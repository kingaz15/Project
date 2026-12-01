package com.example.project.data.account

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.Account

class AccountRepository(context: Context) {

    private val dbHelper = DatabaseHelper.getInstance(context)
    private val accountDao = dbHelper.accountDao

    fun register(
        username: String,
        email: String,
        password: String,
        fullName: String,
        phone: String = "",
        defaultAddress: String = ""
    ): Long = accountDao.registerAccount(
        username = username,
        email = email,
        password = password,
        fullName = fullName,
        phone = phone,
        defaultAddress = defaultAddress
    )

    fun login(
        usernameOrEmail: String,
        password: String
    ): Account? = accountDao.loginAccount(usernameOrEmail, password)

    fun getProfile(id: Int): Account? = accountDao.getAccountById(id)

    fun updateProfile(account: Account): Int = accountDao.updateAccount(account)

    fun changePassword(
        id: Int,
        oldPassword: String,
        newPassword: String
    ): Boolean = accountDao.changePassword(id, oldPassword, newPassword)

    fun deleteAccount(id: Int): Int = accountDao.deleteAccount(id)

    fun getAllAccounts(limit: Int = 100, offset: Int = 0): List<Account> =
        accountDao.getAllAccounts(limit, offset)

    fun createFirstAdmin(
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long = accountDao.createFirstAdmin(username, email, password, fullName)

    fun createAccountByAdmin(
        adminId: Int,
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long = accountDao.createAccountByAdmin(adminId, username, email, password, fullName)

    fun updateRole(accountId: Int, role: String): Int = accountDao.updateRole(accountId, role)

    fun setActive(accountId: Int, isActive: Boolean): Int = accountDao.setActive(accountId, isActive)

    fun logout() {
        // Session state is managed at UI / SessionManager / ViewModel level
    }

    fun close() {
        // Shared singleton DatabaseHelper lifecycle is managed by the application process
    }
}
