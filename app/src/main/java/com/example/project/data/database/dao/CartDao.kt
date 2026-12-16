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
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.example.project.model.CartItem
import com.example.project.model.CartItemWithProduct

class CartDao(
    private val appContext: Context,
    private val dbHelper: SQLiteOpenHelper
) {

    /** Giữ chữ ký cũ (Boolean). Dòng giỏ hàng được xác định bởi (accountId, productId, variantLabel). */
    fun addOrIncrement(
        accountId: Int,
        productId: Int,
        deltaQuantity: Int = 1,
        variantLabel: String = ""
    ): Boolean = addOrIncrementReturningId(accountId, productId, deltaQuantity, variantLabel) > 0L

    /**
     * Thêm vào giỏ, trả về id dòng giỏ hàng (> 0) hoặc -1 nếu thất bại.
     * Cùng productId nhưng khác variantLabel => dòng riêng. Chỉ cộng dồn khi trùng cả 3 khóa.
     * Tồn kho được kiểm tra trên TỔNG số lượng của sản phẩm ở mọi phân loại.
     */
    fun addOrIncrementReturningId(
        accountId: Int,
        productId: Int,
        deltaQuantity: Int = 1,
        variantLabel: String = ""
    ): Long {
        if (accountId <= 0 || productId <= 0 || deltaQuantity <= 0) return -1L
        val label = variantLabel.trim()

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
                    if (!cursor.moveToFirst()) return@inTransaction -1L
                    val isActive = cursor.getInt(1) != 0
                    if (!isActive) return@inTransaction -1L
                    cursor.getInt(0)
                }

                val totalInCart = db.rawQuery(
                    """
                    SELECT COALESCE(SUM(${CartItemsTable.COL_QUANTITY}), 0)
                    FROM ${CartItemsTable.TABLE}
                    WHERE ${CartItemsTable.COL_ACCOUNT_ID} = ? AND ${CartItemsTable.COL_PRODUCT_ID} = ?
                    """.trimIndent(),
                    arrayOf(accountId.toString(), productId.toString())
                ).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else 0
                }

                if (totalInCart + deltaQuantity > stockQuantity) return@inTransaction -1L

                val existing = db.rawQuery(
                    """
                    SELECT ${CartItemsTable.COL_ID}, ${CartItemsTable.COL_QUANTITY}
                    FROM ${CartItemsTable.TABLE}
                    WHERE ${CartItemsTable.COL_ACCOUNT_ID} = ?
                      AND ${CartItemsTable.COL_PRODUCT_ID} = ?
                      AND ${CartItemsTable.COL_VARIANT_LABEL} = ?
                    """.trimIndent(),
                    arrayOf(accountId.toString(), productId.toString(), label)
                ).use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getInt(0) to cursor.getInt(1)
                    } else {
                        null
                    }
                }

                val now = System.currentTimeMillis()
                if (existing == null) {
                    val values = ContentValues().apply {
                        put(CartItemsTable.COL_ACCOUNT_ID, accountId)
                        put(CartItemsTable.COL_PRODUCT_ID, productId)
                        put(CartItemsTable.COL_QUANTITY, deltaQuantity)
                        put(CartItemsTable.COL_IS_SELECTED, 1)
                        put(CartItemsTable.COL_UPDATED_AT, now)
                        put(CartItemsTable.COL_VARIANT_LABEL, label)
                    }
                    val rowId = db.insert(CartItemsTable.TABLE, null, values)
                    if (rowId > 0) rowId else -1L
                } else {
                    val (cartItemId, currentQuantity) = existing
                    val values = ContentValues().apply {
                        put(CartItemsTable.COL_QUANTITY, currentQuantity + deltaQuantity)
                        put(CartItemsTable.COL_IS_SELECTED, 1)
                        put(CartItemsTable.COL_UPDATED_AT, now)
                    }
                    val updated = db.update(
                        CartItemsTable.TABLE,
                        values,
                        "${CartItemsTable.COL_ID} = ?",
                        arrayOf(cartItemId.toString())
                    )
                    if (updated > 0) cartItemId.toLong() else -1L
                }
            }
        } catch (_: SQLiteConstraintException) {
            -1L
        }
    }

    /** Đổi số lượng của MỘT dòng giỏ hàng. newQuantity <= 0 thì xóa dòng. */
    fun updateQuantityById(
        accountId: Int,
        cartItemId: Int,
        newQuantity: Int
    ): Boolean {
        if (accountId <= 0 || cartItemId <= 0) return false
        if (newQuantity <= 0) {
            return removeItemById(accountId, cartItemId) > 0
        }

        return try {
            dbHelper.writableDatabase.inTransaction { db ->
                val productId = db.rawQuery(
                    """
                    SELECT ${CartItemsTable.COL_PRODUCT_ID}
                    FROM ${CartItemsTable.TABLE}
                    WHERE ${CartItemsTable.COL_ID} = ? AND ${CartItemsTable.COL_ACCOUNT_ID} = ?
                    """.trimIndent(),
                    arrayOf(cartItemId.toString(), accountId.toString())
                ).use { cursor ->
                    if (!cursor.moveToFirst()) return@inTransaction false
                    cursor.getInt(0)
                }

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

                // Số lượng của các phân loại khác cùng sản phẩm
                val otherQuantity = db.rawQuery(
                    """
                    SELECT COALESCE(SUM(${CartItemsTable.COL_QUANTITY}), 0)
                    FROM ${CartItemsTable.TABLE}
                    WHERE ${CartItemsTable.COL_ACCOUNT_ID} = ?
                      AND ${CartItemsTable.COL_PRODUCT_ID} = ?
                      AND ${CartItemsTable.COL_ID} <> ?
                    """.trimIndent(),
                    arrayOf(accountId.toString(), productId.toString(), cartItemId.toString())
                ).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else 0
                }

                if (otherQuantity + newQuantity > stockQuantity) return@inTransaction false

                val values = ContentValues().apply {
                    put(CartItemsTable.COL_QUANTITY, newQuantity)
                    put(CartItemsTable.COL_UPDATED_AT, System.currentTimeMillis())
                }
                db.update(
                    CartItemsTable.TABLE,
                    values,
                    "${CartItemsTable.COL_ID} = ? AND ${CartItemsTable.COL_ACCOUNT_ID} = ?",
                    arrayOf(cartItemId.toString(), accountId.toString())
                ) > 0
            }
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    /** Tick / bỏ tick MỘT dòng giỏ hàng. */
    fun setItemSelectedById(
        accountId: Int,
        cartItemId: Int,
        isSelected: Boolean
    ): Boolean {
        if (accountId <= 0 || cartItemId <= 0) return false
        val values = ContentValues().apply {
            put(CartItemsTable.COL_IS_SELECTED, if (isSelected) 1 else 0)
            put(CartItemsTable.COL_UPDATED_AT, System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.update(
            CartItemsTable.TABLE,
            values,
            "${CartItemsTable.COL_ID} = ? AND ${CartItemsTable.COL_ACCOUNT_ID} = ?",
            arrayOf(cartItemId.toString(), accountId.toString())
        ) > 0
    }

    /** Giữ chữ ký cũ: tick / bỏ tick TẤT CẢ phân loại của một sản phẩm. */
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

    /** "Mua ngay": bỏ chọn mọi dòng khác, chỉ chọn đúng dòng [cartItemId], trong một transaction. */
    fun selectOnly(accountId: Int, cartItemId: Int): Boolean {
        if (accountId <= 0 || cartItemId <= 0) return false
        return dbHelper.writableDatabase.inTransaction { db ->
            val now = System.currentTimeMillis()

            val clear = ContentValues().apply {
                put(CartItemsTable.COL_IS_SELECTED, 0)
            }
            db.update(
                CartItemsTable.TABLE,
                clear,
                "${CartItemsTable.COL_ACCOUNT_ID} = ?",
                arrayOf(accountId.toString())
            )

            val pick = ContentValues().apply {
                put(CartItemsTable.COL_IS_SELECTED, 1)
                put(CartItemsTable.COL_UPDATED_AT, now)
            }
            db.update(
                CartItemsTable.TABLE,
                pick,
                "${CartItemsTable.COL_ID} = ? AND ${CartItemsTable.COL_ACCOUNT_ID} = ?",
                arrayOf(cartItemId.toString(), accountId.toString())
            ) > 0
        }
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
                   c.${CartItemsTable.COL_VARIANT_LABEL},
                   p.*
            FROM ${CartItemsTable.TABLE} c
            INNER JOIN ${ProductsTable.TABLE} p
                ON p.${ProductsTable.COL_ID} = c.${CartItemsTable.COL_PRODUCT_ID}
            WHERE c.${CartItemsTable.COL_ACCOUNT_ID} = ?
              AND p.${ProductsTable.COL_IS_ACTIVE} = 1
            ORDER BY c.${CartItemsTable.COL_UPDATED_AT} DESC, c.${CartItemsTable.COL_ID} DESC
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
                    updatedAt = cursor.getLongOrDefault(CartItemsTable.COL_UPDATED_AT),
                    variantLabel = cursor.getStringOrEmpty(CartItemsTable.COL_VARIANT_LABEL)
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

    /** Xóa MỘT dòng giỏ hàng. */
    fun removeItemById(accountId: Int, cartItemId: Int): Int {
        if (accountId <= 0 || cartItemId <= 0) return 0
        return dbHelper.writableDatabase.delete(
            CartItemsTable.TABLE,
            "${CartItemsTable.COL_ID} = ? AND ${CartItemsTable.COL_ACCOUNT_ID} = ?",
            arrayOf(cartItemId.toString(), accountId.toString())
        )
    }

    /** Giữ chữ ký cũ: xóa TẤT CẢ phân loại của một sản phẩm khỏi giỏ. */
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