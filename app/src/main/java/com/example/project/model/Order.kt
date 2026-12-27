package com.example.project.model

/**
 * Lifecycle states of a buyer order.
 */
object OrderStatus {
    const val PENDING = "PENDING"
    const val CONFIRMED = "CONFIRMED"
    const val SHIPPING = "SHIPPING"
    const val DELIVERED = "DELIVERED"
    const val CANCELLED = "CANCELLED"
    /** Set when an admin forces a refund during dispute arbitration. */
    const val REFUNDED = "REFUNDED"

    val all = setOf(PENDING, CONFIRMED, SHIPPING, DELIVERED, CANCELLED, REFUNDED)
}

/**
 * Escrow settlement states for funds collected on an order.
 */
object SettlementStatus {
    /** Funds are held by the platform until delivery is confirmed by the buyer without open disputes. */
    const val HELD = "HELD"

    /** Funds have been released into the vendor's withdrawable balance after buyer confirmation or dispute resolution. */
    const val RELEASED = "RELEASED"

    /** Funds were returned to the buyer via cancellation or admin-enforced refund. */
    const val REFUNDED = "REFUNDED"

    val all = setOf(HELD, RELEASED, REFUNDED)
}

/**
 * Payment methods supported during checkout.
 */
object PaymentMethod {
    const val COD = "COD"
    const val BANK_TRANSFER = "BANK_TRANSFER"
    const val E_WALLET = "E_WALLET"
}

/**
 * Represents a single-vendor order split from checkout, including voucher discounts,
 * platform commission breakdown, and escrow settlement status.
 */
data class Order(
    val id: Int = 0,
    val accountId: Int,
    /** Owning vendor's account ID for this order slice. */
    val vendorId: Int? = null,
    val orderCode: String,
    /** Sum of line items before any voucher discount is applied. */
    val subtotalAmount: Int = 0,
    /** Total discount applied to this order from a platform or shop voucher. */
    val discountAmount: Int = 0,
    /** Final payable amount (`subtotalAmount - discountAmount`). */
    val totalAmount: Int,
    val voucherCode: String = "",
    /** Commission rate locked at checkout time (e.g., 0.10 for 10%). */
    val platformCommissionRate: Double = 0.10,
    /** Commission fee retained by the platform from [totalAmount]. */
    val platformCommissionAmount: Int = 0,
    /** Net earnings credited to the vendor once settlement is released. */
    val vendorNetAmount: Int = 0,
    /** Escrow state from [SettlementStatus]. */
    val settlementStatus: String = SettlementStatus.HELD,
    val shippingAddress: String,
    val receiverName: String,
    val receiverPhone: String,
    val paymentMethod: String = PaymentMethod.COD,
    val status: String = OrderStatus.PENDING,
    val note: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/**
 * Snapshot of a purchased product line item stored at checkout time so historical
 * orders stay accurate even if the product is later edited or removed.
 */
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

/**
 * Composite model pairing an [Order] header with its purchased [OrderItem] rows.
 */
data class OrderWithItems(
    val order: Order,
    val items: List<OrderItem>
)

/**
 * Input payload submitted from the cart checkout dialog to place one or more vendor orders.
 */
data class CheckoutRequest(
    val accountId: Int,
    val shippingAddress: String,
    val receiverName: String,
    val receiverPhone: String,
    val paymentMethod: String = PaymentMethod.COD,
    val note: String = "",
    val selectedOnly: Boolean = true,
    val voucherCode: String = ""
)

/**
 * Outcome of attempting to place an order from the shopping cart.
 */
sealed class OrderPlacementResult {
    /**
     * Checkout succeeded. Multi-vendor carts produce multiple entries in [orders],
     * with [orderWithItems] referencing the first created order for backward compatibility.
     */
    data class Success(
        val orderWithItems: OrderWithItems,
        val orders: List<OrderWithItems> = listOf(orderWithItems)
    ) : OrderPlacementResult()
    data object EmptyCart : OrderPlacementResult()
    data object InvalidShippingInfo : OrderPlacementResult()
    data class InvalidVoucher(val reason: String) : OrderPlacementResult()
    data class InsufficientStock(
        val productId: Int,
        val productName: String,
        val requestedQuantity: Int,
        val availableStock: Int
    ) : OrderPlacementResult()
    data class Error(val message: String) : OrderPlacementResult()
}