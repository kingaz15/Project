package com.example.project.data.order

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.CheckoutRequest
import com.example.project.model.Order
import com.example.project.model.OrderPlacementResult
import com.example.project.model.OrderWithItems

/**
 * Repository exposing multi-vendor cart checkout, buyer order history, vendor order fulfillment,
 * and order status transitions backed by `OrderDao`.
 */
class OrderRepository(context: Context) {

    private val orderDao = DatabaseHelper.getInstance(context).orderDao

    /** Đặt hàng từ các dòng giỏ đã chọn; variantLabel của từng dòng được chép sang OrderItems. */
    fun placeOrderFromCart(request: CheckoutRequest): OrderPlacementResult =
        orderDao.placeOrderFromCart(request)

    fun placeDirectOrder(
        request: CheckoutRequest,
        productId: Int,
        quantity: Int,
        variantLabel: String = ""
    ): OrderPlacementResult = orderDao.placeDirectOrder(request, productId, quantity, variantLabel)

    fun getOrdersByAccount(
        accountId: Int,
        limit: Int = 50,
        offset: Int = 0
    ): List<Order> = orderDao.getOrdersByAccount(accountId, limit, offset)

    fun getOrdersWithItemsByAccount(accountId: Int): List<OrderWithItems> =
        orderDao.getOrdersWithItemsByAccount(accountId)

    fun getOrdersByVendor(
        vendorId: Int,
        status: String? = null,
        limit: Int = 100,
        offset: Int = 0
    ): List<Order> = orderDao.getOrdersByVendor(vendorId, status, limit, offset)

    fun getOrdersWithItemsByVendor(vendorId: Int): List<OrderWithItems> =
        orderDao.getOrdersWithItemsByVendor(vendorId)

    fun getAllOrders(
        status: String? = null,
        limit: Int = 100,
        offset: Int = 0
    ): List<Order> = orderDao.getAllOrders(status, limit, offset)

    fun getOrderDetail(orderId: Int): OrderWithItems? =
        orderDao.getOrderDetail(orderId)

    fun updateOrderStatus(orderId: Int, newStatus: String): Boolean =
        orderDao.updateOrderStatus(orderId, newStatus)

    /** Confirms receipt by [buyerId] and releases escrow funds so the vendor can withdraw. */
    fun confirmOrderReceived(orderId: Int, buyerId: Int): Boolean =
        orderDao.confirmOrderReceived(orderId, buyerId)
}