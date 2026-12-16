//WishlistItem.kt
package com.example.project.model

data class WishlistItem(
    val id: Int = 0,
    val accountId: Int,
    val productId: Int,
    val createdAt: Long = 0L
)

data class WishlistItemWithProduct(
    val wishlistItem: WishlistItem,
    val product: Products
)
