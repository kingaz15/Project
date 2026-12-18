package com.example.project.model

/**
 * Identifies who authored a message inside the 24/7 customer support chatbox.
 */
enum class ChatboxSender {
    USER,
    BOT;

    companion object {
        fun fromRaw(raw: String): ChatboxSender {
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: BOT
        }
    }
}

/**
 * Tracks whether a bot reply was generated via Gemini Hybrid RAG or the offline fallback engine.
 */
enum class ChatboxResponseSource {
    AI_RAG,
    LOCAL_FALLBACK;

    companion object {
        fun fromRaw(raw: String): ChatboxResponseSource {
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
                ?: LOCAL_FALLBACK
        }
    }
}

/**
 * Optional deep-link action attached to a bot message for one-tap navigation in the app.
 */
enum class ChatboxActionType {
    NONE,
    OPEN_ORDERS,
    OPEN_CART,
    SEARCH_PRODUCT;

    companion object {
        fun fromRaw(raw: String): ChatboxActionType {
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: NONE
        }
    }
}

/**
 * Persisted chat message in the automated customer support chatbox.
 * [accountId] is `null` for guest sessions.
 */
data class ChatboxMessage(
    val id: Int = 0,
    val accountId: Int? = null,
    val sender: ChatboxSender,
    val content: String,
    val actionType: ChatboxActionType = ChatboxActionType.NONE,
    val actionPayload: String = "",
    val sourceType: ChatboxResponseSource = ChatboxResponseSource.LOCAL_FALLBACK,
    val createdAt: Long = 0L
)

/**
 * Predefined quick-reply suggestion chip displayed above the chat input bar.
 */
data class QuickReplyChip(
    val label: String,
    val prompt: String
)

/**
 * Single retrievable knowledge unit from static policy JSON (`support_kb.json`)
 * or dynamic product catalog summaries.
 */
data class KnowledgeChunk(
    val id: String,
    val category: String,
    val title: String,
    val content: String,
    val keywords: List<String> = emptyList(),
    val contentHash: String = ""
)

/**
 * Retrieved [KnowledgeChunk] paired with its similarity/relevance score.
 */
data class RagScoredChunk(
    val chunk: KnowledgeChunk,
    val score: Float
)
