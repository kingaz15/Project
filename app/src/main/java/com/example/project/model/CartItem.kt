package com.example.project.model

import com.example.project.ui.utils.effectiveUnitPrice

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
    /** Đơn giá đã gồm phụ phí/hệ số của phân loại (cùng công thức với OrderDao). */
    val unitPrice: Int
        get() = product.effectiveUnitPrice(cartItem.variantLabel)

    /** Giữ kiểu Int cho code cũ. Dùng [lineTotalLong] khi cộng dồn nhiều dòng. */
    val lineTotal: Int
        get() = unitPrice * cartItem.quantity

    val lineTotalLong: Long
        get() = unitPrice.toLong() * cartItem.quantity

    val variantLabel: String
        get() = cartItem.variantLabel
}