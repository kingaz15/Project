//Account.kt
package com.example.project.model

object AccountRole {
    const val USER = "USER"
    const val ADMIN = "ADMIN"
}

data class Account(
    val id: Int = 0,
    val username: String,
    val email: String,
    val fullName: String,
    val role: String = AccountRole.USER,
    val phone: String = "",
    val defaultAddress: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = 0L
)
