package com.example.project.data.remote

import com.google.gson.annotations.SerializedName

/**
 * Shared text part inside Gemini content payloads.
 */
data class GeminiPart(
    @SerializedName("text") val text: String? = null
)

/**
 * Multi-turn or system content container for Gemini REST endpoints.
 */
data class GeminiContent(
    @SerializedName("role") val role: String? = null,
    @SerializedName("parts") val parts: List<GeminiPart> = emptyList()
)

data class EmbedContentRequest(
    @SerializedName("model") val model: String? = null,
    @SerializedName("content") val content: GeminiContent,
    @SerializedName("taskType") val taskType: String? = null,
    @SerializedName("title") val title: String? = null
)

data class GeminiEmbeddingValues(
    @SerializedName("values") val values: List<Float>? = null
)

data class EmbedContentResponse(
    @SerializedName("embedding") val embedding: GeminiEmbeddingValues? = null
)

data class BatchEmbedContentsRequest(
    @SerializedName("requests") val requests: List<EmbedContentRequest>
)

data class BatchEmbedContentsResponse(
    @SerializedName("embeddings") val embeddings: List<GeminiEmbeddingValues>? = null
)

data class GeminiGenerationConfig(
    @SerializedName("temperature") val temperature: Float = 0.2f,
    @SerializedName("maxOutputTokens") val maxOutputTokens: Int = 650
)

data class GenerateContentRequest(
    @SerializedName("systemInstruction") val systemInstruction: GeminiContent? = null,
    @SerializedName("contents") val contents: List<GeminiContent>,
    @SerializedName("generationConfig") val generationConfig: GeminiGenerationConfig? = null
)

data class GeminiCandidate(
    @SerializedName("content") val content: GeminiContent? = null,
    @SerializedName("finishReason") val finishReason: String? = null
)

data class GenerateContentResponse(
    @SerializedName("candidates") val candidates: List<GeminiCandidate>? = null
) {
    /** Extracts the concatenated non-blank text from the top candidate, if present. */
    fun extractText(): String? {
        val parts = candidates?.firstOrNull()?.content?.parts ?: return null
        val text = parts.mapNotNull { it.text }.joinToString(separator = "").trim()
        return text.takeIf { it.isNotEmpty() }
    }
}
