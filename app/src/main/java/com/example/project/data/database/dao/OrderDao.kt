package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.CartItemsTable
import com.example.project.data.database.DbContract.DisputesTable
import com.example.project.data.database.DbContract.OrderItemsTable
import com.example.project.data.database.DbContract.OrdersTable
import com.example.project.data.database.DbContract.ProductsTable
import com.example.project.data.database.getDoubleOrDefault
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getIntOrNull
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.example.project.model.CheckoutRequest
import com.example.project.model.DisputeStatus
import com.example.project.model.Order
import com.example.project.model.OrderItem
import com.example.project.model.OrderPlacementResult
import com.example.project.model.OrderStatus
import com.example.project.model.OrderWithItems
import com.example.project.model.ProductModerationStatus
import com.example.project.model.SettlementStatus
import com.example.project.model.Voucher
import com.example.project.model.VoucherScope
import com.example.project.ui.utils.computeVariantUnitPrice
import java.util.UUID
import kotlin.math.roundToInt

/**
 * DAO managing multi-vendor cart checkout with product variants, direct purchases, voucher allocation,
 * locked platform commission calculations, escrow settlement transitions, and stock rollback.
 *
 * Đơn giá của từng dòng = giá gốc sản phẩm điều chỉnh theo phân loại ([computeVariantUnitPrice]),
 * cùng công thức với giỏ hàng và ProductDetailSheet; được snapshot vào OrderItems.unitPriceSnapshot.
 */
class OrderDao(private val dbHelper: SQLiteOpenHelper) {

    /**
     * Represents one line item to be converted into an [OrderItem].
     * [cartItemId] is 0 for direct purchases that bypass the cart.
     * [unitPrice] đã gồm phụ phí/hệ số của [variantLabel].
     */
    private data class PendingLineItem(
        val cartItemId: Int,
        val productId: Int,
        val vendorId: Int?,
        val productName: String,
        val imageKey: String,
        val unitPrice: Int,
        val availableStock: Int,
        val quantity: Int,
        val variantLabel: String
    )

    /**
     * Places orders from the buyer's cart inside a single transaction, validating active/approved
     * products, grouping stock checks across variants, splitting line items per vendor, applying
     * vouchers, deducting stock, and removing only the ordered cart lines by [CartItemsTable.COL_ID].
     */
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
                           p.${ProductsTable.COL_VENDOR_ID},
                           p.${ProductsTable.COL_NAME},
                           p.${ProductsTable.COL_IMAGE_KEY},
                           p.${ProductsTable.COL_PRICE},
                           p.${ProductsTable.COL_STOCK_QUANTITY},
                           p.${ProductsTable.COL_IS_ACTIVE},
                           p.${ProductsTable.COL_MODERATION_STATUS},
                           c.${CartItemsTable.COL_QUANTITY},
                           c.${CartItemsTable.COL_ID},
                           c.${CartItemsTable.COL_VARIANT_LABEL},
                           p.${ProductsTable.COL_DESCRIPTION},
                           p.${ProductsTable.COL_CATEGORY_ID}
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
                        val isActive = cursor.getInt(6) != 0
                        val moderation = cursor.getString(7) ?: ProductModerationStatus.APPROVED
                        val available = if (isActive && moderation == ProductModerationStatus.APPROVED) {
                            cursor.getInt(5)
                        } else {
                            0
                        }
                        val rawName = cursor.getString(2) ?: ""
                        val variantLabel = cursor.getString(10) ?: ""
                        val description = cursor.getString(11) ?: ""
                        val categoryId = if (cursor.isNull(12)) null else cursor.getInt(12)
                        val unitPrice = computeVariantUnitPrice(
                            basePrice = cursor.getInt(4),
                            name = rawName,
                            description = description,
                            categoryId = categoryId,
                            variantLabel = variantLabel
                        )
                        pendingItems.add(
                            PendingLineItem(
                                cartItemId = cursor.getInt(9),
                                productId = cursor.getInt(0),
                                vendorId = if (cursor.isNull(1)) null else cursor.getInt(1),
                                productName = rawName.ifBlank { "Product #${cursor.getInt(0)}" },
                                imageKey = cursor.getString(3) ?: "",
                                unitPrice = unitPrice,
                                availableStock = available,
                                quantity = cursor.getInt(8),
                                variantLabel = variantLabel
                            )
                        )
                    }
                }

                if (pendingItems.isEmpty()) {
                    return@inTransaction OrderPlacementResult.EmptyCart
                }

                val result = createOrdersSplitByVendorInternal(db, request, pendingItems)
                if (result is OrderPlacementResult.Success) {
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

    /** Places an immediate order for a single product/variant bypassing the shopping cart. */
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
                           ${ProductsTable.COL_VENDOR_ID},
                           ${ProductsTable.COL_NAME},
                           ${ProductsTable.COL_IMAGE_KEY},
                           ${ProductsTable.COL_PRICE},
                           ${ProductsTable.COL_STOCK_QUANTITY},
                           ${ProductsTable.COL_IS_ACTIVE},
                           ${ProductsTable.COL_MODERATION_STATUS},
                           ${ProductsTable.COL_DESCRIPTION},
                           ${ProductsTable.COL_CATEGORY_ID}
                    FROM ${ProductsTable.TABLE}
                    WHERE ${ProductsTable.COL_ID} = ?
                    """.trimIndent(),
                    arrayOf(productId.toString())
                ).use { cursor ->
                    if (!cursor.moveToFirst()) return@use null
                    val isActive = cursor.getInt(6) != 0
                    val moderation = cursor.getString(7) ?: ProductModerationStatus.APPROVED
                    val available = if (isActive && moderation == ProductModerationStatus.APPROVED) {
                        cursor.getInt(5)
                    } else {
                        0
                    }
                    val rawName = cursor.getString(2) ?: ""
                    val label = variantLabel.trim()
                    val description = cursor.getString(8) ?: ""
                    val categoryId = if (cursor.isNull(9)) null else cursor.getInt(9)
                    PendingLineItem(
                        cartItemId = 0,
                        productId = cursor.getInt(0),
                        vendorId = if (cursor.isNull(1)) null else cursor.getInt(1),
                        productName = rawName.ifBlank { "Product #${cursor.getInt(0)}" },
                        imageKey = cursor.getString(3) ?: "",
                        unitPrice = computeVariantUnitPrice(
                            basePrice = cursor.getInt(4),
                            name = rawName,
                            description = description,
                            categoryId = categoryId,
                            variantLabel = label
                        ),
                        availableStock = available,
                        quantity = quantity,
                        variantLabel = label
                    )
                } ?: return@inTransaction OrderPlacementResult.EmptyCart

                createOrdersSplitByVendorInternal(db, request, listOf(item))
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

    fun getOrdersWithItemsByAccount(accountId: Int): List<OrderWithItems> {
        return getOrdersByAccount(accountId, limit = 100).mapNotNull { order ->
            getOrderDetail(order.id)
        }
    }

    /** Returns orders belonging to a specific [vendorId], optionally filtered by [OrderStatus]. */
    fun getOrdersByVendor(
        vendorId: Int,
        status: String? = null,
        limit: Int = 100,
        offset: Int = 0
    ): List<Order> {
        val orders = mutableListOf<Order>()
        val args = mutableListOf(vendorId.toString())
        val statusFilter = if (!status.isNullOrBlank()) {
            args.add(status)
            "AND ${OrdersTable.COL_STATUS} = ?"
        } else {
            ""
        }
        args.add(limit.toString())
        args.add(offset.toString())

        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${OrdersTable.TABLE}
            WHERE ${OrdersTable.COL_VENDOR_ID} = ?
            $statusFilter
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

    fun getOrdersWithItemsByVendor(vendorId: Int): List<OrderWithItems> {
        return getOrdersByVendor(vendorId, limit = 100).mapNotNull { order ->
            getOrderDetail(order.id)
        }
    }

    fun getAllOrders(
        status: String? = null,
        limit: Int = 100,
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

    /**
     * Transitions an order to [newStatus] and synchronizes its escrow settlement state:
     * - DELIVERED keeps funds HELD in escrow until the buyer explicitly confirms receipt.
     * - CANCELLED or REFUNDED marks settlement REFUNDED and restores purchased stock across all variants.
     */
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
            if (currentStatus == OrderStatus.CANCELLED ||
                currentStatus == OrderStatus.DELIVERED ||
                currentStatus == OrderStatus.REFUNDED
            ) {
                return@inTransaction false
            }

            val newSettlement = when (newStatus) {
                OrderStatus.CANCELLED, OrderStatus.REFUNDED -> SettlementStatus.REFUNDED
                else -> SettlementStatus.HELD
            }

            val values = ContentValues().apply {
                put(OrdersTable.COL_STATUS, newStatus)
                put(OrdersTable.COL_SETTLEMENT_STATUS, newSettlement)
                put(OrdersTable.COL_UPDATED_AT, System.currentTimeMillis())
            }
            val updated = db.update(
                OrdersTable.TABLE,
                values,
                "${OrdersTable.COL_ID} = ?",
                arrayOf(orderId.toString())
            ) > 0

            if (updated && (newStatus == OrderStatus.CANCELLED || newStatus == OrderStatus.REFUNDED)) {
                restoreOrderItemsStock(db, orderId)
            }
            updated
        }
    }

    /**
     * Confirms receipt of a [OrderStatus.DELIVERED] order on behalf of [buyerId] and releases
     * escrow funds (`HELD` -> `RELEASED`) so the vendor can withdraw earnings.
     * Fails if the order does not belong to [buyerId], is not yet delivered, is already settled,
     * or has an active [DisputeStatus.OPEN] dispute.
     */
    fun confirmOrderReceived(orderId: Int, buyerId: Int): Boolean {
        if (orderId <= 0 || buyerId <= 0) return false

        return dbHelper.writableDatabase.inTransaction { db ->
            var status = ""
            var settlementStatus = ""
            db.rawQuery(
                """
                SELECT ${OrdersTable.COL_STATUS}, ${OrdersTable.COL_SETTLEMENT_STATUS}
                FROM ${OrdersTable.TABLE}
                WHERE ${OrdersTable.COL_ID} = ? AND ${OrdersTable.COL_ACCOUNT_ID} = ?
                LIMIT 1
                """.trimIndent(),
                arrayOf(orderId.toString(), buyerId.toString())
            ).use { cursor ->
                if (!cursor.moveToFirst()) return@inTransaction false
                status = cursor.getString(0)
                settlementStatus = cursor.getString(1)
            }

            if (status != OrderStatus.DELIVERED || settlementStatus != SettlementStatus.HELD) {
                return@inTransaction false
            }

            val hasOpenDispute = db.rawQuery(
                """
                SELECT 1 FROM ${DisputesTable.TABLE}
                WHERE ${DisputesTable.COL_ORDER_ID} = ? AND ${DisputesTable.COL_STATUS} = ?
                LIMIT 1
                """.trimIndent(),
                arrayOf(orderId.toString(), DisputeStatus.OPEN)
            ).use { cursor -> cursor.moveToFirst() }

            if (hasOpenDispute) {
                return@inTransaction false
            }

            val values = ContentValues().apply {
                put(OrdersTable.COL_SETTLEMENT_STATUS, SettlementStatus.RELEASED)
                put(OrdersTable.COL_UPDATED_AT, System.currentTimeMillis())
            }
            db.update(
                OrdersTable.TABLE,
                values,
                "${OrdersTable.COL_ID} = ? AND ${OrdersTable.COL_ACCOUNT_ID} = ? AND ${OrdersTable.COL_SETTLEMENT_STATUS} = ?",
                arrayOf(orderId.toString(), buyerId.toString(), SettlementStatus.HELD)
            ) > 0
        }
    }

    internal fun insertSeedOrder(
        order: Order,
        items: List<OrderItem>
    ): Long {
        return dbHelper.writableDatabase.inTransaction { db ->
            val orderValues = ContentValues().apply {
                put(OrdersTable.COL_ACCOUNT_ID, order.accountId)
                if (order.vendorId != null) {
                    put(OrdersTable.COL_VENDOR_ID, order.vendorId)
                } else {
                    putNull(OrdersTable.COL_VENDOR_ID)
                }
                put(OrdersTable.COL_ORDER_CODE, order.orderCode)
                put(OrdersTable.COL_SUBTOTAL_AMOUNT, order.subtotalAmount)
                put(OrdersTable.COL_DISCOUNT_AMOUNT, order.discountAmount)
                put(OrdersTable.COL_TOTAL_AMOUNT, order.totalAmount)
                put(OrdersTable.COL_VOUCHER_CODE, order.voucherCode)
                put(OrdersTable.COL_PLATFORM_COMMISSION_RATE, order.platformCommissionRate)
                put(OrdersTable.COL_PLATFORM_COMMISSION_AMOUNT, order.platformCommissionAmount)
                put(OrdersTable.COL_VENDOR_NET_AMOUNT, order.vendorNetAmount)
                put(OrdersTable.COL_SETTLEMENT_STATUS, order.settlementStatus)
                put(OrdersTable.COL_SHIPPING_ADDRESS, order.shippingAddress)
                put(OrdersTable.COL_RECEIVER_NAME, order.receiverName)
                put(OrdersTable.COL_RECEIVER_PHONE, order.receiverPhone)
                put(OrdersTable.COL_PAYMENT_METHOD, order.paymentMethod)
                put(OrdersTable.COL_STATUS, order.status)
                put(OrdersTable.COL_NOTE, order.note)
                put(OrdersTable.COL_CREATED_AT, order.createdAt)
                put(OrdersTable.COL_UPDATED_AT, order.updatedAt)
            }
            val orderId = db.insert(OrdersTable.TABLE, null, orderValues)
            if (orderId <= 0L) return@inTransaction -1L

            items.forEach { item ->
                val itemValues = ContentValues().apply {
                    put(OrderItemsTable.COL_ORDER_ID, orderId.toInt())
                    if (item.productId != null) {
                        put(OrderItemsTable.COL_PRODUCT_ID, item.productId)
                    } else {
                        putNull(OrderItemsTable.COL_PRODUCT_ID)
                    }
                    put(OrderItemsTable.COL_PRODUCT_NAME_SNAPSHOT, item.productNameSnapshot)
                    put(OrderItemsTable.COL_IMAGE_KEY_SNAPSHOT, item.imageKeySnapshot)
                    put(OrderItemsTable.COL_UNIT_PRICE_SNAPSHOT, item.unitPriceSnapshot)
                    put(OrderItemsTable.COL_QUANTITY, item.quantity)
                    put(OrderItemsTable.COL_VARIANT_LABEL, item.variantLabel)
                }
                db.insert(OrderItemsTable.TABLE, null, itemValues)
            }
            orderId
        }
    }

    private fun restoreOrderItemsStock(db: SQLiteDatabase, orderId: Int) {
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

    private class RollbackWithResult(val result: OrderPlacementResult) : RuntimeException()

    /**
     * Core checkout engine: verifies aggregate stock per product across all selected variants,
     * validates optional platform/vendor voucher, atomically decrements inventory once per product,
     * proportionally splits platform voucher discounts across vendors, calculates effective
     * commission/net amounts, and inserts one order per vendor preserving each line's [PendingLineItem.variantLabel].
     */
    private fun createOrdersSplitByVendorInternal(
        db: SQLiteDatabase,
        request: CheckoutRequest,
        items: List<PendingLineItem>
    ): OrderPlacementResult {
        // Group by productId so total stock is checked across all variants of the same product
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

        val groupedByVendor = items.groupBy { it.vendorId }
        val overallSubtotal = items.sumOf { it.unitPrice * it.quantity }

        // Resolve and validate optional voucher before mutating inventory
        val appliedVoucher: Voucher? = if (request.voucherCode.isNotBlank()) {
            val found = VoucherDao.getVoucherByCode(db, request.voucherCode)
                ?: return OrderPlacementResult.InvalidVoucher("Voucher code not found")
            if (!found.isActive) {
                return OrderPlacementResult.InvalidVoucher("Voucher is currently inactive")
            }
            if (found.usageLimit > 0 && found.usedCount >= found.usageLimit) {
                return OrderPlacementResult.InvalidVoucher("Voucher has reached its usage limit")
            }
            val eligibleSubtotal = when (found.scope) {
                VoucherScope.PLATFORM -> overallSubtotal
                else -> groupedByVendor[found.vendorId]?.sumOf { it.unitPrice * it.quantity } ?: 0
            }
            if (eligibleSubtotal <= 0) {
                return OrderPlacementResult.InvalidVoucher("Voucher does not apply to selected shop items")
            }
            if (eligibleSubtotal < found.minOrderAmount) {
                return OrderPlacementResult.InvalidVoucher("Minimum order amount not met for this voucher")
            }
            found
        } else {
            null
        }

        // Atomically deduct total quantity per product across all variants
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

        val totalPlatformDiscount = if (appliedVoucher != null && appliedVoucher.scope == VoucherScope.PLATFORM) {
            appliedVoucher.calculateDiscount(overallSubtotal)
        } else {
            0
        }

        val now = System.currentTimeMillis()
        val createdOrders = mutableListOf<OrderWithItems>()
        val vendorEntries = groupedByVendor.entries.toList()
        var remainingPlatformDiscount = totalPlatformDiscount

        vendorEntries.forEachIndexed { index, (vendorId, vendorItems) ->
            val subtotal = vendorItems.sumOf { it.unitPrice * it.quantity }
            val discount = when {
                appliedVoucher == null -> 0
                appliedVoucher.scope == VoucherScope.VENDOR && appliedVoucher.vendorId == vendorId ->
                    appliedVoucher.calculateDiscount(subtotal)
                appliedVoucher.scope == VoucherScope.PLATFORM && totalPlatformDiscount > 0 -> {
                    if (index == vendorEntries.lastIndex) {
                        remainingPlatformDiscount.coerceIn(0, subtotal)
                    } else {
                        val share = ((subtotal.toDouble() / overallSubtotal.toDouble()) * totalPlatformDiscount)
                            .roundToInt()
                            .coerceIn(0, minOf(remainingPlatformDiscount, subtotal))
                        remainingPlatformDiscount -= share
                        share
                    }
                }
                else -> 0
            }

            val totalAmount = (subtotal - discount).coerceAtLeast(0)
            val commissionRate = VendorDao.getEffectiveCommissionRate(db, vendorId)
            val commissionAmount = (totalAmount * commissionRate).roundToInt().coerceIn(0, totalAmount)
            val vendorNet = (totalAmount - commissionAmount).coerceAtLeast(0)
            val appliedCode = if (discount > 0 && appliedVoucher != null) appliedVoucher.code else ""
            val orderCode = "ORD-$now-${UUID.randomUUID().toString().take(6).uppercase()}"

            val orderValues = ContentValues().apply {
                put(OrdersTable.COL_ACCOUNT_ID, request.accountId)
                if (vendorId != null) {
                    put(OrdersTable.COL_VENDOR_ID, vendorId)
                } else {
                    putNull(OrdersTable.COL_VENDOR_ID)
                }
                put(OrdersTable.COL_ORDER_CODE, orderCode)
                put(OrdersTable.COL_SUBTOTAL_AMOUNT, subtotal)
                put(OrdersTable.COL_DISCOUNT_AMOUNT, discount)
                put(OrdersTable.COL_TOTAL_AMOUNT, totalAmount)
                put(OrdersTable.COL_VOUCHER_CODE, appliedCode)
                put(OrdersTable.COL_PLATFORM_COMMISSION_RATE, commissionRate)
                put(OrdersTable.COL_PLATFORM_COMMISSION_AMOUNT, commissionAmount)
                put(OrdersTable.COL_VENDOR_NET_AMOUNT, vendorNet)
                put(OrdersTable.COL_SETTLEMENT_STATUS, SettlementStatus.HELD)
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

            val savedOrderItems = vendorItems.map { item ->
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
                vendorId = vendorId,
                orderCode = orderCode,
                subtotalAmount = subtotal,
                discountAmount = discount,
                totalAmount = totalAmount,
                voucherCode = appliedCode,
                platformCommissionRate = commissionRate,
                platformCommissionAmount = commissionAmount,
                vendorNetAmount = vendorNet,
                settlementStatus = SettlementStatus.HELD,
                shippingAddress = request.shippingAddress.trim(),
                receiverName = request.receiverName.trim(),
                receiverPhone = request.receiverPhone.trim(),
                paymentMethod = request.paymentMethod,
                status = OrderStatus.PENDING,
                note = request.note.trim(),
                createdAt = now,
                updatedAt = now
            )
            createdOrders.add(OrderWithItems(order = order, items = savedOrderItems))
        }

        if (appliedVoucher != null) {
            VoucherDao.incrementUsage(db, appliedVoucher.id)
        }

        return OrderPlacementResult.Success(
            orderWithItems = createdOrders.first(),
            orders = createdOrders
        )
    }

    private fun Cursor.toOrder(): Order {
        val total = getIntOrDefault(OrdersTable.COL_TOTAL_AMOUNT)
        val subtotal = getIntOrDefault(OrdersTable.COL_SUBTOTAL_AMOUNT, total)
        val commission = getIntOrDefault(OrdersTable.COL_PLATFORM_COMMISSION_AMOUNT)
        val vendorNet = getIntOrDefault(OrdersTable.COL_VENDOR_NET_AMOUNT, (total - commission).coerceAtLeast(0))
        return Order(
            id = getIntOrDefault(OrdersTable.COL_ID),
            accountId = getIntOrDefault(OrdersTable.COL_ACCOUNT_ID),
            vendorId = getIntOrNull(OrdersTable.COL_VENDOR_ID),
            orderCode = getStringOrEmpty(OrdersTable.COL_ORDER_CODE),
            subtotalAmount = if (subtotal > 0) subtotal else total,
            discountAmount = getIntOrDefault(OrdersTable.COL_DISCOUNT_AMOUNT),
            totalAmount = total,
            voucherCode = getStringOrEmpty(OrdersTable.COL_VOUCHER_CODE),
            platformCommissionRate = getDoubleOrDefault(OrdersTable.COL_PLATFORM_COMMISSION_RATE, 0.10),
            platformCommissionAmount = commission,
            vendorNetAmount = vendorNet,
            settlementStatus = getStringOrEmpty(OrdersTable.COL_SETTLEMENT_STATUS).ifBlank { SettlementStatus.HELD },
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