package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.cart.CartRepository
import com.example.project.data.order.OrderRepository
import com.example.project.data.voucher.VoucherRepository
import com.example.project.model.CartItemWithProduct
import com.example.project.model.CheckoutRequest
import com.example.project.model.OrderPlacementResult
import com.example.project.model.PaymentMethod
import com.example.project.model.Products
import com.example.project.model.Voucher
import com.example.project.model.VoucherScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lỗi phát sinh khi đặt hàng, hiển thị TRONG dialog Confirm Order (snackbar bị dialog che).
 * [isVoucher] = true khi lỗi do mã voucher, để dialog tô đỏ ô nhập voucher.
 */
data class CheckoutError(
    val message: String,
    val isVoucher: Boolean = false
)

/**
 * ViewModel driving the buyer shopping cart, eligible platform/shop voucher discovery,
 * live discount preview, and multi-vendor split checkout.
 * Mọi con số tiền đều dùng [CartItemWithProduct.unitPrice] (đã gồm giá theo phân loại).
 */
class CartViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val cartRepository = CartRepository(application)
    private val orderRepository = OrderRepository(application)
    private val voucherRepository = VoucherRepository(application)

    private var currentAccountId: Int? = null

    private val _cartItems = MutableStateFlow<List<CartItemWithProduct>>(emptyList())
    val cartItems: StateFlow<List<CartItemWithProduct>> = _cartItems.asStateFlow()

    private val _totalQuantity = MutableStateFlow(0)
    val totalQuantity: StateFlow<Int> = _totalQuantity.asStateFlow()

    private val _selectedTotalPrice = MutableStateFlow(0L)
    val selectedTotalPrice: StateFlow<Long> = _selectedTotalPrice.asStateFlow()

    private val _allSelected = MutableStateFlow(false)
    val allSelected: StateFlow<Boolean> = _allSelected.asStateFlow()

    private val _availableVouchers = MutableStateFlow<List<Voucher>>(emptyList())
    val availableVouchers: StateFlow<List<Voucher>> = _availableVouchers.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _checkoutError = MutableStateFlow<CheckoutError?>(null)
    val checkoutError: StateFlow<CheckoutError?> = _checkoutError.asStateFlow()

    private val _lastOrderResult = MutableStateFlow<OrderPlacementResult?>(null)
    val lastOrderResult: StateFlow<OrderPlacementResult?> = _lastOrderResult.asStateFlow()

    fun bindAccount(accountId: Int?) {
        if (currentAccountId == accountId) {
            if (accountId != null && _cartItems.value.isEmpty()) {
                loadCart()
            }
            return
        }
        currentAccountId = accountId
        _message.value = null
        _checkoutError.value = null
        if (accountId == null || accountId <= 0) {
            _cartItems.value = emptyList()
            _totalQuantity.value = 0
            _selectedTotalPrice.value = 0L
            _allSelected.value = false
            _availableVouchers.value = emptyList()
        } else {
            loadCart()
        }
    }

    fun loadCart() {
        val accountId = currentAccountId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val (items, totalQty, vouchers) = withContext(Dispatchers.IO) {
                    val loadedItems = cartRepository.getCart(accountId)
                    val qty = cartRepository.getTotalQuantity(accountId)
                    val vendorIds = loadedItems.mapNotNull { it.product.vendorId }.toSet()
                    val available = voucherRepository.getAvailableVouchersForVendors(vendorIds)
                    Triple(loadedItems, qty, available)
                }
                applyCartSnapshot(items, totalQty)
                _availableVouchers.value = vouchers
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Unable to load cart: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Thêm vào giỏ kèm phân loại. Cùng sản phẩm nhưng khác [variantLabel] sẽ là các dòng riêng.
     * Giá của phân loại được suy ra từ [variantLabel] (xem ProductVariants.computeVariantUnitPrice).
     */
    fun addToCart(
        product: Products,
        quantity: Int = 1,
        variantLabel: String = "",
        onRequireLogin: () -> Unit = {}
    ) {
        val accountId = currentAccountId
        if (accountId == null || accountId <= 0) {
            _message.value = "Please log in to add products to your cart"
            onRequireLogin()
            return
        }

        viewModelScope.launch {
            try {
                val (added, items, totalQty) = withContext(Dispatchers.IO) {
                    val id = cartRepository.addToCartReturningId(
                        accountId = accountId,
                        productId = product.id,
                        quantity = quantity,
                        variantLabel = variantLabel
                    )
                    val refreshed = cartRepository.getCart(accountId)
                    val qty = cartRepository.getTotalQuantity(accountId)
                    Triple(id > 0L, refreshed, qty)
                }
                applyCartSnapshot(items, totalQty)
                refreshAvailableVouchers(items)
                _message.value = if (added) {
                    "Added to cart"
                } else {
                    "Exceeds stock quantity or product is unavailable"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Error adding to cart: ${e.message}"
            }
        }
    }

    /**
     * Mua ngay: thêm (kèm phân loại + số lượng), bỏ chọn mọi dòng khác, chỉ chọn đúng dòng vừa thêm,
     * rồi gọi [onReady] (NavController dùng để chuyển sang CartScreen). Thất bại thì không gọi [onReady].
     */
    fun buyNow(
        product: Products,
        quantity: Int = 1,
        variantLabel: String = "",
        onRequireLogin: () -> Unit = {},
        onReady: () -> Unit = {}
    ) {
        val accountId = currentAccountId
        if (accountId == null || accountId <= 0) {
            _message.value = "Please log in to buy products"
            onRequireLogin()
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val (ok, items, totalQty) = withContext(Dispatchers.IO) {
                    val id = cartRepository.addToCartReturningId(
                        accountId = accountId,
                        productId = product.id,
                        quantity = quantity,
                        variantLabel = variantLabel
                    )
                    val selected = id > 0L && cartRepository.selectOnly(accountId, id.toInt())
                    val refreshed = cartRepository.getCart(accountId)
                    val qty = cartRepository.getTotalQuantity(accountId)
                    Triple(selected, refreshed, qty)
                }
                applyCartSnapshot(items, totalQty)
                if (ok) {
                    onReady()
                } else {
                    _message.value = "Exceeds stock quantity or product is unavailable"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun incrementQuantity(item: CartItemWithProduct) {
        updateQuantity(item.cartItem.id, item.cartItem.quantity + 1)
    }

    fun decrementQuantity(item: CartItemWithProduct) {
        updateQuantity(item.cartItem.id, item.cartItem.quantity - 1)
    }

    /** [cartItemId] là id dòng giỏ hàng (CartItem.id), không phải productId. */
    fun updateQuantity(cartItemId: Int, newQuantity: Int) {
        val accountId = currentAccountId ?: return
        viewModelScope.launch {
            try {
                val (updated, items, totalQty) = withContext(Dispatchers.IO) {
                    val ok = cartRepository.updateQuantity(accountId, cartItemId, newQuantity)
                    val refreshed = cartRepository.getCart(accountId)
                    val qty = cartRepository.getTotalQuantity(accountId)
                    Triple(ok, refreshed, qty)
                }
                applyCartSnapshot(items, totalQty)
                if (!updated && newQuantity > 0) {
                    _message.value = "Quantity exceeds available stock"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Error updating quantity: ${e.message}"
            }
        }
    }

    fun setItemSelected(cartItemId: Int, isSelected: Boolean) {
        val accountId = currentAccountId ?: return
        viewModelScope.launch {
            val (items, totalQty) = withContext(Dispatchers.IO) {
                cartRepository.setItemSelected(accountId, cartItemId, isSelected)
                cartRepository.getCart(accountId) to cartRepository.getTotalQuantity(accountId)
            }
            applyCartSnapshot(items, totalQty)
        }
    }

    fun setAllSelected(isSelected: Boolean) {
        val accountId = currentAccountId ?: return
        viewModelScope.launch {
            val (items, totalQty) = withContext(Dispatchers.IO) {
                cartRepository.setAllSelected(accountId, isSelected)
                cartRepository.getCart(accountId) to cartRepository.getTotalQuantity(accountId)
            }
            applyCartSnapshot(items, totalQty)
        }
    }

    fun removeFromCart(cartItemId: Int) {
        val accountId = currentAccountId ?: return
        viewModelScope.launch {
            val (items, totalQty) = withContext(Dispatchers.IO) {
                cartRepository.removeFromCart(accountId, cartItemId)
                cartRepository.getCart(accountId) to cartRepository.getTotalQuantity(accountId)
            }
            applyCartSnapshot(items, totalQty)
            refreshAvailableVouchers(items)
        }
    }

    fun clearCart() {
        val accountId = currentAccountId ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                cartRepository.clearCart(accountId)
            }
            applyCartSnapshot(emptyList(), 0)
            _availableVouchers.value = emptyList()
        }
    }

    /**
     * Calculates the real-time discount preview for the currently selected cart items
     * based on whether [voucher] is platform-wide or scoped to a specific vendor.
     * Dùng đơn giá đã gồm phân loại để khớp với OrderDao.
     */
    fun previewVoucherDiscount(voucher: Voucher?): Long {
        if (voucher == null) return 0L
        val selectedItems = _cartItems.value.filter { it.cartItem.isSelected }
        if (selectedItems.isEmpty()) return 0L
        val eligibleSubtotal = when (voucher.scope) {
            VoucherScope.PLATFORM -> selectedItems.sumOf { it.lineTotal }
            else -> selectedItems
                .filter { it.product.vendorId == voucher.vendorId }
                .sumOf { it.lineTotal }
        }
        return voucher.calculateDiscount(eligibleSubtotal).toLong()
    }

    /**
     * Submits checkout for selected cart items with an optional [voucherCode],
     * splitting items into separate vendor orders. Lỗi đặt hàng (voucher, tồn kho, thông tin giao hàng...)
     * được đưa vào [checkoutError] để dialog hiển thị trực tiếp; thành công mới dùng [message].
     */
    fun placeOrderFromCart(
        shippingAddress: String,
        receiverName: String,
        receiverPhone: String,
        paymentMethod: String = PaymentMethod.COD,
        note: String = "",
        voucherCode: String = "",
        onOrderSuccess: (() -> Unit)? = null
    ) {
        val accountId = currentAccountId
        if (accountId == null || accountId <= 0) {
            _message.value = "Please log in to place an order"
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _checkoutError.value = null
            try {
                val request = CheckoutRequest(
                    accountId = accountId,
                    shippingAddress = shippingAddress,
                    receiverName = receiverName,
                    receiverPhone = receiverPhone,
                    paymentMethod = paymentMethod,
                    note = note,
                    selectedOnly = true,
                    voucherCode = voucherCode.trim()
                )

                val (result, items, totalQty) = withContext(Dispatchers.IO) {
                    val placement = orderRepository.placeOrderFromCart(request)
                    val refreshed = cartRepository.getCart(accountId)
                    val qty = cartRepository.getTotalQuantity(accountId)
                    Triple(placement, refreshed, qty)
                }

                applyCartSnapshot(items, totalQty)
                refreshAvailableVouchers(items)
                _lastOrderResult.value = result

                when (result) {
                    is OrderPlacementResult.Success -> {
                        val codes = result.orders.joinToString(", ") { it.order.orderCode }
                        _message.value = if (result.orders.size > 1) {
                            "Placed ${result.orders.size} vendor orders: $codes"
                        } else {
                            "Order placed successfully! Order code: ${result.orderWithItems.order.orderCode}"
                        }
                        onOrderSuccess?.invoke()
                    }
                    OrderPlacementResult.EmptyCart -> {
                        _checkoutError.value =
                            CheckoutError("Please select at least 1 item to place an order")
                    }
                    OrderPlacementResult.InvalidShippingInfo -> {
                        _checkoutError.value =
                            CheckoutError("Please fill in full name, phone number, and shipping address")
                    }
                    is OrderPlacementResult.InvalidVoucher -> {
                        _checkoutError.value =
                            CheckoutError("Voucher error: ${result.reason}", isVoucher = true)
                    }
                    is OrderPlacementResult.InsufficientStock -> {
                        _checkoutError.value = CheckoutError(
                            "\"${result.productName}\" only has ${result.availableStock} item(s) in stock (requested ${result.requestedQuantity})"
                        )
                    }
                    is OrderPlacementResult.Error -> {
                        _checkoutError.value = CheckoutError("Order failed: ${result.message}")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _checkoutError.value = CheckoutError("Order error: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun clearCheckoutError() {
        _checkoutError.value = null
    }

    fun clearOrderResult() {
        _lastOrderResult.value = null
    }

    private fun refreshAvailableVouchers(items: List<CartItemWithProduct>) {
        viewModelScope.launch {
            val vendorIds = items.mapNotNull { it.product.vendorId }.toSet()
            val vouchers = withContext(Dispatchers.IO) {
                voucherRepository.getAvailableVouchersForVendors(vendorIds)
            }
            _availableVouchers.value = vouchers
        }
    }

    private fun applyCartSnapshot(items: List<CartItemWithProduct>, totalQty: Int) {
        _cartItems.value = items
        _totalQuantity.value = totalQty
        _selectedTotalPrice.value = items
            .filter { it.cartItem.isSelected }
            .sumOf { it.lineTotalLong }
        _allSelected.value = items.isNotEmpty() && items.all { it.cartItem.isSelected }
    }
}