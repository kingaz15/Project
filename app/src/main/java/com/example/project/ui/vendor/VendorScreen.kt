package com.example.project.ui.vendor

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.model.Account
import com.example.project.model.AccountRole
import com.example.project.model.Category
import com.example.project.model.DiscountType
import com.example.project.model.OrderStatus
import com.example.project.model.OrderWithItems
import com.example.project.model.ProductModerationStatus
import com.example.project.model.Products
import com.example.project.model.SettlementStatus
import com.example.project.model.SupportThreadSummary
import com.example.project.model.VendorApprovalStatus
import com.example.project.model.VendorFinanceSummary
import com.example.project.model.VendorProfile
import com.example.project.model.Voucher
import com.example.project.model.Withdrawal
import com.example.project.model.WithdrawalStatus
import com.example.project.ui.components.DashboardMetricCard
import com.example.project.ui.components.EcomOrange
import com.example.project.ui.components.EcomOrangeLight
import com.example.project.ui.components.EmptyStateCard
import com.example.project.ui.components.NeutralGray
import com.example.project.ui.components.StatusAmber
import com.example.project.ui.components.StatusBadge
import com.example.project.ui.components.StatusBlue
import com.example.project.ui.components.StatusGreen
import com.example.project.ui.components.StatusPurple
import com.example.project.ui.components.StatusRed
import com.example.project.ui.components.SupportChatDialog
import com.example.project.ui.components.VoucherFormDialog
import com.example.project.ui.components.formatTimestamp
import com.example.project.ui.theme.ProjectTheme
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.displayName
import com.example.project.ui.utils.formatVnd
import com.example.project.viewModel.AccountViewModel
import com.example.project.viewModel.VendorUiState
import com.example.project.viewModel.VendorViewModel

private enum class VendorTab(val label: String) {
    OVERVIEW("Revenue"),
    INVENTORY("Inventory"),
    ORDERS("Orders"),
    VOUCHERS("Vouchers"),
    PROFILE("Shop Profile"),
    SUPPORT("Support")
}

/**
 * Stateful entry point for the Vendor Center, connecting [AccountViewModel] and [VendorViewModel]
 * to [VendorDashboardContent].
 */
@Composable
fun VendorScreen(
    accountViewModel: AccountViewModel,
    onBackToHomeClick: () -> Unit,
    onLogoutClick: () -> Unit,
    vendorViewModel: VendorViewModel = viewModel()
) {
    val currentAccount by accountViewModel.account.collectAsState()
    val uiState by vendorViewModel.uiState.collectAsState()
    val vendorId = currentAccount?.id

    LaunchedEffect(vendorId) {
        if (vendorId != null) {
            vendorViewModel.loadDashboard(vendorId)
        }
    }

    VendorDashboardContent(
        account = currentAccount,
        uiState = uiState,
        onBackToHomeClick = onBackToHomeClick,
        onLogoutClick = {
            accountViewModel.logout()
            onLogoutClick()
        },
        onClearSnackbar = { vendorViewModel.clearMessage() },
        onRetryLoad = { vendorId?.let { vendorViewModel.loadDashboard(it) } },
        onAddProduct = { name, price, stock, desc, catId, imgUrl, isLazMall ->
            vendorId?.let {
                vendorViewModel.addProduct(it, name, price, stock, desc, catId, imgUrl, isLazMall)
            }
        },
        onUpdateProduct = { product, resubmit ->
            vendorId?.let { vendorViewModel.updateProduct(it, product, resubmit) }
        },
        onDeleteProduct = { productId ->
            vendorId?.let { vendorViewModel.deleteProduct(it, productId) }
        },
        onUpdateOrderStatus = { orderId, status ->
            vendorId?.let { vendorViewModel.updateOrderStatus(it, orderId, status) }
        },
        onCreateVoucher = { code, title, type, value, minOrder, maxCap, limit ->
            vendorId?.let {
                vendorViewModel.createVoucher(it, code, title, type, value, minOrder, maxCap, limit)
            }
        },
        onToggleVoucher = { voucherId, active ->
            vendorId?.let { vendorViewModel.toggleVoucherActive(it, voucherId, active) }
        },
        onDeleteVoucher = { voucherId ->
            vendorId?.let { vendorViewModel.deleteVoucher(it, voucherId) }
        },
        onSaveProfile = { profile -> vendorViewModel.saveShopProfile(profile) },
        onRequestWithdrawal = { amount, bankInfo ->
            vendorId?.let { vendorViewModel.requestWithdrawal(it, amount, bankInfo) }
        },
        onOpenSupportThread = { buyerId, buyerName ->
            vendorId?.let { vendorViewModel.openSupportThread(it, buyerId, buyerName) }
        },
        onCloseSupportThread = { vendorViewModel.closeSupportThread() },
        onSendSupportReply = { buyerId, content ->
            vendorId?.let { vendorViewModel.sendSupportReply(it, buyerId, content) }
        }
    )
}

/**
 * Stateless 6-tab Vendor Center shell (Revenue, Inventory, Orders, Vouchers, Shop Profile, Support)
 * with role access guard, contextual FABs, and modal forms for products, vouchers, withdrawals, and chat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorDashboardContent(
    account: Account?,
    uiState: VendorUiState,
    onBackToHomeClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onClearSnackbar: () -> Unit,
    onRetryLoad: () -> Unit,
    onAddProduct: (String, Int, Int, String, Int?, String, Boolean) -> Unit,
    onUpdateProduct: (Products, Boolean) -> Unit,
    onDeleteProduct: (Int) -> Unit,
    onUpdateOrderStatus: (Int, String) -> Unit,
    onCreateVoucher: (String, String, String, Int, Int, Int, Int) -> Unit,
    onToggleVoucher: (Int, Boolean) -> Unit,
    onDeleteVoucher: (Int) -> Unit,
    onSaveProfile: (VendorProfile) -> Unit,
    onRequestWithdrawal: (Int, String) -> Unit,
    onOpenSupportThread: (Int, String) -> Unit,
    onCloseSupportThread: () -> Unit,
    onSendSupportReply: (Int, String) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedTab = VendorTab.entries[selectedTabIndex]

    var showAddProductDialog by remember { mutableStateOf(false) }
    var productToEdit by remember { mutableStateOf<Products?>(null) }
    var showCreateVoucherDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    val isApproved = uiState.profile?.approvalStatus == VendorApprovalStatus.APPROVED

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
                title = {
                    Column {
                        Text("Vendor Center", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        uiState.profile?.shopName?.takeIf { it.isNotBlank() }?.let { shop ->
                            Text(
                                text = shop,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackToHomeClick) {
                        Icon(imageVector = Icons.Default.Home, contentDescription = "Storefront")
                    }
                },
                actions = {
                    IconButton(onClick = onLogoutClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Log out"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EcomOrange,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                VendorTab.INVENTORY -> if (isApproved) {
                    ExtendedFloatingActionButton(
                        onClick = { showAddProductDialog = true },
                        containerColor = EcomOrange,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Add Product") }
                    )
                }
                VendorTab.VOUCHERS -> if (isApproved) {
                    ExtendedFloatingActionButton(
                        onClick = { showCreateVoucherDialog = true },
                        containerColor = EcomOrange,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Default.LocalOffer, contentDescription = null) },
                        text = { Text("New Voucher") }
                    )
                }
                VendorTab.OVERVIEW -> if (isApproved && uiState.financeSummary.availableBalance > 0L) {
                    ExtendedFloatingActionButton(
                        onClick = { showWithdrawDialog = true },
                        containerColor = StatusGreen,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Default.Payments, contentDescription = null) },
                        text = { Text("Withdraw") }
                    )
                }
                else -> Unit
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            uiState.profile?.let { profile ->
                if (profile.approvalStatus != VendorApprovalStatus.APPROVED) {
                    VendorApprovalBanner(profile = profile)
                }
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = EcomOrange,
                edgePadding = 8.dp
            ) {
                VendorTab.entries.forEachIndexed { index, tab ->
                    val badgeCount = when (tab) {
                        VendorTab.ORDERS -> uiState.orders.count { it.order.status == OrderStatus.PENDING }
                        VendorTab.SUPPORT -> uiState.supportThreads.sumOf { it.unreadCount }
                        else -> 0
                    }
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Text(
                                text = if (badgeCount > 0) "${tab.label} ($badgeCount)" else tab.label,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            when {
                uiState.isLoading && uiState.profile == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EcomOrange)
                    }
                }
                uiState.errorMessage != null && uiState.profile == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(uiState.errorMessage, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onRetryLoad) { Text("Retry") }
                    }
                }
                else -> {
                    when (selectedTab) {
                        VendorTab.OVERVIEW -> VendorOverviewTab(
                            profile = uiState.profile,
                            summary = uiState.financeSummary,
                            withdrawals = uiState.withdrawals,
                            disputesCount = uiState.disputes.size,
                            canWithdraw = isApproved && uiState.financeSummary.availableBalance > 0L,
                            onWithdrawClick = { showWithdrawDialog = true }
                        )
                        VendorTab.INVENTORY -> VendorInventoryTab(
                            products = uiState.products,
                            onEditProduct = { productToEdit = it },
                            onDeleteProduct = onDeleteProduct
                        )
                        VendorTab.ORDERS -> VendorOrdersTab(
                            orders = uiState.orders,
                            onUpdateStatus = onUpdateOrderStatus,
                            onChatWithBuyer = { buyerId, buyerName ->
                                onOpenSupportThread(buyerId, buyerName)
                            }
                        )
                        VendorTab.VOUCHERS -> VendorVouchersTab(
                            vouchers = uiState.vouchers,
                            onToggleActive = onToggleVoucher,
                            onDelete = onDeleteVoucher
                        )
                        VendorTab.PROFILE -> VendorProfileTab(
                            profile = uiState.profile,
                            onSaveProfile = onSaveProfile
                        )
                        VendorTab.SUPPORT -> VendorSupportTab(
                            threads = uiState.supportThreads,
                            onOpenThread = { thread ->
                                onOpenSupportThread(thread.buyerId, thread.buyerName)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddProductDialog) {
        VendorProductFormDialog(
            title = "Add New Product",
            existing = null,
            categories = uiState.categories,
            onDismiss = { showAddProductDialog = false },
            onSave = { name, price, stock, desc, catId, imgUrl, isLazMall, _ ->
                onAddProduct(name, price, stock, desc, catId, imgUrl, isLazMall)
                showAddProductDialog = false
            }
        )
    }

    productToEdit?.let { editing ->
        VendorProductFormDialog(
            title = "Edit Product",
            existing = editing,
            categories = uiState.categories,
            onDismiss = { productToEdit = null },
            onSave = { name, price, stock, desc, catId, imgUrl, isLazMall, resubmit ->
                onUpdateProduct(
                    editing.copy(
                        name = name,
                        Price = price,
                        stockQuantity = stock,
                        description = desc,
                        categoryId = catId,
                        imageKey = imgUrl,
                        isLazMall = isLazMall
                    ),
                    resubmit
                )
                productToEdit = null
            }
        )
    }

    if (showCreateVoucherDialog) {
        VoucherFormDialog(
            dialogTitle = "Create Shop Voucher",
            onDismiss = { showCreateVoucherDialog = false },
            onCreate = { code, title, type, value, minOrder, maxCap, limit ->
                onCreateVoucher(code, title, type, value, minOrder, maxCap, limit)
                showCreateVoucherDialog = false
            }
        )
    }

    if (showWithdrawDialog) {
        WithdrawRequestDialog(
            availableBalance = uiState.financeSummary.availableBalance,
            defaultBankInfo = uiState.profile?.bankAccountInfo.orEmpty(),
            onDismiss = { showWithdrawDialog = false },
            onSubmit = { amount, bankInfo ->
                onRequestWithdrawal(amount, bankInfo)
                showWithdrawDialog = false
            }
        )
    }

    val activeBuyerId = uiState.activeChatBuyerId
    if (activeBuyerId != null && account != null) {
        SupportChatDialog(
            title = "Customer: ${uiState.activeChatBuyerName.ifBlank { "Buyer #$activeBuyerId" }}",
            currentUserId = account.id,
            messages = uiState.activeChatMessages,
            onDismiss = onCloseSupportThread,
            onSendMessage = { text -> onSendSupportReply(activeBuyerId, text) }
        )
    }
}

/** Warning banner shown at the top of Vendor Center while a shop is PENDING, REJECTED, or SUSPENDED. */
@Composable
private fun VendorApprovalBanner(profile: VendorProfile) {
    val bgColor = when (profile.approvalStatus) {
        VendorApprovalStatus.PENDING -> StatusAmber
        else -> StatusRed
    }
    val message = when (profile.approvalStatus) {
        VendorApprovalStatus.PENDING -> "Your shop is awaiting Admin approval. Product listing, vouchers, and withdrawals are temporarily locked."
        VendorApprovalStatus.REJECTED -> "Shop application rejected: ${profile.rejectionReason.ifBlank { "Contact platform admin." }}"
        else -> "Your shop has been suspended: ${profile.rejectionReason.ifBlank { "Contact platform admin." }}"
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor.copy(alpha = 0.14f))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(text = message, color = bgColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

/** Tab 1 — Revenue & Payouts: displays sales/commission/escrow/available KPIs, withdrawal CTA, and payout history. */
@Composable
private fun VendorOverviewTab(
    profile: VendorProfile?,
    summary: VendorFinanceSummary,
    withdrawals: List<Withdrawal>,
    disputesCount: Int,
    canWithdraw: Boolean,
    onWithdrawClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(EcomOrange, EcomOrangeLight)))
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        text = profile?.shopName ?: "Vendor Shop",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Available to withdraw",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 12.sp
                    )
                    Text(
                        text = formatVnd(summary.availableBalance),
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(
                            text = "Status: ${profile?.approvalStatus ?: "UNKNOWN"}",
                            color = Color.White
                        )
                        if (canWithdraw) {
                            OutlinedButton(
                                onClick = onWithdrawClick,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text("Request Payout", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(
                        title = "Gross Sales",
                        value = formatVnd(summary.grossSales),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accent = EcomOrange,
                        subtitle = "${summary.totalOrders} orders",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = "Escrow Held",
                        value = formatVnd(summary.heldBalance),
                        icon = Icons.Default.AccountBalanceWallet,
                        accent = StatusAmber,
                        subtitle = "Awaiting buyer confirm",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(
                        title = "Commission Fee",
                        value = formatVnd(summary.platformCommission),
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        accent = StatusBlue,
                        subtitle = "Platform share",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = "Paid Out",
                        value = formatVnd(summary.withdrawnApproved),
                        icon = Icons.Default.Payments,
                        accent = StatusGreen,
                        subtitle = if (summary.withdrawnPending > 0) "Pending: ${formatVnd(summary.withdrawnPending)}" else "$disputesCount disputes",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Text(
                text = "Withdrawal History",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        if (withdrawals.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No withdrawal requests yet",
                    subtitle = "Funds release into your available balance once buyers confirm receipt of delivered orders."
                )
            }
        } else {
            items(withdrawals, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formatVnd(item.amount),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                            val badgeColor = when (item.status) {
                                WithdrawalStatus.APPROVED -> StatusGreen
                                WithdrawalStatus.REJECTED -> StatusRed
                                else -> StatusAmber
                            }
                            StatusBadge(text = item.status, color = badgeColor)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Bank: ${item.bankInfo}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "Requested: ${formatTimestamp(item.createdAt)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.adminNote.isNotBlank()) {
                            Text(
                                text = "Admin note: ${item.adminNote}",
                                fontSize = 12.sp,
                                color = StatusBlue,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Tab 2 — Inventory: lists shop products with stock counts, admin moderation badges, edit/resubmit, and deactivate actions. */
@Composable
private fun VendorInventoryTab(
    products: List<Products>,
    onEditProduct: (Products) -> Unit,
    onDeleteProduct: (Int) -> Unit
) {
    if (products.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "Your inventory is empty",
                subtitle = "Tap 'Add Product' to list your first item for Admin moderation."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(products, key = { it.id }) { product ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductThumbnail(product = product, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.displayName(),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatVnd(product.Price)} · Stock: ${product.stockQuantity}",
                            color = EcomOrange,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val modColor = when (product.moderationStatus) {
                                ProductModerationStatus.APPROVED -> StatusGreen
                                ProductModerationStatus.REJECTED -> StatusRed
                                else -> StatusAmber
                            }
                            StatusBadge(text = product.moderationStatus, color = modColor)
                            if (!product.isActive) {
                                StatusBadge(text = "INACTIVE", color = NeutralGray)
                            }
                        }
                        if (product.moderationNote.isNotBlank()) {
                            Text(
                                text = "Note: ${product.moderationNote}",
                                fontSize = 11.sp,
                                color = StatusRed,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                    IconButton(onClick = { onEditProduct(product) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = StatusBlue)
                    }
                    IconButton(onClick = { onDeleteProduct(product.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Deactivate", tint = StatusRed)
                    }
                }
            }
        }
    }
}

/** Tab 3 — Orders: manages incoming shop orders, fulfillment status progression, settlement badges, and buyer chat shortcuts. */
@Composable
private fun VendorOrdersTab(
    orders: List<OrderWithItems>,
    onUpdateStatus: (Int, String) -> Unit,
    onChatWithBuyer: (Int, String) -> Unit
) {
    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No orders yet",
                subtitle = "Orders containing your shop's products will appear here automatically."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(orders, key = { it.order.id }) { orderWithItems ->
            val order = orderWithItems.order
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = order.orderCode,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(text = order.status, color = orderStatusColor(order.status))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Buyer: ${order.receiverName} · ${order.receiverPhone}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Address: ${order.shippingAddress}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    orderWithItems.items.forEach { item ->
                        Text(
                            text = "• ${item.productNameSnapshot} × ${item.quantity} (${formatVnd(item.lineTotal)})",
                            fontSize = 12.sp
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total: ${formatVnd(order.totalAmount)} | Net: ${formatVnd(order.vendorNetAmount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EcomOrange
                            )
                            val settlementLabel = when {
                                order.status == OrderStatus.DELIVERED &&
                                    order.settlementStatus == SettlementStatus.HELD ->
                                    "HELD (Awaiting buyer confirm)"
                                order.settlementStatus == SettlementStatus.RELEASED ->
                                    "RELEASED (Ready to withdraw)"
                                else -> order.settlementStatus
                            }
                            Text(
                                text = "Commission: ${formatVnd(order.platformCommissionAmount)} · Settlement: $settlementLabel",
                                fontSize = 11.sp,
                                color = if (order.settlementStatus == SettlementStatus.RELEASED) {
                                    StatusGreen
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = { onChatWithBuyer(order.accountId, order.receiverName) }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = "Chat with buyer",
                                tint = StatusBlue
                            )
                        }
                    }

                    val nextAction = when (order.status) {
                        OrderStatus.PENDING -> OrderStatus.CONFIRMED to "Confirm Order"
                        OrderStatus.CONFIRMED -> OrderStatus.SHIPPING to "Mark as Shipping"
                        OrderStatus.SHIPPING -> OrderStatus.DELIVERED to "Mark as Delivered"
                        else -> null
                    }
                    if (nextAction != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onUpdateStatus(order.id, nextAction.first) },
                                colors = ButtonDefaults.buttonColors(containerColor = EcomOrange),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(nextAction.second, fontSize = 12.sp)
                            }
                            if (order.status == OrderStatus.PENDING) {
                                OutlinedButton(
                                    onClick = { onUpdateStatus(order.id, OrderStatus.CANCELLED) }
                                ) {
                                    Text("Cancel", fontSize = 12.sp, color = StatusRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tab 4 — Vouchers: displays shop-scoped vouchers with active toggle switches and deletion controls. */
@Composable
private fun VendorVouchersTab(
    vouchers: List<Voucher>,
    onToggleActive: (Int, Boolean) -> Unit,
    onDelete: (Int) -> Unit
) {
    if (vouchers.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No shop vouchers yet",
                subtitle = "Create exclusive discount codes to boost your shop's conversion rate."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(vouchers, key = { it.id }) { voucher ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge(text = voucher.code, color = EcomOrange)
                            Text(
                                text = if (voucher.discountType == DiscountType.PERCENT) "${voucher.discountValue}% OFF" else formatVnd(voucher.discountValue),
                                fontWeight = FontWeight.Bold,
                                color = StatusGreen,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = voucher.title, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(
                            text = "Min order: ${formatVnd(voucher.minOrderAmount)} · Used: ${voucher.usedCount}/${voucher.usageLimit}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = voucher.isActive,
                        onCheckedChange = { onToggleActive(voucher.id, it) }
                    )
                    IconButton(onClick = { onDelete(voucher.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusRed)
                    }
                }
            }
        }
    }
}

/** Tab 5 — Shop Profile: form for editing shop name, description, phone, address, and bank payout details. */
@Composable
private fun VendorProfileTab(
    profile: VendorProfile?,
    onSaveProfile: (VendorProfile) -> Unit
) {
    if (profile == null) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(title = "Shop profile not found", subtitle = "Contact platform administrator.")
        }
        return
    }

    var shopName by remember(profile.id) { mutableStateOf(profile.shopName) }
    var description by remember(profile.id) { mutableStateOf(profile.description) }
    var address by remember(profile.id) { mutableStateOf(profile.address) }
    var phone by remember(profile.id) { mutableStateOf(profile.phone) }
    var bankAccountInfo by remember(profile.id) { mutableStateOf(profile.bankAccountInfo) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = EcomOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Shop Profile Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("Shop Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Business Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Warehouse / Pickup Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bankAccountInfo,
                    onValueChange = { bankAccountInfo = it },
                    label = { Text("Bank Payout Account (Bank - Number - Name)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Shop Description & Policy") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (shopName.isNotBlank()) {
                            onSaveProfile(
                                profile.copy(
                                    shopName = shopName,
                                    description = description,
                                    address = address,
                                    phone = phone,
                                    bankAccountInfo = bankAccountInfo
                                )
                            )
                        }
                    },
                    enabled = shopName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EcomOrange),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Shop Profile")
                }
            }
        }
    }
}

/** Tab 6 — Customer Support: inbox of buyer conversations with unread message counters. */
@Composable
private fun VendorSupportTab(
    threads: List<SupportThreadSummary>,
    onOpenThread: (SupportThreadSummary) -> Unit
) {
    if (threads.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No customer messages yet",
                subtitle = "Customer inquiries about orders and products will appear here."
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
                            text = thread.buyerName.ifBlank { "Customer #${thread.buyerId}" },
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

/** Modal form for adding a new product (enters PENDING review) or editing/resubmitting an existing shop listing. */
@Composable
private fun VendorProductFormDialog(
    title: String,
    existing: Products?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        price: Int,
        stock: Int,
        description: String,
        categoryId: Int?,
        imageUrl: String,
        isLazMall: Boolean,
        resubmitForModeration: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var priceText by remember { mutableStateOf(existing?.Price?.toString().orEmpty()) }
    var stockText by remember { mutableStateOf(existing?.stockQuantity?.toString() ?: "10") }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var imageUrl by remember { mutableStateOf(existing?.imageKey.orEmpty()) }
    var selectedCategoryId by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id) }
    var isLazMall by remember { mutableStateOf(existing?.isLazMall ?: false) }
    var resubmit by remember { mutableStateOf(existing?.moderationStatus == ProductModerationStatus.REJECTED) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit); error = null },
                        label = { Text("Price (VND)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter(Char::isDigit); error = null },
                        label = { Text("Stock") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("Image URL (https://...) or drawable key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (categories.isNotEmpty()) {
                    Text("Category", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.take(3).forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name, fontSize = 11.sp, maxLines = 1) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("LazMall Authentic", modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Switch(checked = isLazMall, onCheckedChange = { isLazMall = it })
                }
                if (existing != null && existing.moderationStatus == ProductModerationStatus.REJECTED) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Resubmit for Admin Review", modifier = Modifier.weight(1f), fontSize = 13.sp)
                        Switch(checked = resubmit, onCheckedChange = { resubmit = it })
                    }
                }
                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toIntOrNull()
                    val stock = stockText.toIntOrNull()
                    error = when {
                        name.isBlank() -> "Product name is required"
                        price == null || price <= 0 -> "Enter a valid price > 0"
                        stock == null || stock < 0 -> "Enter valid stock >= 0"
                        else -> null
                    }
                    if (error == null && price != null && stock != null) {
                        onSave(name, price, stock, description, selectedCategoryId, imageUrl, isLazMall, resubmit)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EcomOrange)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/** Modal form letting a vendor request a bank payout up to their released [availableBalance]. */
@Composable
private fun WithdrawRequestDialog(
    availableBalance: Long,
    defaultBankInfo: String,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    var amountText by remember { mutableStateOf(availableBalance.toString()) }
    var bankInfo by remember { mutableStateOf(defaultBankInfo) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Payout", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Available balance: ${formatVnd(availableBalance)}",
                    color = StatusGreen,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit); error = null },
                    label = { Text("Amount (VND)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bankInfo,
                    onValueChange = { bankInfo = it; error = null },
                    label = { Text("Bank Account Details") },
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
                    val amount = amountText.toIntOrNull()
                    error = when {
                        amount == null || amount <= 0 -> "Enter a valid amount > 0"
                        amount.toLong() > availableBalance -> "Exceeds available balance"
                        bankInfo.isBlank() -> "Bank account info is required"
                        else -> null
                    }
                    if (error == null && amount != null) {
                        onSubmit(amount, bankInfo)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
            ) {
                Text("Submit Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun orderStatusColor(status: String): Color = when (status) {
    OrderStatus.PENDING -> StatusAmber
    OrderStatus.CONFIRMED -> StatusBlue
    OrderStatus.SHIPPING -> StatusPurple
    OrderStatus.DELIVERED -> StatusGreen
    OrderStatus.CANCELLED, OrderStatus.REFUNDED -> StatusRed
    else -> NeutralGray
}

@Preview(showBackground = true)
@Composable
private fun VendorDashboardPreview() {
    ProjectTheme {
        VendorDashboardContent(
            account = Account(
                id = 3,
                username = "vendor",
                email = "vendor@example.com",
                fullName = "Tran Minh Tech",
                role = AccountRole.VENDOR
            ),
            uiState = VendorUiState(
                profile = VendorProfile(
                    id = 1,
                    accountId = 3,
                    shopName = "Lazada Tech & Home Official",
                    approvalStatus = VendorApprovalStatus.APPROVED,
                    bankAccountInfo = "Vietcombank - 0071001234567"
                ),
                financeSummary = VendorFinanceSummary(
                    grossSales = 10_680_000L,
                    platformCommission = 1_068_000L,
                    heldBalance = 1_071_000L,
                    releasedEarnings = 8_541_000L,
                    availableBalance = 8_541_000L,
                    totalOrders = 2,
                    deliveredOrders = 1
                )
            ),
            onBackToHomeClick = {},
            onLogoutClick = {},
            onClearSnackbar = {},
            onRetryLoad = {},
            onAddProduct = { _, _, _, _, _, _, _ -> },
            onUpdateProduct = { _, _ -> },
            onDeleteProduct = {},
            onUpdateOrderStatus = { _, _ -> },
            onCreateVoucher = { _, _, _, _, _, _, _ -> },
            onToggleVoucher = { _, _ -> },
            onDeleteVoucher = {},
            onSaveProfile = {},
            onRequestWithdrawal = { _, _ -> },
            onOpenSupportThread = { _, _ -> },
            onCloseSupportThread = {},
            onSendSupportReply = { _, _ -> }
        )
    }
}
