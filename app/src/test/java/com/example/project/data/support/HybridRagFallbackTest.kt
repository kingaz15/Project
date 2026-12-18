package com.example.project.data.support

import com.example.project.data.database.dao.CachedEmbedding
import com.example.project.model.KnowledgeChunk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridRagFallbackTest {

    private val chunks = listOf(
        KnowledgeChunk(
            id = "kb_voucher",
            category = "VOUCHERS",
            title = "Vouchers and Promo Codes",
            content = "Apply LAZADA10 or FREESHIP50K at checkout.",
            keywords = listOf("voucher", "discount", "ma giam gia"),
            contentHash = "hash_voucher"
        ),
        KnowledgeChunk(
            id = "kb_orders",
            category = "ORDERS",
            title = "Order Tracking",
            content = "Track PENDING, SHIPPING, and DELIVERED orders in My Orders.",
            keywords = listOf("order", "tracking", "don hang"),
            contentHash = "hash_orders"
        )
    )

    private class FakeCacheStore : RagEmbeddingCacheStore {
        val map = linkedMapOf<String, CachedEmbedding>()

        override fun getAllAsMap(): Map<String, CachedEmbedding> = map.toMap()

        override fun upsertBatch(entries: List<CachedEmbedding>) {
            entries.forEach { map[it.chunkId] = it }
        }

        override fun deleteMissing(validIds: Set<String>): Int {
            val keysToRemove = map.keys.filter { it !in validIds }
            keysToRemove.forEach { map.remove(it) }
            return keysToRemove.size
        }
    }

    @Test
    fun retrieve_whenApiKeyBlank_skipsRemoteAndUsesLexicalFallback() = runBlocking {
        var remoteCalls = 0
        val retriever = HybridRagRetriever(
            chunkProvider = { chunks },
            cacheStore = FakeCacheStore(),
            remoteEmbedder = object : RagRemoteEmbedder {
                override suspend fun embedDocuments(
                    model: String,
                    apiKey: String,
                    chunks: List<KnowledgeChunk>
                ): List<FloatArray?> {
                    remoteCalls++
                    return emptyList()
                }

                override suspend fun embedQuery(model: String, apiKey: String, query: String): FloatArray? {
                    remoteCalls++
                    return null
                }
            },
            apiKeyProvider = { "" }
        )

        val result = retriever.retrieve("Any voucher discount code?")

        assertEquals(0, remoteCalls)
        assertFalse(result.usedVectorSearch)
        assertEquals("kb_voucher", result.chunks.firstOrNull()?.chunk?.id)
    }

    @Test
    fun retrieve_whenApiKeyPresentAndRemoteThrows_fallsBackToLexical() = runBlocking {
        val retriever = HybridRagRetriever(
            chunkProvider = { chunks },
            cacheStore = FakeCacheStore(),
            remoteEmbedder = object : RagRemoteEmbedder {
                override suspend fun embedDocuments(
                    model: String,
                    apiKey: String,
                    chunks: List<KnowledgeChunk>
                ): List<FloatArray?> {
                    throw IllegalStateException("Simulated network timeout")
                }

                override suspend fun embedQuery(model: String, apiKey: String, query: String): FloatArray? {
                    throw IllegalStateException("Simulated network timeout")
                }
            },
            apiKeyProvider = { "fake-test-key" }
        )

        val result = retriever.retrieve("Track my order status")

        assertFalse(result.usedVectorSearch)
        assertEquals("kb_orders", result.chunks.firstOrNull()?.chunk?.id)
    }

    @Test
    fun retrieve_whenRemoteSucceeds_cachesDocumentVectorsAndReusesOnNextQuery() = runBlocking {
        val cache = FakeCacheStore()
        var docEmbedCalls = 0

        val retriever = HybridRagRetriever(
            chunkProvider = { chunks },
            cacheStore = cache,
            remoteEmbedder = object : RagRemoteEmbedder {
                override suspend fun embedDocuments(
                    model: String,
                    apiKey: String,
                    chunks: List<KnowledgeChunk>
                ): List<FloatArray?> {
                    docEmbedCalls++
                    return chunks.map { chunk ->
                        if (chunk.id == "kb_voucher") floatArrayOf(1f, 0f) else floatArrayOf(0f, 1f)
                    }
                }

                override suspend fun embedQuery(model: String, apiKey: String, query: String): FloatArray {
                    return floatArrayOf(0.98f, 0.02f)
                }
            },
            apiKeyProvider = { "fake-test-key" }
        )

        val firstResult = retriever.retrieve("promo code")
        assertTrue(firstResult.usedVectorSearch)
        assertEquals("kb_voucher", firstResult.chunks.first().chunk.id)
        assertEquals(1, docEmbedCalls)
        assertEquals(2, cache.map.size)

        val secondResult = retriever.retrieve("another promo question")
        assertTrue(secondResult.usedVectorSearch)
        assertEquals(1, docEmbedCalls) // Reused cached embeddings without re-embedding chunks
    }
}
