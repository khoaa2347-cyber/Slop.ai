package com.example.offline

import com.example.core.TextNormalizer

/**
 * Bộ phân tích Văn học ngoại tuyến trên máy:
 * Khi người dùng dán một đoạn thơ/đoạn văn để phân tích, tìm biện pháp tu từ hoặc xác định thể thơ,
 * engine sẽ đếm tiếng/dòng, nhận diện thể thơ, phát hiện biện pháp tu từ, giọng điệu và gợi ý dàn ý 3 phần.
 */
object LiteratureAnalyzerEngine {

    private val analysisTriggers = listOf(
        "phan tich doan tho",
        "phan tich bai tho",
        "phan tich cau tho",
        "phan tich kho tho",
        "phan tich doan van",
        "phan tich cau van",
        "cam nhan doan tho",
        "cam nhan kho tho",
        "cam nhan doan van",
        "tim bien phap tu tu",
        "chi ra bien phap tu tu",
        "bien phap tu tu trong",
        "xac dinh the tho",
        "the tho nao",
        "the tho gi",
        "phuong thuc bieu dat cua",
        "ptbd cua",
    )

    private val humanActionWords = setOf(
        "khoc", "cuoi", "hat", "ru", "ngu", "thuc", "doi", "cho", "buon", "vui",
        "nho", "thuong", "gian", "hen", "thi tham", "goi", "vay", "om", "hon",
        "dung", "ngoi", "chay", "nhin", "nghe", "ngai", "e then", "ghen", "hon",
        "trach", "than", "khoe", "tram ngam", "lung lo", "chung chinh", "denh dang",
    )

    private val natureWords = setOf(
        "trang", "sao", "may", "gio", "mua", "nang", "song", "bien", "nui", "rung",
        "cay", "hoa", "la", "chim", "troi", "dat", "suong", "khoi", "chieu", "dem",
        "xuan", "ha", "thu", "dong", "buom", "ong", "thuyen", "do", "lua", "tre",
    )

    private val sadToneWords = setOf(
        "buon", "sau", "le", "khoc", "co don", "hiu", "vang", "lanh", "chia ly",
        "xa", "xot", "dau", "dang", "tui", "chet", "tan", "phai", "heo", "mo coi", "nghen",
    )

    private val heroicToneWords = setOf(
        "sung", "giac", "chien", "hung", "hao", "trung", "hieu", "quyet", "xung",
        "thep", "lua", "co do", "doc lap", "tu do", "to quoc", "anh hung", "hi sinh", "tien",
    )

    private val romanticToneWords = setOf(
        "yeu", "nho", "thuong", "em", "anh", "tim", "mo", "say", "nong", "am",
        "diu em", "thuy chung", "ngot", "hoa", "trang", "xuan", "hon", "lang man",
    )

    private val joyfulToneWords = setOf(
        "vui", "tuoi", "cuoi", "ruc ro", "sang", "xanh", "trong", "ron rang", "hat", "binh minh", "hi vong",
    )

    /**
     * Trả về bài phân tích văn học có cấu trúc nếu người dùng dán kèm đoạn thơ / câu văn cần phân tích.
     * Nếu người dùng chỉ hỏi tên tác phẩm ngắn (vd: "phân tích Tây Tiến"), trả về null để tra thẳng kho chuyên đề.
     */
    fun tryAnalyze(rawPrompt: String): String? {
        val trimmed = rawPrompt.trim()
        if (trimmed.length < 24) return null

        val norm = TextNormalizer.normalize(trimmed)
        val hasTrigger = analysisTriggers.any { it in norm }
        val excerpt = extractExcerpt(trimmed, hasTrigger) ?: return null

        val lines = excerpt
            .split('\n', '/')
            .map { it.trim().trim('"', '“', '”', '‘', '’', '\'', '—', '-') }
            .filter { it.any { ch -> ch.isLetter() } }

        if (lines.isEmpty()) return null

        val totalWords = lines.sumOf { countSyllables(it) }
        if (totalWords < 6) return null

        // Phân biệt thơ hay văn xuôi
        val avgSyllables = totalWords.toDouble() / lines.size
        val isLikelyPoem = lines.size >= 2 && avgSyllables <= 11.5

        val poeticForm = if (isLikelyPoem) detectPoeticForm(lines) else "Văn xuôi (đoạn văn)"
        val ptbd = if (isLikelyPoem) "Biểu cảm (kết hợp miêu tả/tự sự nếu có)" else detectProsePtbd(excerpt)
        val devices = detectLiteraryDevices(excerpt, lines)
        val tone = detectTone(excerpt)

        val normExcerpt = TextNormalizer.normalize(excerpt)
        val previewLines = lines.take(8).joinToString("\n") { "> $it" } +
            if (lines.size > 8) "\n> _(...còn ${lines.size - 8} dòng)_" else ""

        return buildString {
            appendLine("### Phân tích Văn học (Ngoại tuyến)")
            appendLine(previewLines)
            appendLine()
            appendLine("**1. Nhận diện hình thức & đọc hiểu nhanh**")
            if (isLikelyPoem) {
                val countsPreview = lines.take(6).joinToString(" – ") { "${countSyllables(it)}" }
                appendLine("- **Thể thơ:** $poeticForm _(số tiếng/dòng: $countsPreview${if (lines.size > 6) "..." else ""}; tổng ${lines.size} dòng)_.")
            } else {
                appendLine("- **Hình thức:** $poeticForm _(~$totalWords tiếng, ${lines.size} câu/đoạn)_.")
            }
            appendLine("- **Phương thức biểu đạt chính:** $ptbd.")
            appendLine("- **Giọng điệu & cảm hứng chủ đạo:** $tone.")
            appendLine()

            appendLine("**2. Biện pháp tu từ & tín hiệu nghệ thuật phát hiện được**")
            if (devices.isEmpty()) {
                appendLine("- Đoạn trích dùng **ngôn ngữ giản dị, giàu sức gợi**, thiên về tả thực hoặc giãi bày cảm xúc tự nhiên. Bạn hãy chú ý thêm các động từ mạnh, tính từ màu sắc/âm thanh và cách ngắt nhịp khi bình sâu.")
            } else {
                devices.forEach { d -> appendLine("- $d") }
            }
            appendLine()

            appendLine("**3. Khung dàn ý phân tích 3 phần (dùng viết đoạn/bài ngay)**")
            appendLine("- **Mở đoạn:** Giới thiệu khái quát tác giả, tác phẩm (nếu có) và trích dẫn ngắn gọn ý chính của đoạn ${if (isLikelyPoem) "thơ" else "văn"} mang âm hưởng _${tone.lowercase()}_.")
            appendLine("- **Thân đoạn – Nội dung:** Làm rõ hình ảnh trung tâm, trạng thái cảm xúc/thông điệp tư tưởng ẩn sau từng ${if (isLikelyPoem) "câu thơ" else "chi tiết"}; tránh diễn xuôi mà cần cắt nghĩa vì sao tác giả chọn từ ngữ đó.")
            appendLine("- **Thân đoạn – Nghệ thuật:** Đánh giá hiệu quả của **${if (isLikelyPoem) poeticForm.lowercase() else "lối viết"}**${if (devices.isNotEmpty()) " kết hợp các biện pháp tu từ đã nêu trên" else ""} (gợi hình – gợi cảm – nhấn mạnh tư tưởng).")
            appendLine("- **Kết đoạn:** Khẳng định giá trị thẩm mỹ, sức lay động của đoạn trích và liên hệ bài học/cảm xúc cá nhân.")

            if ("tho" in normExcerpt || lines.size >= 4) {
                appendLine()
                appendLine("_Mẹo: Bạn có thể nạp thêm dàn ý riêng của thầy/cô vào mục **Kho kiến thức → Nạp code AI** để mình phân tích sát đề cương trên lớp của bạn hơn nữa!_")
            }
        }.trim()
    }

    private fun extractExcerpt(raw: String, hasTrigger: Boolean): String? {
        // 1. Có dấu ngoặc kép "..." hoặc “...”
        val quoteRegex = Regex("[\"“]([^\"”]{18,})[\"”]")
        val quoted = quoteRegex.find(raw)?.groupValues?.getOrNull(1)?.trim()
        if (!quoted.isNullOrBlank() && (hasTrigger || quoted.contains('/') || quoted.contains('\n'))) {
            return quoted
        }

        // 2. Có dấu hai chấm diikuti đoạn thơ/văn (vd: "Phân tích đoạn thơ sau: Dữ dội và dịu êm / Ồn ào và lặng lẽ")
        val colonIdx = raw.indexOf(':')
        if (hasTrigger && colonIdx in 4..(raw.length - 16)) {
            val afterColon = raw.substring(colonIdx + 1).trim()
            if (afterColon.length >= 15) return afterColon
        }

        // 3. Có nhiều dòng (dòng 1 là lệnh, các dòng sau là đoạn thơ)
        val rawLines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (hasTrigger && rawLines.size >= 2) {
            val rest = rawLines.drop(1).joinToString("\n")
            if (countSyllables(rest) >= 8) return rest
        }

        // 4. Người dùng dán trực tiếp 1 khổ thơ >= 2 dòng có '/' hoặc xuống dòng ngắn (mà không gõ chữ lệnh)
        if (!hasTrigger && rawLines.size in 2..12) {
            val counts = rawLines.map { countSyllables(it) }
            val allPoemSized = counts.all { it in 4..9 }
            val looksUniformOrLucBat = counts.distinct().size == 1 ||
                (counts.size >= 2 && counts[0] == 6 && counts[1] == 8)
            val noMathSymbols = !raw.contains('=') && !raw.contains('+') && !raw.contains('^') && !raw.contains('{')
            if (allPoemSized && looksUniformOrLucBat && noMathSymbols) {
                return rawLines.joinToString("\n")
            }
        }

        // 5. Có trigger + dấu '/' phân cách câu thơ trên cùng 1 dòng
        if (hasTrigger && raw.contains('/')) {
            val stripped = raw
                .replace(Regex("(?i)^(hãy\\s+)?(phân tích|cảm nhận|tìm biện pháp tu từ|chỉ ra biện pháp tu từ|xác định thể thơ|nêu phương thức biểu đạt)(\\s+(đoạn|bài|khổ|câu)\\s+(thơ|văn))?(\\s+(sau|này|trong))?\\s*[:,-]?\\s*"), "")
                .trim()
            if (countSyllables(stripped) >= 8) return stripped
        }

        return null
    }

    private fun countSyllables(line: String): Int =
        line.replace(Regex("[^\\p{L}\\p{N}\\s-]"), " ")
            .replace('-', ' ')
            .trim()
            .split(Regex("\\s+"))
            .count { it.isNotBlank() }

    private fun detectPoeticForm(lines: List<String>): String {
        val counts = lines.map { countSyllables(it) }
        if (counts.size >= 2 && counts.indices.all { i -> if (i % 2 == 0) counts[i] == 6 else counts[i] == 8 }) {
            return "Lục bát (6 – 8)"
        }
        if (counts.size >= 4 && counts.take(4) == listOf(7, 7, 6, 8)) {
            return "Song thất lục bát (7 – 7 – 6 – 8)"
        }
        val first = counts.first()
        if (counts.all { it == first }) {
            return when (first) {
                4 -> "Thơ 4 chữ"
                5 -> "Thơ 5 chữ (Ngũ ngôn)"
                6 -> "Thơ 6 chữ"
                7 -> when (counts.size) {
                    4 -> "Thất ngôn tứ tuyệt (7 chữ · 4 dòng)"
                    8 -> "Thất ngôn bát cú (7 chữ · 8 dòng)"
                    else -> "Thơ 7 chữ (Thất ngôn)"
                }
                8 -> "Thơ 8 chữ"
                else -> "Thơ $first chữ"
            }
        }
        val dominant = counts.groupingBy { it }.eachCount().maxByOrNull { it.value }
        if (dominant != null && dominant.value >= counts.size - 1 && counts.size >= 4) {
            return "Thơ ${dominant.key} chữ (có biến thể nhẹ)"
        }
        return "Thơ tự do"
    }

    private fun detectProsePtbd(text: String): String {
        val norm = TextNormalizer.normalize(text)
        return when {
            listOf("can phai", "chinh vi vay", "do do", "chung ta nen", "quan diem", "bai hoc", "gia tri").any { it in norm } ->
                "Nghị luận"
            listOf("ngay xua", "hom ay", "anh ay", "co ay", "ong ", "ba ", "noi rang", "ke lai").any { it in norm } ->
                "Tự sự (kết hợp miêu tả/biểu cảm)"
            listOf("la mot loai", "duoc cau tao", "xuat xu", "dien tich", "dan so", "nam trong").any { it in norm } ->
                "Thuyết minh"
            else -> "Miêu tả / Biểu cảm"
        }
    }

    private fun detectLiteraryDevices(excerpt: String, lines: List<String>): List<String> {
        val found = mutableListOf<String>()
        val norm = TextNormalizer.normalize(excerpt)
        val normLines = lines.map { TextNormalizer.normalize(it) }

        // 1. So sánh
        val simileHits = listOf(" nhu la ", " tua nhu ", " giong nhu ", " nhu ", " tua ", " chang bang ")
            .filter { " $norm ".contains(it) }
            .map { it.trim() }
        if (simileHits.isNotEmpty()) {
            found += "**So sánh** (từ so sánh: _\"${simileHits.first()}\"_): làm hình ảnh trở nên cụ thể, sinh động và giàu sức liên tưởng."
        }

        // 2. Điệp cấu trúc / điệp ngữ đầu dòng
        if (normLines.size >= 2) {
            val firstWords = normLines.mapNotNull { it.split(' ').firstOrNull()?.takeIf { w -> w.length >= 2 } }
            val repeatedStart = firstWords.groupingBy { it }.eachCount().filterValues { it >= 2 }.keys
            if (repeatedStart.isNotEmpty()) {
                found += "**Điệp ngữ đầu dòng** (lặp từ _\"${repeatedStart.joinToString(", ")}\"_): tạo nhịp điệu dồn dập, tăng tính nhạc và nhấn mạnh cảm xúc."
            }
        }

        // Điệp từ trong toàn đoạn
        val meaningful = TextNormalizer.tokenizeMeaningful(excerpt)
        val repeatedWords = meaningful.groupingBy { it }.eachCount()
            .filter { (word, count) -> count >= 2 && word.length >= 3 }
            .entries.sortedByDescending { it.value }
            .take(3)
            .map { "${it.key} (${it.value} lần)" }
        if (repeatedWords.isNotEmpty()) {
            found += "**Điệp từ / lặp ý** (${repeatedWords.joinToString(", ")}): tô đậm hình ảnh trung tâm và mạch cảm xúc chủ đạo."
        }

        // 3. Nhân hóa
        val words = TextNormalizer.wordSet(norm)
        val hitNature = natureWords.firstOrNull { it in words }
        val hitAction = humanActionWords.firstOrNull { it in norm }
        if (hitNature != null && hitAction != null) {
            found += "**Dấu hiệu Nhân hóa** (gắn thiên nhiên _\"$hitNature\"_ với trạng thái/hành động con người _\"$hitAction\"_): khiến cảnh vật có hồn, gần gũi với tâm trạng tác giả."
        }

        // 4. Câu hỏi tu từ
        if (excerpt.contains('?')) {
            found += "**Câu hỏi tu từ** (dấu `?`): không nhằm tìm câu trả lời mà để bộc lộ băn khoăn, day dứt hoặc khẳng định sâu sắc hơn."
        }

        // 5. Cảm thán
        if (excerpt.contains('!') || listOf("oi ", "hoi ", "chao oi", "biet bao", "xiet bao").any { it in norm }) {
            found += "**Câu / từ ngữ cảm thán**: bộc lộ trực tiếp cảm xúc dâng trào, tha thiết."
        }

        // 6. Liệt kê
        val commaCount = excerpt.count { it == ',' || it == ';' }
        if (commaCount >= 3) {
            found += "**Liệt kê** (nhiều vế nối tiếp bằng dấu phẩy): mở rộng bức tranh chi tiết, thể hiện sự phong phú hoặc mức độ tăng tiến."
        }

        // 7. Từ láy giàu tính tạo hình (kiểm tra cặp từ 2 tiếng cùng phụ âm đầu hoặc giống nhau)
        val rawWords = excerpt.lowercase().replace(Regex("[^\\p{L}\\s]"), " ").trim().split(Regex("\\s+"))
        val reduplicatives = mutableSetOf<String>()
        for (i in 0 until rawWords.size - 1) {
            val a = rawWords[i]
            val b = rawWords[i + 1]
            if (a.length >= 2 && b.length >= 2 && a == b) {
                reduplicatives += "$a $b"
            }
        }
        if (reduplicatives.isNotEmpty()) {
            found += "**Từ láy toàn bộ** (_${reduplicatives.take(3).joinToString(", ")}_): tăng sức gợi hình, gợi cảm và nhạc tính cho câu văn/thơ."
        }

        return found
    }

    private fun detectTone(excerpt: String): String {
        val norm = TextNormalizer.normalize(excerpt)
        val scores = listOf(
            "Hào hùng, mạnh mẽ, đậm chất bi tráng" to heroicToneWords.count { it in norm },
            "Trữ tình, tha thiết, sâu lắng" to romanticToneWords.count { it in norm },
            "Man mác buồn, suy tư, thương cảm" to sadToneWords.count { it in norm },
            "Tươi vui, trong trẻo, giàu sức sống" to joyfulToneWords.count { it in norm },
        )
        val best = scores.maxByOrNull { it.second }
        return if (best != null && best.second > 0) best.first else "Trầm lắng, chiêm nghiệm, giàu cảm xúc"
    }
}
