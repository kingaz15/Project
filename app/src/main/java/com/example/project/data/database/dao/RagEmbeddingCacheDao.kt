package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.RagEmbeddingCacheTable
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.google.gson.Gson

/**
 * Cached vector embedding record persisted in SQLite (`RagEmbeddingCache`).
 */
data class CachedEmbedding(
    val chunkId: String,
    val contentHash: String,
    val embedding: FloatArray,
    val updatedAt: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CachedEmbedding) return false
        return chunkId == other.chunkId &&
            contentHash == other.contentHash &&
            embedding.contentEquals(other.embedding) &&
            updatedAt == other.updatedAt
    }

    override fun hashCode(): Int {
        var result = chunkId.hashCode()
        result = 31 * result + contentHash.hashCode()
        result = 31 * result + embedding.contentHashCode()
        result = 31 * result + updatedAt.hashCode()
        return result
    }
}

/**
 * DAO managing local vector embedding cache entries so Gemini embeddings are only
 * fetched when a knowledge chunk is new or its [CachedEmbedding.contentHash] changes.
 */
class RagEmbeddingCacheDao(private val dbHelper: SQLiteOpenHelper) {

    /** Returns all valid cached embeddings keyed by `chunkId`. */
    fun getAllAsMap(): Map<String, CachedEmbedding> {
        val result = linkedMapOf<String, CachedEmbedding>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT ${RagEmbeddingCacheTable.COL_CHUNK_ID},
                   ${RagEmbeddingCacheTable.COL_CONTENT_HASH},
                   ${RagEmbeddingCacheTable.COL_EMBEDDING_JSON},
                   ${RagEmbeddingCacheTable.COL_UPDATED_AT}
            FROM ${RagEmbeddingCacheTable.TABLE}
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val chunkId = cursor.getStringOrEmpty(RagEmbeddingCacheTable.COL_CHUNK_ID)
                val contentHash = cursor.getStringOrEmpty(RagEmbeddingCacheTable.COL_CONTENT_HASH)
                val rawJson = cursor.getStringOrEmpty(RagEmbeddingCacheTable.COL_EMBEDDING_JSON)
                val updatedAt = cursor.getLongOrDefault(RagEmbeddingCacheTable.COL_UPDATED_AT)

                val vector = decodeEmbeddingJson(rawJson)
                if (chunkId.isNotBlank() && vector != null && vector.isNotEmpty()) {
                    result[chunkId] = CachedEmbedding(
                        chunkId = chunkId,
                        contentHash = contentHash,
                        embedding = vector,
                        updatedAt = updatedAt
                    )
                }
            }
        }
        return result
    }

    /** Inserts or replaces [entries] atomically inside a SQLite transaction. */
    fun upsertBatch(entries: List<CachedEmbedding>) {
        if (entries.isEmpty()) return
        dbHelper.writableDatabase.inTransaction { db ->
            entries.forEach { entry ->
                if (entry.chunkId.isBlank() || entry.embedding.isEmpty()) return@forEach
                val values = ContentValues().apply {
                    put(RagEmbeddingCacheTable.COL_CHUNK_ID, entry.chunkId)
                    put(RagEmbeddingCacheTable.COL_CONTENT_HASH, entry.contentHash)
                    put(RagEmbeddingCacheTable.COL_EMBEDDING_JSON, encodeEmbeddingJson(entry.embedding))
                    put(RagEmbeddingCacheTable.COL_UPDATED_AT, entry.updatedAt)
                }
                db.insertWithOnConflict(
                    RagEmbeddingCacheTable.TABLE,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
        }
    }

    /** Removes stale cache entries whose `chunkId` is no longer in [validIds]. */
    fun deleteMissing(validIds: Set<String>): Int {
        return dbHelper.writableDatabase.inTransaction { db ->
            if (validIds.isEmpty()) {
                return@inTransaction db.delete(RagEmbeddingCacheTable.TABLE, null, null)
            }

            val existingIds = mutableListOf<String>()
            db.rawQuery(
                "SELECT ${RagEmbeddingCacheTable.COL_CHUNK_ID} FROM ${RagEmbeddingCacheTable.TABLE}",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getStringOrEmpty(RagEmbeddingCacheTable.COL_CHUNK_ID)
                    if (id.isNotEmpty() && id !in validIds) {
                        existingIds.add(id)
                    }
                }
            }

            if (existingIds.isEmpty()) return@inTransaction 0

            var deleted = 0
            existingIds.chunked(500).forEach { batch ->
                val placeholders = batch.joinToString(",") { "?" }
                deleted += db.delete(
                    RagEmbeddingCacheTable.TABLE,
                    "${RagEmbeddingCacheTable.COL_CHUNK_ID} IN ($placeholders)",
                    batch.toTypedArray()
                )
            }
            deleted
        }
    }

    companion object {
        private val gson = Gson()

        fun encodeEmbeddingJson(embedding: FloatArray): String {
            return gson.toJson(embedding)
        }

        fun decodeEmbeddingJson(json: String): FloatArray? {
            if (json.isBlank()) return null
            return try {
                val parsed = gson.fromJson(json, FloatArray::class.java) ?: return null
                if (parsed.isEmpty() || parsed.any { !it.isFinite() }) null else parsed
            } catch (_: Exception) {
                null
            }
        }
    }
}
