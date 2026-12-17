package com.example.project.data.support

import com.example.project.model.KnowledgeChunk
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale
import kotlin.math.sqrt

/**
 * Pure Kotlin vector similarity, Vietnamese/English text normalization, lexical scoring,
 * and SHA-256 hashing utilities for Hybrid Vector RAG and offline fallback.
 */
object VectorMath {

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9\\s]+")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val VIETNAMESE_DIACRITIC_CHAR_REGEX =
        Regex("[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđÀÁẢÃẠĂẰẮẲẴẶÂẦẤẨẪẬÈÉẺẼẸÊỀẾỂỄỆÌÍỈĨỊÒÓỎÕỌÔỒỐỔỖỘƠỜỚỞỠỢÙÚỦŨỤƯỪỨỬỮỰỲÝỶỸỴĐ]")

    private val VIETNAMESE_ASCII_WORDS = setOf(
        "don", "hang", "kiem", "tra", "theo", "doi", "huy", "hoan", "tien",
        "khieu", "nai", "tranh", "chap", "ma", "giam", "gia",
        "khuyen", "mai", "uu", "dai", "san", "pham", "bao", "nhieu", "van",
        "chuyen", "giao", "mien", "phi", "nhan", "tin", "lien", "he", "tai",
        "khoan", "dang", "nhap", "ky", "mua", "ban", "chao", "xin", "giup",
        "toi", "minh", "cua", "nhung", "nao", "co", "khong", "tim", "xem"
    )

    /**
     * Computes cosine similarity in `[-1f, 1f]` between [a] and [b].
     * Returns `0f` if vectors are empty, mismatched in size, zero-norm, or non-finite.
     */
    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.isEmpty() || b.isEmpty() || a.size != b.size) return 0f
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in a.indices) {
            val av = a[i]
            val bv = b[i]
            if (!av.isFinite() || !bv.isFinite()) return 0f
            dot += av.toDouble() * bv.toDouble()
            normA += av.toDouble() * av.toDouble()
            normB += bv.toDouble() * bv.toDouble()
        }
        if (normA <= 0.0 || normB <= 0.0) return 0f
        val similarity = dot / (sqrt(normA) * sqrt(normB))
        return if (similarity.isFinite()) similarity.toFloat().coerceIn(-1f, 1f) else 0f
    }

    /**
     * Normalizes text to lowercase ASCII (folding Vietnamese diacritics and `đ -> d`)
     * with collapsed single spaces.
     */
    fun normalizeText(input: String): String {
        if (input.isBlank()) return ""
        val foldedD = input.replace('đ', 'd').replace('Đ', 'D')
        val decomposed = Normalizer.normalize(foldedD, Normalizer.Form.NFD)
        val noMarks = decomposed.replace(DIACRITICS_REGEX, "")
        return noMarks
            .lowercase(Locale.ROOT)
            .replace(NON_ALNUM_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    /** Extracts normalized tokens of length >= 2 (or single-character numeric tokens). */
    fun tokenize(input: String): Set<String> {
        val normalized = normalizeText(input)
        if (normalized.isEmpty()) return emptySet()
        return normalized.split(' ')
            .filter { token -> token.length >= 2 || (token.length == 1 && token[0].isDigit()) }
            .toSet()
    }

    /**
     * Computes a normalized lexical relevance score in `[0f, 1f]` between [query] and [chunk],
     * weighting exact/keyword matches higher than title and body overlap.
     */
    fun lexicalScore(query: String, chunk: KnowledgeChunk): Float {
        val normalizedQuery = normalizeText(query)
        val queryTokens = tokenize(query)
        if (normalizedQuery.isEmpty() || queryTokens.isEmpty()) return 0f

        val normalizedKeywords = chunk.keywords.map { normalizeText(it) }.filter { it.isNotEmpty() }
        val keywordTokens = normalizedKeywords.flatMap { tokenize(it) }.toSet()
        val titleTokens = tokenize(chunk.title)
        val contentTokens = tokenize(chunk.content)

        var keywordPhraseHit = 0f
        for (kw in normalizedKeywords) {
            if (kw.length >= 3 && (normalizedQuery.contains(kw) || kw.contains(normalizedQuery))) {
                keywordPhraseHit = 1f
                break
            }
        }

        val keywordOverlap = overlapRatio(queryTokens, keywordTokens)
        val titleOverlap = overlapRatio(queryTokens, titleTokens)
        val contentOverlap = overlapRatio(queryTokens, contentTokens)

        val keywordScore = maxOf(keywordPhraseHit, keywordOverlap)
        val combined = 0.50f * keywordScore + 0.30f * titleOverlap + 0.20f * contentOverlap
        return combined.coerceIn(0f, 1f)
    }

    /** Heuristic to detect whether [input] is Vietnamese (with or without diacritics). */
    fun isVietnameseText(input: String): Boolean {
        if (input.isBlank()) return false
        if (VIETNAMESE_DIACRITIC_CHAR_REGEX.containsMatchIn(input)) return true
        val tokens = tokenize(input)
        if (tokens.isEmpty()) return false
        val vietHits = tokens.count { it in VIETNAMESE_ASCII_WORDS }
        return vietHits >= 2 || (tokens.size <= 3 && vietHits >= 1)
    }

    /** Computes lowercase SHA-256 hex digest for cache invalidation checks. */
    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(bytes.size * 2) {
            for (b in bytes) {
                val hex = (b.toInt() and 0xFF).toString(16)
                if (hex.length == 1) append('0')
                append(hex)
            }
        }
    }

    private fun overlapRatio(queryTokens: Set<String>, targetTokens: Set<String>): Float {
        if (queryTokens.isEmpty() || targetTokens.isEmpty()) return 0f
        val matches = queryTokens.count { token ->
            token in targetTokens || targetTokens.any { target ->
                target.length >= 4 && token.length >= 4 && (target.contains(token) || token.contains(target))
            }
        }
        return matches.toFloat() / queryTokens.size.toFloat()
    }
}
