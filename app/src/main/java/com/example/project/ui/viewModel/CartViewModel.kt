package com.example.project.ui.viewModel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.example.project.model.Products

class CartViewModel : ViewModel() {

    private val _cartItems = mutableStateOf<List<Products>>(emptyList())

    val cartItems: State<List<Products>>
        get() = _cartItems

    fun addToCart(product: Products) {
        _cartItems.value += product
    }

    fun removeFromCart(product: Products) {
        _cartItems.value -= product
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }
}