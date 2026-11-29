
package com.example.project.data.product

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.Products

class ProductRepository(context: Context) {

    private val dbHelper = DatabaseHelper(context)

    // INSERT PRODUCT
    fun insertProduct(product: Products): Long {
        return dbHelper.insertProduct(product)
    }

    // GET ALL PRODUCTS
    fun getAllProducts(): List<Products> {
        return dbHelper.getAllProducts()
    }

    // GET PRODUCT BY ID
    fun getProductById(id: Int): Products? {
        return dbHelper.getAllProducts()
            .find { it.id == id }
    }

    // UPDATE PRODUCT
    fun updateProduct(product: Products): Int {
        return dbHelper.updateProduct(product)
    }

    // DELETE PRODUCT
    fun deleteProduct(id: Int): Int {
        return dbHelper.deleteProduct(id)
    }

    // GET PRODUCT COUNT
    fun getProductCount(): Int {
        return dbHelper.getAllProducts().size
    }

    // CLOSE DATABASE
    fun close() {
        dbHelper.close()
    }
}
