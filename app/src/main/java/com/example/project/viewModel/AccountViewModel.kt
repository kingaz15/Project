
package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.account.AccountRepository
import com.example.project.model.Account
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AccountViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = AccountRepository(application)

    // Current logged-in account
    private val _account = MutableStateFlow<Account?>(null)
    val account: StateFlow<Account?> = _account

    // Loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Message state
    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message

    // ==============================
    // REGISTER
    // ==============================

    fun register(
        username: String,
        email: String,
        password: String,
        fullName: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.register(
                        username,
                        email,
                        password,
                        fullName
                    )
                }

                _message.value = if (result > 0) {
                    "Registration successful"
                } else {
                    "Registration failed. Please check your information."
                }

            } catch (e: Exception) {
                _message.value = "Registration error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // LOGIN
    // ==============================

    fun login(
        usernameOrEmail: String,
        password: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.login(
                        usernameOrEmail,
                        password
                    )
                }

                _account.value = result

                _message.value = if (result != null) {
                    "Login successful"
                } else {
                    "Invalid username or password"
                }

            } catch (e: Exception) {
                _message.value = "Login error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // GET PROFILE
    // ==============================

    fun getProfile(accountId: Int) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.getProfile(accountId)
                }

                _account.value = result

                _message.value = if (result != null) {
                    "Profile loaded"
                } else {
                    "Account not found"
                }

            } catch (e: Exception) {
                _message.value = "Unable to load profile"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // UPDATE PROFILE
    // ==============================

    fun updateProfile(account: Account) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.updateProfile(account)
                }

                if (result > 0) {
                    _account.value = account
                    _message.value = "Profile updated successfully"
                } else {
                    _message.value = "Profile update failed"
                }

            } catch (e: Exception) {
                _message.value = "Update error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // CHANGE PASSWORD
    // ==============================

    fun changePassword(
        accountId: Int,
        oldPassword: String,
        newPassword: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val success = withContext(Dispatchers.IO) {
                    repository.changePassword(
                        accountId,
                        oldPassword,
                        newPassword
                    )
                }

                _message.value = if (success) {
                    "Password changed successfully"
                } else {
                    "Password change failed"
                }

            } catch (e: Exception) {
                _message.value = "Password error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // DELETE ACCOUNT
    // ==============================

    fun deleteAccount(accountId: Int) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.deleteAccount(accountId)
                }

                if (result > 0) {
                    _account.value = null
                    _message.value = "Account deleted successfully"
                } else {
                    _message.value = "Delete account failed"
                }

            } catch (e: Exception) {
                _message.value = "Delete error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==============================
    // LOGOUT
    // ==============================

    fun logout() {
        _account.value = null
        _message.value = "Logged out successfully"
    }

    // ==============================
    // CLEAR MESSAGE
    // ==============================

    fun clearMessage() {
        _message.value = ""
    }
}
