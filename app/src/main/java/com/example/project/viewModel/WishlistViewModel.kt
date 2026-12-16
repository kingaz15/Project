package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.wishlist.WishlistRepository
import com.example.project.model.Products
import com.example.project.model.WishlistItemWithProduct
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WishlistViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = WishlistRepository(application)

    private var currentAccountId: Int? = null

    private val _items = MutableStateFlow<List<WishlistItemWithProduct>>(emptyList())
    val items: StateFlow<List<WishlistItemWithProduct>> = _items.asStateFlow()

    /** Tập id sản phẩm đã thả tim, dùng để tô màu tim ở mọi màn hình. */
    private val _wishlistIds = MutableStateFlow<Set<Int>>(emptySet())
    val wishlistIds: StateFlow<Set<Int>> = _wishlistIds.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun bindAccount(accountId: Int?) {
        if (accountId == null || accountId <= 0) {
            currentAccountId = null
            _items.value = emptyList()
            _wishlistIds.value = emptySet()
            return
        }
        if (currentAccountId == accountId) return
        currentAccountId = accountId
        loadWishlist()
    }

    fun loadWishlist() {
        val accountId = currentAccountId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                fetchAndApply(accountId)
            } catch (e: Exception) {
                _message.value = "Unable to load favorites: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Bấm tim: chưa đăng nhập -> nhắc đăng nhập; đã đăng nhập -> thêm/xóa trong SQLite.
     * Trạng thái tim đổi ngay (optimistic), sau đó đồng bộ lại từ DB và
     * thông báo dựa trên trạng thái THẬT trong DB.
     */
    fun toggleWishlist(product: Products, onRequireLogin: () -> Unit = {}) {
        val accountId = currentAccountId
        if (accountId == null || accountId <= 0) {
            _message.value = "Please log in to save favorites"
            onRequireLogin()
            return
        }

        val wasFavorite = product.id in _wishlistIds.value
        val previousIds = _wishlistIds.value
        _wishlistIds.value = if (wasFavorite) previousIds - product.id else previousIds + product.id

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (wasFavorite) {
                        repository.removeFromWishlist(accountId, product.id)
                    } else {
                        repository.addToWishlist(accountId, product.id)
                    }
                }
                fetchAndApply(accountId)

                val isFavoriteNow = product.id in _wishlistIds.value
                _message.value = when {
                    !wasFavorite && isFavoriteNow -> "Added to favorites"
                    wasFavorite && !isFavoriteNow -> "Removed from favorites"
                    else -> "Could not update favorites"
                }
            } catch (e: Exception) {
                _wishlistIds.value = previousIds
                _message.value = "Favorite error: ${e.message}"
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    private suspend fun fetchAndApply(accountId: Int) {
        val list = withContext(Dispatchers.IO) { repository.getWishlist(accountId) }
        _items.value = list
        _wishlistIds.value = list.map { it.product.id }.toSet()
    }
}