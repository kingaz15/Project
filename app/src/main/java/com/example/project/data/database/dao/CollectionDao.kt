package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.CollectionsTable
import com.example.project.data.database.DbContract.ProductCollectionsTable
import com.example.project.data.database.getBooleanInt
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.example.project.model.ProductCollection

class CollectionDao(private val dbHelper: SQLiteOpenHelper) {

    fun insertCollection(collection: ProductCollection): Long {
        if (collection.code.isBlank() || collection.title.isBlank()) return -1
        val now = if (collection.createdAt > 0L) collection.createdAt else System.currentTimeMillis()
        val values = ContentValues().apply {
            put(CollectionsTable.COL_CODE, collection.code.trim().uppercase())
            put(CollectionsTable.COL_TITLE, collection.title.trim())
            put(CollectionsTable.COL_TITLE_RES_KEY, collection.titleResKey.trim())
            put(CollectionsTable.COL_ICON_KEY, collection.iconKey.trim())
            put(CollectionsTable.COL_SORT_ORDER, collection.sortOrder)
            put(CollectionsTable.COL_IS_ACTIVE, if (collection.isActive) 1 else 0)
            put(CollectionsTable.COL_CREATED_AT, now)
        }
        return try {
            dbHelper.writableDatabase.insert(CollectionsTable.TABLE, null, values)
        } catch (_: SQLiteConstraintException) {
            -1
        }
    }

    fun insertCollections(collections: List<ProductCollection>) {
        if (collections.isEmpty()) return
        dbHelper.writableDatabase.inTransaction { db ->
            val now = System.currentTimeMillis()
            collections.forEach { collection ->
                if (collection.code.isBlank() || collection.title.isBlank()) return@forEach
                val values = ContentValues().apply {
                    put(CollectionsTable.COL_CODE, collection.code.trim().uppercase())
                    put(CollectionsTable.COL_TITLE, collection.title.trim())
                    put(CollectionsTable.COL_TITLE_RES_KEY, collection.titleResKey.trim())
                    put(CollectionsTable.COL_ICON_KEY, collection.iconKey.trim())
                    put(CollectionsTable.COL_SORT_ORDER, collection.sortOrder)
                    put(CollectionsTable.COL_IS_ACTIVE, if (collection.isActive) 1 else 0)
                    put(CollectionsTable.COL_CREATED_AT, if (collection.createdAt > 0L) collection.createdAt else now)
                }
                db.insertWithOnConflict(
                    CollectionsTable.TABLE,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_IGNORE
                )
            }
        }
    }

    fun getAllCollections(activeOnly: Boolean = true): List<ProductCollection> {
        val result = mutableListOf<ProductCollection>()
        val whereClause = if (activeOnly) "WHERE ${CollectionsTable.COL_IS_ACTIVE} = 1" else ""
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${CollectionsTable.TABLE}
            $whereClause
            ORDER BY ${CollectionsTable.COL_SORT_ORDER} ASC, ${CollectionsTable.COL_ID} ASC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toProductCollection())
            }
        }
        return result
    }

    fun getCollectionByCode(code: String): ProductCollection? {
        if (code.isBlank()) return null
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${CollectionsTable.TABLE}
            WHERE ${CollectionsTable.COL_CODE} = ? COLLATE NOCASE
            LIMIT 1
            """.trimIndent(),
            arrayOf(code.trim())
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toProductCollection() else null
        }
    }

    fun updateCollection(collection: ProductCollection): Int {
        if (collection.code.isBlank() || collection.title.isBlank()) return -1
        val values = ContentValues().apply {
            put(CollectionsTable.COL_CODE, collection.code.trim().uppercase())
            put(CollectionsTable.COL_TITLE, collection.title.trim())
            put(CollectionsTable.COL_TITLE_RES_KEY, collection.titleResKey.trim())
            put(CollectionsTable.COL_ICON_KEY, collection.iconKey.trim())
            put(CollectionsTable.COL_SORT_ORDER, collection.sortOrder)
            put(CollectionsTable.COL_IS_ACTIVE, if (collection.isActive) 1 else 0)
        }
        return try {
            dbHelper.writableDatabase.update(
                CollectionsTable.TABLE,
                values,
                "${CollectionsTable.COL_ID} = ?",
                arrayOf(collection.id.toString())
            )
        } catch (_: SQLiteConstraintException) {
            -1
        }
    }

    fun deleteCollection(collectionId: Int): Int {
        return dbHelper.writableDatabase.delete(
            CollectionsTable.TABLE,
            "${CollectionsTable.COL_ID} = ?",
            arrayOf(collectionId.toString())
        )
    }

    fun addProductToCollection(
        productId: Int,
        collectionId: Int,
        sortOrder: Int = 0
    ): Boolean {
        val values = ContentValues().apply {
            put(ProductCollectionsTable.COL_PRODUCT_ID, productId)
            put(ProductCollectionsTable.COL_COLLECTION_ID, collectionId)
            put(ProductCollectionsTable.COL_SORT_ORDER, sortOrder)
            put(ProductCollectionsTable.COL_CREATED_AT, System.currentTimeMillis())
        }
        return try {
            dbHelper.writableDatabase.insertWithOnConflict(
                ProductCollectionsTable.TABLE,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
            ) >= 0
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    fun addProductToCollectionByCode(
        productId: Int,
        collectionCode: String,
        sortOrder: Int = 0
    ): Boolean {
        val collection = getCollectionByCode(collectionCode) ?: return false
        return addProductToCollection(productId, collection.id, sortOrder)
    }

    fun removeProductFromCollection(productId: Int, collectionId: Int): Int {
        return dbHelper.writableDatabase.delete(
            ProductCollectionsTable.TABLE,
            "${ProductCollectionsTable.COL_PRODUCT_ID} = ? AND ${ProductCollectionsTable.COL_COLLECTION_ID} = ?",
            arrayOf(productId.toString(), collectionId.toString())
        )
    }

    fun setProductCollections(productId: Int, collectionIds: List<Int>) {
        dbHelper.writableDatabase.inTransaction { db ->
            db.delete(
                ProductCollectionsTable.TABLE,
                "${ProductCollectionsTable.COL_PRODUCT_ID} = ?",
                arrayOf(productId.toString())
            )
            val now = System.currentTimeMillis()
            collectionIds.distinct().forEachIndexed { index, collectionId ->
                val values = ContentValues().apply {
                    put(ProductCollectionsTable.COL_PRODUCT_ID, productId)
                    put(ProductCollectionsTable.COL_COLLECTION_ID, collectionId)
                    put(ProductCollectionsTable.COL_SORT_ORDER, index)
                    put(ProductCollectionsTable.COL_CREATED_AT, now)
                }
                db.insertWithOnConflict(
                    ProductCollectionsTable.TABLE,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_IGNORE
                )
            }
        }
    }

    fun getCollectionsForProduct(productId: Int, activeOnly: Boolean = true): List<ProductCollection> {
        val result = mutableListOf<ProductCollection>()
        val activeFilter = if (activeOnly) "AND c.${CollectionsTable.COL_IS_ACTIVE} = 1" else ""
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT c.*
            FROM ${CollectionsTable.TABLE} c
            INNER JOIN ${ProductCollectionsTable.TABLE} pc
                ON pc.${ProductCollectionsTable.COL_COLLECTION_ID} = c.${CollectionsTable.COL_ID}
            WHERE pc.${ProductCollectionsTable.COL_PRODUCT_ID} = ?
            $activeFilter
            ORDER BY c.${CollectionsTable.COL_SORT_ORDER} ASC, c.${CollectionsTable.COL_ID} ASC
            """.trimIndent(),
            arrayOf(productId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toProductCollection())
            }
        }
        return result
    }

    private fun Cursor.toProductCollection(): ProductCollection {
        return ProductCollection(
            id = getIntOrDefault(CollectionsTable.COL_ID),
            code = getStringOrEmpty(CollectionsTable.COL_CODE),
            title = getStringOrEmpty(CollectionsTable.COL_TITLE),
            titleResKey = getStringOrEmpty(CollectionsTable.COL_TITLE_RES_KEY),
            iconKey = getStringOrEmpty(CollectionsTable.COL_ICON_KEY),
            sortOrder = getIntOrDefault(CollectionsTable.COL_SORT_ORDER),
            isActive = getBooleanInt(CollectionsTable.COL_IS_ACTIVE, default = true),
            createdAt = getLongOrDefault(CollectionsTable.COL_CREATED_AT)
        )
    }
}
