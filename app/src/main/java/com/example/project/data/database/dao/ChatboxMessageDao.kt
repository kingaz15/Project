package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.ChatboxMessagesTable
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getIntOrNull
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.model.ChatboxActionType
import com.example.project.model.ChatboxMessage
import com.example.project.model.ChatboxResponseSource
import com.example.project.model.ChatboxSender

/**
 * DAO managing persisted 24/7 automated customer support chatbox history,
 * isolated per signed-in account or guest (`accountId = null`).
 */
class ChatboxMessageDao(private val dbHelper: SQLiteOpenHelper) {

    /** Persists a single chatbox message and returns the inserted row ID, or `-1L` if blank. */
    fun insertMessage(
        accountId: Int?,
        sender: ChatboxSender,
        content: String,
        actionType: ChatboxActionType = ChatboxActionType.NONE,
        actionPayload: String = "",
        sourceType: ChatboxResponseSource = ChatboxResponseSource.LOCAL_FALLBACK,
        createdAt: Long = System.currentTimeMillis()
    ): Long {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return -1L

        val values = ContentValues().apply {
            if (accountId != null) {
                put(ChatboxMessagesTable.COL_ACCOUNT_ID, accountId)
            } else {
                putNull(ChatboxMessagesTable.COL_ACCOUNT_ID)
            }
            put(ChatboxMessagesTable.COL_SENDER, sender.name)
            put(ChatboxMessagesTable.COL_CONTENT, trimmed)
            put(ChatboxMessagesTable.COL_ACTION_TYPE, actionType.name)
            put(ChatboxMessagesTable.COL_ACTION_PAYLOAD, actionPayload)
            put(ChatboxMessagesTable.COL_SOURCE_TYPE, sourceType.name)
            put(ChatboxMessagesTable.COL_CREATED_AT, createdAt)
        }
        return dbHelper.writableDatabase.insert(ChatboxMessagesTable.TABLE, null, values)
    }

    /** Loads full chronological chatbox history for [accountId] (or guest when `null`). */
    fun getMessages(accountId: Int?): List<ChatboxMessage> {
        val messages = mutableListOf<ChatboxMessage>()
        val whereClause = if (accountId == null) {
            "${ChatboxMessagesTable.COL_ACCOUNT_ID} IS NULL"
        } else {
            "${ChatboxMessagesTable.COL_ACCOUNT_ID} = ?"
        }
        val selectionArgs = if (accountId == null) {
            emptyArray()
        } else {
            arrayOf(accountId.toString())
        }

        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${ChatboxMessagesTable.TABLE}
            WHERE $whereClause
            ORDER BY ${ChatboxMessagesTable.COL_CREATED_AT} ASC, ${ChatboxMessagesTable.COL_ID} ASC
            """.trimIndent(),
            selectionArgs
        ).use { cursor ->
            while (cursor.moveToNext()) {
                messages.add(cursor.toChatboxMessage())
            }
        }
        return messages
    }

    /** Clears all persisted chatbox messages for [accountId] (or guest when `null`). */
    fun clearMessages(accountId: Int?): Int {
        return if (accountId == null) {
            dbHelper.writableDatabase.delete(
                ChatboxMessagesTable.TABLE,
                "${ChatboxMessagesTable.COL_ACCOUNT_ID} IS NULL",
                null
            )
        } else {
            dbHelper.writableDatabase.delete(
                ChatboxMessagesTable.TABLE,
                "${ChatboxMessagesTable.COL_ACCOUNT_ID} = ?",
                arrayOf(accountId.toString())
            )
        }
    }

    private fun Cursor.toChatboxMessage(): ChatboxMessage {
        return ChatboxMessage(
            id = getIntOrDefault(ChatboxMessagesTable.COL_ID),
            accountId = getIntOrNull(ChatboxMessagesTable.COL_ACCOUNT_ID),
            sender = ChatboxSender.fromRaw(getStringOrEmpty(ChatboxMessagesTable.COL_SENDER)),
            content = getStringOrEmpty(ChatboxMessagesTable.COL_CONTENT),
            actionType = ChatboxActionType.fromRaw(getStringOrEmpty(ChatboxMessagesTable.COL_ACTION_TYPE)),
            actionPayload = getStringOrEmpty(ChatboxMessagesTable.COL_ACTION_PAYLOAD),
            sourceType = ChatboxResponseSource.fromRaw(getStringOrEmpty(ChatboxMessagesTable.COL_SOURCE_TYPE)),
            createdAt = getLongOrDefault(ChatboxMessagesTable.COL_CREATED_AT)
        )
    }
}
