package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.AccountsTable
import com.example.project.data.database.DbContract.DisputesTable
import com.example.project.data.database.DbContract.OrderItemsTable
import com.example.project.data.database.DbContract.OrdersTable
import com.example.project.data.database.DbContract.ProductsTable
import com.example.project.data.database.DbContract.VendorProfilesTable
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getIntOrNull
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.example.project.model.Dispute
import com.example.project.model.DisputeStatus
import com.example.project.model.OrderStatus
import com.example.project.model.SettlementStatus

/**
 * DAO handling buyer-initiated order disputes and admin arbitration workflows,
 * including escrow freezing while a dispute is open and forced refund + stock restoration.
 */
class DisputeDao(private val dbHelper: SQLiteOpenHelper) {

    /**
     * Opens a new dispute for [orderId] owned by [buyerId] and immediately holds escrow funds.
     * Returns row ID, `-1L` if order/input invalid, `-2L` if order already cancelled/refunded,
     * `-3L` if a dispute already exists for this order, or `-4L` if buyer already confirmed receipt.
     */
    fun createDispute(
        orderId: Int,
        buyerId: Int,
        reason: String,
        description: String
    ): Long {
        if (reason.isBlank() || description.isBlank()) return -1L

        return try {
            dbHelper.writableDatabase.inTransaction { db ->
                var vendorId: Int? = null
                var orderStatus = ""
                var settlementStatus = ""
                db.rawQuery(
                    """
                    SELECT ${OrdersTable.COL_VENDOR_ID}, ${OrdersTable.COL_STATUS}, ${OrdersTable.COL_SETTLEMENT_STATUS}
                    FROM ${OrdersTable.TABLE}
                    WHERE ${OrdersTable.COL_ID} = ? AND ${OrdersTable.COL_ACCOUNT_ID} = ?
                    LIMIT 1
                    """.trimIndent(),
                    arrayOf(orderId.toString(), buyerId.toString())
                ).use { cursor ->
                    if (!cursor.moveToFirst()) return@inTransaction -1L
                    vendorId = if (cursor.isNull(0)) null else cursor.getInt(0)
                    orderStatus = cursor.getString(1)
                    settlementStatus = cursor.getString(2)
                }

                if (orderStatus == OrderStatus.CANCELLED || orderStatus == OrderStatus.REFUNDED) {
                    return@inTransaction -2L
                }
                if (settlementStatus == SettlementStatus.RELEASED) {
                    return@inTransaction -4L
                }

                val values = ContentValues().apply {
                    put(DisputesTable.COL_ORDER_ID, orderId)
                    put(DisputesTable.COL_BUYER_ID, buyerId)
                    if (vendorId != null) {
                        put(DisputesTable.COL_VENDOR_ID, vendorId)
                    } else {
                        putNull(DisputesTable.COL_VENDOR_ID)
                    }
                    put(DisputesTable.COL_REASON, reason.trim())
                    put(DisputesTable.COL_DESCRIPTION, description.trim())
                    put(DisputesTable.COL_STATUS, DisputeStatus.OPEN)
                    put(DisputesTable.COL_ADMIN_DECISION_NOTE, "")
                    put(DisputesTable.COL_CREATED_AT, System.currentTimeMillis())
                    put(DisputesTable.COL_RESOLVED_AT, 0L)
                }
                val id = db.insert(DisputesTable.TABLE, null, values)
                if (id > 0L) {
                    // Hold settlement while dispute is open
                    val holdValues = ContentValues().apply {
                        put(OrdersTable.COL_SETTLEMENT_STATUS, SettlementStatus.HELD)
                        put(OrdersTable.COL_UPDATED_AT, System.currentTimeMillis())
                    }
                    db.update(
                        OrdersTable.TABLE,
                        holdValues,
                        "${OrdersTable.COL_ID} = ? AND ${OrdersTable.COL_SETTLEMENT_STATUS} != ?",
                        arrayOf(orderId.toString(), SettlementStatus.REFUNDED)
                    )
                }
                id
            }
        } catch (_: SQLiteConstraintException) {
            -3L // Dispute already exists for this order
        }
    }

    fun getDisputesByBuyer(buyerId: Int): List<Dispute> {
        return queryDisputes("WHERE d.${DisputesTable.COL_BUYER_ID} = ?", arrayOf(buyerId.toString()))
    }

    fun getDisputesByVendor(vendorId: Int): List<Dispute> {
        return queryDisputes("WHERE d.${DisputesTable.COL_VENDOR_ID} = ?", arrayOf(vendorId.toString()))
    }

    fun getAllDisputes(statusFilter: String? = null): List<Dispute> {
        return if (!statusFilter.isNullOrBlank()) {
            queryDisputes("WHERE d.${DisputesTable.COL_STATUS} = ?", arrayOf(statusFilter))
        } else {
            queryDisputes("", emptyArray())
        }
    }

    /**
     * Resolves an OPEN dispute in a single transaction:
     * - If [forceRefundToBuyer] is `true`: marks order & settlement REFUNDED and restores purchased stock.
     * - If `false`: sides with the vendor and releases escrow funds if the order is already DELIVERED.
     */
    fun resolveDispute(
        disputeId: Int,
        forceRefundToBuyer: Boolean,
        adminNote: String
    ): Boolean {
        return dbHelper.writableDatabase.inTransaction { db ->
            var orderId = 0
            var currentStatus = ""
            db.rawQuery(
                """
                SELECT ${DisputesTable.COL_ORDER_ID}, ${DisputesTable.COL_STATUS}
                FROM ${DisputesTable.TABLE}
                WHERE ${DisputesTable.COL_ID} = ?
                LIMIT 1
                """.trimIndent(),
                arrayOf(disputeId.toString())
            ).use { cursor ->
                if (!cursor.moveToFirst()) return@inTransaction false
                orderId = cursor.getInt(0)
                currentStatus = cursor.getString(1)
            }

            if (currentStatus != DisputeStatus.OPEN) return@inTransaction false

            val now = System.currentTimeMillis()
            val newDisputeStatus = if (forceRefundToBuyer) {
                DisputeStatus.REFUNDED_TO_BUYER
            } else {
                DisputeStatus.REJECTED_KEEP_VENDOR
            }

            val disputeValues = ContentValues().apply {
                put(DisputesTable.COL_STATUS, newDisputeStatus)
                put(DisputesTable.COL_ADMIN_DECISION_NOTE, adminNote.trim())
                put(DisputesTable.COL_RESOLVED_AT, now)
            }
            val updated = db.update(
                DisputesTable.TABLE,
                disputeValues,
                "${DisputesTable.COL_ID} = ?",
                arrayOf(disputeId.toString())
            ) > 0
            if (!updated) return@inTransaction false

            if (forceRefundToBuyer) {
                val orderValues = ContentValues().apply {
                    put(OrdersTable.COL_STATUS, OrderStatus.REFUNDED)
                    put(OrdersTable.COL_SETTLEMENT_STATUS, SettlementStatus.REFUNDED)
                    put(OrdersTable.COL_UPDATED_AT, now)
                }
                db.update(
                    OrdersTable.TABLE,
                    orderValues,
                    "${OrdersTable.COL_ID} = ?",
                    arrayOf(orderId.toString())
                )

                // Restore stock when forced refund occurs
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
            } else {
                // Dispute rejected in favor of vendor -> release funds if order is already delivered
                val releaseValues = ContentValues().apply {
                    put(OrdersTable.COL_SETTLEMENT_STATUS, SettlementStatus.RELEASED)
                    put(OrdersTable.COL_UPDATED_AT, now)
                }
                db.update(
                    OrdersTable.TABLE,
                    releaseValues,
                    "${OrdersTable.COL_ID} = ? AND ${OrdersTable.COL_STATUS} = ?",
                    arrayOf(orderId.toString(), OrderStatus.DELIVERED)
                )
            }
            true
        }
    }

    private fun queryDisputes(whereClause: String, args: Array<String>): List<Dispute> {
        val list = mutableListOf<Dispute>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT d.*,
                   COALESCE(o.${OrdersTable.COL_ORDER_CODE}, '') AS orderCode,
                   COALESCE(o.${OrdersTable.COL_TOTAL_AMOUNT}, 0) AS orderTotalAmount,
                   COALESCE(b.${AccountsTable.COL_FULL_NAME}, '') AS buyerName,
                   COALESCE(vp.${VendorProfilesTable.COL_SHOP_NAME}, '') AS vendorShopName
            FROM ${DisputesTable.TABLE} d
            LEFT JOIN ${OrdersTable.TABLE} o ON o.${OrdersTable.COL_ID} = d.${DisputesTable.COL_ORDER_ID}
            LEFT JOIN ${AccountsTable.TABLE} b ON b.${AccountsTable.COL_ID} = d.${DisputesTable.COL_BUYER_ID}
            LEFT JOIN ${VendorProfilesTable.TABLE} vp ON vp.${VendorProfilesTable.COL_ACCOUNT_ID} = d.${DisputesTable.COL_VENDOR_ID}
            $whereClause
            ORDER BY CASE d.${DisputesTable.COL_STATUS}
                WHEN '${DisputeStatus.OPEN}' THEN 0
                ELSE 1
            END, d.${DisputesTable.COL_CREATED_AT} DESC
            """.trimIndent(),
            args
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toDispute())
            }
        }
        return list
    }

    private fun Cursor.toDispute(): Dispute {
        return Dispute(
            id = getIntOrDefault(DisputesTable.COL_ID),
            orderId = getIntOrDefault(DisputesTable.COL_ORDER_ID),
            orderCode = getStringOrEmpty("orderCode"),
            orderTotalAmount = getIntOrDefault("orderTotalAmount"),
            buyerId = getIntOrDefault(DisputesTable.COL_BUYER_ID),
            buyerName = getStringOrEmpty("buyerName"),
            vendorId = getIntOrNull(DisputesTable.COL_VENDOR_ID),
            vendorShopName = getStringOrEmpty("vendorShopName"),
            reason = getStringOrEmpty(DisputesTable.COL_REASON),
            description = getStringOrEmpty(DisputesTable.COL_DESCRIPTION),
            status = getStringOrEmpty(DisputesTable.COL_STATUS).ifBlank { DisputeStatus.OPEN },
            adminDecisionNote = getStringOrEmpty(DisputesTable.COL_ADMIN_DECISION_NOTE),
            createdAt = getLongOrDefault(DisputesTable.COL_CREATED_AT),
            resolvedAt = getLongOrDefault(DisputesTable.COL_RESOLVED_AT)
        )
    }
}
