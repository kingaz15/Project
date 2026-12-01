package com.example.project.data.database.dao

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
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
import com.example.project.model.Products

class ProductDao(
    private val appContext: Context,
    private val dbHelper: SQLiteOpenHelper
) {

    fun insertProduct(product: Products): Long {
        if (product.Price < 0 || product.stockQuantity < 0) return -1
        val values = product.toContentValues(includeCreatedAt = true)
        return dbHelper.writableDatabase.insert(ProductsTable.TABLE, null, values)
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
    }
}
