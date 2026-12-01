package com.example.project.data.product

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.Products

class ProductRepository(context: Context) {

    private val dbHelper = DatabaseHelper.getInstance(context)
    private val productDao = dbHelper.productDao

    fun insertProduct(product: Products): Long = productDao.insertProduct(product)

    fun insertProducts(products: List<Products>) = productDao.insertProducts(products)

    fun getAllProducts(
        categoryId: Int? = null,
        collectionCode: String? = null,
        searchQuery: String = "",
        lazMallOnly: Boolean = false,
        activeOnly: Boolean = true,
        limit: Int = 100,
        offset: Int = 0
    ): List<Products> = productDao.getAllProducts(
        categoryId = categoryId,
        collectionCode = collectionCode,
        searchQuery = searchQuery,
        lazMallOnly = lazMallOnly,
        activeOnly = activeOnly,
        limit = limit,
        offset = offset
    )

    fun getProductsByCollection(
        collectionCode: String,
        searchQuery: String = "",
        limit: Int = 100,
        offset: Int = 0
    ): List<Products> = productDao.getAllProducts(
        collectionCode = collectionCode,
        searchQuery = searchQuery,
        limit = limit,
        offset = offset
    )

    fun getProductById(id: Int): Products? = productDao.getProductById(id)

    fun updateProduct(product: Products): Int = productDao.updateProduct(product)

    fun updateStock(productId: Int, newStockQuantity: Int): Int =
        productDao.updateStock(productId, newStockQuantity)

    fun softDeleteProduct(id: Int): Int = productDao.softDeleteProduct(id)

    fun deleteProduct(id: Int): Int = productDao.deleteProduct(id)

    fun getProductCount(activeOnly: Boolean = true): Int =
        productDao.getProductCount(activeOnly = activeOnly)

    fun close() {
        // Shared singleton DatabaseHelper lifecycle is managed by the application process
    }
}
