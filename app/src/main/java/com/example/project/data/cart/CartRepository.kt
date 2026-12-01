package com.example.project.data.cart

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.CartItemWithProduct

class CartRepository(context: Context) {

    private val cartDao = DatabaseHelper.getInstance(context).cartDao

    fun getCart(accountId: Int): List<CartItemWithProduct> =
        cartDao.getCartByAccount(accountId)

    fun addToCart(
        accountId: Int,
        productId: Int,
        quantity: Int = 1
    ): Boolean = cartDao.addOrIncrement(accountId, productId, quantity)

    fun updateQuantity(
        accountId: Int,
        productId: Int,
        quantity: Int
    ): Boolean = cartDao.updateQuantity(accountId, productId, quantity)

    fun setItemSelected(
        accountId: Int,
        productId: Int,
        isSelected: Boolean
    ): Boolean = cartDao.setItemSelected(accountId, productId, isSelected)

    fun setAllSelected(
        accountId: Int,
        isSelected: Boolean
    ): Int = cartDao.setAllSelected(accountId, isSelected)

    fun removeFromCart(
        accountId: Int,
        productId: Int
    ): Int = cartDao.removeItem(accountId, productId)

    fun clearCart(accountId: Int): Int = cartDao.clearCart(accountId)

    fun getTotalQuantity(accountId: Int): Int = cartDao.getTotalQuantity(accountId)
}
