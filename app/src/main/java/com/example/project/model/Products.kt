package com.example.project.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/**
 * Admin content-moderation states controlling whether a product is visible on the storefront.
 */
object ProductModerationStatus {
    /** Newly created by a vendor and awaiting admin review before appearing to buyers. */
    const val PENDING = "PENDING"

    /** Reviewed and approved by an admin; eligible to be displayed on the storefront. */
    const val APPROVED = "APPROVED"

    /** Rejected or taken down by an admin; hidden from buyers with a rejection reason in [Products.moderationNote]. */
    const val REJECTED = "REJECTED"

    val all = setOf(PENDING, APPROVED, REJECTED)
}

/**
 * Represents a catalog product listed by a vendor.
 *
 * @property vendorId Foreign key to the owning vendor's account ID (`null` for legacy unowned items).
 * @property moderationStatus Current admin review status from [ProductModerationStatus].
 * @property moderationNote Optional feedback provided by an admin when rejecting or taking down the listing.
 */
data class Products(
    val id: Int = 0,
    @StringRes val nameResource: Int = 0,
    @DrawableRes val imageResource: Int = 0,
    val Price: Int,
    val stockQuantity: Int,
    val description: String = "",
    val categoryId: Int? = null,
    val name: String = "",
    val nameResKey: String = "",
    val imageKey: String = "",
    val isLazMall: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val vendorId: Int? = null,
    val moderationStatus: String = ProductModerationStatus.APPROVED,
    val moderationNote: String = ""
)
