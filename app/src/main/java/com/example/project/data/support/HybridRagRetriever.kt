package com.example.project.data.support

import android.content.Context
import android.util.Log
import com.example.project.BuildConfig
import com.example.project.data.database.DatabaseHelper
import com.example.project.data.database.dao.CachedEmbedding
import com.example.project.data.database.dao.RagEmbeddingCacheDao
import com.example.project.data.remote.BatchEmbedContentsRequest
import com.example.project.data.remote.EmbedContentRequest
import com.example.project.data.remote.GeminiApi
import com.example.project.data.remote.GeminiContent
import com.example.project.data.remote.GeminiPart
import com.example.project.data.remote.GeminiRetrofitClient
import com.example.project.model.KnowledgeChunk
import com.example.project.model.RagScoredChunk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/**
 * Abstraction over local embedding vector persistence so retrieval logic can be unit-tested on JVM.
 */
interface RagEmbeddingCacheStore {
    fun getAllAsMap(): Map<String, CachedEmbedding>
    fun upsertBatch(entries: List<CachedEmbedding>)
    fun deleteMissing(validIds: Set<String>): Int
}

/**
 * Abstraction over remote embedding generation (Gemini `embedContent` / `batchEmbedContents`).
 */
interface RagRemoteEmbedder {
    suspend fun embedDocuments(
        model: String,
        apiKey: String,
        chunks: List<KnowledgeChunk>
    ): List<FloatArray?>

    suspend fun embedQuery(
        model: String,
        apiKey: String,
        query: String
    ): FloatArray?
}

/**
 * Output of [HybridRagRetriever.retrieve], indicating matched chunks and whether vector search ran.
 */
data class RagRetrievalResult(
    val chunks: List<RagScoredChunk>,
    val usedVectorSearch: Boolean
)

/**
 * Level 2 Hybrid Vector RAG retriever:
 * - When `GEMINI_API_KEY` is configured and reachable, syncs changed/missing chunk embeddings into
 *   SQLite (`RagEmbeddingCache`), embeds the query, and ranks via Cosine Similarity + lexical tie-breaker.
 * - On blank API key, network failure, HTTP error, or parse failure, falls back transparently to
 *   pure Kotlin lexical scoring ([VectorMath.lexicalScore]).
 */
class HybridRagRetriever(
    private val chunkProvider: () -> List<KnowledgeChunk>,
    private val cacheStore: RagEmbeddingCacheStore,
    private val remoteEmbedder: RagRemoteEmbedder,
    private val apiKeyProvider: () -> String = { BuildConfig.GEMINI_API_KEY },
    private val embeddingModel: String = BuildConfig.GEMINI_EMBEDDING_MODEL
) {

    constructor(
        context: Context,
        geminiApi: GeminiApi = GeminiRetrofitClient.geminiApi,
        apiKeyProvider: () -> String = { BuildConfig.GEMINI_API_KEY },
        embeddingModel: String = BuildConfig.GEMINI_EMBEDDING_MODEL
    ) : this(
        chunkProvider = { KnowledgeBaseLoader(context.applicationContext).loadAllChunks() },
        cacheStore = DaoCacheStore(DatabaseHelper.getInstance(context.applicationContext).ragEmbeddingCacheDao),
        remoteEmbedder = GeminiRemoteEmbedder(geminiApi),
        apiKeyProvider = apiKeyProvider,
        embeddingModel = embeddingModel
    )

    suspend fun retrieve(
        query: String,
        topK: Int = DEFAULT_TOP_K
    ): RagRetrievalResult = withContext(Dispatchers.IO) {
        val chunks = chunkProvider()
        if (chunks.isEmpty() || query.isBlank()) {
            return@withContext RagRetrievalResult(chunks = emptyList(), usedVectorSearch = false)
        }

        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty()) {
            return@withContext lexicalFallback(query, chunks, topK)
        }

        return@withContext try {
            val cachedMap = cacheStore.getAllAsMap().toMutableMap()
            val missingOrStale = chunks.filter { chunk ->
                val cached = cachedMap[chunk.id]
                cached == null || cached.contentHash != chunk.contentHash
            }

            if (missingOrStale.isNotEmpty()) {
                val now = System.currentTimeMillis()
                val newEntries = mutableListOf<CachedEmbedding>()
                missingOrStale.chunked(EMBED_BATCH_SIZE).forEach { batch ->
                    val vectors = remoteEmbedder.embedDocuments(embeddingModel, apiKey, batch)
                    batch.forEachIndexed { index, chunk ->
                        val vector = vectors.getOrNull(index)
                        if (vector != null && vector.isNotEmpty()) {
                            val entry = CachedEmbedding(
                                chunkId = chunk.id,
                                contentHash = chunk.contentHash,
                                embedding = vector,
                                updatedAt = now
                            )
                            cachedMap[chunk.id] = entry
                            newEntries.add(entry)
                        }
                    }
                }
                if (newEntries.isNotEmpty()) {
                    cacheStore.upsertBatch(newEntries)
                }
            }

            cacheStore.deleteMissing(chunks.map { it.id }.toSet())

            val queryVector = remoteEmbedder.embedQuery(embeddingModel, apiKey, query)
            if (queryVector == null || queryVector.isEmpty()) {
                return@withContext lexicalFallback(query, chunks, topK)
            }

            val scored = chunks.mapNotNull { chunk ->
                val chunkVector = cachedMap[chunk.id]?.embedding ?: return@mapNotNull null
                val cosine = VectorMath.cosineSimilarity(queryVector, chunkVector)
                val lexical = VectorMath.lexicalScore(query, chunk)
                val hybridScore = (VECTOR_WEIGHT * cosine + LEXICAL_TIE_BREAKER_WEIGHT * lexical)
                    .coerceIn(0f, 1f)
                RagScoredChunk(chunk = chunk, score = hybridScore)
            }

            if (scored.isEmpty()) {
                return@withContext lexicalFallback(query, chunks, topK)
            }

            val topVectorMatches = scored
                .filter { it.score >= MIN_VECTOR_SCORE }
                .sortedByDescending { it.score }
                .take(topK.coerceAtLeast(1))

            if (topVectorMatches.isNotEmpty()) {
                RagRetrievalResult(chunks = topVectorMatches, usedVectorSearch = true)
            } else {
                // Keep top lexical matches if vector threshold filtered everything out
                val lexicalResult = lexicalFallback(query, chunks, topK)
                if (lexicalResult.chunks.isNotEmpty()) {
                    lexicalResult
                } else {
                    RagRetrievalResult(
                        chunks = scored.sortedByDescending { it.score }.take(topK.coerceAtLeast(1)),
                        usedVectorSearch = true
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: HttpException) {
            val errorBody = runCatching { e.response()?.errorBody()?.string() }
                .getOrNull()
                ?.replace(Regex("\\s+"), " ")
                ?.take(MAX_ERROR_LOG_LENGTH)
                .orEmpty()
            logWarning("Gemini embedding HTTP ${e.code()} (model=$embeddingModel): $errorBody")
            lexicalFallback(query, chunks, topK)
        } catch (e: Exception) {
            logWarning("Gemini embedding failed (${e::class.java.simpleName}): ${e.message}")
            lexicalFallback(query, chunks, topK)
        }
    }

    private fun logWarning(message: String) {
        runCatching { Log.w(LOG_TAG, message) }
    }

    private fun lexicalFallback(
        query: String,
        chunks: List<KnowledgeChunk>,
        topK: Int
    ): RagRetrievalResult {
        val ranked = chunks
            .map { chunk -> RagScoredChunk(chunk = chunk, score = VectorMath.lexicalScore(query, chunk)) }
            .filter { it.score > 0f }
            .sortedByDescending { it.score }
            .take(topK.coerceAtLeast(1))
        return RagRetrievalResult(chunks = ranked, usedVectorSearch = false)
    }

    private class DaoCacheStore(private val dao: RagEmbeddingCacheDao) : RagEmbeddingCacheStore {
        override fun getAllAsMap(): Map<String, CachedEmbedding> = dao.getAllAsMap()
        override fun upsertBatch(entries: List<CachedEmbedding>) = dao.upsertBatch(entries)
        override fun deleteMissing(validIds: Set<String>): Int = dao.deleteMissing(validIds)
    }

    private class GeminiRemoteEmbedder(private val geminiApi: GeminiApi) : RagRemoteEmbedder {
        override suspend fun embedDocuments(
            model: String,
            apiKey: String,
            chunks: List<KnowledgeChunk>
        ): List<FloatArray?> {
            val normalizedModel = model.removePrefix("models/")
            val requests = chunks.map { chunk ->
                val text = buildString {
                    if (chunk.title.isNotBlank()) {
                        append(chunk.title)
                        append(": ")
                    }
                    append(chunk.content)
                }
                EmbedContentRequest(
                    model = "models/$normalizedModel",
                    content = GeminiContent(parts = listOf(GeminiPart(text = text))),
                    taskType = TASK_RETRIEVAL_DOCUMENT,
                    title = chunk.title.takeIf { it.isNotBlank() }
                )
            }
            val response = geminiApi.batchEmbedContents(
                model = normalizedModel,
                apiKey = apiKey,
                request = BatchEmbedContentsRequest(requests = requests)
            )
            val embeddings = response.embeddings.orEmpty()
            return chunks.indices.map { index ->
                embeddings.getOrNull(index)?.values?.toFloatArray()?.takeIf { it.isNotEmpty() }
            }
        }

        override suspend fun embedQuery(
            model: String,
            apiKey: String,
            query: String
        ): FloatArray? {
            val normalizedModel = model.removePrefix("models/")
            val response = geminiApi.embedContent(
                model = normalizedModel,
                apiKey = apiKey,
                request = EmbedContentRequest(
                    model = "models/$normalizedModel",
                    content = GeminiContent(parts = listOf(GeminiPart(text = query))),
                    taskType = TASK_RETRIEVAL_QUERY
                )
            )
            return response.embedding?.values?.toFloatArray()?.takeIf { it.isNotEmpty() }
        }
    }

    companion object {
        private const val LOG_TAG = "HybridRagRetriever"
        private const val MAX_ERROR_LOG_LENGTH = 500
        private const val DEFAULT_TOP_K = 4
        private const val EMBED_BATCH_SIZE = 50
        private const val MIN_VECTOR_SCORE = 0.45f
        private const val VECTOR_WEIGHT = 0.85f
        private const val LEXICAL_TIE_BREAKER_WEIGHT = 0.15f
        private const val TASK_RETRIEVAL_DOCUMENT = "RETRIEVAL_DOCUMENT"
        private const val TASK_RETRIEVAL_QUERY = "RETRIEVAL_QUERY"
    }
}
