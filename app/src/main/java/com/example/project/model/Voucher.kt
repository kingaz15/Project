package com.example.project.model

/**
 * Determines whether a voucher applies across the whole platform or only to a specific vendor's items.
 */
object VoucherScope {
    /** Created by an admin and applicable to any order meeting the minimum spend. */
    const val PLATFORM = "PLATFORM"

    /** Created by a vendor and applicable only to orders belonging to that vendor. */
    const val VENDOR = "VENDOR"
}

/**
 * Supported discount calculation modes for [Voucher].
 */
object DiscountType {
    /** Percentage off the eligible order subtotal, optionally capped by [Voucher.maxDiscountAmount]. */
    const val PERCENT = "PERCENT"

    /** Flat currency amount subtracted from the eligible order subtotal. */
    const val FIXED = "FIXED"
}

/**
 * Promotional discount coupon issued either by the platform admin or by a specific vendor.
 */
data class Voucher(
    val id: Int = 0,
    val code: String,
    val title: String,
    val scope: String = VoucherScope.VENDOR,
    val vendorId: Int? = null,
    val discountType: String = DiscountType.FIXED,
    val discountValue: Int,
    val minOrderAmount: Int = 0,
    val maxDiscountAmount: Int = 0,
    val usageLimit: Int = 100,
    val usedCount: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = 0L
) {
    /**
     * Computes the actual discount amount for the given [subtotal], enforcing active status,
     * minimum spend, usage quota, maximum discount cap, and subtotal bounds.
     */
    fun calculateDiscount(subtotal: Int): Int {
        if (!isActive || subtotal <= 0 || subtotal < minOrderAmount) return 0
        if (usageLimit > 0 && usedCount >= usageLimit) return 0
        val raw = when (discountType) {
            DiscountType.PERCENT -> (subtotal.toLong() * discountValue.coerceIn(1, 100) / 100L).toInt()
            else -> discountValue.coerceAtLeast(0)
        }
        val capped = if (maxDiscountAmount > 0) minOf(raw, maxDiscountAmount) else raw
        return capped.coerceIn(0, subtotal)
    }
}
