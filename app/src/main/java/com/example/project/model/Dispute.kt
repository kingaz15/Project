package com.example.project.model

/**
 * Predefined complaint categories a buyer can select when opening an order dispute.
 */
object DisputeReason {
    const val DEFECTIVE_ITEM = "DEFECTIVE_ITEM"
    const val NOT_RECEIVED = "NOT_RECEIVED"
    const val WRONG_ITEM = "WRONG_ITEM"
    const val OTHER = "OTHER"

    val all = listOf(DEFECTIVE_ITEM, NOT_RECEIVED, WRONG_ITEM, OTHER)
}

/**
 * Arbitration outcomes for a buyer–vendor [Dispute].
 */
object DisputeStatus {
    /** Active dispute awaiting admin arbitration; blocks escrow release on the order. */
    const val OPEN = "OPEN"

    /** Admin ruled in favor of the buyer and forced a full refund with stock restoration. */
    const val REFUNDED_TO_BUYER = "REFUNDED_TO_BUYER"

    /** Admin ruled in favor of the vendor; delivered orders can now release escrow funds. */
    const val REJECTED_KEEP_VENDOR = "REJECTED_KEEP_VENDOR"

    val all = setOf(OPEN, REFUNDED_TO_BUYER, REJECTED_KEEP_VENDOR)
}

/**
 * Formal complaint filed by a buyer against a vendor order for platform admin arbitration.
 */
data class Dispute(
    val id: Int = 0,
    val orderId: Int,
    val orderCode: String = "",
    val orderTotalAmount: Int = 0,
    val buyerId: Int,
    val buyerName: String = "",
    val vendorId: Int? = null,
    val vendorShopName: String = "",
    val reason: String,
    val description: String,
    val status: String = DisputeStatus.OPEN,
    val adminDecisionNote: String = "",
    val createdAt: Long = 0L,
    val resolvedAt: Long = 0L
)
