//VoucherRepository
package com.example.project.data.voucher

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.Voucher

/**
 * Repository for creating, toggling, deleting, and querying platform-wide and vendor-specific vouchers.
 */
class VoucherRepository(context: Context) {

    private val voucherDao = DatabaseHelper.getInstance(context).voucherDao

    fun createVoucher(voucher: Voucher): Long = voucherDao.createVoucher(voucher)

    fun setVoucherActive(voucherId: Int, isActive: Boolean): Boolean =
        voucherDao.setVoucherActive(voucherId, isActive)

    fun deleteVoucher(voucherId: Int): Boolean = voucherDao.deleteVoucher(voucherId)

    fun getPlatformVouchers(activeOnly: Boolean = false): List<Voucher> =
        voucherDao.getPlatformVouchers(activeOnly)

    fun getVendorVouchers(vendorId: Int, activeOnly: Boolean = false): List<Voucher> =
        voucherDao.getVendorVouchers(vendorId, activeOnly)

    fun getAvailableVouchersForVendors(vendorIds: Set<Int>): List<Voucher> =
        voucherDao.getAvailableVouchersForVendors(vendorIds)

    fun getVoucherByCode(code: String): Voucher? = voucherDao.getVoucherByCode(code)
}
