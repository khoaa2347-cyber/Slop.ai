package com.example.data.remote

import android.util.Log
import com.example.data.model.Citation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
 * Used automatically when an APK built on GitHub Actions does not include
 * `app/google-services.json`, so users can search online over Wi-Fi immediately
 * without configuring secrets or signing in.
 */
class FreeWebSearchRepository {

    companion object {
        private const val TAG = "FreeWebSearch"
        private const val USER_AGENT = "GiaSuAI-Android/1.0 (Educational Study App)"
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 10_000

        private val leadingNoise = listOf(
            "cho minh hoi", "cho toi hoi", "cho em hoi", "cho hoi",
            "hay giai thich", "giai thich ve", "giai thich cho minh", "giai thich",
            "tim hieu ve", "tra cuu ve", "tra cuu", "tim kiem", "search",
            "tom tat ve", "tom tat", "gioi thieu ve", "gioi thieu",
            "ban biet gi ve", "noi ve", "ke ve", "dinh nghia", "khai niem",
            "what is", "who is", "tell me about", "explain",
        )

        private val trailingNoise = listOf(
            "la gi", "la ai", "la nhu the nao", "nhu the nao", "the nao",
            "o dau", "khi nao", "nam nao", "bao nhieu", "tai sao", "vi sao",
            "co nghia la gi", "nghia la gi", "la sao", "vay ban", "nhi", "nhe", "nha", "a",
        )
    }

    suspend fun searchLive(rawQuery: String): FreeWebSearchResult? = withContext(Dispatchers.IO) {
        val cleaned = cleanSearchQuery(rawQuery)
        if (cleaned.length < 2) return@withContext null

        // 1. Try Vietnamese Wikipedia first
        val viResult = queryWikipedia(lang = "vi", query = cleaned, originalPrompt = rawQuery)
        if (viResult != null) return@withContext viResult

        // 2. Fallback to English Wikipedia for English/international terms
        queryWikipedia(lang = "en", query = cleaned, originalPrompt = rawQuery)
    }

    private fun cleanSearchQuery(raw: String): String {
        var s = raw.trim()
            .replace(Regex("[?!。？！]+$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val lower = s.lowercase()
        for (prefix in leadingNoise) {
            if (lower.startsWith("$prefix ")) {
                s = s.substring(prefix.length).trim()
                break
            }
        }
        val lowerAfter = s.lowercase()
        for (suffix in trailingNoise) {
            if (lowerAfter.endsWith(" $suffix") && s.length > suffix.length + 2) {
                s = s.substring(0, s.length - suffix.length).trim()
                break
            }
        }
        return s.trim('"', '\'', '“', '”', ':', '-', ' ')
    }

    private fun queryWikipedia(
        lang: String,
        query: String,
        originalPrompt: String,
    ): FreeWebSearchResult? {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val searchUrl = "https://$lang.wikipedia.org/w/api.php" +
                "?action=query&list=search&srsearch=$encoded&srlimit=3&utf8=1&format=json"
            val searchJson = httpGet(searchUrl) ?: return null
            val searchArr = JSONObject(searchJson)
                .optJSONObject("query")
                ?.optJSONArray("search")
                ?: return null
            if (searchArr.length() == 0) return null

            val topTitle = searchArr.getJSONObject(0).optString("title").trim()
            if (topTitle.isBlank()) return null

            val relatedTitles = mutableListOf<String>()
            val citations = mutableListOf<Citation>()

            val titleEncoded = URLEncoder.encode(topTitle.replace(' ', '_'), "UTF-8")
            val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$titleEncoded"
            val summaryRaw = httpGet(summaryUrl)
            val summaryObj = summaryRaw?.let { runCatching { JSONObject(it) }.getOrNull() }

            val extract = summaryObj?.optString("extract").orEmpty().trim()
            val description = summaryObj?.optString("description").orEmpty().trim()
            val pageUrl = summaryObj
                ?.optJSONObject("content_urls")
                ?.optJSONObject("desktop")
                ?.optString("page")
                ?.takeIf { it.isNotBlank() }
                ?: "https://$lang.wikipedia.org/wiki/$titleEncoded"

            citations.add(Citation(title = "$topTitle — Wikipedia (${lang.uppercase()})", url = pageUrl))

            for (i in 1 until searchArr.length()) {
                val itemTitle = searchArr.getJSONObject(i).optString("title").trim()
                if (itemTitle.isNotBlank()) {
                    relatedTitles.add(itemTitle)
                    val enc = URLEncoder.encode(itemTitle.replace(' ', '_'), "UTF-8")
                    citations.add(
                        Citation(
                            title = "$itemTitle — Wikipedia",
                            url = "https://$lang.wikipedia.org/wiki/$enc",
                        )
                    )
                }
            }

            if (extract.isBlank()) {
                val snippet = stripHtml(searchArr.getJSONObject(0).optString("snippet"))
                if (snippet.isBlank()) return null
                val md = buildString {
                    appendLine("Mình vừa tra cứu trực tuyến qua Wi-Fi cho câu hỏi **\"$originalPrompt\"**:")
                    appendLine()
                    appendLine("### $topTitle")
                    appendLine(snippet)
                    if (relatedTitles.isNotEmpty()) {
                        appendLine()
                        appendLine("**Chủ đề liên quan:** ${relatedTitles.joinToString(" · ") { "_${it}_" }}")
                    }
                    appendLine()
                    appendLine("_Bạn có thể bấm vào thẻ nguồn bên dưới để đọc đầy đủ bài viết nhé!_")
                }.trim()
                return FreeWebSearchResult(markdown = md, citations = citations)
            }

            val md = buildString {
                appendLine(
                    if (lang == "vi")
                        "Mình vừa tra cứu trực tuyến qua Wi-Fi và tìm thấy thông tin về **$topTitle**:"
                    else
                        "Mình tìm thấy bài viết quốc tế (Wikipedia EN) về **$topTitle**:"
                )
                appendLine()
                appendLine("### $topTitle")
                if (description.isNotBlank()) {
                    appendLine("_${description.replaceFirstChar { it.uppercase() }}_")
                    appendLine()
                }
                appendLine(extract)
                if (relatedTitles.isNotEmpty()) {
                    appendLine()
                    appendLine("**Chủ đề liên quan bạn có thể hỏi thêm:**")
                    relatedTitles.forEach { t -> appendLine("- **$t**") }
                }
                appendLine()
                appendLine("_Nguồn: tra cứu trực tuyến miễn phí qua Wikipedia (không cần đăng nhập). Bấm thẻ liên kết bên dưới để xem chi tiết._")
            }.trim()

            FreeWebSearchResult(markdown = md, citations = citations)
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia ($lang) lookup failed: ${e.message}")
            null
        }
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

    private fun stripHtml(html: String): String =
        html.replace(Regex("<[^>]+>"), "")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
}
