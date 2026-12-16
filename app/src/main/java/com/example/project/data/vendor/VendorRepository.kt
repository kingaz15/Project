package com.example.project.data.vendor

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.VendorProfile
import com.example.project.model.VendorWithAccount

/**
 * Repository managing vendor shop profiles, admin approval/suspension actions,
 * per-vendor commission overrides, and shop-name lookup maps.
 */
class VendorRepository(context: Context) {

    private val vendorDao = DatabaseHelper.getInstance(context).vendorDao

    fun getVendorProfileByAccountId(accountId: Int): VendorProfile? =
        vendorDao.getVendorProfileByAccountId(accountId)

    fun getAllVendorsWithAccounts(statusFilter: String? = null): List<VendorWithAccount> =
        vendorDao.getAllVendorsWithAccounts(statusFilter)

    fun updateVendorProfile(profile: VendorProfile): Boolean =
        vendorDao.updateVendorProfile(profile)

    fun updateApprovalStatus(accountId: Int, status: String, reason: String = ""): Boolean =
        vendorDao.updateApprovalStatus(accountId, status, reason)

    fun updateVendorCommissionRate(accountId: Int, commissionRate: Double?): Boolean =
        vendorDao.updateVendorCommissionRate(accountId, commissionRate)

    fun getShopNamesMap(): Map<Int, String> = vendorDao.getShopNamesMap()
}
