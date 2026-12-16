package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.CartItemsTable
import com.example.project.data.database.DbContract.OrderItemsTable
import com.example.project.data.database.DbContract.OrdersTable
import com.example.project.data.database.DbContract.ProductsTable
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getIntOrNull
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.example.project.model.CheckoutRequest
import com.example.project.model.Order
import com.example.project.model.OrderItem
import com.example.project.model.OrderPlacementResult
import com.example.project.model.OrderStatus
import com.example.project.model.OrderWithItems
import java.util.UUID

class OrderDao(private val dbHelper: SQLiteOpenHelper) {

    /**
     * Một dòng sẽ trở thành một OrderItem.
     * cartItemId = id dòng giỏ hàng (0 nếu là đơn mua trực tiếp, không đi qua giỏ).
     */
    private data class PendingLineItem(
        val cartItemId: Int,
        val productId: Int,
        val productName: String,
        val imageKey: String,
        val unitPrice: Int,
        val availableStock: Int,
        val quantity: Int,
        val variantLabel: String
    )

    fun placeOrderFromCart(request: CheckoutRequest): OrderPlacementResult {
        if (request.shippingAddress.isBlank() ||
            request.receiverName.isBlank() ||
            request.receiverPhone.isBlank()
        ) {
            return OrderPlacementResult.InvalidShippingInfo
        }

        return try {
            dbHelper.writableDatabase.inTransaction { db ->
                val selectedFilter = if (request.selectedOnly) {
                    "AND c.${CartItemsTable.COL_IS_SELECTED} = 1"
                } else {
                    ""
                }

                val pendingItems = mutableListOf<PendingLineItem>()
                db.rawQuery(
                    """
                    SELECT p.${ProductsTable.COL_ID},
                           p.${ProductsTable.COL_NAME},
                           p.${ProductsTable.COL_IMAGE_KEY},
                           p.${ProductsTable.COL_PRICE},
                           p.${ProductsTable.COL_STOCK_QUANTITY},
                           p.${ProductsTable.COL_IS_ACTIVE},
                           c.${CartItemsTable.COL_QUANTITY},
                           c.${CartItemsTable.COL_ID},
                           c.${CartItemsTable.COL_VARIANT_LABEL}
                    FROM ${CartItemsTable.TABLE} c
                    INNER JOIN ${ProductsTable.TABLE} p
                        ON p.${ProductsTable.COL_ID} = c.${CartItemsTable.COL_PRODUCT_ID}
                    WHERE c.${CartItemsTable.COL_ACCOUNT_ID} = ?
                    $selectedFilter
                    ORDER BY c.${CartItemsTable.COL_ID} ASC
                    """.trimIndent(),
                    arrayOf(request.accountId.toString())
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val isActive = cursor.getInt(5) != 0
                        val stock = if (isActive) cursor.getInt(4) else 0
                        pendingItems.add(
                            PendingLineItem(
                                cartItemId = cursor.getInt(7),
                                productId = cursor.getInt(0),
                                productName = (cursor.getString(1) ?: "")
                                    .ifBlank { "Product #${cursor.getInt(0)}" },
                                imageKey = cursor.getString(2) ?: "",
                                unitPrice = cursor.getInt(3),
                                availableStock = stock,
                                quantity = cursor.getInt(6),
                                variantLabel = cursor.getString(8) ?: ""
                            )
                        )
                    }
                }

                if (pendingItems.isEmpty()) {
                    return@inTransaction OrderPlacementResult.EmptyCart
                }

                val result = createOrderInternal(db, request, pendingItems)
                if (result is OrderPlacementResult.Success) {
                    // Chỉ xóa đúng các dòng giỏ hàng vừa đặt (theo cartItem.id)
                    val ids = pendingItems.map { it.cartItemId }
                    val placeholders = ids.joinToString(",") { "?" }
                    db.delete(
                        CartItemsTable.TABLE,
                        "${CartItemsTable.COL_ACCOUNT_ID} = ? AND ${CartItemsTable.COL_ID} IN ($placeholders)",
                        arrayOf(request.accountId.toString()) + ids.map { it.toString() }
                    )
                }
                result
            }
        } catch (e: RollbackWithResult) {
            e.result
        } catch (e: Exception) {
            OrderPlacementResult.Error(e.message ?: "Checkout failed")
        }
    }

    fun placeDirectOrder(
        request: CheckoutRequest,
        productId: Int,
        quantity: Int,
        variantLabel: String = ""
    ): OrderPlacementResult {
        if (request.shippingAddress.isBlank() ||
            request.receiverName.isBlank() ||
            request.receiverPhone.isBlank()
        ) {
            return OrderPlacementResult.InvalidShippingInfo
        }
        if (quantity <= 0) {
            return OrderPlacementResult.EmptyCart
        }

        return try {
            dbHelper.writableDatabase.inTransaction { db ->
                val item = db.rawQuery(
                    """
                    SELECT ${ProductsTable.COL_ID},
                           ${ProductsTable.COL_NAME},
                           ${ProductsTable.COL_IMAGE_KEY},
                           ${ProductsTable.COL_PRICE},
                           ${ProductsTable.COL_STOCK_QUANTITY},
                           ${ProductsTable.COL_IS_ACTIVE}
                    FROM ${ProductsTable.TABLE}
                    WHERE ${ProductsTable.COL_ID} = ?
                    """.trimIndent(),
                    arrayOf(productId.toString())
                ).use { cursor ->
                    if (!cursor.moveToFirst()) return@use null
                    val isActive = cursor.getInt(5) != 0
                    val stock = if (isActive) cursor.getInt(4) else 0
                    PendingLineItem(
                        cartItemId = 0,
                        productId = cursor.getInt(0),
                        productName = (cursor.getString(1) ?: "")
                            .ifBlank { "Product #${cursor.getInt(0)}" },
                        imageKey = cursor.getString(2) ?: "",
                        unitPrice = cursor.getInt(3),
                        availableStock = stock,
                        quantity = quantity,
                        variantLabel = variantLabel.trim()
                    )
                } ?: return@inTransaction OrderPlacementResult.EmptyCart

                createOrderInternal(db, request, listOf(item))
            }
        } catch (e: RollbackWithResult) {
            e.result
        } catch (e: Exception) {
            OrderPlacementResult.Error(e.message ?: "Checkout failed")
        }
    }

    fun getOrdersByAccount(
        accountId: Int,
        limit: Int = 50,
        offset: Int = 0
    ): List<Order> {
        val orders = mutableListOf<Order>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${OrdersTable.TABLE}
            WHERE ${OrdersTable.COL_ACCOUNT_ID} = ?
            ORDER BY ${OrdersTable.COL_CREATED_AT} DESC, ${OrdersTable.COL_ID} DESC
            LIMIT ? OFFSET ?
            """.trimIndent(),
            arrayOf(accountId.toString(), limit.toString(), offset.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                orders.add(cursor.toOrder())
            }
        }
        return orders
    }

    fun getAllOrders(
        status: String? = null,
        limit: Int = 50,
        offset: Int = 0
    ): List<Order> {
        val orders = mutableListOf<Order>()
        val args = mutableListOf<String>()
        val whereClause = if (!status.isNullOrBlank()) {
            args.add(status)
            "WHERE ${OrdersTable.COL_STATUS} = ?"
        } else {
            ""
        }
        args.add(limit.toString())
        args.add(offset.toString())

        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${OrdersTable.TABLE}
            $whereClause
            ORDER BY ${OrdersTable.COL_CREATED_AT} DESC, ${OrdersTable.COL_ID} DESC
            LIMIT ? OFFSET ?
            """.trimIndent(),
            args.toTypedArray()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                orders.add(cursor.toOrder())
            }
        }
        return orders
    }

    fun getOrderDetail(orderId: Int): OrderWithItems? {
        val db = dbHelper.readableDatabase
        val order = db.rawQuery(
            "SELECT * FROM ${OrdersTable.TABLE} WHERE ${OrdersTable.COL_ID} = ?",
            arrayOf(orderId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.toOrder() else null
        } ?: return null

        val items = mutableListOf<OrderItem>()
        db.rawQuery(
            """
            SELECT * FROM ${OrderItemsTable.TABLE}
            WHERE ${OrderItemsTable.COL_ORDER_ID} = ?
            ORDER BY ${OrderItemsTable.COL_ID} ASC
            """.trimIndent(),
            arrayOf(orderId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                items.add(cursor.toOrderItem())
            }
        }
        return OrderWithItems(order = order, items = items)
    }

    fun updateOrderStatus(orderId: Int, newStatus: String): Boolean {
        if (newStatus !in OrderStatus.all) return false

        return dbHelper.writableDatabase.inTransaction { db ->
            val currentStatus = db.rawQuery(
                "SELECT ${OrdersTable.COL_STATUS} FROM ${OrdersTable.TABLE} WHERE ${OrdersTable.COL_ID} = ?",
                arrayOf(orderId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else return@inTransaction false
            }

            if (currentStatus == newStatus) return@inTransaction true
            if (currentStatus == OrderStatus.CANCELLED || currentStatus == OrderStatus.DELIVERED) {
                return@inTransaction false
            }

            val values = ContentValues().apply {
                put(OrdersTable.COL_STATUS, newStatus)
                put(OrdersTable.COL_UPDATED_AT, System.currentTimeMillis())
            }
            val updated = db.update(
                OrdersTable.TABLE,
                values,
                "${OrdersTable.COL_ID} = ?",
                arrayOf(orderId.toString())
            ) > 0

            if (updated && newStatus == OrderStatus.CANCELLED) {
                // Hoàn kho theo từng dòng OrderItems; nhiều phân loại cùng sản phẩm tự cộng dồn.
                db.rawQuery(
                    """
                    SELECT ${OrderItemsTable.COL_PRODUCT_ID}, ${OrderItemsTable.COL_QUANTITY}
                    FROM ${OrderItemsTable.TABLE}
                    WHERE ${OrderItemsTable.COL_ORDER_ID} = ?
                      AND ${OrderItemsTable.COL_PRODUCT_ID} IS NOT NULL
                    """.trimIndent(),
                    arrayOf(orderId.toString())
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val prodId = cursor.getInt(0)
                        val qty = cursor.getInt(1)
                        db.execSQL(
                            """
                            UPDATE ${ProductsTable.TABLE}
                            SET ${ProductsTable.COL_STOCK_QUANTITY} = ${ProductsTable.COL_STOCK_QUANTITY} + ?
                            WHERE ${ProductsTable.COL_ID} = ?
                            """.trimIndent(),
                            arrayOf(qty, prodId)
                        )
                    }
                }
            }
            updated
        }
    }

    private class RollbackWithResult(val result: OrderPlacementResult) : RuntimeException()

    private fun createOrderInternal(
        db: SQLiteDatabase,
        request: CheckoutRequest,
        items: List<PendingLineItem>
    ): OrderPlacementResult {
        // Gom theo sản phẩm: tồn kho được kiểm tra và trừ theo TỔNG số lượng ở mọi phân loại.
        val byProduct = items.groupBy { it.productId }

        for ((_, rows) in byProduct) {
            val first = rows.first()
            val totalQuantity = rows.sumOf { it.quantity }
            if (totalQuantity > first.availableStock) {
                return OrderPlacementResult.InsufficientStock(
                    productId = first.productId,
                    productName = first.productName,
                    requestedQuantity = totalQuantity,
                    availableStock = first.availableStock
                )
            }
        }

        // Trừ kho nguyên tử, mỗi sản phẩm một lần với tổng số lượng
        for ((productId, rows) in byProduct) {
            val first = rows.first()
            val totalQuantity = rows.sumOf { it.quantity }

            val stmt = db.compileStatement(
                """
                UPDATE ${ProductsTable.TABLE}
                SET ${ProductsTable.COL_STOCK_QUANTITY} = ${ProductsTable.COL_STOCK_QUANTITY} - ?
                WHERE ${ProductsTable.COL_ID} = ?
                  AND ${ProductsTable.COL_STOCK_QUANTITY} >= ?
                  AND ${ProductsTable.COL_IS_ACTIVE} = 1
                """.trimIndent()
            )
            stmt.bindLong(1, totalQuantity.toLong())
            stmt.bindLong(2, productId.toLong())
            stmt.bindLong(3, totalQuantity.toLong())
            val affected = stmt.executeUpdateDelete()
            stmt.close()

            if (affected == 0) {
                throw RollbackWithResult(
                    OrderPlacementResult.InsufficientStock(
                        productId = productId,
                        productName = first.productName,
                        requestedQuantity = totalQuantity,
                        availableStock = first.availableStock
                    )
                )
            }
        }

        val now = System.currentTimeMillis()
        val totalAmount = items.sumOf { it.unitPrice * it.quantity }
        val orderCode = "ORD-$now-${UUID.randomUUID().toString().take(6).uppercase()}"

        val orderValues = ContentValues().apply {
            put(OrdersTable.COL_ACCOUNT_ID, request.accountId)
            put(OrdersTable.COL_ORDER_CODE, orderCode)
            put(OrdersTable.COL_TOTAL_AMOUNT, totalAmount)
            put(OrdersTable.COL_SHIPPING_ADDRESS, request.shippingAddress.trim())
            put(OrdersTable.COL_RECEIVER_NAME, request.receiverName.trim())
            put(OrdersTable.COL_RECEIVER_PHONE, request.receiverPhone.trim())
            put(OrdersTable.COL_PAYMENT_METHOD, request.paymentMethod)
            put(OrdersTable.COL_STATUS, OrderStatus.PENDING)
            put(OrdersTable.COL_NOTE, request.note.trim())
            put(OrdersTable.COL_CREATED_AT, now)
            put(OrdersTable.COL_UPDATED_AT, now)
        }

        val orderIdLong = db.insert(OrdersTable.TABLE, null, orderValues)
        if (orderIdLong <= 0) {
            throw IllegalStateException("Failed to insert order header")
        }
        val orderId = orderIdLong.toInt()

        // Mỗi dòng giỏ hàng => một dòng OrderItems, kèm variant_label
        val savedOrderItems = items.map { item ->
            val itemValues = ContentValues().apply {
                put(OrderItemsTable.COL_ORDER_ID, orderId)
                put(OrderItemsTable.COL_PRODUCT_ID, item.productId)
                put(OrderItemsTable.COL_PRODUCT_NAME_SNAPSHOT, item.productName)
                put(OrderItemsTable.COL_IMAGE_KEY_SNAPSHOT, item.imageKey)
                put(OrderItemsTable.COL_UNIT_PRICE_SNAPSHOT, item.unitPrice)
                put(OrderItemsTable.COL_QUANTITY, item.quantity)
                put(OrderItemsTable.COL_VARIANT_LABEL, item.variantLabel)
            }
            val itemIdLong = db.insert(OrderItemsTable.TABLE, null, itemValues)
            if (itemIdLong <= 0) {
                throw IllegalStateException("Failed to insert order item")
            }
            OrderItem(
                id = itemIdLong.toInt(),
                orderId = orderId,
                productId = item.productId,
                productNameSnapshot = item.productName,
                imageKeySnapshot = item.imageKey,
                unitPriceSnapshot = item.unitPrice,
                quantity = item.quantity,
                variantLabel = item.variantLabel
            )
        }

        val order = Order(
            id = orderId,
            accountId = request.accountId,
            orderCode = orderCode,
            totalAmount = totalAmount,
            shippingAddress = request.shippingAddress.trim(),
            receiverName = request.receiverName.trim(),
            receiverPhone = request.receiverPhone.trim(),
            paymentMethod = request.paymentMethod,
            status = OrderStatus.PENDING,
            note = request.note.trim(),
            createdAt = now,
            updatedAt = now
        )

        return OrderPlacementResult.Success(OrderWithItems(order = order, items = savedOrderItems))
    }

    private fun Cursor.toOrder(): Order {
        return Order(
            id = getIntOrDefault(OrdersTable.COL_ID),
            accountId = getIntOrDefault(OrdersTable.COL_ACCOUNT_ID),
            orderCode = getStringOrEmpty(OrdersTable.COL_ORDER_CODE),
            totalAmount = getIntOrDefault(OrdersTable.COL_TOTAL_AMOUNT),
            shippingAddress = getStringOrEmpty(OrdersTable.COL_SHIPPING_ADDRESS),
            receiverName = getStringOrEmpty(OrdersTable.COL_RECEIVER_NAME),
            receiverPhone = getStringOrEmpty(OrdersTable.COL_RECEIVER_PHONE),
            paymentMethod = getStringOrEmpty(OrdersTable.COL_PAYMENT_METHOD),
            status = getStringOrEmpty(OrdersTable.COL_STATUS).ifBlank { OrderStatus.PENDING },
            note = getStringOrEmpty(OrdersTable.COL_NOTE),
            createdAt = getLongOrDefault(OrdersTable.COL_CREATED_AT),
            updatedAt = getLongOrDefault(OrdersTable.COL_UPDATED_AT)
        )
    }

    private fun Cursor.toOrderItem(): OrderItem {
        return OrderItem(
            id = getIntOrDefault(OrderItemsTable.COL_ID),
            orderId = getIntOrDefault(OrderItemsTable.COL_ORDER_ID),
            productId = getIntOrNull(OrderItemsTable.COL_PRODUCT_ID),
            productNameSnapshot = getStringOrEmpty(OrderItemsTable.COL_PRODUCT_NAME_SNAPSHOT),
            imageKeySnapshot = getStringOrEmpty(OrderItemsTable.COL_IMAGE_KEY_SNAPSHOT),
            unitPriceSnapshot = getIntOrDefault(OrderItemsTable.COL_UNIT_PRICE_SNAPSHOT),
            quantity = getIntOrDefault(OrderItemsTable.COL_QUANTITY, 1),
            variantLabel = getStringOrEmpty(OrderItemsTable.COL_VARIANT_LABEL)
        )
    }
}