//CartScreen
package com.example.project.ui.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.project.model.Account
import com.example.project.model.AccountRole
import com.example.project.model.CartItemWithProduct
import com.example.project.model.PaymentMethod
import com.example.project.model.Voucher
import com.example.project.model.VoucherScope
import com.example.project.ui.components.NavigationAppBar
import com.example.project.ui.components.StatusGreen
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.displayName
import com.example.project.ui.utils.formatVnd
import com.example.project.viewModel.CartViewModel
import com.example.project.viewModel.CheckoutError
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Stateful shopping cart screen binding [CartViewModel] state (variant-aware items, totals,
 * eligible vouchers, checkout errors) into [CartScreenContent].
 */
@Composable
fun CartScreen(
    cartViewModel: CartViewModel,
    currentAccount: Account?,
    onBackButtonClick: () -> Unit,
    onLoginClick: () -> Unit,
    onOrderPlaced: () -> Unit,
    navController: NavController
) {
    val cartItems by cartViewModel.cartItems.collectAsState()
    val totalQuantity by cartViewModel.totalQuantity.collectAsState()
    val selectedTotalPrice by cartViewModel.selectedTotalPrice.collectAsState()
    val allSelected by cartViewModel.allSelected.collectAsState()
    val availableVouchers by cartViewModel.availableVouchers.collectAsState()
    val isLoading by cartViewModel.isLoading.collectAsState()
    val message by cartViewModel.message.collectAsState()
    val checkoutError by cartViewModel.checkoutError.collectAsState()

    CartScreenContent(
        cartItems = cartItems,
        totalQuantity = totalQuantity,
        selectedTotalPrice = selectedTotalPrice,
        allSelected = allSelected,
        availableVouchers = availableVouchers,
        isLoading = isLoading,
        message = message,
        checkoutError = checkoutError,
        currentAccount = currentAccount,
        onBackButtonClick = onBackButtonClick,
        onLoginClick = onLoginClick,
        onOrderPlaced = onOrderPlaced,
        onClearMessage = cartViewModel::clearMessage,
        onClearCheckoutError = cartViewModel::clearCheckoutError,
        onPreviewVoucherDiscount = cartViewModel::previewVoucherDiscount,
        onPlaceOrder = { shippingAddress, receiverName, receiverPhone, paymentMethod, note, voucherCode, onOrderSuccess ->
            cartViewModel.placeOrderFromCart(
                shippingAddress = shippingAddress,
                receiverName = receiverName,
                receiverPhone = receiverPhone,
                paymentMethod = paymentMethod,
                note = note,
                voucherCode = voucherCode,
                onOrderSuccess = onOrderSuccess
            )
        },
        onSetAllSelected = cartViewModel::setAllSelected,
        onSetItemSelected = cartViewModel::setItemSelected,
        onIncrementQuantity = cartViewModel::incrementQuantity,
        onDecrementQuantity = cartViewModel::decrementQuantity,
        onRemoveFromCart = cartViewModel::removeFromCart,
        navController = navController
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartScreenContent(
    cartItems: List<CartItemWithProduct>,
    totalQuantity: Int,
    selectedTotalPrice: Long,
    allSelected: Boolean,
    availableVouchers: List<Voucher>,
    isLoading: Boolean,
    message: String?,
    checkoutError: CheckoutError?,
    currentAccount: Account?,
    onBackButtonClick: () -> Unit,
    onLoginClick: () -> Unit,
    onOrderPlaced: () -> Unit,
    onClearMessage: () -> Unit,
    onClearCheckoutError: () -> Unit,
    onPreviewVoucherDiscount: (Voucher?) -> Long,
    onPlaceOrder: (
        shippingAddress: String,
        receiverName: String,
        receiverPhone: String,
        paymentMethod: String,
        note: String,
        voucherCode: String,
        onOrderSuccess: () -> Unit
    ) -> Unit,
    onSetAllSelected: (Boolean) -> Unit,
    onSetItemSelected: (Int, Boolean) -> Unit,
    onIncrementQuantity: (CartItemWithProduct) -> Unit,
    onDecrementQuantity: (CartItemWithProduct) -> Unit,
    onRemoveFromCart: (Int) -> Unit,
    navController: NavController
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showCheckoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        val msg = message
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearMessage()
        }
    }

    if (showCheckoutDialog && currentAccount != null) {
        CheckoutDialog(
            account = currentAccount,
            totalAmount = selectedTotalPrice,
            availableVouchers = availableVouchers,
            previewDiscount = onPreviewVoucherDiscount,
            isLoading = isLoading,
            checkoutError = checkoutError,
            onClearCheckoutError = onClearCheckoutError,
            onDismiss = {
                onClearCheckoutError()
                showCheckoutDialog = false
            },
            onConfirm = { receiverName, receiverPhone, shippingAddress, paymentMethod, note, voucherCode ->
                onPlaceOrder(
                    shippingAddress,
                    receiverName,
                    receiverPhone,
                    paymentMethod,
                    note,
                    voucherCode
                ) {
                    showCheckoutDialog = false
                    onOrderPlaced()
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Shopping Cart ($totalQuantity)") },
                navigationIcon = {
                    IconButton(onClick = onBackButtonClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column {
                if (currentAccount != null && cartItems.isNotEmpty()) {
                    HorizontalDivider()
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Total Payment",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatVnd(selectedTotalPrice),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEE4D2D)
                                )
                            }

                            Button(
                                onClick = {
                                    onClearCheckoutError()
                                    showCheckoutDialog = true
                                },
                                enabled = selectedTotalPrice > 0L && !isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEE4D2D))
                            ) {
                                Text("Buy Now")
                            }
                        }
                    }
                }
                NavigationAppBar(
                    navController = navController,
                    cartCount = totalQuantity,
                    isLoggedIn = currentAccount != null,
                    isAdmin = currentAccount?.role == AccountRole.ADMIN,
                    onUnsupportedTabClick = { info ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(info)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        when {
            currentAccount == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "You are not logged in",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Please log in to view your cart and purchase products.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onLoginClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEE4D2D))
                    ) {
                        Text("Log in now")
                    }
                }
            }
            isLoading && cartItems.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            cartItems.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Your cart is empty",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 16.sp
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { checked ->
                                onSetAllSelected(checked)
                            }
                        )
                        Text(
                            text = "Select all (${cartItems.size} items)",
                            fontWeight = FontWeight.Medium
                        )
                    }
                    HorizontalDivider()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(cartItems, key = { it.cartItem.id }) { item ->
                            // Aggregate quantity across all variants of the same product to cap stock
                            val totalForProduct = cartItems
                                .filter { it.product.id == item.product.id }
                                .sumOf { it.cartItem.quantity }

                            CartItemRow(
                                item = item,
                                canIncrement = totalForProduct < item.product.stockQuantity,
                                onToggleSelect = { selected ->
                                    onSetItemSelected(item.cartItem.id, selected)
                                },
                                onIncrement = { onIncrementQuantity(item) },
                                onDecrement = { onDecrementQuantity(item) },
                                onRemove = { onRemoveFromCart(item.cartItem.id) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItemWithProduct,
    canIncrement: Boolean,
    onToggleSelect: (Boolean) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    val quantity = item.cartItem.quantity

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = item.cartItem.isSelected,
            onCheckedChange = onToggleSelect
        )

        ProductThumbnail(
            product = item.product,
            modifier = Modifier.size(72.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.product.displayName(),
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (item.cartItem.variantLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = item.cartItem.variantLabel,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Thành tiền của dòng = đơn giá (đã gồm phân loại) x số lượng
            Text(
                text = formatVnd(item.lineTotalLong),
                color = Color(0xFFEE4D2D),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Text(
                text = if (quantity > 1) {
                    "${formatVnd(item.unitPrice)} × $quantity"
                } else {
                    "${formatVnd(item.unitPrice)} / item"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "In stock: ${item.product.stockQuantity}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Decrease quantity"
                    )
                }

                Text(
                    text = quantity.toString(),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                IconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increase quantity"
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove from cart",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

/**
 * Checkout modal collecting receiver shipping details, payment method, and optional
 * platform/shop voucher code with live subtotal, discount, and final payable breakdown.
 * Mọi lỗi đặt hàng hiển thị ngay trong dialog (vùng cố định phía trên nút xác nhận),
 * vì Snackbar của Scaffold nằm dưới dialog nên người dùng không nhìn thấy.
 */
@Composable
private fun CheckoutDialog(
    account: Account,
    totalAmount: Long,
    availableVouchers: List<Voucher>,
    previewDiscount: (Voucher?) -> Long,
    isLoading: Boolean,
    checkoutError: CheckoutError?,
    onClearCheckoutError: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (
        receiverName: String,
        receiverPhone: String,
        shippingAddress: String,
        paymentMethod: String,
        note: String,
        voucherCode: String
    ) -> Unit
) {
    var receiverName by remember(account.id) { mutableStateOf(account.fullName) }
    var receiverPhone by remember(account.id) { mutableStateOf(account.phone) }
    var shippingAddress by remember(account.id) { mutableStateOf(account.defaultAddress) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.COD) }
    var note by remember { mutableStateOf("") }
    var voucherCode by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val matchedVoucher = remember(voucherCode, availableVouchers) {
        availableVouchers.firstOrNull { it.code.equals(voucherCode.trim(), ignoreCase = true) }
    }
    val discount = remember(matchedVoucher, totalAmount) { previewDiscount(matchedVoucher) }
    val finalTotal = (totalAmount - discount).coerceAtLeast(0L)

    val visibleError: String? = checkoutError?.message ?: validationError

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Confirm Order") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Subtotal: ${formatVnd(totalAmount)}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (discount > 0L) {
                        Text(
                            text = "Voucher Discount: -${formatVnd(discount)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusGreen
                        )
                    }
                    Text(
                        text = "Total Payment: ${formatVnd(finalTotal)}",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEE4D2D)
                    )

                    OutlinedTextField(
                        value = voucherCode,
                        onValueChange = {
                            voucherCode = it.uppercase(Locale.ROOT).trim()
                            onClearCheckoutError()
                        },
                        label = { Text("Voucher Code (optional)") },
                        singleLine = true,
                        isError = checkoutError?.isVoucher == true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (availableVouchers.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(availableVouchers, key = { it.id }) { voucher ->
                                val scopeLabel = if (voucher.scope == VoucherScope.PLATFORM) "All" else "Shop"
                                val selected = voucherCode.equals(voucher.code, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        voucherCode = if (selected) "" else voucher.code
                                        onClearCheckoutError()
                                    },
                                    label = {
                                        Text("${voucher.code} ($scopeLabel)", fontSize = 11.sp)
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = receiverName,
                        onValueChange = {
                            receiverName = it
                            validationError = null
                        },
                        label = { Text("Recipient Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = receiverPhone,
                        onValueChange = {
                            receiverPhone = it
                            validationError = null
                        },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = shippingAddress,
                        onValueChange = {
                            shippingAddress = it
                            validationError = null
                        },
                        label = { Text("Shipping Address") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Payment Method",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            PaymentMethod.COD to "COD",
                            PaymentMethod.BANK_TRANSFER to "Bank Transfer",
                            PaymentMethod.E_WALLET to "E-Wallet"
                        ).forEach { (method, label) ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Vùng lỗi cố định, luôn nhìn thấy ngay phía trên nút xác nhận
                if (visibleError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    DialogErrorBox(text = visibleError)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (receiverName.isBlank() || receiverPhone.isBlank() || shippingAddress.isBlank()) {
                        validationError = "Please enter recipient name, phone number, and address."
                    } else {
                        onConfirm(receiverName, receiverPhone, shippingAddress, paymentMethod, note, voucherCode)
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEE4D2D))
            ) {
                Text("Place Order")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DialogErrorBox(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CartScreenPreview() {
    val navController = rememberNavController()
    CartScreenContent(
        cartItems = emptyList(),
        totalQuantity = 0,
        selectedTotalPrice = 0L,
        allSelected = false,
        availableVouchers = emptyList(),
        isLoading = false,
        message = null,
        checkoutError = null,
        currentAccount = null,
        onBackButtonClick = {},
        onLoginClick = {},
        onOrderPlaced = {},
        onClearMessage = {},
        onClearCheckoutError = {},
        onPreviewVoucherDiscount = { 0L },
        onPlaceOrder = { _, _, _, _, _, _, _ -> },
        onSetAllSelected = {},
        onSetItemSelected = { _, _ -> },
        onIncrementQuantity = {},
        onDecrementQuantity = {},
        onRemoveFromCart = {},
        navController = navController
    )
}