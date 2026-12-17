package com.example.project.data.support

import android.content.Context
import android.util.Log
import com.example.project.BuildConfig
import com.example.project.data.database.DatabaseHelper
import com.example.project.data.database.dao.ChatboxMessageDao
import com.example.project.data.remote.GeminiApi
import com.example.project.data.remote.GeminiContent
import com.example.project.data.remote.GeminiGenerationConfig
import com.example.project.data.remote.GeminiPart
import com.example.project.data.remote.GeminiRetrofitClient
import com.example.project.data.remote.GenerateContentRequest
import com.example.project.model.ChatboxActionType
import com.example.project.model.ChatboxMessage
import com.example.project.model.ChatboxResponseSource
import com.example.project.model.ChatboxSender
import com.example.project.model.RagScoredChunk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/**
 * Coordinates 24/7 automated CSKH chatbox persistence, Level 2 Hybrid Vector RAG retrieval,
 * live SQLite context injection, Gemini generation, and seamless 100% offline fallback.
 */
class SupportChatboxRepository(
    private val chatboxDao: ChatboxMessageDao,
    private val ragRetriever: HybridRagRetriever,
    private val contextLoader: suspend (accountId: Int?, query: String) -> LiveSupportContext,
    private val geminiApi: GeminiApi,
    private val apiKeyProvider: () -> String = { BuildConfig.GEMINI_API_KEY },
    private val chatModel: String = BuildConfig.GEMINI_MODEL
) {

    constructor(context: Context) : this(
        chatboxDao = DatabaseHelper.getInstance(context.applicationContext).chatboxMessageDao,
        ragRetriever = HybridRagRetriever(context.applicationContext),
        contextLoader = { accountId, query ->
            SupportContextBuilder(context.applicationContext).buildContext(accountId, query)
        },
        geminiApi = GeminiRetrofitClient.geminiApi
    )

    fun isAiConfigured(): Boolean = apiKeyProvider().trim().isNotEmpty()

    suspend fun getMessages(accountId: Int?): List<ChatboxMessage> = withContext(Dispatchers.IO) {
        chatboxDao.getMessages(accountId)
    }

    suspend fun clearMessages(accountId: Int?): Int = withContext(Dispatchers.IO) {
        chatboxDao.clearMessages(accountId)
    }

    /**
     * Persists [userText], runs Hybrid RAG + live SQLite context lookup on [Dispatchers.IO],
     * calls Gemini when configured (falling back transparently to [LocalSupportBotEngine] on
     * any network/API error), persists the bot response, and returns updated thread history.
     */
    suspend fun sendUserMessage(
        accountId: Int?,
        userText: String
    ): List<ChatboxMessage> = withContext(Dispatchers.IO) {
        val trimmedQuery = userText.trim()
        if (trimmedQuery.isEmpty()) {
            return@withContext chatboxDao.getMessages(accountId)
        }

        val priorHistory = chatboxDao.getMessages(accountId).takeLast(MAX_HISTORY_TURNS)
        chatboxDao.insertMessage(
            accountId = accountId,
            sender = ChatboxSender.USER,
            content = trimmedQuery,
            actionType = ChatboxActionType.NONE,
            sourceType = ChatboxResponseSource.LOCAL_FALLBACK
        )

        val (retrieval, liveContext) = coroutineScope {
            val ragDeferred = async { ragRetriever.retrieve(trimmedQuery) }
            val contextDeferred = async { contextLoader(accountId, trimmedQuery) }
            ragDeferred.await() to contextDeferred.await()
        }

        val isSignedIn = accountId != null
        val apiKey = apiKeyProvider().trim()
        var botText: String? = null
        var sourceType = ChatboxResponseSource.LOCAL_FALLBACK
        var (actionType, actionPayload) = LocalSupportBotEngine.inferAction(
            query = trimmedQuery,
            liveContext = liveContext,
            isSignedIn = isSignedIn
        )

        if (apiKey.isNotEmpty()) {
            botText = tryGenerateWithGemini(
                apiKey = apiKey,
                userQuery = trimmedQuery,
                priorHistory = priorHistory,
                retrievedChunks = retrieval.chunks,
                liveContext = liveContext,
                isSignedIn = isSignedIn
            )
            if (!botText.isNullOrBlank()) {
                sourceType = ChatboxResponseSource.AI_RAG
            }
        }

        if (botText.isNullOrBlank()) {
            val fallbackReply = LocalSupportBotEngine.generateReply(
                query = trimmedQuery,
                retrievedChunks = retrieval.chunks,
                liveContext = liveContext,
                isSignedIn = isSignedIn
            )
            botText = fallbackReply.content
            actionType = fallbackReply.actionType
            actionPayload = fallbackReply.actionPayload
            sourceType = ChatboxResponseSource.LOCAL_FALLBACK
        }

        chatboxDao.insertMessage(
            accountId = accountId,
            sender = ChatboxSender.BOT,
            content = botText,
            actionType = actionType,
            actionPayload = actionPayload,
            sourceType = sourceType
        )

        chatboxDao.getMessages(accountId)
    }

    private suspend fun tryGenerateWithGemini(
        apiKey: String,
        userQuery: String,
        priorHistory: List<ChatboxMessage>,
        retrievedChunks: List<RagScoredChunk>,
        liveContext: LiveSupportContext,
        isSignedIn: Boolean
    ): String? {
        return try {
            val normalizedModel = chatModel.removePrefix("models/").ifBlank { DEFAULT_CHAT_MODEL }
            val contents = mutableListOf<GeminiContent>()

            priorHistory.forEach { msg ->
                val role = if (msg.sender == ChatboxSender.USER) "user" else "model"
                contents.add(GeminiContent(role = role, parts = listOf(GeminiPart(text = msg.content))))
            }

            val groundedUserPrompt = buildGroundedUserPrompt(
                userQuery = userQuery,
                retrievedChunks = retrievedChunks,
                liveContext = liveContext,
                isSignedIn = isSignedIn
            )
            contents.add(GeminiContent(role = "user", parts = listOf(GeminiPart(text = groundedUserPrompt))))

            val request = GenerateContentRequest(
                systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = SYSTEM_INSTRUCTION))),
                contents = contents,
                generationConfig = GeminiGenerationConfig(
                    temperature = 0.2f,
                    maxOutputTokens = 650
                )
            )
            val response = geminiApi.generateContent(
                model = normalizedModel,
                apiKey = apiKey,
                request = request
            )
            val text = response.extractText()
            if (text.isNullOrBlank()) {
                val finishReason = response.candidates?.firstOrNull()?.finishReason ?: "NONE"
                logWarning("Gemini returned empty text (model=$normalizedModel, finishReason=$finishReason)")
            }
            text
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: HttpException) {
            val errorBody = runCatching { e.response()?.errorBody()?.string() }
                .getOrNull()
                ?.replace(Regex("\\s+"), " ")
                ?.take(MAX_ERROR_LOG_LENGTH)
                .orEmpty()
            val modelName = chatModel.removePrefix("models/").ifBlank { DEFAULT_CHAT_MODEL }
            logWarning("Gemini generateContent HTTP ${e.code()} (model=$modelName): $errorBody")
            null
        } catch (e: Exception) {
            logWarning("Gemini generateContent failed (${e::class.java.simpleName}): ${e.message}")
            null
        }
    }

    private fun logWarning(message: String) {
        runCatching { Log.w(LOG_TAG, message) }
    }

    private fun buildGroundedUserPrompt(
        userQuery: String,
        retrievedChunks: List<RagScoredChunk>,
        liveContext: LiveSupportContext,
        isSignedIn: Boolean
    ): String = buildString {
        appendLine("=== RETRIEVED KNOWLEDGE BASE ===")
        if (retrievedChunks.isEmpty()) {
            appendLine("No specific static KB chunk matched.")
        } else {
            retrievedChunks.forEachIndexed { idx, scored ->
                appendLine("[${idx + 1}] (${scored.chunk.category}) ${scored.chunk.title}: ${scored.chunk.content}")
            }
        }
        appendLine()
        appendLine(liveContext.toPromptSummary(isSignedIn))
        appendLine()
        append("USER QUESTION: ")
        append(userQuery)
    }.trim()

    companion object {
        private const val LOG_TAG = "SupportChatbox"
        private const val MAX_ERROR_LOG_LENGTH = 500
        private const val MAX_HISTORY_TURNS = 6
        private const val DEFAULT_CHAT_MODEL = "gemini-3.5-flash-lite"

        private val SYSTEM_INSTRUCTION = """
            You are a helpful, concise 24/7 Customer Support assistant for an Android multi-vendor e-commerce marketplace app.
            STRICT GROUNDING RULES:
            1. Answer ONLY using facts present in RETRIEVED KNOWLEDGE BASE and LIVE STORE DATA.
            2. NEVER invent order codes, order statuses, voucher codes, product names, prices, or stock quantities.
            3. If the user is not signed in and asks about personal orders or disputes, tell them to sign in under Account -> My Orders.
            4. If the user needs direct negotiation or order-specific help from a seller, guide them to Account -> My Orders -> Chat Shop.
            5. Match the language of USER QUESTION (reply in Vietnamese if the user writes in Vietnamese; reply in English if the user writes in English).
            6. Keep answers clear, accurate, and concise (bullet points when listing items).
        """.trimIndent()
    }
}
