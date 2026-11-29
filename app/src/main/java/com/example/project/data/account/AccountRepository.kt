
package com.example.project.data.account

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.Account

class AccountRepository(context: Context) {

    private val dbHelper = DatabaseHelper(context)

    // Register
    fun register(
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long {
        return dbHelper.registerAccount(
            username,
            email,
            password,
            fullName
        )
    }

    // Login
    fun login(
        usernameOrEmail: String,
        password: String
    ): Account? {
        return dbHelper.loginAccount(
            usernameOrEmail,
            password
        )
    }

    // Get Profile
    fun getProfile(id: Int): Account? {
        return dbHelper.getAccountById(id)
    }

    // Update Profile
    fun updateProfile(account: Account): Int {
        return dbHelper.updateAccount(account)
    }

    // Change Password
    fun changePassword(
        id: Int,
        oldPassword: String,
        newPassword: String
    ): Boolean {
        return dbHelper.changePassword(
            id,
            oldPassword,
            newPassword
        )
    }

    // Delete Account
    fun deleteAccount(id: Int): Int {
        return dbHelper.deleteAccount(id)
    }

    // Get All Accounts
    fun getAllAccounts(): List<Account> {
        return dbHelper.getAllAccounts()
    }

    // Logout
    fun logout() {
        // Session sẽ được xử lý tại UI hoặc SessionManager
    }

    fun close() {
        dbHelper.close()
    }
}
