//WishlistDao
package com.example.project.data.database.dao

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.ProductsTable
import com.example.project.data.database.DbContract.WishlistItemsTable
import com.example.project.data.database.dao.ProductDao.Companion.toProduct
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.inTransaction
import com.example.project.model.WishlistItem
import com.example.project.model.WishlistItemWithProduct

class WishlistDao(
    private val appContext: Context,
    private val dbHelper: SQLiteOpenHelper
) {

    fun addToWishlist(accountId: Int, productId: Int): Long {
        if (accountId <= 0 || productId <= 0) return -1L
        val values = ContentValues().apply {
            put(WishlistItemsTable.COL_ACCOUNT_ID, accountId)
            put(WishlistItemsTable.COL_PRODUCT_ID, productId)
            put(WishlistItemsTable.COL_CREATED_AT, System.currentTimeMillis())
        }
        return try {
            dbHelper.writableDatabase.insertWithOnConflict(
                WishlistItemsTable.TABLE,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
            )
        } catch (_: SQLiteConstraintException) {
            -1L
        }
    }

    fun removeFromWishlist(accountId: Int, productId: Int): Int {
        if (accountId <= 0 || productId <= 0) return 0
        return dbHelper.writableDatabase.delete(
            WishlistItemsTable.TABLE,
            "${WishlistItemsTable.COL_ACCOUNT_ID} = ? AND ${WishlistItemsTable.COL_PRODUCT_ID} = ?",
            arrayOf(accountId.toString(), productId.toString())
        )
    }

    /**
     * Toggles wishlist state for (accountId, productId).
     * Returns true if the item is now in wishlist, false if it was removed or invalid.
     */
    fun toggleWishlist(accountId: Int, productId: Int): Boolean {
        if (accountId <= 0 || productId <= 0) return false
        return try {
            dbHelper.writableDatabase.inTransaction { db ->
                val exists = db.rawQuery(
                    """
                    SELECT 1 FROM ${WishlistItemsTable.TABLE}
                    WHERE ${WishlistItemsTable.COL_ACCOUNT_ID} = ? AND ${WishlistItemsTable.COL_PRODUCT_ID} = ?
                    LIMIT 1
                    """.trimIndent(),
                    arrayOf(accountId.toString(), productId.toString())
                ).use { it.moveToFirst() }

                if (exists) {
                    db.delete(
                        WishlistItemsTable.TABLE,
                        "${WishlistItemsTable.COL_ACCOUNT_ID} = ? AND ${WishlistItemsTable.COL_PRODUCT_ID} = ?",
                        arrayOf(accountId.toString(), productId.toString())
                    )
                    false
                } else {
                    val values = ContentValues().apply {
                        put(WishlistItemsTable.COL_ACCOUNT_ID, accountId)
                        put(WishlistItemsTable.COL_PRODUCT_ID, productId)
                        put(WishlistItemsTable.COL_CREATED_AT, System.currentTimeMillis())
                    }
                    db.insert(WishlistItemsTable.TABLE, null, values) > 0
                }
            }
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    fun isInWishlist(accountId: Int, productId: Int): Boolean {
        if (accountId <= 0 || productId <= 0) return false
        return dbHelper.readableDatabase.rawQuery(
            """
            SELECT 1 FROM ${WishlistItemsTable.TABLE}
            WHERE ${WishlistItemsTable.COL_ACCOUNT_ID} = ? AND ${WishlistItemsTable.COL_PRODUCT_ID} = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(accountId.toString(), productId.toString())
        ).use { it.moveToFirst() }
    }

    fun getWishlistByAccount(accountId: Int): List<WishlistItemWithProduct> {
        if (accountId <= 0) return emptyList()
        val items = mutableListOf<WishlistItemWithProduct>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT w.${WishlistItemsTable.COL_ID} AS wishlistItemId,
                   w.${WishlistItemsTable.COL_ACCOUNT_ID},
                   w.${WishlistItemsTable.COL_PRODUCT_ID},
                   w.${WishlistItemsTable.COL_CREATED_AT} AS wishlistCreatedAt,
                   p.*
            FROM ${WishlistItemsTable.TABLE} w
            INNER JOIN ${ProductsTable.TABLE} p
                ON p.${ProductsTable.COL_ID} = w.${WishlistItemsTable.COL_PRODUCT_ID}
            WHERE w.${WishlistItemsTable.COL_ACCOUNT_ID} = ?
              AND p.${ProductsTable.COL_IS_ACTIVE} = 1
            ORDER BY w.${WishlistItemsTable.COL_CREATED_AT} DESC
            """.trimIndent(),
            arrayOf(accountId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val wishlistItem = WishlistItem(
                    id = cursor.getIntOrDefault("wishlistItemId"),
                    accountId = cursor.getIntOrDefault(WishlistItemsTable.COL_ACCOUNT_ID),
                    productId = cursor.getIntOrDefault(WishlistItemsTable.COL_PRODUCT_ID),
                    createdAt = cursor.getLongOrDefault("wishlistCreatedAt")
                )
                val product = cursor.toProduct(appContext)
                items.add(WishlistItemWithProduct(wishlistItem = wishlistItem, product = product))
            }
        }
        return items
    }

    fun clearWishlist(accountId: Int): Int {
        if (accountId <= 0) return 0
        return dbHelper.writableDatabase.delete(
            WishlistItemsTable.TABLE,
            "${WishlistItemsTable.COL_ACCOUNT_ID} = ?",
            arrayOf(accountId.toString())
        )
    }
}
