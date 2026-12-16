package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.PlatformSettingsTable

/**
 * DAO for global platform settings persisted in [PlatformSettingsTable],
 * currently storing the default marketplace commission rate.
 */
class PlatformSettingsDao(private val dbHelper: SQLiteOpenHelper) {

    /** Returns the configured default platform commission rate (e.g., 0.10 = 10%). */
    fun getDefaultCommissionRate(): Double {
        return getDefaultCommissionRate(dbHelper.readableDatabase)
    }

    /** Persists a new global default commission rate clamped safely between 0% and 50%. */
    fun setDefaultCommissionRate(rate: Double): Boolean {
        val clamped = rate.coerceIn(0.0, 0.5)
        val values = ContentValues().apply {
            put(PlatformSettingsTable.COL_KEY, PlatformSettingsTable.KEY_DEFAULT_COMMISSION_RATE)
            put(PlatformSettingsTable.COL_VALUE, clamped.toString())
            put(PlatformSettingsTable.COL_UPDATED_AT, System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.insertWithOnConflict(
            PlatformSettingsTable.TABLE,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        ) != -1L
    }

    companion object {
        const val DEFAULT_COMMISSION_RATE = 0.10

        internal fun getDefaultCommissionRate(db: SQLiteDatabase): Double {
            return db.rawQuery(
                """
                SELECT ${PlatformSettingsTable.COL_VALUE}
                FROM ${PlatformSettingsTable.TABLE}
                WHERE ${PlatformSettingsTable.COL_KEY} = ?
                LIMIT 1
                """.trimIndent(),
                arrayOf(PlatformSettingsTable.KEY_DEFAULT_COMMISSION_RATE)
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.toDoubleOrNull()?.coerceIn(0.0, 0.5) ?: DEFAULT_COMMISSION_RATE
                } else {
                    DEFAULT_COMMISSION_RATE
                }
            }
        }
    }
}
