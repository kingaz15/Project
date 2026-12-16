package com.example.project.model

/**
 * Single customer-support chat message exchanged between a buyer and a vendor shop,
 * optionally scoped to a specific order.
 */
data class SupportMessage(
    val id: Int = 0,
    val vendorId: Int,
    val buyerId: Int,
    val orderId: Int? = null,
    val senderId: Int,
    val senderRole: String,
    val senderName: String = "",
    val content: String,
    val isRead: Boolean = false,
    val createdAt: Long = 0L
)

/**
 * Aggregated inbox preview representing a buyer–vendor conversation thread and unread badge count.
 */
data class SupportThreadSummary(
    val vendorId: Int,
    val vendorShopName: String,
    val buyerId: Int,
    val buyerName: String,
    val orderId: Int? = null,
    val lastMessage: String,
    val lastTimestamp: Long,
    val unreadCount: Int = 0
)
