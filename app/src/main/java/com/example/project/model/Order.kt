package com.example.project.model

object OrderStatus {
    const val PENDING = "PENDING"
    const val CONFIRMED = "CONFIRMED"
    const val SHIPPING = "SHIPPING"
    const val DELIVERED = "DELIVERED"
    const val CANCELLED = "CANCELLED"

    val all = setOf(PENDING, CONFIRMED, SHIPPING, DELIVERED, CANCELLED)
}

object PaymentMethod {
    const val COD = "COD"
    const val BANK_TRANSFER = "BANK_TRANSFER"
    const val E_WALLET = "E_WALLET"
}

data class Order(
    val id: Int = 0,
    val accountId: Int,
    val orderCode: String,
    val totalAmount: Int,
    val shippingAddress: String,
    val receiverName: String,
    val receiverPhone: String,
    val paymentMethod: String = PaymentMethod.COD,
    val status: String = OrderStatus.PENDING,
    val note: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class OrderItem(
    val id: Int = 0,
    val orderId: Int,
    val productId: Int?,
    val productNameSnapshot: String,
    val imageKeySnapshot: String = "",
    val unitPriceSnapshot: Int,
    val quantity: Int,
    /** Phân loại đã chọn lúc đặt hàng, ví dụ "Size: M, Color: Black". Rỗng nếu không có. */
    val variantLabel: String = ""
) {
    val lineTotal: Int
        get() = unitPriceSnapshot * quantity
}

data class OrderWithItems(
    val order: Order,
    val items: List<OrderItem>
)

data class CheckoutRequest(
    val accountId: Int,
    val shippingAddress: String,
    val receiverName: String,
    val receiverPhone: String,
    val paymentMethod: String = PaymentMethod.COD,
    val note: String = "",
    val selectedOnly: Boolean = true
)

sealed class OrderPlacementResult {
    data class Success(val orderWithItems: OrderWithItems) : OrderPlacementResult()
    data object EmptyCart : OrderPlacementResult()
    data object InvalidShippingInfo : OrderPlacementResult()
    data class InsufficientStock(
        val productId: Int,
        val productName: String,
        val requestedQuantity: Int,
        val availableStock: Int
    ) : OrderPlacementResult()
    data class Error(val message: String) : OrderPlacementResult()
}