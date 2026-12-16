package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.AccountsTable
import com.example.project.data.database.DbContract.SupportMessagesTable
import com.example.project.data.database.DbContract.VendorProfilesTable
import com.example.project.data.database.getBooleanInt
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getIntOrNull
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.model.SupportMessage
import com.example.project.model.SupportThreadSummary

/**
 * DAO managing 1-to-1 buyer–vendor customer support chat threads, message history,
 * unread counters, and read-receipt updates.
 */
class SupportMessageDao(private val dbHelper: SQLiteOpenHelper) {

    /** Persists a new chat message in a buyer–vendor thread, optionally referencing an [orderId]. */
    fun sendMessage(
        vendorId: Int,
        buyerId: Int,
        orderId: Int?,
        senderId: Int,
        senderRole: String,
        content: String
    ): Long {
        if (content.isBlank()) return -1L
        val values = ContentValues().apply {
            put(SupportMessagesTable.COL_VENDOR_ID, vendorId)
            put(SupportMessagesTable.COL_BUYER_ID, buyerId)
            if (orderId != null) {
                put(SupportMessagesTable.COL_ORDER_ID, orderId)
            } else {
                putNull(SupportMessagesTable.COL_ORDER_ID)
            }
            put(SupportMessagesTable.COL_SENDER_ID, senderId)
            put(SupportMessagesTable.COL_SENDER_ROLE, senderRole)
            put(SupportMessagesTable.COL_CONTENT, content.trim())
            put(SupportMessagesTable.COL_IS_READ, 0)
            put(SupportMessagesTable.COL_CREATED_AT, System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.insert(SupportMessagesTable.TABLE, null, values)
    }

    /** Loads the full chronological message history between [vendorId] and [buyerId]. */
    fun getMessages(vendorId: Int, buyerId: Int): List<SupportMessage> {
        val list = mutableListOf<SupportMessage>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT m.*, COALESCE(a.${AccountsTable.COL_FULL_NAME}, '') AS senderName
            FROM ${SupportMessagesTable.TABLE} m
            LEFT JOIN ${AccountsTable.TABLE} a ON a.${AccountsTable.COL_ID} = m.${SupportMessagesTable.COL_SENDER_ID}
            WHERE m.${SupportMessagesTable.COL_VENDOR_ID} = ?
              AND m.${SupportMessagesTable.COL_BUYER_ID} = ?
            ORDER BY m.${SupportMessagesTable.COL_CREATED_AT} ASC, m.${SupportMessagesTable.COL_ID} ASC
            """.trimIndent(),
            arrayOf(vendorId.toString(), buyerId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toSupportMessage())
            }
        }
        return list
    }

    /** Lists all customer support inbox threads for [vendorId], including last message and unread count. */
    fun getThreadsForVendor(vendorId: Int): List<SupportThreadSummary> {
        val list = mutableListOf<SupportThreadSummary>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT m.${SupportMessagesTable.COL_VENDOR_ID} AS vendorId,
                   COALESCE(vp.${VendorProfilesTable.COL_SHOP_NAME}, '') AS vendorShopName,
                   m.${SupportMessagesTable.COL_BUYER_ID} AS buyerId,
                   COALESCE(b.${AccountsTable.COL_FULL_NAME}, '') AS buyerName,
                   m.${SupportMessagesTable.COL_ORDER_ID} AS orderId,
                   m.${SupportMessagesTable.COL_CONTENT} AS lastMessage,
                   m.${SupportMessagesTable.COL_CREATED_AT} AS lastTimestamp,
                   (
                       SELECT COUNT(*) FROM ${SupportMessagesTable.TABLE} u
                       WHERE u.${SupportMessagesTable.COL_VENDOR_ID} = m.${SupportMessagesTable.COL_VENDOR_ID}
                         AND u.${SupportMessagesTable.COL_BUYER_ID} = m.${SupportMessagesTable.COL_BUYER_ID}
                         AND u.${SupportMessagesTable.COL_SENDER_ID} != ?
                         AND u.${SupportMessagesTable.COL_IS_READ} = 0
                   ) AS unreadCount
            FROM ${SupportMessagesTable.TABLE} m
            INNER JOIN (
                SELECT ${SupportMessagesTable.COL_BUYER_ID} AS bId, MAX(${SupportMessagesTable.COL_ID}) AS maxId
                FROM ${SupportMessagesTable.TABLE}
                WHERE ${SupportMessagesTable.COL_VENDOR_ID} = ?
                GROUP BY ${SupportMessagesTable.COL_BUYER_ID}
            ) latest ON latest.maxId = m.${SupportMessagesTable.COL_ID}
            LEFT JOIN ${VendorProfilesTable.TABLE} vp ON vp.${VendorProfilesTable.COL_ACCOUNT_ID} = m.${SupportMessagesTable.COL_VENDOR_ID}
            LEFT JOIN ${AccountsTable.TABLE} b ON b.${AccountsTable.COL_ID} = m.${SupportMessagesTable.COL_BUYER_ID}
            ORDER BY m.${SupportMessagesTable.COL_CREATED_AT} DESC
            """.trimIndent(),
            arrayOf(vendorId.toString(), vendorId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toThreadSummary())
            }
        }
        return list
    }

    /** Lists all shop chat threads for [buyerId], ordered by most recent activity. */
    fun getThreadsForBuyer(buyerId: Int): List<SupportThreadSummary> {
        val list = mutableListOf<SupportThreadSummary>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT m.${SupportMessagesTable.COL_VENDOR_ID} AS vendorId,
                   COALESCE(vp.${VendorProfilesTable.COL_SHOP_NAME}, '') AS vendorShopName,
                   m.${SupportMessagesTable.COL_BUYER_ID} AS buyerId,
                   COALESCE(b.${AccountsTable.COL_FULL_NAME}, '') AS buyerName,
                   m.${SupportMessagesTable.COL_ORDER_ID} AS orderId,
                   m.${SupportMessagesTable.COL_CONTENT} AS lastMessage,
                   m.${SupportMessagesTable.COL_CREATED_AT} AS lastTimestamp,
                   (
                       SELECT COUNT(*) FROM ${SupportMessagesTable.TABLE} u
                       WHERE u.${SupportMessagesTable.COL_VENDOR_ID} = m.${SupportMessagesTable.COL_VENDOR_ID}
                         AND u.${SupportMessagesTable.COL_BUYER_ID} = m.${SupportMessagesTable.COL_BUYER_ID}
                         AND u.${SupportMessagesTable.COL_SENDER_ID} != ?
                         AND u.${SupportMessagesTable.COL_IS_READ} = 0
                   ) AS unreadCount
            FROM ${SupportMessagesTable.TABLE} m
            INNER JOIN (
                SELECT ${SupportMessagesTable.COL_VENDOR_ID} AS vId, MAX(${SupportMessagesTable.COL_ID}) AS maxId
                FROM ${SupportMessagesTable.TABLE}
                WHERE ${SupportMessagesTable.COL_BUYER_ID} = ?
                GROUP BY ${SupportMessagesTable.COL_VENDOR_ID}
            ) latest ON latest.maxId = m.${SupportMessagesTable.COL_ID}
            LEFT JOIN ${VendorProfilesTable.TABLE} vp ON vp.${VendorProfilesTable.COL_ACCOUNT_ID} = m.${SupportMessagesTable.COL_VENDOR_ID}
            LEFT JOIN ${AccountsTable.TABLE} b ON b.${AccountsTable.COL_ID} = m.${SupportMessagesTable.COL_BUYER_ID}
            ORDER BY m.${SupportMessagesTable.COL_CREATED_AT} DESC
            """.trimIndent(),
            arrayOf(buyerId.toString(), buyerId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toThreadSummary())
            }
        }
        return list
    }

    /** Marks all incoming messages sent by the counterparty as read for [readerAccountId]. */
    fun markThreadAsRead(vendorId: Int, buyerId: Int, readerAccountId: Int) {
        val values = ContentValues().apply {
            put(SupportMessagesTable.COL_IS_READ, 1)
        }
        dbHelper.writableDatabase.update(
            SupportMessagesTable.TABLE,
            values,
            """
            ${SupportMessagesTable.COL_VENDOR_ID} = ?
            AND ${SupportMessagesTable.COL_BUYER_ID} = ?
            AND ${SupportMessagesTable.COL_SENDER_ID} != ?
            AND ${SupportMessagesTable.COL_IS_READ} = 0
            """.trimIndent(),
            arrayOf(vendorId.toString(), buyerId.toString(), readerAccountId.toString())
        )
    }

    private fun Cursor.toSupportMessage(): SupportMessage {
        return SupportMessage(
            id = getIntOrDefault(SupportMessagesTable.COL_ID),
            vendorId = getIntOrDefault(SupportMessagesTable.COL_VENDOR_ID),
            buyerId = getIntOrDefault(SupportMessagesTable.COL_BUYER_ID),
            orderId = getIntOrNull(SupportMessagesTable.COL_ORDER_ID),
            senderId = getIntOrDefault(SupportMessagesTable.COL_SENDER_ID),
            senderRole = getStringOrEmpty(SupportMessagesTable.COL_SENDER_ROLE),
            senderName = getStringOrEmpty("senderName"),
            content = getStringOrEmpty(SupportMessagesTable.COL_CONTENT),
            isRead = getBooleanInt(SupportMessagesTable.COL_IS_READ, default = false),
            createdAt = getLongOrDefault(SupportMessagesTable.COL_CREATED_AT)
        )
    }

    private fun Cursor.toThreadSummary(): SupportThreadSummary {
        return SupportThreadSummary(
            vendorId = getIntOrDefault("vendorId"),
            vendorShopName = getStringOrEmpty("vendorShopName"),
            buyerId = getIntOrDefault("buyerId"),
            buyerName = getStringOrEmpty("buyerName"),
            orderId = getIntOrNull("orderId"),
            lastMessage = getStringOrEmpty("lastMessage"),
            lastTimestamp = getLongOrDefault("lastTimestamp"),
            unreadCount = getIntOrDefault("unreadCount")
        )
    }
}
