package com.example.project.model

/**
 * Processing states for a vendor payout/withdrawal request.
 */
object WithdrawalStatus {
    /** Submitted by a vendor and awaiting admin payout approval. */
    const val PENDING = "PENDING"

    /** Approved by an admin and deducted from the vendor's released balance. */
    const val APPROVED = "APPROVED"

    /** Rejected by an admin; reserved amount returns to the vendor's available balance. */
    const val REJECTED = "REJECTED"

    val all = setOf(PENDING, APPROVED, REJECTED)
}

/**
 * Represents a vendor's request to withdraw released earnings to their registered bank account.
 */
data class Withdrawal(
    val id: Int = 0,
    val vendorId: Int,
    val vendorShopName: String = "",
    val amount: Int,
    val bankInfo: String,
    val status: String = WithdrawalStatus.PENDING,
    val adminNote: String = "",
    val createdAt: Long = 0L,
    val processedAt: Long = 0L
)
