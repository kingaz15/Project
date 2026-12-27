package com.example.project.ui.buyer

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.model.Account
import com.example.project.model.Dispute
import com.example.project.model.DisputeReason
import com.example.project.model.DisputeStatus
import com.example.project.model.Order
import com.example.project.model.OrderItem
import com.example.project.model.OrderStatus
import com.example.project.model.OrderWithItems
import com.example.project.model.SettlementStatus
import com.example.project.model.SupportThreadSummary
import com.example.project.ui.components.EcomOrange
import com.example.project.ui.components.EmptyStateCard
import com.example.project.ui.components.NeutralGray
import com.example.project.ui.components.StatusAmber
import com.example.project.ui.components.StatusBadge
import com.example.project.ui.components.StatusBlue
import com.example.project.ui.components.StatusGreen
import com.example.project.ui.components.StatusPurple
import com.example.project.ui.components.StatusRed
import com.example.project.ui.components.SupportChatDialog
import com.example.project.ui.components.formatTimestamp
import com.example.project.ui.theme.ProjectTheme
import com.example.project.ui.utils.formatVnd
import com.example.project.viewModel.BuyerOrderUiState
import com.example.project.viewModel.BuyerOrderViewModel

/**
 * Stateful buyer post-purchase screen connecting [BuyerOrderViewModel] to [BuyerOrdersContent].
 */
@Composable
fun BuyerOrdersScreen(
    currentAccount: Account?,
    onBackClick: () -> Unit,
    onLoginClick: () -> Unit,
    buyerOrderViewModel: BuyerOrderViewModel = viewModel()
) {
    val uiState by buyerOrderViewModel.uiState.collectAsState()
    val buyerId = currentAccount?.id

    LaunchedEffect(buyerId) {
        if (buyerId != null) {
            buyerOrderViewModel.loadBuyerData(buyerId)
        }
    }

    BuyerOrdersContent(
        currentAccount = currentAccount,
        uiState = uiState,
        onBackClick = onBackClick,
        onLoginClick = onLoginClick,
        onClearSnackbar = { buyerOrderViewModel.clearMessage() },
        onCancelOrder = { orderId ->
            buyerId?.let { buyerOrderViewModel.cancelOrder(it, orderId) }
        },
        onConfirmReceived = { orderId ->
            buyerId?.let { buyerOrderViewModel.confirmOrderReceived(it, orderId) }
        },
        onSubmitDispute = { orderId, reason, desc ->
            buyerId?.let { buyerOrderViewModel.submitDispute(it, orderId, reason, desc) }
        },
        onOpenChat = { vendorId, shopName, orderId ->
            buyerId?.let { buyerOrderViewModel.openChatWithVendor(it, vendorId, shopName, orderId) }
        },
        onCloseChat = { buyerOrderViewModel.closeChat() },
        onSendMessage = { text ->
            buyerId?.let { buyerOrderViewModel.sendMessage(it, text) }
        }
    )
}

/**
 * Stateless buyer dashboard with two tabs (My Orders and Shop Support Chats),
 * plus modal dialogs for confirming receipt, reporting an order dispute, and chatting with a vendor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyerOrdersContent(
    currentAccount: Account?,
    uiState: BuyerOrderUiState,
    onBackClick: () -> Unit,
    onLoginClick: () -> Unit,
    onClearSnackbar: () -> Unit,
    onCancelOrder: (Int) -> Unit,
    onConfirmReceived: (Int) -> Unit,
    onSubmitDispute: (Int, String, String) -> Unit,
    onOpenChat: (Int, String, Int?) -> Unit,
    onCloseChat: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var orderForDispute by remember { mutableStateOf<Order?>(null) }
    var orderPendingConfirm by remember { mutableStateOf<Order?>(null) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearSnackbar()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("My Orders & Support", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EcomOrange,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        if (currentAccount == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Please log in to view your orders", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onLoginClick,
                    colors = ButtonDefaults.buttonColors(containerColor = EcomOrange)
                ) {
                    Text("Log In")
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = EcomOrange
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Orders (${uiState.orders.size})", fontWeight = FontWeight.SemiBold) }
                )
                val unread = uiState.supportThreads.sumOf { it.unreadCount }
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        Text(
                            text = if (unread > 0) "Shop Chat ($unread)" else "Shop Chat",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                )
            }

            if (uiState.isLoading && uiState.orders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EcomOrange)
                }
            } else if (selectedTabIndex == 0) {
                BuyerOrdersList(
                    orders = uiState.orders,
                    disputesByOrderId = uiState.disputesByOrderId,
                    shopNamesByVendorId = uiState.shopNamesByVendorId,
                    onCancelOrder = onCancelOrder,
                    onConfirmReceived = { orderPendingConfirm = it },
                    onOpenDispute = { orderForDispute = it },
                    onOpenChat = onOpenChat
                )
            } else {
                BuyerChatThreadsList(
                    threads = uiState.supportThreads,
                    onOpenThread = { thread ->
                        onOpenChat(thread.vendorId, thread.vendorShopName, thread.orderId)
                    }
                )
            }
        }
    }

    orderPendingConfirm?.let { targetOrder ->
        ConfirmReceiptDialog(
            order = targetOrder,
            onDismiss = { orderPendingConfirm = null },
            onConfirm = {
                onConfirmReceived(targetOrder.id)
                orderPendingConfirm = null
            }
        )
    }

    orderForDispute?.let { targetOrder ->
        OpenDisputeDialog(
            order = targetOrder,
            onDismiss = { orderForDispute = null },
            onSubmit = { reason, description ->
                onSubmitDispute(targetOrder.id, reason, description)
                orderForDispute = null
            }
        )
    }

    val activeVendorId = uiState.activeChatVendorId
    if (activeVendorId != null && currentAccount != null) {
        SupportChatDialog(
            title = "Shop: ${uiState.activeChatShopName}",
            currentUserId = currentAccount.id,
            messages = uiState.activeChatMessages,
            onDismiss = onCloseChat,
            onSendMessage = onSendMessage
        )
    }
}

/** Displays the buyer's order cards with status badges, receipt confirmation, dispute verdicts, and chat actions. */
@Composable
private fun BuyerOrdersList(
    orders: List<OrderWithItems>,
    disputesByOrderId: Map<Int, Dispute>,
    shopNamesByVendorId: Map<Int, String>,
    onCancelOrder: (Int) -> Unit,
    onConfirmReceived: (Order) -> Unit,
    onOpenDispute: (Order) -> Unit,
    onOpenChat: (Int, String, Int?) -> Unit
) {
    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No orders placed yet",
                subtitle = "Your purchase history and delivery tracking will appear here."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(orders, key = { it.order.id }) { orderWithItems ->
            val order = orderWithItems.order
            val shopName = order.vendorId?.let { shopNamesByVendorId[it] } ?: "Marketplace Shop"
            val dispute = disputesByOrderId[order.id]

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = shopName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = order.orderCode, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(text = order.status, color = buyerOrderStatusColor(order.status))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    orderWithItems.items.forEach { item ->
                        Text(
                            text = "• ${item.productNameSnapshot} × ${item.quantity} — ${formatVnd(item.lineTotal)}",
                            fontSize = 12.sp
                        )
                    }
                    if (order.voucherCode.isNotBlank() && order.discountAmount > 0) {
                        Text(
                            text = "Voucher ${order.voucherCode}: -${formatVnd(order.discountAmount)}",
                            fontSize = 12.sp,
                            color = StatusGreen
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Paid: ${formatVnd(order.totalAmount)}",
                            fontWeight = FontWeight.Bold,
                            color = EcomOrange,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatTimestamp(order.createdAt),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (dispute != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val disputeColor = when (dispute.status) {
                            DisputeStatus.OPEN -> StatusAmber
                            DisputeStatus.REFUNDED_TO_BUYER -> StatusGreen
                            else -> StatusRed
                        }
                        StatusBadge(text = "Dispute: ${dispute.status}", color = disputeColor)
                        if (dispute.adminDecisionNote.isNotBlank()) {
                            Text(
                                text = "Admin verdict: ${dispute.adminDecisionNote}",
                                fontSize = 12.sp,
                                color = StatusBlue,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    val canConfirmReceived = order.status == OrderStatus.DELIVERED &&
                        order.settlementStatus == SettlementStatus.HELD &&
                        dispute == null
                    val isReceiptConfirmed = order.status == OrderStatus.DELIVERED &&
                        order.settlementStatus == SettlementStatus.RELEASED

                    if (isReceiptConfirmed) {
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusBadge(text = "Received Confirmed", color = StatusGreen)
                    } else if (canConfirmReceived) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Delivered — confirm receipt to release payment to the shop.",
                            fontSize = 12.sp,
                            color = StatusAmber
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { onConfirmReceived(order) },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Confirm Received", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (order.vendorId != null) {
                            OutlinedButton(
                                onClick = { onOpenChat(order.vendorId, shopName, order.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Chat Shop", fontSize = 12.sp)
                            }
                        }
                        if (order.status == OrderStatus.PENDING) {
                            OutlinedButton(
                                onClick = { onCancelOrder(order.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel", fontSize = 12.sp, color = StatusRed)
                            }
                        } else if (dispute == null &&
                            order.status != OrderStatus.CANCELLED &&
                            order.status != OrderStatus.REFUNDED &&
                            order.settlementStatus != SettlementStatus.RELEASED
                        ) {
                            Button(
                                onClick = { onOpenDispute(order) },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusAmber),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Report Issue", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Displays the buyer's active customer-support chat threads across vendor shops. */
@Composable
private fun BuyerChatThreadsList(
    threads: List<SupportThreadSummary>,
    onOpenThread: (SupportThreadSummary) -> Unit
) {
    if (threads.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No conversations yet",
                subtitle = "Tap 'Chat Shop' on any order to message the vendor directly."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(threads, key = { "${it.vendorId}_${it.buyerId}" }) { thread ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenThread(thread) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = EcomOrange,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = thread.vendorShopName.ifBlank { "Vendor #${thread.vendorId}" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = thread.lastMessage,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatTimestamp(thread.lastTimestamp),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (thread.unreadCount > 0) {
                        StatusBadge(text = "${thread.unreadCount} new", color = EcomOrange)
                    }
                }
            }
        }
    }
}

/** Modal form letting a buyer pick a dispute category and explain the issue for admin arbitration. */
@Composable
private fun OpenDisputeDialog(
    order: Order,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var selectedReason by remember { mutableStateOf(DisputeReason.DEFECTIVE_ITEM) }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Order Issue", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Order: ${order.orderCode}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(text = "Select reason:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        DisputeReason.DEFECTIVE_ITEM to "Defective",
                        DisputeReason.NOT_RECEIVED to "Not Received"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedReason == key,
                            onClick = { selectedReason = key },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        DisputeReason.WRONG_ITEM to "Wrong Item",
                        DisputeReason.OTHER to "Other"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedReason == key,
                            onClick = { selectedReason = key },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; error = null },
                    label = { Text("Describe the issue for Admin arbitration") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (description.isBlank()) {
                        error = "Please describe the problem"
                    } else {
                        onSubmit(selectedReason, description.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EcomOrange)
            ) {
                Text("Submit Dispute")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/** Confirmation dialog ensuring the buyer verifies received items before releasing escrow to the shop. */
@Composable
private fun ConfirmReceiptDialog(
    order: Order,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Order Received", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Order: ${order.orderCode} (${formatVnd(order.totalAmount)})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Confirm that you have received all items in good condition. Payment will be released to the shop for withdrawal and you will no longer be able to file a dispute for this order.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
            ) {
                Text("Confirm Received")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun buyerOrderStatusColor(status: String): Color = when (status) {
    OrderStatus.PENDING -> StatusAmber
    OrderStatus.CONFIRMED -> StatusBlue
    OrderStatus.SHIPPING -> StatusPurple
    OrderStatus.DELIVERED -> StatusGreen
    OrderStatus.CANCELLED, OrderStatus.REFUNDED -> StatusRed
    else -> NeutralGray
}

@Preview(showBackground = true)
@Composable
private fun BuyerOrdersPreview() {
    ProjectTheme {
        BuyerOrdersContent(
            currentAccount = Account(
                id = 2,
                username = "user",
                email = "user@example.com",
                fullName = "Nguyen Van Khach"
            ),
            uiState = BuyerOrderUiState(
                orders = listOf(
                    OrderWithItems(
                        order = Order(
                            id = 1,
                            accountId = 2,
                            vendorId = 3,
                            orderCode = "ORD-SEED-SHIPPING-02",
                            totalAmount = 1_190_000,
                            shippingAddress = "123 Le Loi, Q1",
                            receiverName = "Nguyen Van Khach",
                            receiverPhone = "0901234567",
                            status = OrderStatus.DELIVERED,
                            settlementStatus = SettlementStatus.HELD
                        ),
                        items = listOf(
                            OrderItem(
                                id = 1,
                                orderId = 1,
                                productId = 2,
                                productNameSnapshot = "Sony WH-CH520 Headphones",
                                unitPriceSnapshot = 1_190_000,
                                quantity = 1
                            )
                        )
                    )
                ),
                shopNamesByVendorId = mapOf(3 to "Lazada Tech & Home Official")
            ),
            onBackClick = {},
            onLoginClick = {},
            onClearSnackbar = {},
            onCancelOrder = {},
            onConfirmReceived = {},
            onSubmitDispute = { _, _, _ -> },
            onOpenChat = { _, _, _ -> },
            onCloseChat = {},
            onSendMessage = {}
        )
    }
}
