package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.account.AccountRepository
import com.example.project.data.account.SessionManager
import com.example.project.data.database.DatabaseSeeder
import com.example.project.model.Account
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel managing authentication session restoration, buyer/vendor sign-up, login with
 * admin-lock detection, profile editing, password updates, and logout across the app.
 */
class AccountViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = AccountRepository(application)
    private val sessionManager = SessionManager(application)

    private val _account = MutableStateFlow<Account?>(null)
    val account: StateFlow<Account?> = _account.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()

    init {
        restoreSession()
    }

    /** Restores a previously saved session if the account still exists and has not been locked. */
    private fun restoreSession() {
        viewModelScope.launch {
            try {
                val restoredAccount = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    val savedAccountId = sessionManager.getSavedAccountId() ?: return@withContext null
                    val loaded = repository.getProfile(savedAccountId)
                    if (loaded != null && loaded.isActive) {
                        loaded
                    } else {
                        sessionManager.clearSession()
                        null
                    }
                }
                _account.value = restoredAccount
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Error to restore user data: ${e.message}"
            }
        }
    }

    fun register(
        username: String,
        email: String,
        password: String,
        fullName: String,
        phone: String = "",
        defaultAddress: String = ""
    ) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    repository.register(
                        username = username,
                        email = email,
                        password = password,
                        fullName = fullName,
                        phone = phone,
                        defaultAddress = defaultAddress
                    )
                }

                _message.value = if (result > 0) {
                    "Registration successful"
                } else {
                    "Registration failed. Username or email may already exist."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Registration error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Submits a new seller application with role VENDOR and initial PENDING admin approval status. */
    fun registerVendor(
        username: String,
        email: String,
        password: String,
        fullName: String,
        shopName: String,
        phone: String = "",
        address: String = "",
        description: String = ""
    ) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    repository.registerVendor(
                        username = username,
                        email = email,
                        password = password,
                        fullName = fullName,
                        shopName = shopName,
                        phone = phone,
                        address = address,
                        description = description
                    )
                }

                _message.value = if (result > 0) {
                    "Vendor registration submitted! Pending admin approval."
                } else {
                    "Vendor registration failed. Username or email may already exist."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Registration error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Authenticates a user by username or email, distinguishing between invalid credentials
     * and an admin-locked account so the UI displays an accurate error message.
     */
    fun login(
        usernameOrEmail: String,
        password: String,
        onResult: ((Account?) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val (result, isLocked) = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    val account = repository.login(
                        usernameOrEmail = usernameOrEmail,
                        password = password
                    )
                    val locked = account == null && repository.isAccountLocked(usernameOrEmail)
                    account to locked
                }

                if (result != null) {
                    sessionManager.saveAccountId(result.id)
                    _account.value = result
                    _message.value = "Login successful"
                } else if (isLocked) {
                    _message.value = "Login error: Account has been locked by administrator"
                } else {
                    _message.value = "Invalid username or password!"
                }

                onResult?.invoke(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Login error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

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
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _message.value = "Failed to load profile"
            } finally {
                _isLoading.value = false
            }
        }
    }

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
                    _message.value = "Failed to update profile"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Update error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Password error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteAccount(accountId: Int) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = withContext(Dispatchers.IO) {
                    repository.deleteAccount(accountId)
                }

                if (result > 0) {
                    sessionManager.clearSession()
                    _account.value = null
                    _message.value = "Account deleted successfully"
                } else {
                    _message.value = "Delete account failed"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Delete error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun logout() {
        sessionManager.clearSession()
        repository.logout()
        _account.value = null
        _message.value = "Logged out successfully"
    }

    fun clearMessage() {
        _message.value = ""
    }
}
