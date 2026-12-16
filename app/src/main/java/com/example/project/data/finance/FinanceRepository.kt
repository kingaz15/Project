package com.example.project.data.finance

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.PlatformFinanceSummary
import com.example.project.model.VendorFinanceSummary
import com.example.project.model.Withdrawal

/**
 * Repository aggregating vendor/platform financial ledgers, withdrawal requests,
 * admin payout processing, and global default commission settings.
 */
class FinanceRepository(context: Context) {

    private val dbHelper = DatabaseHelper.getInstance(context)
    private val withdrawalDao = dbHelper.withdrawalDao
    private val settingsDao = dbHelper.platformSettingsDao

    fun requestWithdrawal(vendorId: Int, amount: Int, bankInfo: String): Long =
        withdrawalDao.requestWithdrawal(vendorId, amount, bankInfo)

    fun getWithdrawalsByVendor(vendorId: Int): List<Withdrawal> =
        withdrawalDao.getWithdrawalsByVendor(vendorId)

    fun getAllWithdrawals(statusFilter: String? = null): List<Withdrawal> =
        withdrawalDao.getAllWithdrawals(statusFilter)

    fun processWithdrawal(withdrawalId: Int, approve: Boolean, adminNote: String = ""): Boolean =
        withdrawalDao.processWithdrawal(withdrawalId, approve, adminNote)

    fun getVendorFinanceSummary(vendorId: Int): VendorFinanceSummary =
        withdrawalDao.getVendorFinanceSummary(vendorId)

    fun getPlatformFinanceSummary(): PlatformFinanceSummary =
        withdrawalDao.getPlatformFinanceSummary()

    fun getDefaultCommissionRate(): Double = settingsDao.getDefaultCommissionRate()

    fun setDefaultCommissionRate(rate: Double): Boolean = settingsDao.setDefaultCommissionRate(rate)
}
