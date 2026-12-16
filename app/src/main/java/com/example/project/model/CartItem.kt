package com.example.project.model

data class CartItem(
    val id: Int = 0,
    val accountId: Int,
    val productId: Int,
    val quantity: Int = 1,
    val isSelected: Boolean = true,
    val updatedAt: Long = 0L,
    /** Phân loại đã chọn, ví dụ "Size: M, Color: Black". Rỗng nếu sản phẩm không có phân loại. */
    val variantLabel: String = ""
)

data class CartItemWithProduct(
    val cartItem: CartItem,
    val product: Products
) {
    val lineTotal: Int
        get() = product.Price * cartItem.quantity

    val variantLabel: String
        get() = cartItem.variantLabel
}