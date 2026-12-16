package com.example.project.model

/**
 * Aggregated financial metrics displayed in a vendor's revenue & withdrawal dashboard.
 *
 * @property heldBalance Net vendor earnings currently locked in platform escrow (undelivered or disputed orders).
 * @property releasedEarnings Cumulative net earnings released after successful delivery.
 * @property availableBalance Withdrawable balance (`releasedEarnings - withdrawnApproved - withdrawnPending`).
 */
data class VendorFinanceSummary(
    val grossSales: Long = 0L,
    val platformCommission: Long = 0L,
    val heldBalance: Long = 0L,
    val releasedEarnings: Long = 0L,
    val withdrawnApproved: Long = 0L,
    val withdrawnPending: Long = 0L,
    val availableBalance: Long = 0L,
    val refundedAmount: Long = 0L,
    val totalOrders: Int = 0,
    val deliveredOrders: Int = 0
)

/**
 * Marketplace-wide cash-flow, commission, and governance KPIs displayed on the Admin Finance tab.
 */
data class PlatformFinanceSummary(
    val totalGmv: Long = 0L,
    val totalCommissionEarned: Long = 0L,
    val totalHeldEscrow: Long = 0L,
    val totalVendorPayoutsApproved: Long = 0L,
    val totalPendingWithdrawals: Long = 0L,
    val totalRefundedAmount: Long = 0L,
    val defaultCommissionRate: Double = 0.10,
    val totalOrders: Int = 0,
    val totalVendors: Int = 0,
    val pendingVendors: Int = 0,
    val totalAccounts: Int = 0,
    val openDisputes: Int = 0
)
