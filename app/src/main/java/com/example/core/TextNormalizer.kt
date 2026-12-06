package com.example.core

import java.text.Normalizer
import java.util.Locale

object TextNormalizer {
    private val combiningMarks = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val whitespace = Regex("\\s+")

    /**
     * Common Vietnamese filler words / stopwords stripped during offline semantic matching
     * so casual questions never accidentally trigger unrelated textbook entries.
     */
    val vietnameseStopwords: Set<String> = setOf(
        "la", "gi", "cua", "cho", "minh", "ban", "co", "khong", "ko", "k", "hong", "hông",
        "the", "nao", "sao", "nhu", "va", "hay", "hoac", "thi", "ma", "ne", "a", "ah", "uh",
        "oi", "di", "nhe", "nha", "voi", "ve", "trong", "ngoai", "tren", "duoi", "nay", "kia",
        "do", "day", "hoi", "noi", "biet", "hieu", "xem", "lam", "cach", "tinh", "giai", "bai",
        "tap", "cau", "giup", "to", "toi", "em", "anh", "chi", "thay", "duoc", "dc", "bi",
        "se", "da", "dang", "rat", "qua", "cu", "ra", "len", "xuong", "tu", "den", "bang",
        "mot", "hai", "ba", "nhieu", "it", "khi", "luc", "vi", "nen", "de", "tai", "sao",
        "hay", "gium", "ho", "cai", "con", "nguoi", "vat", "viec", "dieu", "may", "nhung",
        "cac", "moi", "nua", "thoi", "luon", "ngay", "roi", "chua", "phai", "can", "muon",
        "xin", "vui", "long", "thu", "tim", "tra", "cuu", "thong", "tin", "kien", "thuc",
        "cong", "thuc", "dinh", "nghia", "khai", "niem", "giai", "thich", "chi", "tiet",
        "vi", "du", "minh", "hoa", "nang", "cao", "co", "ban", "lop", "mon", "hoc", "so",
    )

    /**
     * Strips Vietnamese diacritics and lowercases text for fast, accent-insensitive offline matching.
     */
    fun normalize(input: String): String {
        val replaced = input
            .replace('đ', 'd')
            .replace('Đ', 'D')
        val decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD)
        return combiningMarks.replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .replace(whitespace, " ")
            .trim()
    }

    /**
     * General word tokenizer used for manual Knowledge Base search filtering.
     */
    fun tokenize(input: String): List<String> {
        return normalize(input)
            .replace(Regex("[^a-z0-9+\\-*/^=(). ]"), " ")
            .split(' ')
            .filter { it.length >= 2 }
            .distinct()
    }

    /**
     * Content-bearing word tokens with Vietnamese stopwords removed for strict offline Q&A matching.
     */
    fun tokenizeMeaningful(input: String): List<String> {
        return normalize(input)
            .replace(Regex("[^a-z0-9 ]"), " ")
            .split(' ')
            .filter { token ->
                token.length >= 2 &&
                    token !in vietnameseStopwords &&
                    !token.all { it.isDigit() }
            }
            .distinct()
    }

    /**
     * Returns whole-word set for fast exact word-boundary checks without accidental substring hits.
     */
    fun wordSet(input: String): Set<String> {
        return normalize(input)
            .replace(Regex("[^a-z0-9 ]"), " ")
            .split(' ')
            .filter { it.isNotBlank() }
            .toSet()
    }
}
