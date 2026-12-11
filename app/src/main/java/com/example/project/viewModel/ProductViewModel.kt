//ProductViewModel.kt
package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.database.DatabaseSeeder
import com.example.project.data.product.ProductRepository
import com.example.project.model.Products
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProductViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = ProductRepository(application)

    private var lastCategoryId: Int? = null
    private var lastCollectionCode: String? = null
    private var lastLazMallOnly: Boolean = false
    private var hasAttemptedRemoteSync: Boolean = false
    private var loadJob: Job? = null
    private var syncJob: Job? = null

    private val _products = MutableStateFlow<List<Products>>(emptyList())
    val products: StateFlow<List<Products>> = _products.asStateFlow()

    private val _selectedProduct = MutableStateFlow<Products?>(null)
    val selectedProduct: StateFlow<Products?> = _selectedProduct.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filteredProducts = MutableStateFlow<List<Products>>(emptyList())
    val filteredProducts: StateFlow<List<Products>> = _filteredProducts.asStateFlow()

    fun loadProducts(
        categoryId: Int? = null,
        collectionCode: String? = null,
        lazMallOnly: Boolean = false
    ) {
        lastCategoryId = categoryId
        lastCollectionCode = collectionCode
        lastLazMallOnly = lazMallOnly

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val currentJob = coroutineContext[Job]
            _isLoading.value = true
            var localLoaded = false

            try {
                val result = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    repository.getAllProducts(
                        categoryId = categoryId,
                        collectionCode = collectionCode,
                        lazMallOnly = lazMallOnly
                    )
                }

                _products.value = result
                applySearch(_searchQuery.value)
                localLoaded = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Unable to load products: ${e.message}"
            } finally {
                if (loadJob == currentJob) {
                    _isLoading.value = false
                }
            }

            if (localLoaded && !hasAttemptedRemoteSync) {
                hasAttemptedRemoteSync = true
                triggerBackgroundSync()
            }
        }
    }

    fun syncProducts() {
        hasAttemptedRemoteSync = true
        triggerBackgroundSync()
    }

    private fun triggerBackgroundSync() {
        if (syncJob?.isActive == true) return
        syncJob = viewModelScope.launch {
            val hasChanges = repository.syncProductsFromApi()
            if (hasChanges) {
                try {
                    val refreshed = withContext(Dispatchers.IO) {
                        repository.getAllProducts(
                            categoryId = lastCategoryId,
                            collectionCode = lastCollectionCode,
                            lazMallOnly = lastLazMallOnly
                        )
                    }
                    _products.value = refreshed
                    applySearch(_searchQuery.value)
                } catch (_: Exception) {
                    // Preserve already-emitted local SQLite products
                }
            }
        }
    }

    fun refreshProducts() {
        loadProducts(
            categoryId = lastCategoryId,
            collectionCode = lastCollectionCode,
            lazMallOnly = lastLazMallOnly
        )
    }

    fun getProductById(id: Int) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    repository.getProductById(id)
                }

                _selectedProduct.value = result

                if (result == null) {
                    _message.value = "Product not found"
                }

            } catch (_: Exception) {
                _message.value = "Unable to load product"
            }
        }
    }

    fun addProduct(product: Products) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.insertProduct(product)
                }

                if (result > 0) {
                    _message.value = "Product added successfully"
                    refreshProducts()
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

    fun updateProduct(product: Products) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.updateProduct(product)
                }

                if (result > 0) {
                    _message.value = "Product updated successfully"
                    refreshProducts()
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

    fun deleteProduct(id: Int) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.softDeleteProduct(id)
                }

                if (result > 0) {
                    _message.value = "Product deleted successfully"
                    refreshProducts()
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

    fun searchProducts(query: String) {
        _searchQuery.value = query
        applySearch(query)
    }

    private fun applySearch(query: String) {
        val trimmed = query.trim()
        _filteredProducts.value = if (trimmed.isEmpty()) {
            _products.value
        } else {
            _products.value.filter { product ->
                val resolvedName = product.name.ifBlank {
                    if (product.nameResource != 0) {
                        try {
                            getApplication<Application>().getString(product.nameResource)
                        } catch (_: Exception) {
                            ""
                        }
                    } else {
                        ""
                    }
                }

                resolvedName.contains(trimmed, ignoreCase = true) ||
                    product.description.contains(trimmed, ignoreCase = true)
            }
        }
    }

    fun clearSelectedProduct() {
        _selectedProduct.value = null
    }

    fun clearMessage() {
        _message.value = ""
    }
}
