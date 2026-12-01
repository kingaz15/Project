package com.example.project.data.category

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.Category

class CategoryRepository(context: Context) {

    private val categoryDao = DatabaseHelper.getInstance(context).categoryDao

    fun insertCategory(category: Category): Long = categoryDao.insertCategory(category)

    fun insertCategories(categories: List<Category>) = categoryDao.insertCategories(categories)

    fun getAllCategories(activeOnly: Boolean = true): List<Category> =
        categoryDao.getAllCategories(activeOnly = activeOnly)

    fun getCategoryById(id: Int): Category? = categoryDao.getCategoryById(id)

    fun updateCategory(category: Category): Int = categoryDao.updateCategory(category)

    fun deleteCategory(id: Int): Int = categoryDao.deleteCategory(id)
}
