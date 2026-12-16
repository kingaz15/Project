package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.account.AccountRepository
import com.example.project.data.database.DatabaseSeeder
import com.example.project.data.dispute.DisputeRepository
import com.example.project.data.finance.FinanceRepository
import com.example.project.data.product.ProductRepository
import com.example.project.data.vendor.VendorRepository
import com.example.project.data.voucher.VoucherRepository
import com.example.project.model.Account
import com.example.project.model.Dispute
import com.example.project.model.PlatformFinanceSummary
import com.example.project.model.ProductModerationStatus
import com.example.project.model.Products
import com.example.project.model.VendorWithAccount
import com.example.project.model.Voucher
import com.example.project.model.VoucherScope
import com.example.project.model.Withdrawal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Immutable UI state powering all seven Admin Governance tabs: Finance, Vendors,
 * Product Moderation, Payouts, Disputes, Accounts, and Platform Vouchers.
 */
data class AdminUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val financeSummary: PlatformFinanceSummary = PlatformFinanceSummary(),
    val vendors: List<VendorWithAccount> = emptyList(),
    val products: List<Products> = emptyList(),
    val shopNamesByVendorId: Map<Int, String> = emptyMap(),
    val withdrawals: List<Withdrawal> = emptyList(),
    val disputes: List<Dispute> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val platformVouchers: List<Voucher> = emptyList()
)

/**
 * ViewModel implementing marketplace governance actions for administrators:
 * platform cash-flow monitoring, global/per-vendor commission configuration, vendor onboarding,
 * product content moderation, payout disbursement, dispute arbitration, account security,
 * and platform-wide voucher management.
 */
class AdminViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val accountRepository = AccountRepository(application)
    private val vendorRepository = VendorRepository(application)
    private val productRepository = ProductRepository(application)
    private val financeRepository = FinanceRepository(application)
    private val disputeRepository = DisputeRepository(application)
    private val voucherRepository = VoucherRepository(application)

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    /** Refreshes all platform governance metrics and management queues on [Dispatchers.IO]. */
    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val loaded = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    AdminUiState(
                        isLoading = false,
                        errorMessage = null,
                        snackbarMessage = _uiState.value.snackbarMessage,
                        financeSummary = financeRepository.getPlatformFinanceSummary(),
                        vendors = vendorRepository.getAllVendorsWithAccounts(),
                        products = productRepository.getProductsForModeration(),
                        shopNamesByVendorId = vendorRepository.getShopNamesMap(),
                        withdrawals = financeRepository.getAllWithdrawals(),
                        disputes = disputeRepository.getAllDisputes(),
                        accounts = accountRepository.getAllAccounts(),
                        platformVouchers = voucherRepository.getPlatformVouchers()
                    )
                }
                _uiState.value = loaded
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Failed to load admin dashboard: ${e.message}"
                    )
                }
            }
        }
    }

    /** Updates the global default commission percentage (0%–50%) applied to new orders. */
    fun updateDefaultCommissionRate(ratePercent: Double) {
        if (ratePercent < 0.0 || ratePercent > 50.0) {
            _uiState.update { it.copy(snackbarMessage = "Commission rate must be between 0% and 50%") }
            return
        }
        viewModelScope.launch {
            try {
                val saved = withContext(Dispatchers.IO) {
                    financeRepository.setDefaultCommissionRate(ratePercent / 100.0)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (saved) {
                            "Platform commission rate updated to ${"%.1f".format(ratePercent)}%"
                        } else {
                            "Failed to update commission rate"
                        }
                    )
                }
                if (saved) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Approves, rejects, or suspends a vendor shop with an optional moderation reason. */
    fun updateVendorApproval(vendorAccountId: Int, status: String, reason: String = "") {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    vendorRepository.updateApprovalStatus(vendorAccountId, status, reason)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (updated) {
                            "Vendor status updated to $status"
                        } else {
                            "Failed to update vendor status"
                        }
                    )
                }
                if (updated) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    fun updateVendorCommissionRate(vendorAccountId: Int, ratePercent: Double?) {
        if (ratePercent != null && (ratePercent < 0.0 || ratePercent > 50.0)) {
            _uiState.update { it.copy(snackbarMessage = "Commission rate must be between 0% and 50%") }
            return
        }
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    vendorRepository.updateVendorCommissionRate(
                        accountId = vendorAccountId,
                        commissionRate = ratePercent?.div(100.0)
                    )
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (updated) "Vendor commission updated" else "Update failed"
                    )
                }
                if (updated) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Approves, rejects, or takes down a vendor product listing from the storefront. */
    fun moderateProduct(
        productId: Int,
        status: String,
        note: String = "",
        isActive: Boolean = (status == ProductModerationStatus.APPROVED)
    ) {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    productRepository.moderateProduct(productId, status, note, isActive)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (updated) {
                            "Product moderation set to $status"
                        } else {
                            "Moderation update failed"
                        }
                    )
                }
                if (updated) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Approves (disburses) or rejects a pending vendor withdrawal request. */
    fun processWithdrawal(withdrawalId: Int, approve: Boolean, adminNote: String = "") {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    financeRepository.processWithdrawal(withdrawalId, approve, adminNote)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (updated) {
                            if (approve) "Withdrawal approved and disbursed" else "Withdrawal rejected"
                        } else {
                            "Withdrawal could not be processed"
                        }
                    )
                }
                if (updated) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Arbitrates an open dispute by forcing a buyer refund (with stock restore) or keeping vendor payout. */
    fun resolveDispute(disputeId: Int, forceRefundToBuyer: Boolean, adminNote: String) {
        viewModelScope.launch {
            try {
                val resolved = withContext(Dispatchers.IO) {
                    disputeRepository.resolveDispute(disputeId, forceRefundToBuyer, adminNote)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (resolved) {
                            if (forceRefundToBuyer) {
                                "Dispute resolved: forced refund issued to buyer"
                            } else {
                                "Dispute rejected: order payout maintained for vendor"
                            }
                        } else {
                            "Unable to resolve dispute"
                        }
                    )
                }
                if (resolved) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Locks or unlocks a user/vendor account for fraud prevention (self-locking is blocked). */
    fun setAccountActive(accountId: Int, currentAdminId: Int?, isActive: Boolean) {
        if (accountId == currentAdminId && !isActive) {
            _uiState.update { it.copy(snackbarMessage = "Cannot lock your own active admin account") }
            return
        }
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    accountRepository.setActive(accountId, isActive) > 0
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (updated) {
                            if (isActive) "Account unlocked" else "Account locked due to policy/fraud"
                        } else {
                            "Account update failed"
                        }
                    )
                }
                if (updated) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Issues a replacement password (minimum 8 chars) for any user account. */
    fun resetAccountPassword(accountId: Int, newPassword: String) {
        if (newPassword.length < 8) {
            _uiState.update { it.copy(snackbarMessage = "New password must be at least 8 characters") }
            return
        }
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    accountRepository.resetPasswordByAdmin(accountId, newPassword)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (updated) {
                            "Password reset successfully"
                        } else {
                            "Failed to reset password"
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Creates a PLATFORM-scoped voucher applicable across all vendors on the marketplace. */
    fun createPlatformVoucher(
        code: String,
        title: String,
        discountType: String,
        discountValue: Int,
        minOrderAmount: Int,
        maxDiscountAmount: Int,
        usageLimit: Int
    ) {
        viewModelScope.launch {
            try {
                val created = withContext(Dispatchers.IO) {
                    voucherRepository.createVoucher(
                        Voucher(
                            code = code,
                            title = title,
                            scope = VoucherScope.PLATFORM,
                            vendorId = null,
                            discountType = discountType,
                            discountValue = discountValue,
                            minOrderAmount = minOrderAmount,
                            maxDiscountAmount = maxDiscountAmount,
                            usageLimit = usageLimit
                        )
                    ) > 0L
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (created) {
                            "Platform voucher created"
                        } else {
                            "Failed to create voucher. Code may already exist."
                        }
                    )
                }
                if (created) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    fun togglePlatformVoucher(voucherId: Int, isActive: Boolean) {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    voucherRepository.setVoucherActive(voucherId, isActive)
                }
                if (updated) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    fun deletePlatformVoucher(voucherId: Int) {
        viewModelScope.launch {
            try {
                val deleted = withContext(Dispatchers.IO) {
                    voucherRepository.deleteVoucher(voucherId)
                }
                _uiState.update {
                    it.copy(snackbarMessage = if (deleted) "Voucher deleted" else "Delete failed")
                }
                if (deleted) loadDashboard()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
