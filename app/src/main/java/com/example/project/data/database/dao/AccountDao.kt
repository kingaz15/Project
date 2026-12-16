package com.example.project.data.database.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteOpenHelper
import android.util.Patterns
import com.example.project.data.account.PasswordHasher
import com.example.project.data.database.DbContract.AccountsTable
import com.example.project.data.database.getBooleanInt
import com.example.project.data.database.getIntOrDefault
import com.example.project.data.database.getLongOrDefault
import com.example.project.data.database.getStringOrEmpty
import com.example.project.model.Account
import com.example.project.model.AccountRole

/**
 * DAO handling account authentication, registration, role changes, fraud-lock enforcement,
 * and admin-triggered password resets.
 */
class AccountDao(private val dbHelper: SQLiteOpenHelper) {

    fun registerAccount(
        username: String,
        email: String,
        password: String,
        fullName: String,
        phone: String = "",
        defaultAddress: String = ""
    ): Long {
        if (username.isBlank() || email.isBlank() || password.isBlank() || fullName.isBlank()) {
            return -1
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return -1
        }
        if (password.length < 8) {
            return -1
        }

        val db = dbHelper.writableDatabase
        val salt = PasswordHasher.generateSalt()
        val hashedPassword = PasswordHasher.hashPassword(password, salt)
        val now = System.currentTimeMillis()

        val values = ContentValues().apply {
            put(AccountsTable.COL_USERNAME, username.trim())
            put(AccountsTable.COL_EMAIL, email.trim())
            put(AccountsTable.COL_PASSWORD_HASH, hashedPassword)
            put(AccountsTable.COL_PASSWORD_SALT, salt)
            put(AccountsTable.COL_FULL_NAME, fullName.trim())
            put(AccountsTable.COL_PHONE, phone.trim())
            put(AccountsTable.COL_DEFAULT_ADDRESS, defaultAddress.trim())
            put(AccountsTable.COL_ROLE, AccountRole.USER)
            put(AccountsTable.COL_IS_ACTIVE, 1)
            put(AccountsTable.COL_CREATED_AT, now)
        }

        return try {
            db.insert(AccountsTable.TABLE, null, values)
        } catch (_: SQLiteConstraintException) {
            -1
        }
    }

    fun loginAccount(
        usernameOrEmail: String,
        password: String
    ): Account? {
        if (usernameOrEmail.isBlank() || password.isEmpty()) {
            return null
        }

        val db = dbHelper.readableDatabase
        val queryArg = usernameOrEmail.trim()

        db.rawQuery(
            """
            SELECT *
            FROM ${AccountsTable.TABLE}
            WHERE (${AccountsTable.COL_USERNAME} = ? COLLATE NOCASE
               OR ${AccountsTable.COL_EMAIL} = ? COLLATE NOCASE)
              AND ${AccountsTable.COL_IS_ACTIVE} = 1
            """.trimIndent(),
            arrayOf(queryArg, queryArg)
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null

            val passwordHash = cursor.getStringOrEmpty(AccountsTable.COL_PASSWORD_HASH)
            val passwordSalt = cursor.getStringOrEmpty(AccountsTable.COL_PASSWORD_SALT)

            val isValid = PasswordHasher.verifyPassword(password, passwordSalt, passwordHash)
            if (!isValid) return null

            return cursor.toAccount()
        }
    }

    fun getAccountById(id: Int): Account? {
        val db = dbHelper.readableDatabase
        db.rawQuery(
            """
            SELECT ${AccountsTable.COL_ID}, ${AccountsTable.COL_USERNAME}, ${AccountsTable.COL_EMAIL},
                   ${AccountsTable.COL_FULL_NAME}, ${AccountsTable.COL_PHONE}, ${AccountsTable.COL_DEFAULT_ADDRESS},
                   ${AccountsTable.COL_ROLE}, ${AccountsTable.COL_IS_ACTIVE}, ${AccountsTable.COL_CREATED_AT}
            FROM ${AccountsTable.TABLE}
            WHERE ${AccountsTable.COL_ID} = ?
            """.trimIndent(),
            arrayOf(id.toString())
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toAccount() else null
        }
    }

    fun getAllAccounts(limit: Int = 100, offset: Int = 0): List<Account> {
        val accountList = mutableListOf<Account>()
        val db = dbHelper.readableDatabase

        db.rawQuery(
            """
            SELECT ${AccountsTable.COL_ID}, ${AccountsTable.COL_USERNAME}, ${AccountsTable.COL_EMAIL},
                   ${AccountsTable.COL_FULL_NAME}, ${AccountsTable.COL_PHONE}, ${AccountsTable.COL_DEFAULT_ADDRESS},
                   ${AccountsTable.COL_ROLE}, ${AccountsTable.COL_IS_ACTIVE}, ${AccountsTable.COL_CREATED_AT}
            FROM ${AccountsTable.TABLE}
            ORDER BY ${AccountsTable.COL_ID} DESC
            LIMIT ? OFFSET ?
            """.trimIndent(),
            arrayOf(limit.toString(), offset.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                accountList.add(cursor.toAccount())
            }
        }

        return accountList
    }

    fun updateAccount(account: Account): Int {
        if (account.username.isBlank() || account.email.isBlank() || account.fullName.isBlank()) {
            return -1
        }
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(AccountsTable.COL_USERNAME, account.username.trim())
            put(AccountsTable.COL_EMAIL, account.email.trim())
            put(AccountsTable.COL_FULL_NAME, account.fullName.trim())
            put(AccountsTable.COL_PHONE, account.phone.trim())
            put(AccountsTable.COL_DEFAULT_ADDRESS, account.defaultAddress.trim())
        }

        return try {
            db.update(
                AccountsTable.TABLE,
                values,
                "${AccountsTable.COL_ID} = ?",
                arrayOf(account.id.toString())
            )
        } catch (_: SQLiteConstraintException) {
            -1
        }
    }

    fun updateRole(accountId: Int, role: String): Int {
        if (role !in AccountRole.all) return -1
        val values = ContentValues().apply {
            put(AccountsTable.COL_ROLE, role)
        }
        return dbHelper.writableDatabase.update(
            AccountsTable.TABLE,
            values,
            "${AccountsTable.COL_ID} = ?",
            arrayOf(accountId.toString())
        )
    }

    /** Returns `true` if an account exists for [usernameOrEmail] and has been locked (`isActive = 0`). */
    fun isAccountLocked(usernameOrEmail: String): Boolean {
        if (usernameOrEmail.isBlank()) return false
        val queryArg = usernameOrEmail.trim()
        return dbHelper.readableDatabase.rawQuery(
            """
            SELECT ${AccountsTable.COL_IS_ACTIVE}
            FROM ${AccountsTable.TABLE}
            WHERE ${AccountsTable.COL_USERNAME} = ? COLLATE NOCASE
               OR ${AccountsTable.COL_EMAIL} = ? COLLATE NOCASE
            LIMIT 1
            """.trimIndent(),
            arrayOf(queryArg, queryArg)
        ).use { cursor ->
            cursor.moveToFirst() && cursor.getInt(0) == 0
        }
    }

    /** Replaces an account's password hash/salt directly on behalf of an admin (minimum 8 chars). */
    fun resetPasswordByAdmin(accountId: Int, newPassword: String): Boolean {
        if (newPassword.length < 8) return false
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        val values = ContentValues().apply {
            put(AccountsTable.COL_PASSWORD_HASH, newHash)
            put(AccountsTable.COL_PASSWORD_SALT, newSalt)
        }
        return dbHelper.writableDatabase.update(
            AccountsTable.TABLE,
            values,
            "${AccountsTable.COL_ID} = ?",
            arrayOf(accountId.toString())
        ) > 0
    }

    /** Looks up an account by case-insensitive username, used during seeding and duplicate checks. */
    fun getAccountByUsername(username: String): Account? {
        if (username.isBlank()) return null
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT ${AccountsTable.COL_ID}, ${AccountsTable.COL_USERNAME}, ${AccountsTable.COL_EMAIL},
                   ${AccountsTable.COL_FULL_NAME}, ${AccountsTable.COL_PHONE}, ${AccountsTable.COL_DEFAULT_ADDRESS},
                   ${AccountsTable.COL_ROLE}, ${AccountsTable.COL_IS_ACTIVE}, ${AccountsTable.COL_CREATED_AT}
            FROM ${AccountsTable.TABLE}
            WHERE ${AccountsTable.COL_USERNAME} = ? COLLATE NOCASE
            LIMIT 1
            """.trimIndent(),
            arrayOf(username.trim())
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toAccount() else null
        }
    }

    /** Locks (`isActive = false`) or unlocks (`isActive = true`) an account for fraud control. */
    fun setActive(accountId: Int, isActive: Boolean): Int {
        val values = ContentValues().apply {
            put(AccountsTable.COL_IS_ACTIVE, if (isActive) 1 else 0)
        }
        return dbHelper.writableDatabase.update(
            AccountsTable.TABLE,
            values,
            "${AccountsTable.COL_ID} = ?",
            arrayOf(accountId.toString())
        )
    }

    fun changePassword(
        accountId: Int,
        oldPassword: String,
        newPassword: String
    ): Boolean {
        if (newPassword.length < 8) return false

        val db = dbHelper.writableDatabase
        val valid = db.rawQuery(
            """
            SELECT ${AccountsTable.COL_PASSWORD_HASH}, ${AccountsTable.COL_PASSWORD_SALT}
            FROM ${AccountsTable.TABLE}
            WHERE ${AccountsTable.COL_ID} = ?
            """.trimIndent(),
            arrayOf(accountId.toString())
        ).use { cursor ->
            if (!cursor.moveToFirst()) return false
            PasswordHasher.verifyPassword(
                oldPassword,
                cursor.getStringOrEmpty(AccountsTable.COL_PASSWORD_SALT),
                cursor.getStringOrEmpty(AccountsTable.COL_PASSWORD_HASH)
            )
        }

        if (!valid) return false

        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        val values = ContentValues().apply {
            put(AccountsTable.COL_PASSWORD_HASH, newHash)
            put(AccountsTable.COL_PASSWORD_SALT, newSalt)
        }

        return db.update(
            AccountsTable.TABLE,
            values,
            "${AccountsTable.COL_ID} = ?",
            arrayOf(accountId.toString())
        ) > 0
    }

    fun deleteAccount(id: Int): Int {
        return dbHelper.writableDatabase.delete(
            AccountsTable.TABLE,
            "${AccountsTable.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun createFirstAdmin(
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long {
        val db = dbHelper.writableDatabase

        val adminCount = db.rawQuery(
            "SELECT COUNT(*) FROM ${AccountsTable.TABLE} WHERE ${AccountsTable.COL_ROLE} = ?",
            arrayOf(AccountRole.ADMIN)
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

        if (adminCount > 0) return -1
        if (username.isBlank() || email.isBlank() || password.length < 8 || fullName.isBlank()) {
            return -1
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return -1
        }

        val salt = PasswordHasher.generateSalt()
        val values = ContentValues().apply {
            put(AccountsTable.COL_USERNAME, username.trim())
            put(AccountsTable.COL_EMAIL, email.trim())
            put(AccountsTable.COL_PASSWORD_HASH, PasswordHasher.hashPassword(password, salt))
            put(AccountsTable.COL_PASSWORD_SALT, salt)
            put(AccountsTable.COL_FULL_NAME, fullName.trim())
            put(AccountsTable.COL_ROLE, AccountRole.ADMIN)
            put(AccountsTable.COL_IS_ACTIVE, 1)
            put(AccountsTable.COL_CREATED_AT, System.currentTimeMillis())
        }

        return try {
            db.insert(AccountsTable.TABLE, null, values)
        } catch (_: SQLiteConstraintException) {
            -1
        }
    }

    fun createAccountByAdmin(
        adminId: Int,
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long {
        val admin = getAccountById(adminId)
        if (admin?.role != AccountRole.ADMIN) return -1
        return registerAccount(username, email, password, fullName)
    }

    private fun Cursor.toAccount(): Account {
        return Account(
            id = getIntOrDefault(AccountsTable.COL_ID),
            username = getStringOrEmpty(AccountsTable.COL_USERNAME),
            email = getStringOrEmpty(AccountsTable.COL_EMAIL),
            fullName = getStringOrEmpty(AccountsTable.COL_FULL_NAME),
            role = getStringOrEmpty(AccountsTable.COL_ROLE).ifBlank { AccountRole.USER },
            phone = getStringOrEmpty(AccountsTable.COL_PHONE),
            defaultAddress = getStringOrEmpty(AccountsTable.COL_DEFAULT_ADDRESS),
            isActive = getBooleanInt(AccountsTable.COL_IS_ACTIVE, default = true),
            createdAt = getLongOrDefault(AccountsTable.COL_CREATED_AT)
        )
    }
}
