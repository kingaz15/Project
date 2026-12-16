package com.example.project.data.support

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.SupportMessage
import com.example.project.model.SupportThreadSummary

/**
 * Repository managing buyer–vendor customer support conversations, message sending,
 * and unread badge clearing.
 */
class SupportRepository(context: Context) {

    private val supportDao = DatabaseHelper.getInstance(context).supportMessageDao

    fun sendMessage(
        vendorId: Int,
        buyerId: Int,
        orderId: Int?,
        senderId: Int,
        senderRole: String,
        content: String
    ): Long = supportDao.sendMessage(vendorId, buyerId, orderId, senderId, senderRole, content)

    fun getMessages(vendorId: Int, buyerId: Int): List<SupportMessage> =
        supportDao.getMessages(vendorId, buyerId)

    fun getThreadsForVendor(vendorId: Int): List<SupportThreadSummary> =
        supportDao.getThreadsForVendor(vendorId)

    fun getThreadsForBuyer(buyerId: Int): List<SupportThreadSummary> =
        supportDao.getThreadsForBuyer(buyerId)

    fun markThreadAsRead(vendorId: Int, buyerId: Int, readerAccountId: Int) =
        supportDao.markThreadAsRead(vendorId, buyerId, readerAccountId)
}
