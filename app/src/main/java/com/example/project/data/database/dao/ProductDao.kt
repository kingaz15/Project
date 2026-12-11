package com.example.project.data.database.dao

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.CollectionsTable
import com.example.project.data.database.DbContract.ProductCollectionsTable
import com.example.project.data.database.DbContract.ProductsTable
import com.example.project.data.database.ResourceKeyResolver
import com.example.project.data.database.getBooleanInt
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getIntOrNull
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.example.project.model.CollectionCode
import com.example.project.model.Products
import java.util.Locale

class ProductDao(
    private val appContext: Context,
    private val dbHelper: SQLiteOpenHelper
) {

    fun insertProduct(product: Products): Long {
        if (product.Price < 0 || product.stockQuantity < 0) return -1
        val values = product.toContentValues(includeCreatedAt = true)
        return dbHelper.writableDatabase.insert(ProductsTable.TABLE, null, values)
    }

    fun insertProductWithCollections(
        product: Products,
        categoryIdsByKey: Map<String, Int>
    ): Long {
        if (product.Price < 0 || product.stockQuantity < 0) return -1
        var insertedId = -1L
        dbHelper.writableDatabase.inTransaction { db ->
            insertedId = db.insert(ProductsTable.TABLE, null, product.toContentValues(includeCreatedAt = true))
            if (insertedId <= 0) return@inTransaction

            val collectionIdByCode = loadActiveCollectionIds(db)
            if (collectionIdByCode.isEmpty()) return@inTransaction

            val productId = insertedId.toInt()
            insertCollectionLinksInTransaction(
                db = db,
                product = product.copy(id = productId),
                index = productId,
                sortOrder = 100 + productId,
                collectionIdByCode = collectionIdByCode,
                categoryIdsByKey = categoryIdsByKey,
                now = System.currentTimeMillis()
            )
        }
        return insertedId
    }

    fun insertProducts(products: List<Products>) {
        if (products.isEmpty()) return
        dbHelper.writableDatabase.inTransaction { db ->
            products.forEach { product ->
                if (product.Price >= 0 && product.stockQuantity >= 0) {
                    db.insert(ProductsTable.TABLE, null, product.toContentValues(includeCreatedAt = true))
                }
            }
        }
    }

    fun upsertProducts(products: List<Products>): Int {
        if (products.isEmpty()) return 0
        var changedCount = 0
        dbHelper.writableDatabase.inTransaction { db ->
            products.forEach { product ->
                if (product.Price < 0 || product.stockQuantity < 0) return@forEach

                val resolvedName = product.name.ifBlank {
                    ResourceKeyResolver.stringByResIdOrEmpty(appContext, product.nameResource)
                }.trim()
                val resolvedNameResKey = product.nameResKey.ifBlank {
                    ResourceKeyResolver.entryNameOrEmpty(appContext, product.nameResource)
                }.trim()
                val resolvedImageKey = product.imageKey.ifBlank {
                    ResourceKeyResolver.entryNameOrEmpty(appContext, product.imageResource)
                }.trim()

                val existing = findExistingProductInTransaction(
                    db = db,
                    nameResKey = resolvedNameResKey,
                    name = resolvedName
                )

                if (existing == null) {
                    val insertedId = db.insert(
                        ProductsTable.TABLE,
                        null,
                        product.toContentValues(includeCreatedAt = true)
                    )
                    if (insertedId > 0) {
                        changedCount++
                    }
                } else {
                    val hasChanges = existing.name != resolvedName ||
                        existing.Price != product.Price ||
                        existing.stockQuantity != product.stockQuantity ||
                        existing.description != product.description ||
                        existing.categoryId != product.categoryId ||
                        existing.imageKey != resolvedImageKey ||
                        existing.isLazMall != product.isLazMall ||
                        existing.nameResKey != resolvedNameResKey

                    if (hasChanges) {
                        val updatedRows = db.update(
                            ProductsTable.TABLE,
                            product.copy(id = existing.id, isActive = existing.isActive)
                                .toContentValues(includeCreatedAt = false),
                            "${ProductsTable.COL_ID} = ?",
                            arrayOf(existing.id.toString())
                        )
                        if (updatedRows > 0) {
                            changedCount++
                        }
                    }
                }
            }
        }
        return changedCount
    }

    private fun findExistingProductInTransaction(
        db: android.database.sqlite.SQLiteDatabase,
        nameResKey: String,
        name: String
    ): Products? {
        if (nameResKey.isNotBlank()) {
            db.rawQuery(
                "SELECT * FROM ${ProductsTable.TABLE} WHERE ${ProductsTable.COL_NAME_RES_KEY} = ? LIMIT 1",
                arrayOf(nameResKey)
            ).use { cursor ->
                if (cursor.moveToFirst()) return cursor.toProduct(appContext)
            }
        }
        if (name.isNotBlank()) {
            db.rawQuery(
                "SELECT * FROM ${ProductsTable.TABLE} WHERE ${ProductsTable.COL_NAME} = ? COLLATE NOCASE LIMIT 1",
                arrayOf(name)
            ).use { cursor ->
                if (cursor.moveToFirst()) return cursor.toProduct(appContext)
            }
        }
        return null
    }

    fun assignCollectionsForSyncedProducts(
        categoryIdsByKey: Map<String, Int>,
        forceResync: Boolean = true
    ): Int {
        var insertedLinks = 0

        dbHelper.writableDatabase.inTransaction { db ->
            if (!forceResync && !hasUnlinkedSyncedProducts(db)) {
                return@inTransaction
            }

            val collectionIdByCode = loadActiveCollectionIds(db)
            if (collectionIdByCode.isEmpty()) return@inTransaction

            val syncedProducts = mutableListOf<Products>()
            db.rawQuery(
                """
                SELECT * FROM ${ProductsTable.TABLE}
                WHERE ${ProductsTable.COL_NAME_RES_KEY} LIKE ?
                ORDER BY ${ProductsTable.COL_ID} ASC
                """.trimIndent(),
                arrayOf("dummyjson_%")
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    syncedProducts.add(cursor.toProduct(appContext))
                }
            }

            val now = System.currentTimeMillis()
            syncedProducts.forEachIndexed { index, product ->
                insertedLinks += insertCollectionLinksInTransaction(
                    db = db,
                    product = product,
                    index = index,
                    sortOrder = 100 + index,
                    collectionIdByCode = collectionIdByCode,
                    categoryIdsByKey = categoryIdsByKey,
                    now = now
                )
            }
        }

        return insertedLinks
    }

    private fun hasUnlinkedSyncedProducts(db: SQLiteDatabase): Boolean {
        db.rawQuery(
            """
            SELECT 1 FROM ${ProductsTable.TABLE} p
            WHERE p.${ProductsTable.COL_NAME_RES_KEY} LIKE ?
              AND NOT EXISTS (
                  SELECT 1 FROM ${ProductCollectionsTable.TABLE} pc
                  WHERE pc.${ProductCollectionsTable.COL_PRODUCT_ID} = p.${ProductsTable.COL_ID}
              )
            LIMIT 1
            """.trimIndent(),
            arrayOf("dummyjson_%")
        ).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    private fun loadActiveCollectionIds(db: SQLiteDatabase): Map<String, Int> {
        val collectionIdByCode = mutableMapOf<String, Int>()
        db.rawQuery(
            """
            SELECT ${CollectionsTable.COL_ID}, ${CollectionsTable.COL_CODE}
            FROM ${CollectionsTable.TABLE}
            WHERE ${CollectionsTable.COL_IS_ACTIVE} = 1
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getIntOrDefault(CollectionsTable.COL_ID)
                val code = cursor.getStringOrEmpty(CollectionsTable.COL_CODE)
                    .trim()
                    .uppercase(Locale.ROOT)
                if (id > 0 && code.isNotEmpty()) {
                    collectionIdByCode[code] = id
                }
            }
        }
        return collectionIdByCode
    }

    private fun insertCollectionLinksInTransaction(
        db: SQLiteDatabase,
        product: Products,
        index: Int,
        sortOrder: Int,
        collectionIdByCode: Map<String, Int>,
        categoryIdsByKey: Map<String, Int>,
        now: Long
    ): Int {
        var insertedLinks = 0
        val targetCodes = resolveCollectionCodesForProduct(
            product = product,
            index = index,
            groceryId = categoryIdsByKey["cat_grocery"],
            beautyId = categoryIdsByKey["cat_beauty"],
            fashionId = categoryIdsByKey["cat_fashion"]
        )
        targetCodes.forEach { code ->
            val collectionId = collectionIdByCode[code] ?: return@forEach
            val values = ContentValues().apply {
                put(ProductCollectionsTable.COL_PRODUCT_ID, product.id)
                put(ProductCollectionsTable.COL_COLLECTION_ID, collectionId)
                put(ProductCollectionsTable.COL_SORT_ORDER, sortOrder)
                put(ProductCollectionsTable.COL_CREATED_AT, now)
            }
            val rowId = db.insertWithOnConflict(
                ProductCollectionsTable.TABLE,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
            )
            if (rowId != -1L) {
                insertedLinks++
            }
        }
        return insertedLinks
    }

    fun getAllProducts(
        categoryId: Int? = null,
        collectionCode: String? = null,
        searchQuery: String = "",
        lazMallOnly: Boolean = false,
        activeOnly: Boolean = true,
        limit: Int = 100,
        offset: Int = 0
    ): List<Products> {
        val productList = mutableListOf<Products>()
        val conditions = mutableListOf<String>()
        val args = mutableListOf<String>()

        val joinClause = if (!collectionCode.isNullOrBlank()) {
            args.add(collectionCode.trim())
            """
            INNER JOIN ${ProductCollectionsTable.TABLE} pc
                ON pc.${ProductCollectionsTable.COL_PRODUCT_ID} = p.${ProductsTable.COL_ID}
            INNER JOIN ${CollectionsTable.TABLE} c
                ON c.${CollectionsTable.COL_ID} = pc.${ProductCollectionsTable.COL_COLLECTION_ID}
               AND c.${CollectionsTable.COL_CODE} = ? COLLATE NOCASE
               AND c.${CollectionsTable.COL_IS_ACTIVE} = 1
            """.trimIndent()
        } else {
            ""
        }

        if (activeOnly) {
            conditions.add("p.${ProductsTable.COL_IS_ACTIVE} = 1")
        }
        if (categoryId != null) {
            conditions.add("p.${ProductsTable.COL_CATEGORY_ID} = ?")
            args.add(categoryId.toString())
        }
        if (lazMallOnly) {
            conditions.add("p.${ProductsTable.COL_IS_LAZMALL} = 1")
        }
        if (searchQuery.isNotBlank()) {
            val likeArg = "%${searchQuery.trim()}%"
            conditions.add("(p.${ProductsTable.COL_NAME} LIKE ? COLLATE NOCASE OR p.${ProductsTable.COL_DESCRIPTION} LIKE ? COLLATE NOCASE)")
            args.add(likeArg)
            args.add(likeArg)
        }

        val whereClause = if (conditions.isNotEmpty()) {
            "WHERE ${conditions.joinToString(" AND ")}"
        } else {
            ""
        }

        val orderClause = if (!collectionCode.isNullOrBlank()) {
            "ORDER BY pc.${ProductCollectionsTable.COL_SORT_ORDER} ASC, p.${ProductsTable.COL_ID} ASC"
        } else {
            "ORDER BY p.${ProductsTable.COL_ID} ASC"
        }

        args.add(limit.toString())
        args.add(offset.toString())

        dbHelper.readableDatabase.rawQuery(
            """
            SELECT p.* FROM ${ProductsTable.TABLE} p
            $joinClause
            $whereClause
            $orderClause
            LIMIT ? OFFSET ?
            """.trimIndent(),
            args.toTypedArray()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                productList.add(cursor.toProduct(appContext))
            }
        }

        return productList
    }

    fun getProductById(id: Int): Products? {
        dbHelper.readableDatabase.rawQuery(
            "SELECT * FROM ${ProductsTable.TABLE} WHERE ${ProductsTable.COL_ID} = ?",
            arrayOf(id.toString())
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toProduct(appContext) else null
        }
    }

    fun updateProduct(product: Products): Int {
        if (product.Price < 0 || product.stockQuantity < 0) return -1
        val values = product.toContentValues(includeCreatedAt = false)
        return dbHelper.writableDatabase.update(
            ProductsTable.TABLE,
            values,
            "${ProductsTable.COL_ID} = ?",
            arrayOf(product.id.toString())
        )
    }

    fun updateStock(productId: Int, newStockQuantity: Int): Int {
        if (newStockQuantity < 0) return -1
        val values = ContentValues().apply {
            put(ProductsTable.COL_STOCK_QUANTITY, newStockQuantity)
        }
        return dbHelper.writableDatabase.update(
            ProductsTable.TABLE,
            values,
            "${ProductsTable.COL_ID} = ?",
            arrayOf(productId.toString())
        )
    }

    fun softDeleteProduct(id: Int): Int {
        val values = ContentValues().apply {
            put(ProductsTable.COL_IS_ACTIVE, 0)
        }
        return dbHelper.writableDatabase.update(
            ProductsTable.TABLE,
            values,
            "${ProductsTable.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteProduct(id: Int): Int {
        return dbHelper.writableDatabase.delete(
            ProductsTable.TABLE,
            "${ProductsTable.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun getProductCount(activeOnly: Boolean = true): Int {
        val whereClause = if (activeOnly) "WHERE ${ProductsTable.COL_IS_ACTIVE} = 1" else ""
        return dbHelper.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${ProductsTable.TABLE} $whereClause",
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    private fun Products.toContentValues(includeCreatedAt: Boolean): ContentValues {
        val resolvedName = name.ifBlank {
            ResourceKeyResolver.stringByResIdOrEmpty(appContext, nameResource)
        }
        val resolvedNameResKey = nameResKey.ifBlank {
            ResourceKeyResolver.entryNameOrEmpty(appContext, nameResource)
        }
        val resolvedImageKey = imageKey.ifBlank {
            ResourceKeyResolver.entryNameOrEmpty(appContext, imageResource)
        }

        return ContentValues().apply {
            if (categoryId != null) {
                put(ProductsTable.COL_CATEGORY_ID, categoryId)
            } else {
                putNull(ProductsTable.COL_CATEGORY_ID)
            }
            put(ProductsTable.COL_NAME, resolvedName.trim())
            put(ProductsTable.COL_NAME_RES_KEY, resolvedNameResKey)
            put(ProductsTable.COL_NAME_RESOURCE, nameResource)
            put(ProductsTable.COL_IMAGE_KEY, resolvedImageKey)
            put(ProductsTable.COL_IMAGE_RESOURCE, imageResource)
            put(ProductsTable.COL_PRICE, Price)
            put(ProductsTable.COL_STOCK_QUANTITY, stockQuantity)
            put(ProductsTable.COL_DESCRIPTION, description)
            put(ProductsTable.COL_IS_LAZMALL, if (isLazMall) 1 else 0)
            put(ProductsTable.COL_IS_ACTIVE, if (isActive) 1 else 0)
            if (includeCreatedAt) {
                val timestamp = if (createdAt > 0L) createdAt else System.currentTimeMillis()
                put(ProductsTable.COL_CREATED_AT, timestamp)
            }
        }
    }

    companion object {
        internal fun Cursor.toProduct(appContext: Context, idColumn: String = ProductsTable.COL_ID): Products {
            val storedNameRes = getIntOrDefault(ProductsTable.COL_NAME_RESOURCE)
            val storedImageRes = getIntOrDefault(ProductsTable.COL_IMAGE_RESOURCE)
            val nameResKey = getStringOrEmpty(ProductsTable.COL_NAME_RES_KEY)
            val imageKey = getStringOrEmpty(ProductsTable.COL_IMAGE_KEY)

            val resolvedNameRes = ResourceKeyResolver.resolveStringResId(
                context = appContext,
                entryName = nameResKey,
                fallbackResId = storedNameRes
            )
            val resolvedImageRes = ResourceKeyResolver.resolveDrawableResId(
                context = appContext,
                imageKey = imageKey,
                fallbackResId = storedImageRes
            )

            val dbName = getStringOrEmpty(ProductsTable.COL_NAME)
            val resolvedName = dbName.ifBlank {
                ResourceKeyResolver.stringByResIdOrEmpty(appContext, resolvedNameRes)
            }

            return Products(
                id = getIntOrDefault(idColumn),
                nameResource = resolvedNameRes,
                imageResource = resolvedImageRes,
                Price = getIntOrDefault(ProductsTable.COL_PRICE),
                stockQuantity = getIntOrDefault(ProductsTable.COL_STOCK_QUANTITY),
                description = getStringOrEmpty(ProductsTable.COL_DESCRIPTION),
                categoryId = getIntOrNull(ProductsTable.COL_CATEGORY_ID),
                name = resolvedName,
                nameResKey = nameResKey,
                imageKey = imageKey,
                isLazMall = getBooleanInt(ProductsTable.COL_IS_LAZMALL, default = false),
                isActive = getBooleanInt(ProductsTable.COL_IS_ACTIVE, default = true),
                createdAt = getLongOrDefault(ProductsTable.COL_CREATED_AT)
            )
        }

        internal fun resolveCollectionCodesForProduct(
            product: Products,
            index: Int,
            groceryId: Int?,
            beautyId: Int?,
            fashionId: Int?
        ): List<String> = buildList {
            if (product.isLazMall) {
                add(CollectionCode.LAZMALL)
            }
            if (product.Price <= 700_000) {
                add(CollectionCode.EVERYDAY)
            }
            if (groceryId != null && product.categoryId == groceryId) {
                add(CollectionCode.GROCERY)
            }
            if (product.Price >= 300_000) {
                add(CollectionCode.FREE_SHIPPING)
            }
            if (index % 2 == 0) {
                add(CollectionCode.DAILY)
            }
            if ((fashionId != null && product.categoryId == fashionId) ||
                (beautyId != null && product.categoryId == beautyId)
            ) {
                add(CollectionCode.TAOBAO)
            }
        }
    }
}
