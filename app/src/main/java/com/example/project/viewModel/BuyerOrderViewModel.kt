package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.database.DatabaseSeeder
import com.example.project.data.dispute.DisputeRepository
import com.example.project.data.order.OrderRepository
import com.example.project.data.support.SupportRepository
import com.example.project.data.vendor.VendorRepository
import com.example.project.model.AccountRole
import com.example.project.model.Dispute
import com.example.project.model.OrderStatus
import com.example.project.model.OrderWithItems
import com.example.project.model.SupportMessage
import com.example.project.model.SupportThreadSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Immutable UI state for the Buyer Orders screen, combining order history, active disputes,
 * vendor shop labels, and shop support chat threads.
 */
data class BuyerOrderUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val orders: List<OrderWithItems> = emptyList(),
    val disputesByOrderId: Map<Int, Dispute> = emptyMap(),
    val shopNamesByVendorId: Map<Int, String> = emptyMap(),
    val supportThreads: List<SupportThreadSummary> = emptyList(),
    val activeChatVendorId: Int? = null,
    val activeChatShopName: String = "",
    val activeChatOrderId: Int? = null,
    val activeChatMessages: List<SupportMessage> = emptyList()
)

/**
 * ViewModel powering the buyer post-purchase experience: tracking per-vendor orders,
 * cancelling pending orders, filing disputes for admin arbitration, and chatting with shop support.
 */
class BuyerOrderViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val orderRepository = OrderRepository(application)
    private val disputeRepository = DisputeRepository(application)
    private val vendorRepository = VendorRepository(application)
    private val supportRepository = SupportRepository(application)

    private val _uiState = MutableStateFlow(BuyerOrderUiState())
    val uiState: StateFlow<BuyerOrderUiState> = _uiState.asStateFlow()

    /** Loads the buyer's orders, associated disputes, vendor shop names, and chat threads. */
    fun loadBuyerData(buyerId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val loaded = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    val orders = orderRepository.getOrdersWithItemsByAccount(buyerId)
                    val disputes = disputeRepository.getDisputesByBuyer(buyerId).associateBy { it.orderId }
                    val shopNames = vendorRepository.getShopNamesMap()
                    val threads = supportRepository.getThreadsForBuyer(buyerId)
                    _uiState.value.copy(
                        isLoading = false,
                        errorMessage = null,
                        orders = orders,
                        disputesByOrderId = disputes,
                        shopNamesByVendorId = shopNames,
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
                        errorMessage = "Unable to load orders: ${e.message}"
                    )
                }
            }
        }
    }

    /** Cancels an eligible pending order and restores product inventory. */
    fun cancelOrder(buyerId: Int, orderId: Int) {
        viewModelScope.launch {
            try {
                val cancelled = withContext(Dispatchers.IO) {
                    orderRepository.updateOrderStatus(orderId, OrderStatus.CANCELLED)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (cancelled) "Order cancelled" else "Cannot cancel this order"
                    )
                }
                if (cancelled) loadBuyerData(buyerId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Confirms delivery receipt for [orderId] and releases escrow funds to the vendor. */
    fun confirmOrderReceived(buyerId: Int, orderId: Int) {
        viewModelScope.launch {
            try {
                val confirmed = withContext(Dispatchers.IO) {
                    orderRepository.confirmOrderReceived(orderId, buyerId)
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (confirmed) {
                            "Receipt confirmed! Funds have been released to the shop."
                        } else {
                            "Cannot confirm receipt for this order"
                        }
                    )
                }
                if (confirmed) loadBuyerData(buyerId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Submits a buyer complaint for [orderId] and places order funds on escrow hold pending admin review. */
    fun submitDispute(buyerId: Int, orderId: Int, reason: String, description: String) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    disputeRepository.createDispute(orderId, buyerId, reason, description)
                }
                val msg = when {
                    result > 0L -> "Dispute submitted! Platform Admin will review and arbitrate."
                    result == -4L -> "Cannot open dispute after confirming order receipt"
                    result == -3L -> "A dispute already exists for this order"
                    result == -2L -> "Cannot open dispute for cancelled or refunded orders"
                    else -> "Please provide complete dispute details"
                }
                _uiState.update { it.copy(snackbarMessage = msg) }
                if (result > 0L) loadBuyerData(buyerId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Error: ${e.message}") }
            }
        }
    }

    /** Opens a customer-support chat dialog with [vendorId], marking unread shop replies as read. */
    fun openChatWithVendor(buyerId: Int, vendorId: Int, shopName: String, orderId: Int? = null) {
        viewModelScope.launch {
            try {
                val (messages, threads) = withContext(Dispatchers.IO) {
                    supportRepository.markThreadAsRead(vendorId, buyerId, buyerId)
                    supportRepository.getMessages(vendorId, buyerId) to
                        supportRepository.getThreadsForBuyer(buyerId)
                }
                _uiState.update {
                    it.copy(
                        activeChatVendorId = vendorId,
                        activeChatShopName = shopName.ifBlank { "Vendor #$vendorId" },
                        activeChatOrderId = orderId,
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

    fun closeChat() {
        _uiState.update {
            it.copy(
                activeChatVendorId = null,
                activeChatShopName = "",
                activeChatOrderId = null,
                activeChatMessages = emptyList()
            )
        }
    }

    fun sendMessage(buyerId: Int, content: String) {
        val vendorId = _uiState.value.activeChatVendorId ?: return
        if (content.isBlank()) return
        viewModelScope.launch {
            try {
                val (messages, threads) = withContext(Dispatchers.IO) {
                    supportRepository.sendMessage(
                        vendorId = vendorId,
                        buyerId = buyerId,
                        orderId = _uiState.value.activeChatOrderId,
                        senderId = buyerId,
                        senderRole = AccountRole.USER,
                        content = content
                    )
                    supportRepository.getMessages(vendorId, buyerId) to
                        supportRepository.getThreadsForBuyer(buyerId)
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
