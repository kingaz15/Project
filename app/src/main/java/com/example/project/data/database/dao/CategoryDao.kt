package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.CategoriesTable
import com.example.project.data.database.getBooleanInt
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.example.project.model.Category

class CategoryDao(private val dbHelper: SQLiteOpenHelper) {

    fun insertCategory(category: Category): Long {
        val now = if (category.createdAt > 0L) category.createdAt else System.currentTimeMillis()
        val values = ContentValues().apply {
            put(CategoriesTable.COL_NAME, category.name.trim())
            put(CategoriesTable.COL_NAME_RES_KEY, category.nameResKey.trim())
            put(CategoriesTable.COL_ICON_KEY, category.iconKey.trim())
            put(CategoriesTable.COL_SORT_ORDER, category.sortOrder)
            put(CategoriesTable.COL_IS_ACTIVE, if (category.isActive) 1 else 0)
            put(CategoriesTable.COL_CREATED_AT, now)
        }
        return dbHelper.writableDatabase.insert(CategoriesTable.TABLE, null, values)
    }

    fun insertCategories(categories: List<Category>) {
        if (categories.isEmpty()) return
        dbHelper.writableDatabase.inTransaction { db ->
            val now = System.currentTimeMillis()
            categories.forEach { category ->
                val values = ContentValues().apply {
                    put(CategoriesTable.COL_NAME, category.name.trim())
                    put(CategoriesTable.COL_NAME_RES_KEY, category.nameResKey.trim())
                    put(CategoriesTable.COL_ICON_KEY, category.iconKey.trim())
                    put(CategoriesTable.COL_SORT_ORDER, category.sortOrder)
                    put(CategoriesTable.COL_IS_ACTIVE, if (category.isActive) 1 else 0)
                    put(CategoriesTable.COL_CREATED_AT, if (category.createdAt > 0L) category.createdAt else now)
                }
                db.insert(CategoriesTable.TABLE, null, values)
            }
        }
    }

    fun getAllCategories(activeOnly: Boolean = true): List<Category> {
        val result = mutableListOf<Category>()
        val whereClause = if (activeOnly) "WHERE ${CategoriesTable.COL_IS_ACTIVE} = 1" else ""
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${CategoriesTable.TABLE}
            $whereClause
            ORDER BY ${CategoriesTable.COL_SORT_ORDER} ASC, ${CategoriesTable.COL_ID} ASC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toCategory())
            }
        }
        return result
    }

    fun getCategoryById(id: Int): Category? {
        dbHelper.readableDatabase.rawQuery(
            "SELECT * FROM ${CategoriesTable.TABLE} WHERE ${CategoriesTable.COL_ID} = ?",
            arrayOf(id.toString())
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toCategory() else null
        }
    }

    fun updateCategory(category: Category): Int {
        val values = ContentValues().apply {
            put(CategoriesTable.COL_NAME, category.name.trim())
            put(CategoriesTable.COL_NAME_RES_KEY, category.nameResKey.trim())
            put(CategoriesTable.COL_ICON_KEY, category.iconKey.trim())
            put(CategoriesTable.COL_SORT_ORDER, category.sortOrder)
            put(CategoriesTable.COL_IS_ACTIVE, if (category.isActive) 1 else 0)
        }
        return dbHelper.writableDatabase.update(
            CategoriesTable.TABLE,
            values,
            "${CategoriesTable.COL_ID} = ?",
            arrayOf(category.id.toString())
        )
    }

    fun deleteCategory(id: Int): Int {
        return dbHelper.writableDatabase.delete(
            CategoriesTable.TABLE,
            "${CategoriesTable.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    private fun Cursor.toCategory(): Category {
        return Category(
            id = getIntOrDefault(CategoriesTable.COL_ID),
            name = getStringOrEmpty(CategoriesTable.COL_NAME),
            nameResKey = getStringOrEmpty(CategoriesTable.COL_NAME_RES_KEY),
            iconKey = getStringOrEmpty(CategoriesTable.COL_ICON_KEY),
            sortOrder = getIntOrDefault(CategoriesTable.COL_SORT_ORDER),
            isActive = getBooleanInt(CategoriesTable.COL_IS_ACTIVE, default = true),
            createdAt = getLongOrDefault(CategoriesTable.COL_CREATED_AT)
        )
    }
}
