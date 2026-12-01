package com.example.project.data.order

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.CheckoutRequest
import com.example.project.model.Order
import com.example.project.model.OrderPlacementResult
import com.example.project.model.OrderWithItems

class OrderRepository(context: Context) {

    private val orderDao = DatabaseHelper.getInstance(context).orderDao

    fun placeOrderFromCart(request: CheckoutRequest): OrderPlacementResult =
        orderDao.placeOrderFromCart(request)

    fun placeDirectOrder(
        request: CheckoutRequest,
        productId: Int,
        quantity: Int
    ): OrderPlacementResult = orderDao.placeDirectOrder(request, productId, quantity)

    fun getOrdersByAccount(
        accountId: Int,
        limit: Int = 50,
        offset: Int = 0
    ): List<Order> = orderDao.getOrdersByAccount(accountId, limit, offset)

    fun getAllOrders(
        status: String? = null,
        limit: Int = 50,
        offset: Int = 0
    ): List<Order> = orderDao.getAllOrders(status, limit, offset)

    fun getOrderDetail(orderId: Int): OrderWithItems? =
        orderDao.getOrderDetail(orderId)

    fun updateOrderStatus(orderId: Int, newStatus: String): Boolean =
        orderDao.updateOrderStatus(orderId, newStatus)
}
