//WishlistRepository.kt
package com.example.project.data.wishlist

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.WishlistItemWithProduct

class WishlistRepository(context: Context) {

    private val wishlistDao = DatabaseHelper.getInstance(context).wishlistDao

    fun getWishlist(accountId: Int): List<WishlistItemWithProduct> =
        wishlistDao.getWishlistByAccount(accountId)

    fun addToWishlist(accountId: Int, productId: Int): Long =
        wishlistDao.addToWishlist(accountId, productId)

    fun removeFromWishlist(accountId: Int, productId: Int): Int =
        wishlistDao.removeFromWishlist(accountId, productId)

    fun toggleWishlist(accountId: Int, productId: Int): Boolean =
        wishlistDao.toggleWishlist(accountId, productId)

    fun isInWishlist(accountId: Int, productId: Int): Boolean =
        wishlistDao.isInWishlist(accountId, productId)

    fun clearWishlist(accountId: Int): Int = wishlistDao.clearWishlist(accountId)
}
