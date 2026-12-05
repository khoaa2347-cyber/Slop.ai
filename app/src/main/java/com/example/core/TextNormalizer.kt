package com.example.core

import java.text.Normalizer
import java.util.Locale

object TextNormalizer {
    private val combiningMarks = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val whitespace = Regex("\\s+")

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

    fun tokenize(input: String): List<String> {
        return normalize(input)
            .replace(Regex("[^a-z0-9+\\-*/^=(). ]"), " ")
            .split(' ')
            .filter { it.length >= 2 || it in setOf("f", "m", "a", "v", "s", "t", "u", "i", "r", "p", "n", "c") }
            .distinct()
    }
}
