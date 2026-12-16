package com.example.project.model

/**
 * Approval states controlling whether a vendor's shop is permitted to sell on the marketplace.
 */
object VendorApprovalStatus {
    /** Newly registered vendor awaiting admin approval. */
    const val PENDING = "PENDING"

    /** Approved vendor allowed to list products and receive orders. */
    const val APPROVED = "APPROVED"

    /** Registration declined by an admin. */
    const val REJECTED = "REJECTED"

    /** Temporarily suspended by an admin; shop products are hidden from buyers. */
    const val SUSPENDED = "SUSPENDED"

    val all = setOf(PENDING, APPROVED, REJECTED, SUSPENDED)
}

/**
 * Storefront profile, payout bank details, and governance settings for a vendor account.
 *
 * @property commissionRate Optional vendor-specific commission override; falls back to the platform default when `null`.
 */
data class VendorProfile(
    val id: Int = 0,
    val accountId: Int,
    val shopName: String,
    val description: String = "",
    val address: String = "",
    val phone: String = "",
    val bankAccountInfo: String = "",
    val approvalStatus: String = VendorApprovalStatus.PENDING,
    val rejectionReason: String = "",
    val commissionRate: Double? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/**
 * Joined view combining a [VendorProfile] with its underlying [Account] for admin governance screens.
 */
data class VendorWithAccount(
    val profile: VendorProfile,
    val account: Account
)
