package com.example.project.data.database

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

internal inline fun <T> SQLiteDatabase.inTransaction(block: (SQLiteDatabase) -> T): T {
    beginTransaction()
    return try {
        val result = block(this)
        setTransactionSuccessful()
        result
    } finally {
        endTransaction()
    }
}

/** Kiểm tra bảng [tableName] đã có cột [columnName] chưa (dùng cho migration). */
internal fun SQLiteDatabase.hasColumn(tableName: String, columnName: String): Boolean {
    return rawQuery("PRAGMA table_info($tableName)", null).use { cursor ->
        val nameIdx = cursor.getColumnIndex("name")
        var found = false
        while (cursor.moveToNext()) {
            if (nameIdx >= 0 && cursor.getString(nameIdx).equals(columnName, ignoreCase = true)) {
                found = true
                break
            }
        }
        found
    }
}

internal fun Cursor.getStringOrEmpty(columnName: String): String {
    val idx = getColumnIndex(columnName)
    return if (idx >= 0 && !isNull(idx)) getString(idx) else ""
}

internal fun Cursor.getIntOrDefault(columnName: String, default: Int = 0): Int {
    val idx = getColumnIndex(columnName)
    return if (idx >= 0 && !isNull(idx)) getInt(idx) else default
}

internal fun Cursor.getIntOrNull(columnName: String): Int? {
    val idx = getColumnIndex(columnName)
    return if (idx >= 0 && !isNull(idx)) getInt(idx) else null
}

internal fun Cursor.getLongOrDefault(columnName: String, default: Long = 0L): Long {
    val idx = getColumnIndex(columnName)
    return if (idx >= 0 && !isNull(idx)) getLong(idx) else default
}

internal fun Cursor.getBooleanInt(columnName: String, default: Boolean = false): Boolean {
    val idx = getColumnIndex(columnName)
    return if (idx >= 0 && !isNull(idx)) getInt(idx) != 0 else default
}

internal object ResourceKeyResolver {

    fun entryNameOrEmpty(context: Context, resId: Int): String {
        if (resId == 0) return ""
        return try {
            context.resources.getResourceEntryName(resId)
        } catch (_: Exception) {
            ""
        }
    }

    fun stringByResIdOrEmpty(context: Context, resId: Int): String {
        if (resId == 0) return ""
        return try {
            context.getString(resId)
        } catch (_: Exception) {
            ""
        }
    }

    fun resolveStringResId(context: Context, entryName: String, fallbackResId: Int = 0): Int {
        if (entryName.isBlank()) return fallbackResId
        val resolved = try {
            context.resources.getIdentifier(entryName, "string", context.packageName)
        } catch (_: Exception) {
            0
        }
        return if (resolved != 0) resolved else fallbackResId
    }

    fun resolveDrawableResId(context: Context, imageKey: String, fallbackResId: Int = 0): Int {
        if (imageKey.isBlank() || imageKey.contains("/") || imageKey.contains(":")) {
            return fallbackResId
        }
        val resolved = try {
            context.resources.getIdentifier(imageKey, "drawable", context.packageName)
        } catch (_: Exception) {
            0
        }
        return if (resolved != 0) resolved else fallbackResId
    }
}