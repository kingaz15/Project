package com.example.project.data.database

import com.example.project.data.database.dao.CachedEmbedding
import com.example.project.data.database.dao.RagEmbeddingCacheDao
import com.example.project.model.ChatboxActionType
import com.example.project.model.ChatboxResponseSource
import com.example.project.model.ChatboxSender
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatboxSchemaAndModelsTest {

    @Test
    fun dbContract_versionIsSixAndContainsChatboxAndRagTables() {
        assertEquals(6, DbContract.DATABASE_VERSION)
        assertTrue(DbContract.ChatboxMessagesTable.CREATE_SQL.contains("ChatboxMessages"))
        assertTrue(DbContract.ChatboxMessagesTable.CREATE_SQL.contains("ON DELETE CASCADE"))
        assertTrue(DbContract.RagEmbeddingCacheTable.CREATE_SQL.contains("RagEmbeddingCache"))
        assertTrue(
            DbContract.INDEX_STATEMENTS.any { it.contains("idx_chatbox_account_created") }
        )
        assertTrue(
            DbContract.DROP_STATEMENTS.any { it.contains(DbContract.ChatboxMessagesTable.TABLE) }
        )
        assertTrue(
            DbContract.DROP_STATEMENTS.any { it.contains(DbContract.RagEmbeddingCacheTable.TABLE) }
        )
    }

    @Test
    fun chatboxEnums_parseValidAndFallbackValuesSafely() {
        assertEquals(ChatboxSender.USER, ChatboxSender.fromRaw("user"))
        assertEquals(ChatboxSender.BOT, ChatboxSender.fromRaw("BOT"))
        assertEquals(ChatboxSender.BOT, ChatboxSender.fromRaw("unknown_sender"))

        assertEquals(ChatboxResponseSource.AI_RAG, ChatboxResponseSource.fromRaw("ai_rag"))
        assertEquals(ChatboxResponseSource.LOCAL_FALLBACK, ChatboxResponseSource.fromRaw("invalid"))

        assertEquals(ChatboxActionType.OPEN_ORDERS, ChatboxActionType.fromRaw("open_orders"))
        assertEquals(ChatboxActionType.OPEN_CART, ChatboxActionType.fromRaw("OPEN_CART"))
        assertEquals(ChatboxActionType.SEARCH_PRODUCT, ChatboxActionType.fromRaw("SEARCH_PRODUCT"))
        assertEquals(ChatboxActionType.NONE, ChatboxActionType.fromRaw(""))
    }

    @Test
    fun ragEmbeddingJson_roundTripsValidVectorAndRejectsInvalidJson() {
        val original = floatArrayOf(0.125f, -0.5f, 0.875f, 0.0f)
        val json = RagEmbeddingCacheDao.encodeEmbeddingJson(original)
        val decoded = RagEmbeddingCacheDao.decodeEmbeddingJson(json)

        assertArrayEquals(original, decoded, 1e-6f)
        assertNull(RagEmbeddingCacheDao.decodeEmbeddingJson(""))
        assertNull(RagEmbeddingCacheDao.decodeEmbeddingJson("[]"))
        assertNull(RagEmbeddingCacheDao.decodeEmbeddingJson("{not_an_array}"))
        assertNull(RagEmbeddingCacheDao.decodeEmbeddingJson("[0.1, \"bad\"]"))
    }

    @Test
    fun cachedEmbedding_valueEqualityComparesFloatArrayContents() {
        val a = CachedEmbedding("kb_1", "hash1", floatArrayOf(1.0f, 2.0f), 100L)
        val b = CachedEmbedding("kb_1", "hash1", floatArrayOf(1.0f, 2.0f), 100L)
        val c = CachedEmbedding("kb_1", "hash1", floatArrayOf(1.0f, 3.0f), 100L)

        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, c)
    }
}
