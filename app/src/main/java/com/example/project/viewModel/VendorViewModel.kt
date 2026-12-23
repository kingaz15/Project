package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.category.CategoryRepository
import com.example.project.data.database.DatabaseSeeder
import com.example.project.data.dispute.DisputeRepository
import com.example.project.data.finance.FinanceRepository
import com.example.project.data.order.OrderRepository
import com.example.project.data.product.ProductRepository
import com.example.project.data.support.SupportRepository
import com.example.project.data.vendor.VendorRepository
import com.example.project.data.voucher.VoucherRepository
import com.example.project.model.AccountRole
import com.example.project.model.Category
import com.example.project.model.Dispute
import com.example.project.model.OrderStatus
import com.example.project.model.OrderWithItems
import com.example.project.model.ProductModerationStatus
import com.example.project.model.Products
import com.example.project.model.SupportMessage
import com.example.project.model.SupportThreadSummary
import com.example.project.model.VendorApprovalStatus
import com.example.project.model.VendorFinanceSummary
import com.example.project.model.VendorProfile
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
 * Immutable UI state backing all six Vendor Center tabs (Revenue/Withdrawals, Inventory,
 * Orders, Vouchers, Shop Profile, and Customer Support chat).
 */
data class VendorUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val profile: VendorProfile? = null,
    val financeSummary: VendorFinanceSummary = VendorFinanceSummary(),
    val products: List<Products> = emptyList(),
    val categories: List<Category> = emptyList(),
    val orders: List<OrderWithItems> = emptyList(),
    val vouchers: List<Voucher> = emptyList(),
    val withdrawals: List<Withdrawal> = emptyList(),
    val disputes: List<Dispute> = emptyList(),
    val supportThreads: List<SupportThreadSummary> = emptyList(),
    val activeChatBuyerId: Int? = null,
    val activeChatBuyerName: String = "",
    val activeChatMessages: List<SupportMessage> = emptyList()
)

/**
 * ViewModel orchestrating vendor seller operations: dashboard aggregation, catalog CRUD with
 * pending admin review, order fulfillment, shop profile updates, shop vouchers, withdrawal requests,
 * and buyer support messaging.
 */
class VendorViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val vendorRepository = VendorRepository(application)
    private val productRepository = ProductRepository(application)
    private val categoryRepository = CategoryRepository(application)
    private val orderRepository = OrderRepository(application)
    private val voucherRepository = VoucherRepository(application)
    private val financeRepository = FinanceRepository(application)
    private val disputeRepository = DisputeRepository(application)
    private val supportRepository = SupportRepository(application)

    private val _uiState = MutableStateFlow(VendorUiState())
    val uiState: StateFlow<VendorUiState> = _uiState.asStateFlow()

    /** Loads all vendor dashboard datasets concurrently on [Dispatchers.IO] for [vendorId]. */
    fun loadDashboard(vendorId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val loaded = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    val profile = vendorRepository.getVendorProfileByAccountId(vendorId)
                    val finance = financeRepository.getVendorFinanceSummary(vendorId)
                    val products = productRepository.getProductsByVendor(vendorId)
                    val categories = categoryRepository.getAllCategories(activeOnly = false)
                    val orders = orderRepository.getOrdersWithItemsByVendor(vendorId)
                    val vouchers = voucherRepository.getVendorVouchers(vendorId)
                    val withdrawals = financeRepository.getWithdrawalsByVendor(vendorId)
                    val disputes = disputeRepository.getDisputesByVendor(vendorId)
                    val threads = supportRepository.getThreadsForVendor(vendorId)

                    _uiState.value.copy(
                        isLoading = false,
                        errorMessage = null,
                        profile = profile,
                        financeSummary = finance,
                        products = products,
                        categories = categories,
                        orders = orders,
                        vouchers = vouchers,
                        withdrawals = withdrawals,
                        disputes = disputes,
                        supportThreads = threads
                    )
                }
                _uiState.value = loaded
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Failed to load vendor dashboard: ${e.message}"
                    )
                }
            }
        }
    }

    /** Creates a new shop product (only for APPROVED shops) in PENDING moderation status. */
    fun addProduct(
        vendorId: Int,
        name: String,
        price: Int,
        stockQuantity: Int,
        description: String,
        categoryId: Int?,
        imageUrl: String,
        isLazMall: Boolean
    ) {
        if (_uiState.value.profile?.approvalStatus != VendorApprovalStatus.APPROVED) {
            _uiState.update { it.copy(snackbarMessage = "Shop must be approved by Admin before listing products") }
            return
        }
        viewModelScope.launch {
            try {
                val insertedId = withContext(Dispatchers.IO) {
                    productRepository.insertProduct(
                        Products(
                            name = name.trim(),
                            Price = price,
                            stockQuantity = stockQuantity,
                            description = description.trim(),
                            categoryId = categoryId,
                            imageKey = imageUrl.trim(),
                            isLazMall = isLazMall,
                            isActive = true,
                            vendorId = vendorId,
                            moderationStatus = ProductModerationStatus.PENDING,
                            moderationNote = ""
                        )
                    )
                }
                if (insertedId > 0L) {
                    _uiState.update {
                        it.copy(snackbarMessage = "Product submitted! Waiting for Admin content approval.")
                    }
                    loadDashboard(vendorId)
                } else {
                    _uiState.update { it.copy(snackbarMessage = "Failed to add product") }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Updates product details/stock and optionally resubmits rejected listings for admin moderation. */
    fun updateProduct(vendorId: Int, product: Products, resubmitForModeration: Boolean = false) {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    val target = if (resubmitForModeration) {
                        product.copy(
                            moderationStatus = ProductModerationStatus.PENDING,
                            moderationNote = "",
                            isActive = true
                        )
                    } else {
                        product
                    }
                    productRepository.updateProduct(target) > 0
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (updated) {
                            if (resubmitForModeration) "Product resubmitted for review"
                            else "Product updated"
                        } else {
                            "Failed to update product"
                        }
                    )
                }
                if (updated) loadDashboard(vendorId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Update error: ${e.message}") }
            }
        }
    }

    fun deleteProduct(vendorId: Int, productId: Int) {
        viewModelScope.launch {
            try {
                val deleted = withContext(Dispatchers.IO) {
                    productRepository.softDeleteProduct(productId) > 0
                }
                _uiState.update {
                    it.copy(snackbarMessage = if (deleted) "Product deactivated" else "Failed to remove product")
                }
                if (deleted) loadDashboard(vendorId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Advances a shop order's fulfillment state (funds remain held in escrow until buyer confirms receipt). */
    fun updateOrderStatus(vendorId: Int, orderId: Int, newStatus: String) {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    orderRepository.updateOrderStatus(orderId, newStatus)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = when {
                            !updated -> "Cannot change status for this order"
                            newStatus == OrderStatus.DELIVERED ->
                                "Order marked as DELIVERED. Waiting for buyer confirmation before payout is available."
                            else -> "Order status updated to $newStatus"
                        }
                    )
                }
                if (updated) loadDashboard(vendorId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Persists edits to the shop's name, description, contact details, and payout bank account. */
    fun saveShopProfile(profile: VendorProfile) {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    vendorRepository.updateVendorProfile(profile)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (updated) "Shop profile saved" else "Failed to save profile"
                    )
                }
                if (updated) loadDashboard(profile.accountId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Creates a VENDOR-scoped promotional voucher for an approved shop. */
    fun createVoucher(
        vendorId: Int,
        code: String,
        title: String,
        discountType: String,
        discountValue: Int,
        minOrderAmount: Int,
        maxDiscountAmount: Int,
        usageLimit: Int
    ) {
        if (_uiState.value.profile?.approvalStatus != VendorApprovalStatus.APPROVED) {
            _uiState.update { it.copy(snackbarMessage = "Only approved shops can create vouchers") }
            return
        }
        viewModelScope.launch {
            try {
                val created = withContext(Dispatchers.IO) {
                    voucherRepository.createVoucher(
                        Voucher(
                            code = code,
                            title = title,
                            scope = VoucherScope.VENDOR,
                            vendorId = vendorId,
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
                            "Shop voucher created"
                        } else {
                            "Failed to create voucher. Code may already exist or values are invalid."
                        }
                    )
                }
                if (created) loadDashboard(vendorId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    fun toggleVoucherActive(vendorId: Int, voucherId: Int, isActive: Boolean) {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    voucherRepository.setVoucherActive(voucherId, isActive)
                }
                if (updated) loadDashboard(vendorId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    fun deleteVoucher(vendorId: Int, voucherId: Int) {
        viewModelScope.launch {
            try {
                val deleted = withContext(Dispatchers.IO) {
                    voucherRepository.deleteVoucher(voucherId)
                }
                _uiState.update {
                    it.copy(snackbarMessage = if (deleted) "Voucher deleted" else "Delete failed")
                }
                if (deleted) loadDashboard(vendorId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Submits a withdrawal request against the vendor's released available balance for admin approval. */
    fun requestWithdrawal(vendorId: Int, amount: Int, bankInfo: String) {
        if (_uiState.value.profile?.approvalStatus != VendorApprovalStatus.APPROVED) {
            _uiState.update { it.copy(snackbarMessage = "Only approved shops can request withdrawals") }
            return
        }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    financeRepository.requestWithdrawal(vendorId, amount, bankInfo)
                }
                val msg = when {
                    result > 0L -> "Withdrawal request submitted for Admin approval"
                    result == -2L -> "Requested amount exceeds available balance"
                    else -> "Invalid withdrawal amount or bank information"
                }
                _uiState.update { it.copy(snackbarMessage = msg) }
                if (result > 0L) loadDashboard(vendorId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Opens a buyer conversation thread, marking incoming buyer messages as read. */
    fun openSupportThread(vendorId: Int, buyerId: Int, buyerName: String) {
        viewModelScope.launch {
            try {
                val (messages, threads) = withContext(Dispatchers.IO) {
                    supportRepository.markThreadAsRead(vendorId, buyerId, vendorId)
                    val msgs = supportRepository.getMessages(vendorId, buyerId)
                    val refreshedThreads = supportRepository.getThreadsForVendor(vendorId)
                    msgs to refreshedThreads
                }
                _uiState.update {
                    it.copy(
                        activeChatBuyerId = buyerId,
                        activeChatBuyerName = buyerName,
                        activeChatMessages = messages,
                        supportThreads = threads
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error loading chat: ${e.message}") }
            }
        }
    }

    fun closeSupportThread() {
        _uiState.update {
            it.copy(activeChatBuyerId = null, activeChatBuyerName = "", activeChatMessages = emptyList())
        }
    }

    fun sendSupportReply(vendorId: Int, buyerId: Int, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            try {
                val (messages, threads) = withContext(Dispatchers.IO) {
                    supportRepository.sendMessage(
                        vendorId = vendorId,
                        buyerId = buyerId,
                        orderId = null,
                        senderId = vendorId,
                        senderRole = AccountRole.VENDOR,
                        content = content
                    )
                    supportRepository.getMessages(vendorId, buyerId) to
                        supportRepository.getThreadsForVendor(vendorId)
                }
                _uiState.update {
                    it.copy(activeChatMessages = messages, supportThreads = threads)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error sending message: ${e.message}") }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
