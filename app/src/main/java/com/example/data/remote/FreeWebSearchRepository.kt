package com.example.data.remote

import android.util.Log
import com.example.core.TextNormalizer
import com.example.data.model.Citation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class FreeWebSearchResult(
    val markdown: String,
    val citations: List<Citation>,
)

/**
 * Zero-key, zero-setup live Wi-Fi knowledge search backed by the official public
 * Wikipedia REST & Action API (Vietnamese first, English fallback).
 *
 * Lookup priority for pinpoint accuracy:
 * 1. Direct exact page summary (following redirects, e.g. "ma túy" -> "Ma túy")
 * 2. OpenSearch title suggestion (handles spelling/diacritic variants like "ma tuý" vs "ma túy")
 * 3. Full-text search reranked by normalized title closeness (prevents unrelated long titles)
 */
class FreeWebSearchRepository {

    companion object {
        private const val TAG = "FreeWebSearch"
        private const val USER_AGENT = "GiaSuAI-Android/1.0 (Educational Study App)"
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 10_000

        // Normalized (accent-free) leading/trailing Vietnamese & English question wrappers
        private val leadingPhrases: List<List<String>> = listOf(
            "cho minh hoi ve", "cho minh hoi", "cho toi hoi ve", "cho toi hoi",
            "cho em hoi ve", "cho em hoi", "cho hoi ve", "cho hoi",
            "hay giai thich ve", "hay giai thich", "giai thich cho minh ve",
            "giai thich cho minh", "giai thich ve", "giai thich ngan gon ve",
            "giai thich ngan gon", "giai thich",
            "tim hieu ve", "tra cuu ve", "tra cuu", "tim kiem ve", "tim kiem", "search",
            "tom tat ve", "tom tat", "gioi thieu ve", "gioi thieu",
            "ban biet gi ve", "noi ro ve", "noi ve", "ke ve", "dinh nghia ve", "dinh nghia",
            "khai niem ve", "khai niem", "thong tin ve", "hoi ve",
            "what is a", "what is the", "what is", "what are", "who is", "who was",
            "tell me about", "define", "explain",
        ).map { it.split(' ') }

        private val trailingPhrases: List<List<String>> = listOf(
            "la cai gi vay ban", "la cai gi vay", "la cai gi the", "la cai gi",
            "la gi vay ban", "la gi vay", "la gi the", "la gi nhi", "la gi a", "la gi",
            "la ai vay ban", "la ai vay", "la ai the", "la ai nhi", "la ai a", "la ai",
            "la nhu the nao", "nhu the nao", "la sao vay", "la sao", "the nao",
            "co nghia la gi", "nghia la gi", "co tac dung gi", "dung de lam gi",
            "o dau vay", "o dau", "khi nao", "nam nao", "bao nhieu",
            "vay ban", "vay a", "nhi", "nhe", "nha", "voi", "a",
        ).map { it.split(' ') }
    }

    private data class WikiSummary(
        val title: String,
        val extract: String,
        val pageUrl: String,
        val isDisambiguation: Boolean,
    )

    fun buildGoogleSearchCitation(rawQuery: String): Citation {
        val encoded = URLEncoder.encode(rawQuery.trim(), "UTF-8")
        return Citation(
            title = "Tìm Google trên Chrome",
            url = "https://www.google.com/search?q=$encoded",
        )
    }

    /**
     * Prevents conversational/generative prompts ("biết viết code không", "làm thơ", "viết văn"...)
     * from being sent to Wikipedia and returning unrelated articles like "Chữ viết".
     */
    fun isConversationalOrCommand(rawQuery: String): Boolean {
        val norm = TextNormalizer.normalize(rawQuery)
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (norm.isEmpty()) return true
        val patterns = listOf(
            "biet viet code", "viet code", "co biet ", "biet lam ", "ban biet ",
            "co the ", "giup minh viet", "viet cho minh", "viet giup", "lam giup",
            "viet bai van", "lam tho", "ke chuyen", "dich sang", "dich cau",
            "ban nghi sao", "ban thay sao", "tam su", "noi chuyen", "choi game",
            "tao anh", "ve anh", "ve hinh",
        )
        if (patterns.any { norm.contains(it) }) return true
        if ((norm.startsWith("biet ") || norm.startsWith("co ")) &&
            (norm.endsWith(" khong") || norm.endsWith(" ko") || norm.endsWith(" k"))
        ) return true
        return false
    }

    suspend fun searchLive(rawQuery: String): FreeWebSearchResult? = withContext(Dispatchers.IO) {
        if (isConversationalOrCommand(rawQuery)) return@withContext null
        val coreTopic = extractCoreTopic(rawQuery)
        if (coreTopic.length < 2) return@withContext null

        // 1. Vietnamese Wikipedia first
        queryWikipedia(lang = "vi", topic = coreTopic, rawQuery = rawQuery)?.let { return@withContext it }

        // 2. English Wikipedia fallback for international/English terms
        queryWikipedia(lang = "en", topic = coreTopic, rawQuery = rawQuery)
    }

    /**
     * Strips Vietnamese/English question wrappers ("cho mình hỏi ... là gì?") accent-insensitively
     * while preserving the exact original Vietnamese diacritics of the core topic.
     */
    private fun extractCoreTopic(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[?!。？！.,;:]+$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return ""

        var tokens = cleaned.split(' ').filter { it.isNotBlank() }
        var changed = true
        while (changed && tokens.size > 1) {
            changed = false
            val normTokens = tokens.map { TextNormalizer.normalize(it.trim('"', '\'', '“', '”', '(', ')')) }

            for (phrase in leadingPhrases) {
                if (tokens.size > phrase.size && normTokens.subList(0, phrase.size) == phrase) {
                    tokens = tokens.drop(phrase.size)
                    changed = true
                    break
                }
            }
            if (changed) continue

            for (phrase in trailingPhrases) {
                if (tokens.size > phrase.size &&
                    normTokens.subList(tokens.size - phrase.size, tokens.size) == phrase
                ) {
                    tokens = tokens.dropLast(phrase.size)
                    changed = true
                    break
                }
            }
        }
        return tokens.joinToString(" ").trim('"', '\'', '“', '”', ':', '-', ' ')
    }

    private fun queryWikipedia(lang: String, topic: String, rawQuery: String): FreeWebSearchResult? {
        return try {
            val normTopic = TextNormalizer.normalize(topic)

            // Step 1: Direct exact article lookup (follows redirects automatically)
            val directTitle = topic.replaceFirstChar { it.uppercaseChar() }
            fetchSummary(lang, directTitle)?.takeIf { !it.isDisambiguation && it.extract.isNotBlank() }?.let {
                return formatConciseResult(lang, it, rawQuery)
            }

            // Step 2: OpenSearch prefix/accent variant match (e.g., "ma tuý" -> "Ma túy")
            val openCandidates = fetchOpenSearchTitles(lang, topic)
            val bestOpen = pickBestTitle(openCandidates, normTopic)
            if (bestOpen != null) {
                fetchSummary(lang, bestOpen)?.takeIf { !it.isDisambiguation && it.extract.isNotBlank() }?.let {
                    return formatConciseResult(lang, it, rawQuery)
                }
            }

            // Step 3: Full-text search reranked strictly by title relevance
            val searchCandidates = fetchFullTextTitles(lang, topic)
            val bestSearch = pickBestTitle(searchCandidates, normTopic) ?: return null
            val topicTokens = TextNormalizer.tokenizeMeaningful(topic)
            val bestWords = TextNormalizer.wordSet(bestSearch)
            val normBest = TextNormalizer.normalize(bestSearch)
            val matchedTokenCount = topicTokens.count { it in bestWords }
            val minRequired = if (topicTokens.size >= 2) 2 else 1
            if (topicTokens.isNotEmpty() && !normBest.contains(normTopic) && matchedTokenCount < minRequired) {
                return null
            }
            fetchSummary(lang, bestSearch)?.takeIf { !it.isDisambiguation && it.extract.isNotBlank() }?.let {
                return formatConciseResult(lang, it, rawQuery)
            }

            null
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia ($lang) lookup failed: ${e.message}")
            null
        }
    }

    private fun pickBestTitle(candidates: List<String>, normTopic: String): String? {
        if (candidates.isEmpty()) return null
        val topicWords = TextNormalizer.wordSet(normTopic)
        return candidates
            .map { title ->
                val normTitle = TextNormalizer.normalize(title)
                val titleWords = TextNormalizer.wordSet(normTitle)
                var score = 0
                when {
                    normTitle == normTopic -> score += 100
                    normTitle.startsWith("$normTopic (") -> score += 85
                    normTitle.startsWith(normTopic) -> score += 60
                    normTitle.contains(normTopic) -> score += 40
                }
                val matchedWords = topicWords.count { it in titleWords }
                score += matchedWords * 12
                // Prefer concise, exact concept articles over long event/news titles
                score -= (normTitle.length - normTopic.length).coerceAtLeast(0)
                // Slight penalty for disambiguation titles
                if (normTitle.contains("dinh huong") || normTitle.contains("disambiguation")) score -= 50
                title to score
            }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first
    }

    private fun fetchOpenSearchTitles(lang: String, topic: String): List<String> {
        val encoded = URLEncoder.encode(topic, "UTF-8")
        val url = "https://$lang.wikipedia.org/w/api.php" +
            "?action=opensearch&search=$encoded&limit=5&namespace=0&format=json"
        val raw = httpGet(url) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        if (arr.length() < 2) return emptyList()
        val titles = arr.optJSONArray(1) ?: return emptyList()
        return List(titles.length()) { titles.optString(it).trim() }.filter { it.isNotBlank() }
    }

    private fun fetchFullTextTitles(lang: String, topic: String): List<String> {
        val encoded = URLEncoder.encode(topic, "UTF-8")
        val url = "https://$lang.wikipedia.org/w/api.php" +
            "?action=query&list=search&srsearch=$encoded&srlimit=6&utf8=1&format=json"
        val raw = httpGet(url) ?: return emptyList()
        val searchArr = runCatching { JSONObject(raw) }.getOrNull()
            ?.optJSONObject("query")
            ?.optJSONArray("search")
            ?: return emptyList()
        return List(searchArr.length()) {
            searchArr.optJSONObject(it)?.optString("title").orEmpty().trim()
        }.filter { it.isNotBlank() }
    }

    private fun fetchSummary(lang: String, title: String): WikiSummary? {
        val titleEncoded = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
        val url = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$titleEncoded"
        val raw = httpGet(url) ?: return null
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val type = obj.optString("type")
        val resolvedTitle = obj.optString("title").ifBlank { title }.trim()
        val extract = obj.optString("extract").trim()
        val pageUrl = obj
            .optJSONObject("content_urls")
            ?.optJSONObject("desktop")
            ?.optString("page")
            ?.takeIf { it.isNotBlank() }
            ?: "https://$lang.wikipedia.org/wiki/$titleEncoded"
        return WikiSummary(
            title = resolvedTitle,
            extract = extract,
            pageUrl = pageUrl,
            isDisambiguation = type == "disambiguation",
        )
    }

    private fun formatConciseResult(lang: String, summary: WikiSummary, rawQuery: String): FreeWebSearchResult {
        val concise = trimToConciseSentences(summary.extract, maxSentences = 3, maxChars = 420)
        val md = buildString {
            appendLine("### ${summary.title}")
            append(concise)
        }.trim()
        val wikiCitation = Citation(
            title = "${summary.title} — Wikipedia",
            url = summary.pageUrl,
        )
        return FreeWebSearchResult(
            markdown = md,
            citations = listOf(wikiCitation, buildGoogleSearchCitation(rawQuery)),
        )
    }

    /**
     * Keeps the answer short, crisp, and direct (2–3 complete sentences max).
     */
    private fun trimToConciseSentences(text: String, maxSentences: Int, maxChars: Int): String {
        val singlePara = text.replace(Regex("\\s+"), " ").trim()
        if (singlePara.length <= maxChars) return singlePara

        val sentences = singlePara.split(Regex("(?<=[.!?])\\s+"))
        val sb = StringBuilder()
        var count = 0
        for (sentence in sentences) {
            if (count >= maxSentences) break
            if (sb.isNotEmpty() && sb.length + sentence.length + 1 > maxChars) break
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(sentence)
            count++
        }
        return if (sb.isNotEmpty()) sb.toString() else singlePara.take(maxChars).trimEnd() + "…"
    }

    private fun httpGet(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            conn.instanceFollowRedirects = true
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
