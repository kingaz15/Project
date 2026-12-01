package com.example.project.data.database.dao

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.CartItemsTable
import com.example.project.data.database.DbContract.ProductsTable
import com.example.project.data.database.dao.ProductDao.Companion.toProduct
import com.example.project.data.database.getBooleanInt
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.inTransaction
import com.example.project.model.CartItem
import com.example.project.model.CartItemWithProduct

class CartDao(
    private val appContext: Context,
    private val dbHelper: SQLiteOpenHelper
) {

    fun addOrIncrement(
        accountId: Int,
        productId: Int,
        deltaQuantity: Int = 1
    ): Boolean {
        if (accountId <= 0 || productId <= 0 || deltaQuantity <= 0) return false

        return try {
            dbHelper.writableDatabase.inTransaction { db ->
                val stockQuantity = db.rawQuery(
                    """
                    SELECT ${ProductsTable.COL_STOCK_QUANTITY}, ${ProductsTable.COL_IS_ACTIVE}
                    FROM ${ProductsTable.TABLE}
                    WHERE ${ProductsTable.COL_ID} = ?
                    """.trimIndent(),
                    arrayOf(productId.toString())
                ).use { cursor ->
                    if (!cursor.moveToFirst()) return@inTransaction false
                    val isActive = cursor.getInt(1) != 0
                    if (!isActive) return@inTransaction false
                    cursor.getInt(0)
                }

                val existing = db.rawQuery(
                    """
                    SELECT ${CartItemsTable.COL_ID}, ${CartItemsTable.COL_QUANTITY}
                    FROM ${CartItemsTable.TABLE}
                    WHERE ${CartItemsTable.COL_ACCOUNT_ID} = ? AND ${CartItemsTable.COL_PRODUCT_ID} = ?
                    """.trimIndent(),
                    arrayOf(accountId.toString(), productId.toString())
                ).use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getInt(0) to cursor.getInt(1)
                    } else {
                        null
                    }
                }

                val now = System.currentTimeMillis()
                if (existing == null) {
                    if (deltaQuantity > stockQuantity) return@inTransaction false
                    val values = ContentValues().apply {
                        put(CartItemsTable.COL_ACCOUNT_ID, accountId)
                        put(CartItemsTable.COL_PRODUCT_ID, productId)
                        put(CartItemsTable.COL_QUANTITY, deltaQuantity)
                        put(CartItemsTable.COL_IS_SELECTED, 1)
                        put(CartItemsTable.COL_UPDATED_AT, now)
                    }
                    db.insert(CartItemsTable.TABLE, null, values) > 0
                } else {
                    val (cartItemId, currentQuantity) = existing
                    val newQuantity = currentQuantity + deltaQuantity
                    if (newQuantity > stockQuantity) return@inTransaction false
                    val values = ContentValues().apply {
                        put(CartItemsTable.COL_QUANTITY, newQuantity)
                        put(CartItemsTable.COL_IS_SELECTED, 1)
                        put(CartItemsTable.COL_UPDATED_AT, now)
                    }
                    db.update(
                        CartItemsTable.TABLE,
                        values,
                        "${CartItemsTable.COL_ID} = ?",
                        arrayOf(cartItemId.toString())
                    ) > 0
                }
            }
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    fun updateQuantity(
        accountId: Int,
        productId: Int,
        newQuantity: Int
    ): Boolean {
        if (accountId <= 0 || productId <= 0) return false
        if (newQuantity <= 0) {
            return removeItem(accountId, productId) > 0
        }

        return try {
            dbHelper.writableDatabase.inTransaction { db ->
                val stockQuantity = db.rawQuery(
                    """
                    SELECT ${ProductsTable.COL_STOCK_QUANTITY}, ${ProductsTable.COL_IS_ACTIVE}
                    FROM ${ProductsTable.TABLE}
                    WHERE ${ProductsTable.COL_ID} = ?
                    """.trimIndent(),
                    arrayOf(productId.toString())
                ).use { cursor ->
                    if (!cursor.moveToFirst()) return@inTransaction false
                    if (cursor.getInt(1) == 0) return@inTransaction false
                    cursor.getInt(0)
                }

                if (newQuantity > stockQuantity) return@inTransaction false

                val values = ContentValues().apply {
                    put(CartItemsTable.COL_QUANTITY, newQuantity)
                    put(CartItemsTable.COL_UPDATED_AT, System.currentTimeMillis())
                }
                db.update(
                    CartItemsTable.TABLE,
                    values,
                    "${CartItemsTable.COL_ACCOUNT_ID} = ? AND ${CartItemsTable.COL_PRODUCT_ID} = ?",
                    arrayOf(accountId.toString(), productId.toString())
                ) > 0
            }
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    fun setItemSelected(
        accountId: Int,
        productId: Int,
        isSelected: Boolean
    ): Boolean {
        if (accountId <= 0 || productId <= 0) return false
        val values = ContentValues().apply {
            put(CartItemsTable.COL_IS_SELECTED, if (isSelected) 1 else 0)
            put(CartItemsTable.COL_UPDATED_AT, System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.update(
            CartItemsTable.TABLE,
            values,
            "${CartItemsTable.COL_ACCOUNT_ID} = ? AND ${CartItemsTable.COL_PRODUCT_ID} = ?",
            arrayOf(accountId.toString(), productId.toString())
        ) > 0
    }

    fun setAllSelected(accountId: Int, isSelected: Boolean): Int {
        if (accountId <= 0) return 0
        val values = ContentValues().apply {
            put(CartItemsTable.COL_IS_SELECTED, if (isSelected) 1 else 0)
            put(CartItemsTable.COL_UPDATED_AT, System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.update(
            CartItemsTable.TABLE,
            values,
            "${CartItemsTable.COL_ACCOUNT_ID} = ?",
            arrayOf(accountId.toString())
        )
    }

    fun getCartByAccount(accountId: Int): List<CartItemWithProduct> {
        if (accountId <= 0) return emptyList()
        val items = mutableListOf<CartItemWithProduct>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT c.${CartItemsTable.COL_ID} AS cartItemId,
                   c.${CartItemsTable.COL_ACCOUNT_ID},
                   c.${CartItemsTable.COL_PRODUCT_ID},
                   c.${CartItemsTable.COL_QUANTITY},
                   c.${CartItemsTable.COL_IS_SELECTED},
                   c.${CartItemsTable.COL_UPDATED_AT},
                   p.*
            FROM ${CartItemsTable.TABLE} c
            INNER JOIN ${ProductsTable.TABLE} p
                ON p.${ProductsTable.COL_ID} = c.${CartItemsTable.COL_PRODUCT_ID}
            WHERE c.${CartItemsTable.COL_ACCOUNT_ID} = ?
              AND p.${ProductsTable.COL_IS_ACTIVE} = 1
            ORDER BY c.${CartItemsTable.COL_UPDATED_AT} DESC
            """.trimIndent(),
            arrayOf(accountId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val cartItem = CartItem(
                    id = cursor.getIntOrDefault("cartItemId"),
                    accountId = cursor.getIntOrDefault(CartItemsTable.COL_ACCOUNT_ID),
                    productId = cursor.getIntOrDefault(CartItemsTable.COL_PRODUCT_ID),
                    quantity = cursor.getIntOrDefault(CartItemsTable.COL_QUANTITY, 1),
                    isSelected = cursor.getBooleanInt(CartItemsTable.COL_IS_SELECTED, default = true),
                    updatedAt = cursor.getLongOrDefault(CartItemsTable.COL_UPDATED_AT)
                )
                val product = cursor.toProduct(appContext)
                items.add(CartItemWithProduct(cartItem = cartItem, product = product))
            }
        }
        return items
    }

    fun getTotalQuantity(accountId: Int): Int {
        if (accountId <= 0) return 0
        return dbHelper.readableDatabase.rawQuery(
            """
            SELECT COALESCE(SUM(c.${CartItemsTable.COL_QUANTITY}), 0)
            FROM ${CartItemsTable.TABLE} c
            INNER JOIN ${ProductsTable.TABLE} p
                ON p.${ProductsTable.COL_ID} = c.${CartItemsTable.COL_PRODUCT_ID}
            WHERE c.${CartItemsTable.COL_ACCOUNT_ID} = ?
              AND p.${ProductsTable.COL_IS_ACTIVE} = 1
            """.trimIndent(),
            arrayOf(accountId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun removeItem(accountId: Int, productId: Int): Int {
        if (accountId <= 0 || productId <= 0) return 0
        return dbHelper.writableDatabase.delete(
            CartItemsTable.TABLE,
            "${CartItemsTable.COL_ACCOUNT_ID} = ? AND ${CartItemsTable.COL_PRODUCT_ID} = ?",
            arrayOf(accountId.toString(), productId.toString())
        )
    }

    fun clearCart(accountId: Int): Int {
        if (accountId <= 0) return 0
        return dbHelper.writableDatabase.delete(
            CartItemsTable.TABLE,
            "${CartItemsTable.COL_ACCOUNT_ID} = ?",
            arrayOf(accountId.toString())
        )
    }
}
