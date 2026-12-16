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
        quantity: Int = 1,
        variantLabel: String = ""
    ): Boolean = cartDao.addOrIncrement(accountId, productId, quantity, variantLabel)

    /** Trả về id dòng giỏ hàng (> 0) hoặc -1 nếu thất bại. */
    fun addToCartReturningId(
        accountId: Int,
        productId: Int,
        quantity: Int = 1,
        variantLabel: String = ""
    ): Long = cartDao.addOrIncrementReturningId(accountId, productId, quantity, variantLabel)

    fun updateQuantity(
        accountId: Int,
        cartItemId: Int,
        quantity: Int
    ): Boolean = cartDao.updateQuantityById(accountId, cartItemId, quantity)

    fun setItemSelected(
        accountId: Int,
        cartItemId: Int,
        isSelected: Boolean
    ): Boolean = cartDao.setItemSelectedById(accountId, cartItemId, isSelected)

    fun setAllSelected(
        accountId: Int,
        isSelected: Boolean
    ): Int = cartDao.setAllSelected(accountId, isSelected)

    fun selectOnly(
        accountId: Int,
        cartItemId: Int
    ): Boolean = cartDao.selectOnly(accountId, cartItemId)

    fun removeFromCart(
        accountId: Int,
        cartItemId: Int
    ): Int = cartDao.removeItemById(accountId, cartItemId)

    fun clearCart(accountId: Int): Int = cartDao.clearCart(accountId)

    fun getTotalQuantity(accountId: Int): Int = cartDao.getTotalQuantity(accountId)
}