package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.VouchersTable
import com.example.project.data.database.getBooleanInt
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getIntOrNull
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.model.DiscountType
import com.example.project.model.Voucher
import com.example.project.model.VoucherScope
import java.util.Locale

/**
 * DAO managing both Admin platform-wide vouchers and Vendor shop-specific vouchers,
 * including checkout eligibility filtering and usage counter increments.
 */
class VoucherDao(private val dbHelper: SQLiteOpenHelper) {

    /** Validates and inserts a new voucher with an uppercase unique code. Returns row ID or `-1L` on failure. */
    fun createVoucher(voucher: Voucher): Long {
        val normalizedCode = voucher.code.trim().uppercase(Locale.ROOT)
        if (normalizedCode.length < 3 || voucher.title.isBlank() || voucher.discountValue <= 0) {
            return -1L
        }
        if (voucher.discountType == DiscountType.PERCENT && voucher.discountValue > 100) {
            return -1L
        }
        if (voucher.scope == VoucherScope.VENDOR && voucher.vendorId == null) {
            return -1L
        }

        val values = ContentValues().apply {
            put(VouchersTable.COL_CODE, normalizedCode)
            put(VouchersTable.COL_TITLE, voucher.title.trim())
            put(VouchersTable.COL_SCOPE, voucher.scope)
            if (voucher.scope == VoucherScope.PLATFORM || voucher.vendorId == null) {
                putNull(VouchersTable.COL_VENDOR_ID)
            } else {
                put(VouchersTable.COL_VENDOR_ID, voucher.vendorId)
            }
            put(VouchersTable.COL_DISCOUNT_TYPE, voucher.discountType)
            put(VouchersTable.COL_DISCOUNT_VALUE, voucher.discountValue)
            put(VouchersTable.COL_MIN_ORDER_AMOUNT, voucher.minOrderAmount.coerceAtLeast(0))
            put(VouchersTable.COL_MAX_DISCOUNT_AMOUNT, voucher.maxDiscountAmount.coerceAtLeast(0))
            put(VouchersTable.COL_USAGE_LIMIT, voucher.usageLimit.coerceAtLeast(0))
            put(VouchersTable.COL_USED_COUNT, voucher.usedCount.coerceAtLeast(0))
            put(VouchersTable.COL_IS_ACTIVE, if (voucher.isActive) 1 else 0)
            put(VouchersTable.COL_CREATED_AT, if (voucher.createdAt > 0L) voucher.createdAt else System.currentTimeMillis())
        }

        return try {
            dbHelper.writableDatabase.insert(VouchersTable.TABLE, null, values)
        } catch (_: SQLiteConstraintException) {
            -1L
        }
    }

    /** Enables or disables an existing voucher without deleting its redemption history. */
    fun setVoucherActive(voucherId: Int, isActive: Boolean): Boolean {
        val values = ContentValues().apply {
            put(VouchersTable.COL_IS_ACTIVE, if (isActive) 1 else 0)
        }
        return dbHelper.writableDatabase.update(
            VouchersTable.TABLE,
            values,
            "${VouchersTable.COL_ID} = ?",
            arrayOf(voucherId.toString())
        ) > 0
    }

    fun deleteVoucher(voucherId: Int): Boolean {
        return dbHelper.writableDatabase.delete(
            VouchersTable.TABLE,
            "${VouchersTable.COL_ID} = ?",
            arrayOf(voucherId.toString())
        ) > 0
    }

    /** Returns all platform-wide vouchers managed by admins. */
    fun getPlatformVouchers(activeOnly: Boolean = false): List<Voucher> {
        val activeCondition = if (activeOnly) "AND ${VouchersTable.COL_IS_ACTIVE} = 1" else ""
        val vouchers = mutableListOf<Voucher>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${VouchersTable.TABLE}
            WHERE ${VouchersTable.COL_SCOPE} = ?
            $activeCondition
            ORDER BY ${VouchersTable.COL_CREATED_AT} DESC, ${VouchersTable.COL_ID} DESC
            """.trimIndent(),
            arrayOf(VoucherScope.PLATFORM)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                vouchers.add(cursor.toVoucher())
            }
        }
        return vouchers
    }

    /** Returns all shop-scoped vouchers owned by [vendorId]. */
    fun getVendorVouchers(vendorId: Int, activeOnly: Boolean = false): List<Voucher> {
        val activeCondition = if (activeOnly) "AND ${VouchersTable.COL_IS_ACTIVE} = 1" else ""
        val vouchers = mutableListOf<Voucher>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${VouchersTable.TABLE}
            WHERE ${VouchersTable.COL_SCOPE} = ?
              AND ${VouchersTable.COL_VENDOR_ID} = ?
            $activeCondition
            ORDER BY ${VouchersTable.COL_CREATED_AT} DESC, ${VouchersTable.COL_ID} DESC
            """.trimIndent(),
            arrayOf(VoucherScope.VENDOR, vendorId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                vouchers.add(cursor.toVoucher())
            }
        }
        return vouchers
    }

    /**
     * Lists active vouchers with remaining quota applicable to the vendors present in a buyer's cart
     * (all active platform vouchers plus shop vouchers for any vendor in [vendorIds]).
     */
    fun getAvailableVouchersForVendors(vendorIds: Set<Int>): List<Voucher> {
        val vouchers = mutableListOf<Voucher>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${VouchersTable.TABLE}
            WHERE ${VouchersTable.COL_IS_ACTIVE} = 1
              AND (${VouchersTable.COL_USAGE_LIMIT} = 0 OR ${VouchersTable.COL_USED_COUNT} < ${VouchersTable.COL_USAGE_LIMIT})
            ORDER BY CASE ${VouchersTable.COL_SCOPE} WHEN '${VoucherScope.PLATFORM}' THEN 0 ELSE 1 END,
                     ${VouchersTable.COL_CREATED_AT} DESC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val voucher = cursor.toVoucher()
                if (voucher.scope == VoucherScope.PLATFORM ||
                    (voucher.vendorId != null && voucher.vendorId in vendorIds)
                ) {
                    vouchers.add(voucher)
                }
            }
        }
        return vouchers
    }

    fun getVoucherByCode(code: String): Voucher? {
        return getVoucherByCode(dbHelper.readableDatabase, code)
    }

    companion object {
        internal fun getVoucherByCode(db: SQLiteDatabase, code: String): Voucher? {
            val normalized = code.trim().uppercase(Locale.ROOT)
            if (normalized.isEmpty()) return null
            db.rawQuery(
                """
                SELECT * FROM ${VouchersTable.TABLE}
                WHERE ${VouchersTable.COL_CODE} = ? COLLATE NOCASE
                LIMIT 1
                """.trimIndent(),
                arrayOf(normalized)
            ).use { cursor ->
                return if (cursor.moveToFirst()) cursor.toVoucher() else null
            }
        }

        /** Atomically increments the redemption count when an order consumes this voucher. */
        internal fun incrementUsage(db: SQLiteDatabase, voucherId: Int) {
            db.execSQL(
                """
                UPDATE ${VouchersTable.TABLE}
                SET ${VouchersTable.COL_USED_COUNT} = ${VouchersTable.COL_USED_COUNT} + 1
                WHERE ${VouchersTable.COL_ID} = ?
                """.trimIndent(),
                arrayOf(voucherId)
            )
        }

        private fun Cursor.toVoucher(): Voucher {
            return Voucher(
                id = getIntOrDefault(VouchersTable.COL_ID),
                code = getStringOrEmpty(VouchersTable.COL_CODE),
                title = getStringOrEmpty(VouchersTable.COL_TITLE),
                scope = getStringOrEmpty(VouchersTable.COL_SCOPE).ifBlank { VoucherScope.VENDOR },
                vendorId = getIntOrNull(VouchersTable.COL_VENDOR_ID),
                discountType = getStringOrEmpty(VouchersTable.COL_DISCOUNT_TYPE).ifBlank { DiscountType.FIXED },
                discountValue = getIntOrDefault(VouchersTable.COL_DISCOUNT_VALUE),
                minOrderAmount = getIntOrDefault(VouchersTable.COL_MIN_ORDER_AMOUNT),
                maxDiscountAmount = getIntOrDefault(VouchersTable.COL_MAX_DISCOUNT_AMOUNT),
                usageLimit = getIntOrDefault(VouchersTable.COL_USAGE_LIMIT, 100),
                usedCount = getIntOrDefault(VouchersTable.COL_USED_COUNT),
                isActive = getBooleanInt(VouchersTable.COL_IS_ACTIVE, default = true),
                createdAt = getLongOrDefault(VouchersTable.COL_CREATED_AT)
            )
        }
    }
}
