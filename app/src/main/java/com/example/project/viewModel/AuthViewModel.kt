//AuthViewModel.kt
package com.example.project.ui.viewModel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class UserRole {
    USER, ADMIN
}

data class UserAccount(
    val username: String,
    val password: String,
    val fullName: String,
    val role: UserRole
)

class AuthViewModel : ViewModel() {

    // Danh sách tài khoản mẫu để test
    private val sampleAccounts = listOf(
        UserAccount("user", "123", "Nguyễn Văn Khách", UserRole.USER),
        UserAccount("admin", "123", "Quản Trị Viên", UserRole.ADMIN)
    )

    private val _currentUser = MutableStateFlow<UserAccount?>(null)
    val currentUser: StateFlow<UserAccount?> = _currentUser.asStateFlow()

    fun login(username: String, password: String): UserAccount? {
        val matchedUser = sampleAccounts.find {
            it.username.equals(username.trim(), ignoreCase = true) && it.password == password
        }
        if (matchedUser != null) {
            _currentUser.value = matchedUser
        }
        return matchedUser
    }

    fun logout() {
        _currentUser.value = null
    }
}