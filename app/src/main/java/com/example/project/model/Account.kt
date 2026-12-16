package com.example.project.model

/**
 * Supported user roles in the marketplace platform.
 */
object AccountRole {
    /** Standard buyer account that browses products, places orders, and files disputes. */
    const val USER = "USER"

    /** Seller account that manages a shop profile, inventory, orders, vouchers, and support chat. */
    const val VENDOR = "VENDOR"

    /** Platform administrator that governs vendors, product moderation, cash flow, disputes, and accounts. */
    const val ADMIN = "ADMIN"

    val all = setOf(USER, VENDOR, ADMIN)
}

/**
 * Represents a registered user account across all roles (buyer, vendor, or admin).
 *
 * @property isActive When `false`, the account is locked by an admin and blocked from signing in.
 */
data class Account(
    val id: Int = 0,
    val username: String,
    val email: String,
    val fullName: String,
    val role: String = AccountRole.USER,
    val phone: String = "",
    val defaultAddress: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = 0L
)
