package com.example.project.data.dispute

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.Dispute

/**
 * Repository handling buyer complaint submissions, vendor/admin dispute queues,
 * and admin arbitration decisions (forced buyer refund vs. vendor release).
 */
class DisputeRepository(context: Context) {

    private val disputeDao = DatabaseHelper.getInstance(context).disputeDao

    fun createDispute(
        orderId: Int,
        buyerId: Int,
        reason: String,
        description: String
    ): Long = disputeDao.createDispute(orderId, buyerId, reason, description)

    fun getDisputesByBuyer(buyerId: Int): List<Dispute> =
        disputeDao.getDisputesByBuyer(buyerId)

    fun getDisputesByVendor(vendorId: Int): List<Dispute> =
        disputeDao.getDisputesByVendor(vendorId)

    fun getAllDisputes(statusFilter: String? = null): List<Dispute> =
        disputeDao.getAllDisputes(statusFilter)

    fun resolveDispute(
        disputeId: Int,
        forceRefundToBuyer: Boolean,
        adminNote: String
    ): Boolean = disputeDao.resolveDispute(disputeId, forceRefundToBuyer, adminNote)
}
