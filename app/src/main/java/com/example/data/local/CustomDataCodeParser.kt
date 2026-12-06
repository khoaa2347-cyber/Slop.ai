package com.example.data.local

import com.example.core.TextNormalizer
import com.example.data.model.CustomAiProfile
import com.example.data.model.StudySubject
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

enum class CodeFormatMode(val label: String) {
    AUTO("Tự động"),
    MARKDOWN("Markdown"),
    JSON("JSON"),
}

data class ParsedCustomData(
    val detectedFormat: CodeFormatMode,
    val aiProfile: CustomAiProfile?,
    val entries: List<KnowledgeEntity>,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
) {
    val isValid: Boolean
        get() = errors.isEmpty() && (entries.isNotEmpty() || (aiProfile != null && !aiProfile.isEmpty))
}

/**
 * Bộ phân tích cú pháp thuần dữ liệu (JSON & Markdown đơn giản) cho phép người dùng tự viết code
 * để nạp thêm kiến thức vào kho và dạy thông tin/quy tắc riêng cho AI.
 */
object CustomDataCodeParser {

    fun parse(rawInput: String, mode: CodeFormatMode = CodeFormatMode.AUTO): ParsedCustomData {
        val text = rawInput
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .removePrefix("\uFEFF")
            .trim()

        if (text.isBlank()) {
            return ParsedCustomData(
                detectedFormat = if (mode == CodeFormatMode.AUTO) CodeFormatMode.MARKDOWN else mode,
                aiProfile = null,
                entries = emptyList(),
                errors = listOf("Chưa có nội dung code. Hãy dán code, chọn tệp hoặc bấm \"Chèn mẫu\"."),
            )
        }

        val resolvedFormat = when (mode) {
            CodeFormatMode.JSON -> CodeFormatMode.JSON
            CodeFormatMode.MARKDOWN -> CodeFormatMode.MARKDOWN
            CodeFormatMode.AUTO -> {
                val stripped = stripMarkdownCodeFence(text)
                if (stripped.startsWith("{") || stripped.startsWith("[")) {
                    CodeFormatMode.JSON
                } else {
                    CodeFormatMode.MARKDOWN
                }
            }
        }

        return when (resolvedFormat) {
            CodeFormatMode.JSON -> parseJson(stripMarkdownCodeFence(text))
            else -> parseMarkdown(text)
        }
    }

    private fun stripMarkdownCodeFence(text: String): String {
        val trimmed = text.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        if (firstNewline == -1) return trimmed
        val body = trimmed.substring(firstNewline + 1)
        val lastFence = body.lastIndexOf("```")
        return if (lastFence >= 0) body.substring(0, lastFence).trim() else body.trim()
    }

    // ==================== JSON PARSER ====================

    private fun parseJson(text: String): ParsedCustomData {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val entries = mutableListOf<KnowledgeEntity>()
        var profile: CustomAiProfile? = null

        val root = try {
            JSONTokener(text).nextValue()
        } catch (e: JSONException) {
            val detail = e.message?.take(140) ?: "sai cú pháp"
            return ParsedCustomData(
                detectedFormat = CodeFormatMode.JSON,
                aiProfile = null,
                entries = emptyList(),
                errors = listOf(
                    "Lỗi cú pháp JSON: $detail. Mẹo: kiểm tra dấu ngoặc kép \"...\", ngoặc nhọn { } và xóa dấu phẩy thừa ở phần tử cuối."
                ),
            )
        }

        when (root) {
            is JSONArray -> {
                for (i in 0 until root.length()) {
                    val item = root.optJSONObject(i)
                    if (item == null) {
                        errors += "Phần tử #${i + 1}: Phải là một đối tượng JSON { ... }."
                    } else {
                        parseJsonEntry(item, i + 1, entries, errors, warnings)
                    }
                }
            }

            is JSONObject -> {
                val profileObj = root.optJSONObject("ai_profile")
                    ?: root.optJSONObject("ai")
                    ?: root.optJSONObject("ho_so_ai")
                if (profileObj != null) {
                    profile = parseJsonProfile(profileObj)
                }

                val entriesArr = root.optJSONArray("entries")
                    ?: root.optJSONArray("knowledge")
                    ?: root.optJSONArray("kho")
                    ?: root.optJSONArray("items")

                if (entriesArr != null) {
                    for (i in 0 until entriesArr.length()) {
                        val item = entriesArr.optJSONObject(i)
                        if (item == null) {
                            errors += "Mục #${i + 1} trong entries: Phải là đối tượng JSON { ... }."
                        } else {
                            parseJsonEntry(item, i + 1, entries, errors, warnings)
                        }
                    }
                } else if (root.has("title") || root.has("tieu_de")) {
                    // Single entry object shortcut
                    parseJsonEntry(root, 1, entries, errors, warnings)
                } else if (profileObj == null) {
                    errors += "JSON cần có khóa \"entries\" (danh sách kiến thức), \"ai_profile\" (thông tin AI), hoặc \"title\" (nếu nạp 1 mục)."
                }
            }

            else -> {
                errors += "Nội dung JSON phải bắt đầu bằng { ... } hoặc [ ... ]."
            }
        }

        if (errors.isEmpty() && entries.isEmpty() && (profile == null || profile.isEmpty)) {
            errors += "Không tìm thấy mục kiến thức hoặc quy tắc AI nào hợp lệ trong JSON."
        }

        return ParsedCustomData(
            detectedFormat = CodeFormatMode.JSON,
            aiProfile = profile?.takeIf { !it.isEmpty },
            entries = entries,
            errors = errors,
            warnings = warnings,
        )
    }

    private fun parseJsonProfile(obj: JSONObject): CustomAiProfile {
        val name = firstNonBlank(obj, "name", "ten", "role", "vai_tro")
        val style = firstNonBlank(obj, "style", "phong_cach", "tone")
        val facts = mutableListOf<String>()

        fun collectFacts(key: String) {
            val raw = obj.opt(key) ?: return
            when (raw) {
                is JSONArray -> {
                    for (i in 0 until raw.length()) {
                        val s = raw.optString(i).trim()
                        if (s.isNotEmpty()) facts += s
                    }
                }
                is String -> {
                    raw.lines().map { it.trim().removePrefix("-").trim() }
                        .filter { it.isNotEmpty() }
                        .forEach { facts += it }
                }
            }
        }
        collectFacts("facts")
        collectFacts("rules")
        collectFacts("ghi_nho")
        collectFacts("thong_tin")

        return CustomAiProfile(
            name = name,
            style = style,
            facts = facts.distinct(),
        )
    }

    private fun parseJsonEntry(
        obj: JSONObject,
        index: Int,
        out: MutableList<KnowledgeEntity>,
        errors: MutableList<String>,
        warnings: MutableList<String>,
    ) {
        val title = firstNonBlank(obj, "title", "tieu_de", "name", "ten")
        if (title.isBlank()) {
            errors += "Mục #$index: Thiếu trường \"title\" (hoặc \"tieu_de\")."
            return
        }

        val rawSubject = firstNonBlank(obj, "subject", "mon", "mon_hoc")
        val subject = normalizeSubject(rawSubject)
        if (rawSubject.isNotBlank() && subject == StudySubject.KHAC && TextNormalizer.normalize(rawSubject) !in setOf("khac", "other")) {
            warnings += "Mục \"$title\": Mã môn \"$rawSubject\" chưa chuẩn → tự xếp vào mục Khác."
        }

        val level = firstNonBlank(obj, "level", "cap_do", "lop").ifBlank { "Tự thêm" }
        val summary = firstNonBlank(obj, "summary", "tom_tat", "y_chinh")
        val formula = firstNonBlank(obj, "formula", "outline", "dan_y", "cong_thuc")
        val explanation = firstNonBlank(obj, "explanation", "content", "noi_dung", "giai_thich", "answer", "tra_loi")
        val example = firstNonBlank(obj, "example", "quotes", "vi_du", "dan_chung")

        if (summary.isBlank() && explanation.isBlank() && formula.isBlank()) {
            errors += "Mục \"$title\": Cần có ít nhất một trong các trường \"summary\", \"content\" (hoặc \"formula\"/\"outline\")."
            return
        }

        val extraKeywords = buildString {
            val kwAny = obj.opt("keywords") ?: obj.opt("tu_khoa")
            when (kwAny) {
                is JSONArray -> {
                    for (i in 0 until kwAny.length()) {
                        append(kwAny.optString(i)).append(", ")
                    }
                }
                is String -> append(kwAny)
            }
        }.trim()

        val rawId = firstNonBlank(obj, "id", "ma")
        val safeId = buildUserId(rawId, title, index)

        out += KnowledgeEntity(
            id = safeId,
            subject = subject.name,
            level = level,
            title = title,
            summary = summary.ifBlank { explanation.lines().firstOrNull()?.take(160).orEmpty() },
            formula = formula,
            explanation = explanation.ifBlank { summary },
            example = example,
            keywordsNormalized = buildNormalizedKeywords(title, summary, extraKeywords),
        )
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val value = obj.opt(k)
            val str = when (value) {
                is JSONArray -> (0 until value.length()).map { value.optString(it).trim() }.filter { it.isNotEmpty() }.joinToString("\n")
                else -> value?.toString()?.trim().orEmpty()
            }
            if (str.isNotBlank()) return str
        }
        return ""
    }

    // ==================== MARKDOWN PARSER ====================

    private data class RawBlock(val startLine: Int, val lines: List<String>)

    private fun parseMarkdown(text: String): ParsedCustomData {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val entries = mutableListOf<KnowledgeEntity>()
        var mergedProfile = CustomAiProfile()

        val allLines = text.lines()
        val blocks = mutableListOf<RawBlock>()
        var currentLines = mutableListOf<String>()
        var blockStart = 1

        allLines.forEachIndexed { idx, line ->
            val trimmed = line.trim()
            if (trimmed.matches(Regex("^-{3,}$"))) {
                if (currentLines.any { it.isNotBlank() }) {
                    blocks += RawBlock(blockStart, currentLines.toList())
                }
                currentLines = mutableListOf()
                blockStart = idx + 2
            } else {
                if (currentLines.isEmpty() && trimmed.isBlank()) {
                    blockStart = idx + 2
                } else {
                    currentLines += line
                }
            }
        }
        if (currentLines.any { it.isNotBlank() }) {
            blocks += RawBlock(blockStart, currentLines.toList())
        }

        val keyValueRegex = Regex("^([a-zA-Z0-9_À-ỹà-ỹ\\s]{1,24})\\s*:\\s*(.*)$")

        blocks.forEachIndexed { blockIdx, block ->
            val nonEmpty = block.lines.dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() }
            if (nonEmpty.isEmpty()) return@forEachIndexed
            val firstLine = nonEmpty.first().trim()

            // Skip comment-only blocks starting with //
            if (nonEmpty.all { it.trim().startsWith("//") }) return@forEachIndexed

            if (firstLine.equals("@ai", ignoreCase = true) || firstLine.equals("[ai]", ignoreCase = true)) {
                var pName = ""
                var pStyle = ""
                val pFacts = mutableListOf<String>()
                var lastKey = ""

                for (rawLine in nonEmpty.drop(1)) {
                    val trimmed = rawLine.trim()
                    if (trimmed.isBlank() || trimmed.startsWith("//")) continue
                    val match = keyValueRegex.matchEntire(trimmed)
                    if (match != null) {
                        val key = TextNormalizer.normalize(match.groupValues[1]).replace(' ', '_')
                        val value = match.groupValues[2].trim()
                        lastKey = key
                        when (key) {
                            "ten", "name", "vai_tro", "role" -> if (value.isNotEmpty()) pName = value
                            "phong_cach", "style", "tone" -> if (value.isNotEmpty()) pStyle = value
                            "ghi_nho", "fact", "facts", "quy_tac", "rule", "rules", "thong_tin" ->
                                if (value.isNotEmpty()) pFacts += value
                        }
                    } else if (trimmed.startsWith("-") || trimmed.startsWith("•") || trimmed.startsWith("*")) {
                        val bullet = trimmed.drop(1).trim()
                        if (bullet.isNotEmpty()) pFacts += bullet
                    } else if (lastKey in setOf("ghi_nho", "fact", "facts", "quy_tac", "rule", "rules", "thong_tin")) {
                        pFacts += trimmed
                    } else if (lastKey in setOf("phong_cach", "style", "tone")) {
                        pStyle = listOf(pStyle, trimmed).filter { it.isNotEmpty() }.joinToString(" ")
                    }
                }
                mergedProfile = mergedProfile.mergeWith(CustomAiProfile(pName, pStyle, pFacts))
                return@forEachIndexed
            }

            // Regular Knowledge Entry block
            val fields = linkedMapOf<String, StringBuilder>()
            var activeField: String? = null

            for (rawLine in nonEmpty) {
                val trimmed = rawLine.trim()
                if (trimmed.startsWith("//")) continue

                if (trimmed.startsWith("# ") && !fields.containsKey("title")) {
                    fields["title"] = StringBuilder(trimmed.removePrefix("# ").trim())
                    activeField = "title"
                    continue
                }

                val match = keyValueRegex.matchEntire(trimmed)
                val normalizedKey = match?.let { mapMarkdownFieldKey(it.groupValues[1]) }
                if (match != null && normalizedKey != null) {
                    activeField = normalizedKey
                    val value = match.groupValues[2].trim()
                    val existing = fields.getOrPut(normalizedKey) { StringBuilder() }
                    if (value.isNotEmpty()) {
                        if (existing.isNotEmpty()) existing.append('\n')
                        existing.append(value)
                    }
                } else if (activeField != null) {
                    val existing = fields.getOrPut(activeField) { StringBuilder() }
                    if (existing.isNotEmpty()) existing.append('\n')
                    existing.append(rawLine.trimEnd())
                } else if (trimmed.isNotEmpty()) {
                    // Freeform content appended to explanation if user started with # Title
                    val existing = fields.getOrPut("content") { StringBuilder() }
                    if (existing.isNotEmpty()) existing.append('\n')
                    existing.append(trimmed)
                }
            }

            val title = fields["title"]?.toString()?.trim().orEmpty()
            if (title.isBlank()) {
                errors += "Khối #${blockIdx + 1} (dòng ${block.startLine}): Thiếu tiêu đề. Hãy thêm dòng `title: Tên bài học` (hoặc `# Tên bài học`)."
                return@forEachIndexed
            }

            val rawSubject = fields["subject"]?.toString()?.trim().orEmpty()
            val subject = normalizeSubject(rawSubject)
            if (rawSubject.isNotBlank() && subject == StudySubject.KHAC && TextNormalizer.normalize(rawSubject) !in setOf("khac", "other")) {
                warnings += "Khối \"$title\": Mã môn \"$rawSubject\" chưa chuẩn → tự xếp vào Khác."
            }

            val level = fields["level"]?.toString()?.trim().orEmpty().ifBlank { "Tự thêm" }
            val keywords = fields["keywords"]?.toString()?.trim().orEmpty()
            val summary = fields["summary"]?.toString()?.trim().orEmpty()
            val formula = fields["formula"]?.toString()?.trim().orEmpty()
            val content = fields["content"]?.toString()?.trim().orEmpty()
            val example = fields["example"]?.toString()?.trim().orEmpty()

            if (summary.isBlank() && content.isBlank() && formula.isBlank()) {
                errors += "Khối \"$title\" (dòng ${block.startLine}): Cần có ít nhất `summary:`, `content:` hoặc `outline:`/`formula:`."
                return@forEachIndexed
            }

            val rawId = fields["id"]?.toString()?.trim().orEmpty()
            entries += KnowledgeEntity(
                id = buildUserId(rawId, title, entries.size + 1),
                subject = subject.name,
                level = level,
                title = title,
                summary = summary.ifBlank { content.lines().firstOrNull()?.take(160).orEmpty() },
                formula = formula,
                explanation = content.ifBlank { summary },
                example = example,
                keywordsNormalized = buildNormalizedKeywords(title, summary, keywords),
            )
        }

        if (errors.isEmpty() && entries.isEmpty() && mergedProfile.isEmpty) {
            errors += "Không nhận diện được mục kiến thức hoặc khối `@ai` nào. Hãy xem tab **Hướng dẫn** để chèn mẫu nhanh."
        }

        return ParsedCustomData(
            detectedFormat = CodeFormatMode.MARKDOWN,
            aiProfile = mergedProfile.takeIf { !it.isEmpty },
            entries = entries,
            errors = errors,
            warnings = warnings,
        )
    }

    private fun mapMarkdownFieldKey(rawKey: String): String? {
        return when (TextNormalizer.normalize(rawKey).replace(' ', '_')) {
            "id", "ma" -> "id"
            "title", "tieu_de", "ten", "bai", "cau_hoi", "q" -> "title"
            "subject", "mon", "mon_hoc", "loai" -> "subject"
            "level", "cap_do", "lop" -> "level"
            "keywords", "keyword", "tu_khoa", "tag", "tags" -> "keywords"
            "summary", "tom_tat", "y_chinh" -> "summary"
            "formula", "outline", "dan_y", "cong_thuc", "khung" -> "formula"
            "content", "explanation", "noi_dung", "giai_thich", "phan_tich", "tra_loi", "answer", "a" -> "content"
            "example", "examples", "quotes", "quote", "vi_du", "dan_chung", "tho" -> "example"
            else -> null
        }
    }

    private fun normalizeSubject(raw: String): StudySubject {
        val norm = TextNormalizer.normalize(raw).replace('_', ' ').trim()
        return when {
            norm in setOf("toan", "toan hoc", "math") -> StudySubject.TOAN
            norm in setOf("van", "ngu van", "van hoc", "tho", "literature") -> StudySubject.VAN
            norm in setOf("ly", "vat ly", "physics") -> StudySubject.LY
            norm in setOf("hoa", "hoa hoc", "chemistry") -> StudySubject.HOA
            norm in setOf("sinh", "sinh hoc", "biology") -> StudySubject.SINH
            norm in setOf("meo", "meo vat", "doi song", "tips") -> StudySubject.MEO_VAT
            else -> StudySubject.KHAC
        }
    }

    private fun buildUserId(rawId: String, title: String, fallbackIndex: Int): String {
        val base = rawId.ifBlank { title }
        val slug = TextNormalizer.normalize(base)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "muc_$fallbackIndex" }
        return if (slug.startsWith(USER_KNOWLEDGE_ID_PREFIX)) slug else "$USER_KNOWLEDGE_ID_PREFIX$slug"
    }

    private fun buildNormalizedKeywords(title: String, summary: String, extraKeywords: String): String {
        val parts = listOf(extraKeywords, title, summary)
            .map { TextNormalizer.normalize(it) }
            .filter { it.isNotBlank() }
        return parts.joinToString(", ")
    }

    // ==================== EXPORTER ====================

    fun exportToJson(profile: CustomAiProfile, userEntries: List<KnowledgeEntity>): String {
        val root = JSONObject()
        if (!profile.isEmpty) {
            val pObj = JSONObject()
            if (profile.name.isNotBlank()) pObj.put("name", profile.name)
            if (profile.style.isNotBlank()) pObj.put("style", profile.style)
            val factsArr = JSONArray()
            profile.facts.forEach { factsArr.put(it) }
            pObj.put("facts", factsArr)
            root.put("ai_profile", pObj)
        }

        val arr = JSONArray()
        userEntries.forEach { e ->
            val obj = JSONObject()
            obj.put("id", e.id.removePrefix(USER_KNOWLEDGE_ID_PREFIX))
            obj.put("subject", e.subject)
            obj.put("level", e.level)
            obj.put("title", e.title)
            obj.put("summary", e.summary)
            if (e.formula.isNotBlank()) {
                val key = if (e.subject == StudySubject.VAN.name) "outline" else "formula"
                obj.put(key, e.formula)
            }
            obj.put("content", e.explanation)
            if (e.example.isNotBlank()) obj.put("example", e.example)
            obj.put("keywords", e.keywordsNormalized)
            arr.put(obj)
        }
        root.put("entries", arr)
        return root.toString(2)
    }

    // ==================== TEMPLATES & GUIDE SAMPLES ====================

    const val SAMPLE_MARKDOWN = """@ai
ten: Gia sư riêng của mình
phong_cach: Ngắn gọn, có gạch đầu dòng và dẫn chứng rõ ràng
ghi_nho: Mình đang ôn thi học kỳ môn Văn và Toán
---
title: Hình tượng người lính Tây Tiến (Ý trọng tâm)
subject: VAN
level: THPT
keywords: tay tien, nguoi linh, quang dung, bi trang, hao hoa
summary: Vẻ đẹp lẫm liệt, hào hoa, lãng mạn và cái chết bi tráng của đoàn binh Tây Tiến.
outline: 1. Ngoại hình oai phong (không mọc tóc, xanh màu lá) | 2. Tâm hồn hào hoa (mơ Hà Nội dáng kiều thơm) | 3. Hy sinh bi tráng (áo bào thay chiếu)
content: Quang Dũng không né tránh hiện thực gian khổ, bệnh sốt rét rừng mà nâng nó lên bằng cảm hứng lãng mạn và tinh thần bi tráng, coi cái chết nhẹ tựa lông hồng.
example: "Tây Tiến đoàn binh không mọc tóc / Quân xanh màu lá dữ oai hùm"
---
title: Lịch học ôn thi của mình
subject: KHAC
level: Cá nhân
keywords: lich hoc, thoi khoa bieu, on thi
summary: Thứ 2-4-6 ôn Toán và Lý; Thứ 3-5-7 ôn Ngữ văn và Tiếng Anh.
content: Mỗi tối học 2 ca theo phương pháp Pomodoro (25 phút học – 5 phút nghỉ), bắt đầu từ 19h30 đến 21h30."""

    const val SAMPLE_JSON = """{
  "ai_profile": {
    "name": "Gia sư riêng của mình",
    "style": "Thân thiện, dễ hiểu, luôn tóm ý chính trước",
    "facts": [
      "Mình thích ví dụ thực tế ngắn gọn",
      "Khi hỏi môn Văn hãy trích kèm 1–2 câu thơ dẫn chứng"
    ]
  },
  "entries": [
    {
      "id": "ve_dep_song_huong",
      "subject": "VAN",
      "level": "THPT",
      "title": "Vẻ đẹp sông Hương trong lòng Huế",
      "keywords": ["song huong", "hue", "dieu slow", "hoang phu ngoc tuong"],
      "summary": "Khi chảy vào Huế, sông Hương uốn lượn mềm mại như điệu slow tình cảm.",
      "outline": "Chuyển dòng mềm mại | Lưu luyến qua Cồn Hến | Ánh hoa đăng rực rỡ",
      "content": "Tác giả so sánh sông Hương với dòng sông Xen của Pa-ri, sông Đa-nuýp của Bu-đa-pét và xem nhịp chảy chậm rãi như điệu slow trữ tình dành riêng cho xứ Huế.",
      "example": "Đấy cũng chính là điệu slow tình cảm dành riêng cho Huế."
    }
  ]
}"""

    const val SAMPLE_AI_ONLY = """@ai
ten: Trợ lý học tập cá nhân
phong_cach: Súc tích, đi thẳng vào đáp án rồi mới giải thích ngắn
ghi_nho:
- Mình tên là Minh, học lớp 9
- Luôn nhắc mình kiểm tra lại đơn vị khi giải Lý và Hóa"""

    const val AI_HELPER_PROMPT = """Hãy tạo cho tôi một file JSON đúng định dạng sau để nạp vào ứng dụng Gia Sư AI (KHÔNG thêm chữ giải thích thừa ngoài khối JSON).
Chủ đề tôi muốn nạp: [NHẬP CHỦ ĐỀ / ĐỀ CƯƠNG CỦA BẠN Ở ĐÂY]

Định dạng bắt buộc:
{
  "entries": [
    {
      "id": "ten_khong_dau",
      "subject": "VAN",
      "level": "THPT",
      "title": "Tiêu đề ngắn gọn",
      "keywords": ["tu khoa 1", "tu khoa 2"],
      "summary": "Tóm tắt 1-2 câu",
      "outline": "Dàn ý hoặc công thức chính",
      "content": "Phân tích / giải thích chi tiết dễ hiểu",
      "example": "Dẫn chứng thơ/văn hoặc ví dụ minh họa"
    }
  ]
}
(Mã subject hợp lệ: TOAN, VAN, LY, HOA, SINH, MEO_VAT, KHAC)"""
}
