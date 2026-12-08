package com.example.project.data.account

import android.content.Context

class SessionManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun saveAccountId(accountId: Int) {
        prefs.edit().putInt(KEY_ACCOUNT_ID, accountId).apply()
    }

    fun getSavedAccountId(): Int? {
        val id = prefs.getInt(KEY_ACCOUNT_ID, INVALID_ID)
        return if (id > 0) id else null
    }

    fun clearSession() {
        prefs.edit().remove(KEY_ACCOUNT_ID).apply()
    }

    companion object {
        private const val PREFS_NAME = "ecommerce_user_session"
        private const val KEY_ACCOUNT_ID = "logged_in_account_id"
        private const val INVALID_ID = -1
    }
}
