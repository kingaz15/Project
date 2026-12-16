package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Patterns
import com.example.project.data.account.PasswordHasher
import com.example.project.data.database.DbContract.AccountsTable
import com.example.project.data.database.DbContract.VendorProfilesTable
import com.example.project.data.database.getBooleanInt
import com.example.project.data.database.getDoubleOrNull
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.data.database.inTransaction
import com.example.project.model.Account
import com.example.project.model.AccountRole
import com.example.project.model.VendorApprovalStatus
import com.example.project.model.VendorProfile
import com.example.project.model.VendorWithAccount

/**
 * DAO managing vendor onboarding, shop profile editing, admin approval/suspension,
 * custom per-vendor commission rates, and approved-vendor lookups for storefront filtering.
 */
class VendorDao(private val dbHelper: SQLiteOpenHelper) {

    /**
     * Atomically creates a [AccountRole.VENDOR] account and its paired [VendorProfile] row.
     * Returns the new account ID or `-1L` if validation fails or username/email already exists.
     */
    fun registerVendorAccount(
        username: String,
        email: String,
        password: String,
        fullName: String,
        shopName: String,
        phone: String = "",
        address: String = "",
        description: String = "",
        bankAccountInfo: String = "",
        initialApprovalStatus: String = VendorApprovalStatus.PENDING
    ): Long {
        if (username.isBlank() || email.isBlank() || password.length < 8 ||
            fullName.isBlank() || shopName.isBlank()
        ) {
            return -1L
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return -1L
        }
        val status = if (initialApprovalStatus in VendorApprovalStatus.all) {
            initialApprovalStatus
        } else {
            VendorApprovalStatus.PENDING
        }

        return try {
            dbHelper.writableDatabase.inTransaction { db ->
                val salt = PasswordHasher.generateSalt()
                val hashedPassword = PasswordHasher.hashPassword(password, salt)
                val now = System.currentTimeMillis()

                val accountValues = ContentValues().apply {
                    put(AccountsTable.COL_USERNAME, username.trim())
                    put(AccountsTable.COL_EMAIL, email.trim())
                    put(AccountsTable.COL_PASSWORD_HASH, hashedPassword)
                    put(AccountsTable.COL_PASSWORD_SALT, salt)
                    put(AccountsTable.COL_FULL_NAME, fullName.trim())
                    put(AccountsTable.COL_PHONE, phone.trim())
                    put(AccountsTable.COL_DEFAULT_ADDRESS, address.trim())
                    put(AccountsTable.COL_ROLE, AccountRole.VENDOR)
                    put(AccountsTable.COL_IS_ACTIVE, 1)
                    put(AccountsTable.COL_CREATED_AT, now)
                }

                val accountId = db.insert(AccountsTable.TABLE, null, accountValues)
                if (accountId <= 0L) return@inTransaction -1L

                val profileValues = ContentValues().apply {
                    put(VendorProfilesTable.COL_ACCOUNT_ID, accountId.toInt())
                    put(VendorProfilesTable.COL_SHOP_NAME, shopName.trim())
                    put(VendorProfilesTable.COL_DESCRIPTION, description.trim())
                    put(VendorProfilesTable.COL_ADDRESS, address.trim())
                    put(VendorProfilesTable.COL_PHONE, phone.trim())
                    put(VendorProfilesTable.COL_BANK_ACCOUNT_INFO, bankAccountInfo.trim())
                    put(VendorProfilesTable.COL_APPROVAL_STATUS, status)
                    put(VendorProfilesTable.COL_REJECTION_REASON, "")
                    put(VendorProfilesTable.COL_CREATED_AT, now)
                    put(VendorProfilesTable.COL_UPDATED_AT, now)
                }
                val profileId = db.insert(VendorProfilesTable.TABLE, null, profileValues)
                if (profileId <= 0L) throw IllegalStateException("Failed to create vendor profile")

                accountId
            }
        } catch (_: SQLiteConstraintException) {
            -1L
        } catch (_: Exception) {
            -1L
        }
    }

    /** Fetches the shop profile associated with a vendor [accountId], or `null` if not found. */
    fun getVendorProfileByAccountId(accountId: Int): VendorProfile? {
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM ${VendorProfilesTable.TABLE}
            WHERE ${VendorProfilesTable.COL_ACCOUNT_ID} = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(accountId.toString())
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toVendorProfile() else null
        }
    }

    /**
     * Loads all vendor profiles joined with their user accounts, prioritizing PENDING shops
     * first so admins immediately see new registration requests.
     */
    fun getAllVendorsWithAccounts(statusFilter: String? = null): List<VendorWithAccount> {
        val result = mutableListOf<VendorWithAccount>()
        val args = mutableListOf<String>()
        val whereStatus = if (!statusFilter.isNullOrBlank()) {
            args.add(statusFilter)
            "AND vp.${VendorProfilesTable.COL_APPROVAL_STATUS} = ?"
        } else {
            ""
        }

        dbHelper.readableDatabase.rawQuery(
            """
            SELECT vp.${VendorProfilesTable.COL_ID} AS vp_id,
                   vp.${VendorProfilesTable.COL_ACCOUNT_ID} AS vp_accountId,
                   vp.${VendorProfilesTable.COL_SHOP_NAME} AS vp_shopName,
                   vp.${VendorProfilesTable.COL_DESCRIPTION} AS vp_description,
                   vp.${VendorProfilesTable.COL_ADDRESS} AS vp_address,
                   vp.${VendorProfilesTable.COL_PHONE} AS vp_phone,
                   vp.${VendorProfilesTable.COL_BANK_ACCOUNT_INFO} AS vp_bankAccountInfo,
                   vp.${VendorProfilesTable.COL_APPROVAL_STATUS} AS vp_approvalStatus,
                   vp.${VendorProfilesTable.COL_REJECTION_REASON} AS vp_rejectionReason,
                   vp.${VendorProfilesTable.COL_COMMISSION_RATE} AS vp_commissionRate,
                   vp.${VendorProfilesTable.COL_CREATED_AT} AS vp_createdAt,
                   vp.${VendorProfilesTable.COL_UPDATED_AT} AS vp_updatedAt,
                   a.${AccountsTable.COL_ID} AS a_id,
                   a.${AccountsTable.COL_USERNAME} AS a_username,
                   a.${AccountsTable.COL_EMAIL} AS a_email,
                   a.${AccountsTable.COL_FULL_NAME} AS a_fullName,
                   a.${AccountsTable.COL_ROLE} AS a_role,
                   a.${AccountsTable.COL_PHONE} AS a_phone,
                   a.${AccountsTable.COL_DEFAULT_ADDRESS} AS a_defaultAddress,
                   a.${AccountsTable.COL_IS_ACTIVE} AS a_isActive,
                   a.${AccountsTable.COL_CREATED_AT} AS a_createdAt
            FROM ${VendorProfilesTable.TABLE} vp
            INNER JOIN ${AccountsTable.TABLE} a
                ON a.${AccountsTable.COL_ID} = vp.${VendorProfilesTable.COL_ACCOUNT_ID}
            WHERE a.${AccountsTable.COL_ROLE} = '${AccountRole.VENDOR}'
            $whereStatus
            ORDER BY CASE vp.${VendorProfilesTable.COL_APPROVAL_STATUS}
                WHEN '${VendorApprovalStatus.PENDING}' THEN 0
                WHEN '${VendorApprovalStatus.APPROVED}' THEN 1
                WHEN '${VendorApprovalStatus.SUSPENDED}' THEN 2
                ELSE 3
            END, vp.${VendorProfilesTable.COL_CREATED_AT} DESC
            """.trimIndent(),
            args.toTypedArray()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val profile = VendorProfile(
                    id = cursor.getIntOrDefault("vp_id"),
                    accountId = cursor.getIntOrDefault("vp_accountId"),
                    shopName = cursor.getStringOrEmpty("vp_shopName"),
                    description = cursor.getStringOrEmpty("vp_description"),
                    address = cursor.getStringOrEmpty("vp_address"),
                    phone = cursor.getStringOrEmpty("vp_phone"),
                    bankAccountInfo = cursor.getStringOrEmpty("vp_bankAccountInfo"),
                    approvalStatus = cursor.getStringOrEmpty("vp_approvalStatus"),
                    rejectionReason = cursor.getStringOrEmpty("vp_rejectionReason"),
                    commissionRate = cursor.getDoubleOrNull("vp_commissionRate"),
                    createdAt = cursor.getLongOrDefault("vp_createdAt"),
                    updatedAt = cursor.getLongOrDefault("vp_updatedAt")
                )
                val account = Account(
                    id = cursor.getIntOrDefault("a_id"),
                    username = cursor.getStringOrEmpty("a_username"),
                    email = cursor.getStringOrEmpty("a_email"),
                    fullName = cursor.getStringOrEmpty("a_fullName"),
                    role = cursor.getStringOrEmpty("a_role"),
                    phone = cursor.getStringOrEmpty("a_phone"),
                    defaultAddress = cursor.getStringOrEmpty("a_defaultAddress"),
                    isActive = cursor.getBooleanInt("a_isActive", default = true),
                    createdAt = cursor.getLongOrDefault("a_createdAt")
                )
                result.add(VendorWithAccount(profile = profile, account = account))
            }
        }
        return result
    }

    /** Updates mutable shop details (name, description, contact, payout bank info) edited by the vendor. */
    fun updateVendorProfile(profile: VendorProfile): Boolean {
        if (profile.shopName.isBlank()) return false
        val values = ContentValues().apply {
            put(VendorProfilesTable.COL_SHOP_NAME, profile.shopName.trim())
            put(VendorProfilesTable.COL_DESCRIPTION, profile.description.trim())
            put(VendorProfilesTable.COL_ADDRESS, profile.address.trim())
            put(VendorProfilesTable.COL_PHONE, profile.phone.trim())
            put(VendorProfilesTable.COL_BANK_ACCOUNT_INFO, profile.bankAccountInfo.trim())
            put(VendorProfilesTable.COL_UPDATED_AT, System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.update(
            VendorProfilesTable.TABLE,
            values,
            "${VendorProfilesTable.COL_ACCOUNT_ID} = ?",
            arrayOf(profile.accountId.toString())
        ) > 0
    }

    /** Updates a vendor's governance approval state (APPROVED, REJECTED, or SUSPENDED) with an optional reason. */
    fun updateApprovalStatus(
        accountId: Int,
        status: String,
        reason: String = ""
    ): Boolean {
        if (status !in VendorApprovalStatus.all) return false
        val values = ContentValues().apply {
            put(VendorProfilesTable.COL_APPROVAL_STATUS, status)
            put(VendorProfilesTable.COL_REJECTION_REASON, reason.trim())
            put(VendorProfilesTable.COL_UPDATED_AT, System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.update(
            VendorProfilesTable.TABLE,
            values,
            "${VendorProfilesTable.COL_ACCOUNT_ID} = ?",
            arrayOf(accountId.toString())
        ) > 0
    }

    /** Sets a custom commission override for a vendor, or clears it (`null`) to inherit the platform default. */
    fun updateVendorCommissionRate(accountId: Int, commissionRate: Double?): Boolean {
        val values = ContentValues().apply {
            if (commissionRate == null) {
                putNull(VendorProfilesTable.COL_COMMISSION_RATE)
            } else {
                put(VendorProfilesTable.COL_COMMISSION_RATE, commissionRate.coerceIn(0.0, 0.5))
            }
            put(VendorProfilesTable.COL_UPDATED_AT, System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.update(
            VendorProfilesTable.TABLE,
            values,
            "${VendorProfilesTable.COL_ACCOUNT_ID} = ?",
            arrayOf(accountId.toString())
        ) > 0
    }

    /** Returns account IDs of active, admin-approved vendors eligible for catalog ownership and storefront display. */
    fun getApprovedVendorAccountIds(): List<Int> {
        val ids = mutableListOf<Int>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT vp.${VendorProfilesTable.COL_ACCOUNT_ID}
            FROM ${VendorProfilesTable.TABLE} vp
            INNER JOIN ${AccountsTable.TABLE} a
                ON a.${AccountsTable.COL_ID} = vp.${VendorProfilesTable.COL_ACCOUNT_ID}
            WHERE vp.${VendorProfilesTable.COL_APPROVAL_STATUS} = ?
              AND a.${AccountsTable.COL_IS_ACTIVE} = 1
            ORDER BY vp.${VendorProfilesTable.COL_ID} ASC
            """.trimIndent(),
            arrayOf(VendorApprovalStatus.APPROVED)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                ids.add(cursor.getInt(0))
            }
        }
        return ids
    }

    fun getShopNamesMap(): Map<Int, String> {
        val map = mutableMapOf<Int, String>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT ${VendorProfilesTable.COL_ACCOUNT_ID}, ${VendorProfilesTable.COL_SHOP_NAME} FROM ${VendorProfilesTable.TABLE}",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                map[cursor.getInt(0)] = cursor.getString(1)
            }
        }
        return map
    }

    companion object {
        /** Resolves the effective commission rate for [vendorId]: custom vendor override if set, else global default. */
        internal fun getEffectiveCommissionRate(db: SQLiteDatabase, vendorId: Int?): Double {
            if (vendorId != null) {
                db.rawQuery(
                    """
                    SELECT ${VendorProfilesTable.COL_COMMISSION_RATE}
                    FROM ${VendorProfilesTable.TABLE}
                    WHERE ${VendorProfilesTable.COL_ACCOUNT_ID} = ?
                    LIMIT 1
                    """.trimIndent(),
                    arrayOf(vendorId.toString())
                ).use { cursor ->
                    if (cursor.moveToFirst() && !cursor.isNull(0)) {
                        return cursor.getDouble(0).coerceIn(0.0, 0.5)
                    }
                }
            }
            return PlatformSettingsDao.getDefaultCommissionRate(db)
        }
    }

    private fun Cursor.toVendorProfile(): VendorProfile {
        return VendorProfile(
            id = getIntOrDefault(VendorProfilesTable.COL_ID),
            accountId = getIntOrDefault(VendorProfilesTable.COL_ACCOUNT_ID),
            shopName = getStringOrEmpty(VendorProfilesTable.COL_SHOP_NAME),
            description = getStringOrEmpty(VendorProfilesTable.COL_DESCRIPTION),
            address = getStringOrEmpty(VendorProfilesTable.COL_ADDRESS),
            phone = getStringOrEmpty(VendorProfilesTable.COL_PHONE),
            bankAccountInfo = getStringOrEmpty(VendorProfilesTable.COL_BANK_ACCOUNT_INFO),
            approvalStatus = getStringOrEmpty(VendorProfilesTable.COL_APPROVAL_STATUS),
            rejectionReason = getStringOrEmpty(VendorProfilesTable.COL_REJECTION_REASON),
            commissionRate = getDoubleOrNull(VendorProfilesTable.COL_COMMISSION_RATE),
            createdAt = getLongOrDefault(VendorProfilesTable.COL_CREATED_AT),
            updatedAt = getLongOrDefault(VendorProfilesTable.COL_UPDATED_AT)
        )
    }
}
