
package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.product.ProductRepository
import com.example.project.model.Products
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProductViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = ProductRepository(application)

    // All products
    private val _products = MutableStateFlow<List<Products>>(emptyList())
    val products: StateFlow<List<Products>> = _products

    // Selected product
    private val _selectedProduct = MutableStateFlow<Products?>(null)
    val selectedProduct: StateFlow<Products?> = _selectedProduct

    // Loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Message state
    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message

    // Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    // Filtered products
    private val _filteredProducts =
        MutableStateFlow<List<Products>>(emptyList())

    val filteredProducts: StateFlow<List<Products>> =
        _filteredProducts

    // ==============================
    // LOAD ALL PRODUCTS
    // ==============================

    fun loadProducts() {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.getAllProducts()
                }

                _products.value = result
                applySearch(_searchQuery.value)

            } catch (e: Exception) {
                _message.value = "Unable to load products: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // GET PRODUCT BY ID
    // ==============================

    fun getProductById(id: Int) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    repository.getProductById(id)
                }

                _selectedProduct.value = result

                if (result == null) {
                    _message.value = "Product not found"
                }

            } catch (e: Exception) {
                _message.value = "Unable to load product"
            }
        }
    }

    // ==============================
    // INSERT PRODUCT
    // ==============================

    fun addProduct(product: Products) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.insertProduct(product)
                }

                if (result > 0) {
                    _message.value = "Product added successfully"
                    loadProducts()
                } else {
                    _message.value = "Failed to add product"
                }

            } catch (e: Exception) {
                _message.value = "Insert error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // UPDATE PRODUCT
    // ==============================

    fun updateProduct(product: Products) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.updateProduct(product)
                }

                if (result > 0) {
                    _message.value = "Product updated successfully"
                    loadProducts()
                } else {
                    _message.value = "Product update failed"
                }

            } catch (e: Exception) {
                _message.value = "Update error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // DELETE PRODUCT
    // ==============================

    fun deleteProduct(id: Int) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.deleteProduct(id)
                }

                if (result > 0) {
                    _message.value = "Product deleted successfully"
                    loadProducts()
                } else {
                    _message.value = "Product deletion failed"
                }

            } catch (e: Exception) {
                _message.value = "Delete error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // SEARCH PRODUCTS
    // ==============================

    fun searchProducts(query: String) {
        _searchQuery.value = query
        applySearch(query)
    }

    private fun applySearch(query: String) {
        _filteredProducts.value = if (query.isBlank()) {
            _products.value
        } else {
            _products.value.filter { product ->
                val name = try {
                    getApplication<Application>()
                        .getString(product.nameResource)
                } catch (e: Exception) {
                    ""
                }

                name.contains(query, ignoreCase = true) ||
                        product.description.contains(query, ignoreCase = true)
            }
        }
    }

    // ==============================
    // CLEAR SELECTED PRODUCT
    // ==============================

    fun clearSelectedProduct() {
        _selectedProduct.value = null
    }

    // ==============================
    // CLEAR MESSAGE
    // ==============================

    fun clearMessage() {
        _message.value = ""
    }
}
