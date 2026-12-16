package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.AccountsTable
import com.example.project.data.database.DbContract.DisputesTable
import com.example.project.data.database.DbContract.OrdersTable
import com.example.project.data.database.DbContract.VendorProfilesTable
import com.example.project.data.database.DbContract.WithdrawalsTable
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.example.project.model.DisputeStatus
import com.example.project.model.OrderStatus
import com.example.project.model.PlatformFinanceSummary
import com.example.project.model.SettlementStatus
import com.example.project.model.VendorApprovalStatus
import com.example.project.model.VendorFinanceSummary
import com.example.project.model.Withdrawal
import com.example.project.model.WithdrawalStatus

/**
 * DAO responsible for vendor withdrawal requests, admin payout approval/rejection,
 * and real-time financial ledger aggregations for both Vendor and Admin dashboards.
 */
class WithdrawalDao(private val dbHelper: SQLiteOpenHelper) {

    /**
     * Creates a PENDING withdrawal request inside a transaction after verifying the vendor's
     * available balance. Returns row ID, `-2L` if balance is insufficient, or `-1L` on invalid input.
     */
    fun requestWithdrawal(
        vendorId: Int,
        amount: Int,
        bankInfo: String
    ): Long {
        if (amount <= 0 || bankInfo.isBlank()) return -1L

        return dbHelper.writableDatabase.inTransaction { db ->
            val summary = computeVendorFinance(db, vendorId)
            if (amount.toLong() > summary.availableBalance) {
                return@inTransaction -2L // Insufficient balance
            }
            val values = ContentValues().apply {
                put(WithdrawalsTable.COL_VENDOR_ID, vendorId)
                put(WithdrawalsTable.COL_AMOUNT, amount)
                put(WithdrawalsTable.COL_BANK_INFO, bankInfo.trim())
                put(WithdrawalsTable.COL_STATUS, WithdrawalStatus.PENDING)
                put(WithdrawalsTable.COL_ADMIN_NOTE, "")
                put(WithdrawalsTable.COL_CREATED_AT, System.currentTimeMillis())
                put(WithdrawalsTable.COL_PROCESSED_AT, 0L)
            }
            db.insert(WithdrawalsTable.TABLE, null, values)
        }
    }

    fun getWithdrawalsByVendor(vendorId: Int): List<Withdrawal> {
        val list = mutableListOf<Withdrawal>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT w.*, COALESCE(vp.${VendorProfilesTable.COL_SHOP_NAME}, '') AS shopName
            FROM ${WithdrawalsTable.TABLE} w
            LEFT JOIN ${VendorProfilesTable.TABLE} vp
                ON vp.${VendorProfilesTable.COL_ACCOUNT_ID} = w.${WithdrawalsTable.COL_VENDOR_ID}
            WHERE w.${WithdrawalsTable.COL_VENDOR_ID} = ?
            ORDER BY w.${WithdrawalsTable.COL_CREATED_AT} DESC, w.${WithdrawalsTable.COL_ID} DESC
            """.trimIndent(),
            arrayOf(vendorId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toWithdrawal())
            }
        }
        return list
    }

    fun getAllWithdrawals(statusFilter: String? = null): List<Withdrawal> {
        val list = mutableListOf<Withdrawal>()
        val args = mutableListOf<String>()
        val whereClause = if (!statusFilter.isNullOrBlank()) {
            args.add(statusFilter)
            "WHERE w.${WithdrawalsTable.COL_STATUS} = ?"
        } else {
            ""
        }
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT w.*, COALESCE(vp.${VendorProfilesTable.COL_SHOP_NAME}, '') AS shopName
            FROM ${WithdrawalsTable.TABLE} w
            LEFT JOIN ${VendorProfilesTable.TABLE} vp
                ON vp.${VendorProfilesTable.COL_ACCOUNT_ID} = w.${WithdrawalsTable.COL_VENDOR_ID}
            $whereClause
            ORDER BY CASE w.${WithdrawalsTable.COL_STATUS}
                WHEN '${WithdrawalStatus.PENDING}' THEN 0
                WHEN '${WithdrawalStatus.APPROVED}' THEN 1
                ELSE 2
            END, w.${WithdrawalsTable.COL_CREATED_AT} DESC
            """.trimIndent(),
            args.toTypedArray()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toWithdrawal())
            }
        }
        return list
    }

    /** Approves or rejects a PENDING withdrawal request with an optional admin payout note. */
    fun processWithdrawal(
        withdrawalId: Int,
        approve: Boolean,
        adminNote: String = ""
    ): Boolean {
        val targetStatus = if (approve) WithdrawalStatus.APPROVED else WithdrawalStatus.REJECTED
        val values = ContentValues().apply {
            put(WithdrawalsTable.COL_STATUS, targetStatus)
            put(WithdrawalsTable.COL_ADMIN_NOTE, adminNote.trim())
            put(WithdrawalsTable.COL_PROCESSED_AT, System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.update(
            WithdrawalsTable.TABLE,
            values,
            "${WithdrawalsTable.COL_ID} = ? AND ${WithdrawalsTable.COL_STATUS} = ?",
            arrayOf(withdrawalId.toString(), WithdrawalStatus.PENDING)
        ) > 0
    }

    /** Computes gross sales, commission, escrow held, released earnings, and withdrawable balance for a vendor. */
    fun getVendorFinanceSummary(vendorId: Int): VendorFinanceSummary {
        return computeVendorFinance(dbHelper.readableDatabase, vendorId)
    }

    /** Aggregates platform-wide GMV, earned commissions, escrow pool, payouts, refunds, and governance counts. */
    fun getPlatformFinanceSummary(): PlatformFinanceSummary {
        val db = dbHelper.readableDatabase

        var totalGmv = 0L
        var totalCommission = 0L
        var totalHeld = 0L
        var totalRefunded = 0L
        var totalOrders = 0

        db.rawQuery(
            """
            SELECT ${OrdersTable.COL_STATUS},
                   ${OrdersTable.COL_SETTLEMENT_STATUS},
                   ${OrdersTable.COL_TOTAL_AMOUNT},
                   ${OrdersTable.COL_PLATFORM_COMMISSION_AMOUNT},
                   ${OrdersTable.COL_VENDOR_NET_AMOUNT}
            FROM ${OrdersTable.TABLE}
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                totalOrders++
                val status = cursor.getString(0)
                val settlement = cursor.getString(1)
                val totalAmount = cursor.getLong(2)
                val commission = cursor.getLong(3)
                val vendorNet = cursor.getLong(4)

                when (status) {
                    OrderStatus.REFUNDED -> totalRefunded += totalAmount
                    OrderStatus.CANCELLED -> Unit
                    OrderStatus.DELIVERED -> {
                        totalGmv += totalAmount
                        totalCommission += commission
                        if (settlement == SettlementStatus.HELD) {
                            totalHeld += vendorNet
                        }
                    }
                    else -> {
                        totalGmv += totalAmount
                        if (settlement == SettlementStatus.HELD) {
                            totalHeld += vendorNet
                        }
                    }
                }
            }
        }

        var payoutsApproved = 0L
        var payoutsPending = 0L
        db.rawQuery(
            "SELECT ${WithdrawalsTable.COL_STATUS}, COALESCE(SUM(${WithdrawalsTable.COL_AMOUNT}), 0) FROM ${WithdrawalsTable.TABLE} GROUP BY ${WithdrawalsTable.COL_STATUS}",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                when (cursor.getString(0)) {
                    WithdrawalStatus.APPROVED -> payoutsApproved = cursor.getLong(1)
                    WithdrawalStatus.PENDING -> payoutsPending = cursor.getLong(1)
                }
            }
        }

        val totalVendors = queryCount(db, "SELECT COUNT(*) FROM ${VendorProfilesTable.TABLE}")
        val pendingVendors = queryCount(
            db,
            "SELECT COUNT(*) FROM ${VendorProfilesTable.TABLE} WHERE ${VendorProfilesTable.COL_APPROVAL_STATUS} = '${VendorApprovalStatus.PENDING}'"
        )
        val totalAccounts = queryCount(db, "SELECT COUNT(*) FROM ${AccountsTable.TABLE}")
        val openDisputes = queryCount(
            db,
            "SELECT COUNT(*) FROM ${DisputesTable.TABLE} WHERE ${DisputesTable.COL_STATUS} = '${DisputeStatus.OPEN}'"
        )
        val defaultCommissionRate = PlatformSettingsDao.getDefaultCommissionRate(db)

        return PlatformFinanceSummary(
            totalGmv = totalGmv,
            totalCommissionEarned = totalCommission,
            totalHeldEscrow = totalHeld,
            totalVendorPayoutsApproved = payoutsApproved,
            totalPendingWithdrawals = payoutsPending,
            totalRefundedAmount = totalRefunded,
            defaultCommissionRate = defaultCommissionRate,
            totalOrders = totalOrders,
            totalVendors = totalVendors,
            pendingVendors = pendingVendors,
            totalAccounts = totalAccounts,
            openDisputes = openDisputes
        )
    }

    /**
     * Calculates a vendor's live balance directly from Orders, open Disputes, and Withdrawals:
     * delivered orders without open disputes contribute to `releasedEarnings`, while undelivered
     * or disputed orders remain in `heldBalance`.
     */
    private fun computeVendorFinance(db: SQLiteDatabase, vendorId: Int): VendorFinanceSummary {
        var grossSales = 0L
        var platformCommission = 0L
        var heldBalance = 0L
        var releasedEarnings = 0L
        var refundedAmount = 0L
        var totalOrders = 0
        var deliveredOrders = 0

        db.rawQuery(
            """
            SELECT o.${OrdersTable.COL_STATUS},
                   o.${OrdersTable.COL_SETTLEMENT_STATUS},
                   o.${OrdersTable.COL_TOTAL_AMOUNT},
                   o.${OrdersTable.COL_PLATFORM_COMMISSION_AMOUNT},
                   o.${OrdersTable.COL_VENDOR_NET_AMOUNT},
                   EXISTS(
                       SELECT 1 FROM ${DisputesTable.TABLE} d
                       WHERE d.${DisputesTable.COL_ORDER_ID} = o.${OrdersTable.COL_ID}
                         AND d.${DisputesTable.COL_STATUS} = '${DisputeStatus.OPEN}'
                   ) AS hasOpenDispute
            FROM ${OrdersTable.TABLE} o
            WHERE o.${OrdersTable.COL_VENDOR_ID} = ?
            """.trimIndent(),
            arrayOf(vendorId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                totalOrders++
                val status = cursor.getString(0)
                val settlement = cursor.getString(1)
                val totalAmount = cursor.getLong(2)
                val commission = cursor.getLong(3)
                val vendorNet = cursor.getLong(4)
                val hasOpenDispute = cursor.getInt(5) != 0

                when (status) {
                    OrderStatus.REFUNDED -> refundedAmount += totalAmount
                    OrderStatus.CANCELLED -> Unit
                    OrderStatus.DELIVERED -> {
                        deliveredOrders++
                        grossSales += totalAmount
                        platformCommission += commission
                        if (settlement == SettlementStatus.RELEASED && !hasOpenDispute) {
                            releasedEarnings += vendorNet
                        } else if (settlement == SettlementStatus.HELD || hasOpenDispute) {
                            heldBalance += vendorNet
                        }
                    }
                    else -> {
                        grossSales += totalAmount
                        platformCommission += commission
                        if (settlement == SettlementStatus.HELD) {
                            heldBalance += vendorNet
                        }
                    }
                }
            }
        }

        var withdrawnApproved = 0L
        var withdrawnPending = 0L
        db.rawQuery(
            """
            SELECT ${WithdrawalsTable.COL_STATUS}, COALESCE(SUM(${WithdrawalsTable.COL_AMOUNT}), 0)
            FROM ${WithdrawalsTable.TABLE}
            WHERE ${WithdrawalsTable.COL_VENDOR_ID} = ?
            GROUP BY ${WithdrawalsTable.COL_STATUS}
            """.trimIndent(),
            arrayOf(vendorId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                when (cursor.getString(0)) {
                    WithdrawalStatus.APPROVED -> withdrawnApproved = cursor.getLong(1)
                    WithdrawalStatus.PENDING -> withdrawnPending = cursor.getLong(1)
                }
            }
        }

        val availableBalance = (releasedEarnings - withdrawnApproved - withdrawnPending).coerceAtLeast(0L)

        return VendorFinanceSummary(
            grossSales = grossSales,
            platformCommission = platformCommission,
            heldBalance = heldBalance,
            releasedEarnings = releasedEarnings,
            withdrawnApproved = withdrawnApproved,
            withdrawnPending = withdrawnPending,
            availableBalance = availableBalance,
            refundedAmount = refundedAmount,
            totalOrders = totalOrders,
            deliveredOrders = deliveredOrders
        )
    }

    private fun queryCount(db: SQLiteDatabase, sql: String): Int {
        return db.rawQuery(sql, null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    private fun Cursor.toWithdrawal(): Withdrawal {
        return Withdrawal(
            id = getIntOrDefault(WithdrawalsTable.COL_ID),
            vendorId = getIntOrDefault(WithdrawalsTable.COL_VENDOR_ID),
            vendorShopName = getStringOrEmpty("shopName"),
            amount = getIntOrDefault(WithdrawalsTable.COL_AMOUNT),
            bankInfo = getStringOrEmpty(WithdrawalsTable.COL_BANK_INFO),
            status = getStringOrEmpty(WithdrawalsTable.COL_STATUS).ifBlank { WithdrawalStatus.PENDING },
            adminNote = getStringOrEmpty(WithdrawalsTable.COL_ADMIN_NOTE),
            createdAt = getLongOrDefault(WithdrawalsTable.COL_CREATED_AT),
            processedAt = getLongOrDefault(WithdrawalsTable.COL_PROCESSED_AT)
        )
    }
}
