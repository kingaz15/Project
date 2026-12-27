package com.example.project.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Search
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
import com.example.project.model.DiscountType
import com.example.project.model.Dispute
import com.example.project.model.DisputeStatus
import com.example.project.model.PlatformFinanceSummary
import com.example.project.model.ProductModerationStatus
import com.example.project.model.Products
import com.example.project.model.VendorApprovalStatus
import com.example.project.model.VendorWithAccount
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
import com.example.project.ui.components.VoucherFormDialog
import com.example.project.ui.components.formatTimestamp
import com.example.project.ui.theme.ProjectTheme
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.displayName
import com.example.project.ui.utils.formatVnd
import com.example.project.viewModel.AccountViewModel
import com.example.project.viewModel.AdminUiState
import com.example.project.viewModel.AdminViewModel
import java.util.Locale

private enum class AdminTab(val label: String) {
    OVERVIEW("Finance"),
    VENDORS("Vendors"),
    MODERATION("Moderation"),
    PAYOUTS("Payouts"),
    DISPUTES("Disputes"),
    ACCOUNTS("Accounts"),
    VOUCHERS("Vouchers")
}

/**
 * Stateful entry point for the Admin Governance Console, wiring [AccountViewModel] and
 * [AdminViewModel] into [AdminDashboardContent] and notifying the storefront when catalog data changes.
 */
@Composable
fun AdminScreen(
    accountViewModel: AccountViewModel,
    onBackToHomeClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDataChanged: () -> Unit = {},
    adminViewModel: AdminViewModel = viewModel()
) {
    val currentAccount by accountViewModel.account.collectAsState()
    val uiState by adminViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        adminViewModel.loadDashboard()
    }

    AdminDashboardContent(
        currentAdmin = currentAccount,
        uiState = uiState,
        onBackToHomeClick = onBackToHomeClick,
        onLogoutClick = {
            accountViewModel.logout()
            onLogoutClick()
        },
        onClearSnackbar = { adminViewModel.clearMessage() },
        onRetryLoad = { adminViewModel.loadDashboard() },
        onUpdateDefaultCommission = { rate -> adminViewModel.updateDefaultCommissionRate(rate) },
        onUpdateVendorApproval = { vendorAccountId, status, reason ->
            adminViewModel.updateVendorApproval(vendorAccountId, status, reason)
            onDataChanged()
        },
        onUpdateVendorCommission = { vendorAccountId, rate ->
            adminViewModel.updateVendorCommissionRate(vendorAccountId, rate)
        },
        onModerateProduct = { productId, status, note, isActive ->
            adminViewModel.moderateProduct(productId, status, note, isActive)
            onDataChanged()
        },
        onProcessWithdrawal = { withdrawalId, approve, note ->
            adminViewModel.processWithdrawal(withdrawalId, approve, note)
        },
        onResolveDispute = { disputeId, forceRefund, note ->
            adminViewModel.resolveDispute(disputeId, forceRefund, note)
            onDataChanged()
        },
        onSetAccountActive = { accountId, isActive ->
            adminViewModel.setAccountActive(accountId, currentAccount?.id, isActive)
            onDataChanged()
        },
        onResetAccountPassword = { accountId, newPassword ->
            adminViewModel.resetAccountPassword(accountId, newPassword)
        },
        onCreatePlatformVoucher = { code, title, type, value, minOrder, maxCap, limit ->
            adminViewModel.createPlatformVoucher(code, title, type, value, minOrder, maxCap, limit)
        },
        onTogglePlatformVoucher = { voucherId, active ->
            adminViewModel.togglePlatformVoucher(voucherId, active)
        },
        onDeletePlatformVoucher = { voucherId ->
            adminViewModel.deletePlatformVoucher(voucherId)
        }
    )
}

/**
 * Stateless 7-tab Admin Governance shell (Finance, Vendors, Moderation, Payouts, Disputes, Accounts, Vouchers)
 * with admin role guard, platform voucher FAB, and decision/configuration dialogs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardContent(
    currentAdmin: Account?,
    uiState: AdminUiState,
    onBackToHomeClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onClearSnackbar: () -> Unit,
    onRetryLoad: () -> Unit,
    onUpdateDefaultCommission: (Double) -> Unit,
    onUpdateVendorApproval: (Int, String, String) -> Unit,
    onUpdateVendorCommission: (Int, Double?) -> Unit,
    onModerateProduct: (Int, String, String, Boolean) -> Unit,
    onProcessWithdrawal: (Int, Boolean, String) -> Unit,
    onResolveDispute: (Int, Boolean, String) -> Unit,
    onSetAccountActive: (Int, Boolean) -> Unit,
    onResetAccountPassword: (Int, String) -> Unit,
    onCreatePlatformVoucher: (String, String, String, Int, Int, Int, Int) -> Unit,
    onTogglePlatformVoucher: (Int, Boolean) -> Unit,
    onDeletePlatformVoucher: (Int) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedTab = AdminTab.entries[selectedTabIndex]

    var showCreateVoucherDialog by remember { mutableStateOf(false) }
    var showCommissionDialog by remember { mutableStateOf(false) }
    var vendorForRejectOrSuspend by remember { mutableStateOf<Pair<VendorWithAccount, String>?>(null) }
    var vendorForCommission by remember { mutableStateOf<VendorWithAccount?>(null) }
    var productForReject by remember { mutableStateOf<Products?>(null) }
    var withdrawalForDecision by remember { mutableStateOf<Pair<Withdrawal, Boolean>?>(null) }
    var disputeForDecision by remember { mutableStateOf<Pair<Dispute, Boolean>?>(null) }
    var accountForPasswordReset by remember { mutableStateOf<Account?>(null) }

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
                        Text("Admin Governance", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = currentAdmin?.fullName ?: "Platform Admin",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        )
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
            if (selectedTab == AdminTab.VOUCHERS) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateVoucherDialog = true },
                    containerColor = EcomOrange,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.LocalOffer, contentDescription = null) },
                    text = { Text("Platform Voucher") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = EcomOrange,
                edgePadding = 8.dp
            ) {
                AdminTab.entries.forEachIndexed { index, tab ->
                    val badgeCount = when (tab) {
                        AdminTab.VENDORS -> uiState.financeSummary.pendingVendors
                        AdminTab.MODERATION -> uiState.products.count { it.moderationStatus == ProductModerationStatus.PENDING }
                        AdminTab.PAYOUTS -> uiState.withdrawals.count { it.status == WithdrawalStatus.PENDING }
                        AdminTab.DISPUTES -> uiState.financeSummary.openDisputes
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
                uiState.isLoading && uiState.accounts.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EcomOrange)
                    }
                }
                uiState.errorMessage != null && uiState.accounts.isEmpty() -> {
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
                        AdminTab.OVERVIEW -> AdminFinanceOverviewTab(
                            summary = uiState.financeSummary,
                            onEditCommissionClick = { showCommissionDialog = true }
                        )
                        AdminTab.VENDORS -> AdminVendorsTab(
                            vendors = uiState.vendors,
                            defaultCommissionRate = uiState.financeSummary.defaultCommissionRate,
                            onApprove = { accountId ->
                                onUpdateVendorApproval(accountId, VendorApprovalStatus.APPROVED, "")
                            },
                            onReject = { vendor ->
                                vendorForRejectOrSuspend = vendor to VendorApprovalStatus.REJECTED
                            },
                            onSuspend = { vendor ->
                                vendorForRejectOrSuspend = vendor to VendorApprovalStatus.SUSPENDED
                            },
                            onEditCommission = { vendor ->
                                vendorForCommission = vendor
                            }
                        )
                        AdminTab.MODERATION -> AdminModerationTab(
                            products = uiState.products,
                            shopNamesByVendorId = uiState.shopNamesByVendorId,
                            onApproveProduct = { productId ->
                                onModerateProduct(productId, ProductModerationStatus.APPROVED, "", true)
                            },
                            onRejectProduct = { product ->
                                productForReject = product
                            }
                        )
                        AdminTab.PAYOUTS -> AdminPayoutsTab(
                            withdrawals = uiState.withdrawals,
                            onApprove = { withdrawal -> withdrawalForDecision = withdrawal to true },
                            onReject = { withdrawal -> withdrawalForDecision = withdrawal to false }
                        )
                        AdminTab.DISPUTES -> AdminDisputesTab(
                            disputes = uiState.disputes,
                            onForceRefund = { dispute -> disputeForDecision = dispute to true },
                            onRejectClaim = { dispute -> disputeForDecision = dispute to false }
                        )
                        AdminTab.ACCOUNTS -> AdminAccountsTab(
                            accounts = uiState.accounts,
                            currentAdminId = currentAdmin?.id,
                            onToggleActive = onSetAccountActive,
                            onResetPasswordClick = { accountForPasswordReset = it }
                        )
                        AdminTab.VOUCHERS -> AdminPlatformVouchersTab(
                            vouchers = uiState.platformVouchers,
                            onToggleActive = onTogglePlatformVoucher,
                            onDelete = onDeletePlatformVoucher
                        )
                    }
                }
            }
        }
    }

    if (showCommissionDialog) {
        CommissionRateDialog(
            title = "Platform Default Commission (%)",
            initialPercent = uiState.financeSummary.defaultCommissionRate * 100.0,
            allowClearToDefault = false,
            onDismiss = { showCommissionDialog = false },
            onSave = { percent ->
                if (percent != null) onUpdateDefaultCommission(percent)
                showCommissionDialog = false
            }
        )
    }

    vendorForCommission?.let { target ->
        val currentPercent = (target.profile.commissionRate ?: uiState.financeSummary.defaultCommissionRate) * 100.0
        CommissionRateDialog(
            title = "Commission for ${target.profile.shopName}",
            initialPercent = currentPercent,
            allowClearToDefault = true,
            onDismiss = { vendorForCommission = null },
            onSave = { percent ->
                onUpdateVendorCommission(target.account.id, percent)
                vendorForCommission = null
            }
        )
    }

    vendorForRejectOrSuspend?.let { (vendor, targetStatus) ->
        ReasonInputDialog(
            title = if (targetStatus == VendorApprovalStatus.REJECTED) "Reject Vendor Application" else "Suspend Vendor Shop",
            message = "Provide a reason for ${vendor.profile.shopName}:",
            confirmLabel = if (targetStatus == VendorApprovalStatus.REJECTED) "Reject" else "Suspend",
            confirmColor = StatusRed,
            onDismiss = { vendorForRejectOrSuspend = null },
            onConfirm = { reason ->
                onUpdateVendorApproval(vendor.account.id, targetStatus, reason)
                vendorForRejectOrSuspend = null
            }
        )
    }

    productForReject?.let { product ->
        ReasonInputDialog(
            title = "Reject / Take Down Product",
            message = "Moderation note for \"${product.displayName()}\":",
            confirmLabel = "Reject & Hide",
            confirmColor = StatusRed,
            onDismiss = { productForReject = null },
            onConfirm = { note ->
                onModerateProduct(product.id, ProductModerationStatus.REJECTED, note, false)
                productForReject = null
            }
        )
    }

    withdrawalForDecision?.let { (withdrawal, approve) ->
        ReasonInputDialog(
            title = if (approve) "Approve Vendor Payout" else "Reject Payout Request",
            message = "${withdrawal.vendorShopName} · ${formatVnd(withdrawal.amount)}\nBank: ${withdrawal.bankInfo}",
            confirmLabel = if (approve) "Approve & Disburse" else "Reject",
            confirmColor = if (approve) StatusGreen else StatusRed,
            requireNote = !approve,
            onDismiss = { withdrawalForDecision = null },
            onConfirm = { note ->
                onProcessWithdrawal(withdrawal.id, approve, note)
                withdrawalForDecision = null
            }
        )
    }

    disputeForDecision?.let { (dispute, forceRefund) ->
        ReasonInputDialog(
            title = if (forceRefund) "Force Refund to Buyer" else "Reject Claim & Release to Vendor",
            message = "Order ${dispute.orderCode} (${formatVnd(dispute.orderTotalAmount)})\nReason: ${dispute.reason}\nDetail: ${dispute.description}",
            confirmLabel = if (forceRefund) "Force Refund" else "Keep Vendor Payout",
            confirmColor = if (forceRefund) StatusRed else StatusGreen,
            requireNote = true,
            onDismiss = { disputeForDecision = null },
            onConfirm = { note ->
                onResolveDispute(dispute.id, forceRefund, note)
                disputeForDecision = null
            }
        )
    }

    accountForPasswordReset?.let { targetAccount ->
        ResetPasswordDialog(
            account = targetAccount,
            onDismiss = { accountForPasswordReset = null },
            onConfirm = { newPassword ->
                onResetAccountPassword(targetAccount.id, newPassword)
                accountForPasswordReset = null
            }
        )
    }

    if (showCreateVoucherDialog) {
        VoucherFormDialog(
            dialogTitle = "Create Platform-Wide Voucher",
            onDismiss = { showCreateVoucherDialog = false },
            onCreate = { code, title, type, value, minOrder, maxCap, limit ->
                onCreatePlatformVoucher(code, title, type, value, minOrder, maxCap, limit)
                showCreateVoucherDialog = false
            }
        )
    }
}

/** Tab 1 — Finance: platform GMV, earned commission, escrow pool, vendor payouts, refunds, and global commission editor. */
@Composable
private fun AdminFinanceOverviewTab(
    summary: PlatformFinanceSummary,
    onEditCommissionClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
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
                        text = "Total Platform Revenue (GMV)",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp
                    )
                    Text(
                        text = formatVnd(summary.totalGmv),
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Platform Commission Earned: ${formatVnd(summary.totalCommissionEarned)}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Default Rate: ${String.format(Locale.US, "%.1f", summary.defaultCommissionRate * 100)}%",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp
                            )
                        }
                        OutlinedButton(
                            onClick = onEditCommissionClick,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Percent, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Edit %",
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(
                        title = "Escrow Held",
                        value = formatVnd(summary.totalHeldEscrow),
                        icon = Icons.Default.AccountBalance,
                        accent = StatusAmber,
                        subtitle = "Active cash flow",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = "Vendor Payouts",
                        value = formatVnd(summary.totalVendorPayoutsApproved),
                        icon = Icons.Default.Payments,
                        accent = StatusGreen,
                        subtitle = "Pending: ${formatVnd(summary.totalPendingWithdrawals)}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(
                        title = "Total Orders",
                        value = summary.totalOrders.toString(),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accent = StatusBlue,
                        subtitle = "Refunded: ${formatVnd(summary.totalRefundedAmount)}",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = "Open Disputes",
                        value = summary.openDisputes.toString(),
                        icon = Icons.Default.Gavel,
                        accent = StatusRed,
                        subtitle = "Needs arbitration",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(
                        title = "Vendors",
                        value = summary.totalVendors.toString(),
                        icon = Icons.Default.Storefront,
                        accent = StatusPurple,
                        subtitle = "${summary.pendingVendors} pending approval",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = "All Accounts",
                        value = summary.totalAccounts.toString(),
                        icon = Icons.Default.People,
                        accent = EcomOrange,
                        subtitle = "Users, Vendors, Admins",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Tab 2 — Vendors: vendor onboarding approvals, suspension/rejection controls, and custom per-vendor commission rates. */
@Composable
private fun AdminVendorsTab(
    vendors: List<VendorWithAccount>,
    defaultCommissionRate: Double,
    onApprove: (Int) -> Unit,
    onReject: (VendorWithAccount) -> Unit,
    onSuspend: (VendorWithAccount) -> Unit,
    onEditCommission: (VendorWithAccount) -> Unit
) {
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    val filtered = remember(vendors, statusFilter) {
        if (statusFilter == "ALL") vendors
        else vendors.filter { it.profile.approvalStatus == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL", VendorApprovalStatus.PENDING, VendorApprovalStatus.APPROVED, VendorApprovalStatus.SUSPENDED).forEach { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = status },
                        label = { Text(status, fontSize = 11.sp) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No vendors in this filter",
                    subtitle = "Vendor applications and shops appear here for approval."
                )
            }
        } else {
            items(filtered, key = { it.account.id }) { item ->
                val profile = item.profile
                val effRate = (profile.commissionRate ?: defaultCommissionRate) * 100.0
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile.shopName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            val badgeColor = when (profile.approvalStatus) {
                                VendorApprovalStatus.APPROVED -> StatusGreen
                                VendorApprovalStatus.PENDING -> StatusAmber
                                else -> StatusRed
                            }
                            StatusBadge(text = profile.approvalStatus, color = badgeColor)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Owner: ${item.account.fullName} (@${item.account.username}) · ${item.account.email}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Commission: ${String.format(Locale.US, "%.1f", effRate)}%${if (profile.commissionRate == null) " (default)" else " (custom)"}",
                            fontSize = 12.sp,
                            color = StatusBlue
                        )
                        if (profile.description.isNotBlank()) {
                            Text(text = profile.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                        if (profile.rejectionReason.isNotBlank()) {
                            Text(text = "Note: ${profile.rejectionReason}", fontSize = 12.sp, color = StatusRed)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (profile.approvalStatus != VendorApprovalStatus.APPROVED) {
                                Button(
                                    onClick = { onApprove(item.account.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Approve", fontSize = 12.sp)
                                }
                            }
                            if (profile.approvalStatus == VendorApprovalStatus.PENDING) {
                                OutlinedButton(
                                    onClick = { onReject(item) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Reject", fontSize = 12.sp, color = StatusRed)
                                }
                            } else if (profile.approvalStatus == VendorApprovalStatus.APPROVED) {
                                OutlinedButton(
                                    onClick = { onSuspend(item) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Suspend", fontSize = 12.sp, color = StatusRed)
                                }
                            }
                            OutlinedButton(onClick = { onEditCommission(item) }) {
                                Text("Fee %", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tab 3 — Moderation: content review queue to approve, reject with feedback, or take down vendor listings. */
@Composable
private fun AdminModerationTab(
    products: List<Products>,
    shopNamesByVendorId: Map<Int, String>,
    onApproveProduct: (Int) -> Unit,
    onRejectProduct: (Products) -> Unit
) {
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(products, statusFilter, searchQuery) {
        val q = searchQuery.trim()
        products.filter { product ->
            val matchesStatus = statusFilter == "ALL" || product.moderationStatus == statusFilter
            val matchesQuery = q.isEmpty() ||
                product.name.contains(q, ignoreCase = true) ||
                product.description.contains(q, ignoreCase = true)
            matchesStatus && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search products to moderate") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", ProductModerationStatus.PENDING, ProductModerationStatus.APPROVED, ProductModerationStatus.REJECTED).forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st, fontSize = 11.sp) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No products to review",
                    subtitle = "New vendor product submissions appear here for content approval."
                )
            }
        } else {
            items(filtered, key = { it.id }) { product ->
                val shopName = product.vendorId?.let { shopNamesByVendorId[it] } ?: "Unassigned Shop"
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProductThumbnail(product = product, modifier = Modifier.size(60.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.displayName(),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$shopName · ${formatVnd(product.Price)} · Stock ${product.stockQuantity}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val modColor = when (product.moderationStatus) {
                                    ProductModerationStatus.APPROVED -> StatusGreen
                                    ProductModerationStatus.REJECTED -> StatusRed
                                    else -> StatusAmber
                                }
                                StatusBadge(text = product.moderationStatus, color = modColor)
                                if (product.moderationNote.isNotBlank()) {
                                    Text(
                                        text = "Note: ${product.moderationNote}",
                                        fontSize = 11.sp,
                                        color = StatusRed
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (product.moderationStatus != ProductModerationStatus.APPROVED || !product.isActive) {
                                Button(
                                    onClick = { onApproveProduct(product.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Approve", fontSize = 12.sp)
                                }
                            }
                            if (product.moderationStatus != ProductModerationStatus.REJECTED) {
                                OutlinedButton(
                                    onClick = { onRejectProduct(product) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Reject / Hide", fontSize = 12.sp, color = StatusRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tab 4 — Payouts: vendor withdrawal approval queue showing bank info, requested amount, and approve/reject actions. */
@Composable
private fun AdminPayoutsTab(
    withdrawals: List<Withdrawal>,
    onApprove: (Withdrawal) -> Unit,
    onReject: (Withdrawal) -> Unit
) {
    if (withdrawals.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No withdrawal requests",
                subtitle = "Vendor payout requests will appear here for approval."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(withdrawals, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.vendorShopName.ifBlank { "Vendor #${item.vendorId}" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = formatVnd(item.amount),
                                color = EcomOrange,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                        }
                        val color = when (item.status) {
                            WithdrawalStatus.APPROVED -> StatusGreen
                            WithdrawalStatus.REJECTED -> StatusRed
                            else -> StatusAmber
                        }
                        StatusBadge(text = item.status, color = color)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Bank: ${item.bankInfo}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = "Requested: ${formatTimestamp(item.createdAt)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.adminNote.isNotBlank()) {
                        Text(text = "Decision note: ${item.adminNote}", fontSize = 12.sp, color = StatusBlue)
                    }
                    if (item.status == WithdrawalStatus.PENDING) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApprove(item) },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Approve Payout", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onReject(item) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Reject", fontSize = 12.sp, color = StatusRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tab 5 — Disputes: buyer–vendor arbitration queue supporting forced buyer refunds or vendor payout retention. */
@Composable
private fun AdminDisputesTab(
    disputes: List<Dispute>,
    onForceRefund: (Dispute) -> Unit,
    onRejectClaim: (Dispute) -> Unit
) {
    if (disputes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No active disputes",
                subtitle = "Buyer complaints regarding defective items or missing deliveries will appear here."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(disputes, key = { it.id }) { dispute ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = dispute.orderCode.ifBlank { "Order #${dispute.orderId}" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        val color = when (dispute.status) {
                            DisputeStatus.OPEN -> StatusAmber
                            DisputeStatus.REFUNDED_TO_BUYER -> StatusRed
                            else -> StatusGreen
                        }
                        StatusBadge(text = dispute.status, color = color)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Amount: ${formatVnd(dispute.orderTotalAmount)} · Reason: ${dispute.reason}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = EcomOrange
                    )
                    Text(
                        text = "Buyer: ${dispute.buyerName} vs Shop: ${dispute.vendorShopName.ifBlank { "N/A" }}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = dispute.description, fontSize = 13.sp)
                    Text(text = "Opened: ${formatTimestamp(dispute.createdAt)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (dispute.adminDecisionNote.isNotBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Text(
                            text = "Arbitration Decision: ${dispute.adminDecisionNote}",
                            fontSize = 12.sp,
                            color = StatusBlue,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (dispute.status == DisputeStatus.OPEN) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onForceRefund(dispute) },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Force Refund", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onRejectClaim(dispute) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Side w/ Vendor", fontSize = 12.sp, color = StatusGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tab 6 — Accounts: user/vendor directory with fraud lock/unlock switches and admin password reset controls. */
@Composable
private fun AdminAccountsTab(
    accounts: List<Account>,
    currentAdminId: Int?,
    onToggleActive: (Int, Boolean) -> Unit,
    onResetPasswordClick: (Account) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(accounts, query) {
        val q = query.trim()
        if (q.isEmpty()) accounts
        else accounts.filter {
            it.username.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true) ||
                it.fullName.contains(q, ignoreCase = true) ||
                it.role.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search account by name, username, email, role") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.id }) { account ->
            val isSelf = account.id == currentAdminId
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${account.fullName} (@${account.username})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(text = account.email, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val roleColor = when (account.role) {
                            AccountRole.ADMIN -> StatusPurple
                            AccountRole.VENDOR -> StatusBlue
                            else -> StatusGreen
                        }
                        StatusBadge(text = account.role, color = roleColor)
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusBadge(
                            text = if (account.isActive) "ACTIVE" else "LOCKED",
                            color = if (account.isActive) StatusGreen else StatusRed
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onResetPasswordClick(account) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset Password", fontSize = 12.sp)
                        }
                        if (!isSelf) {
                            Button(
                                onClick = { onToggleActive(account.id, !account.isActive) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (account.isActive) StatusRed else StatusGreen
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (account.isActive) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (account.isActive) "Lock Account" else "Unlock", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tab 7 — Platform Vouchers: lists marketplace-wide vouchers with active toggle switches and deletion actions. */
@Composable
private fun AdminPlatformVouchersTab(
    vouchers: List<Voucher>,
    onToggleActive: (Int, Boolean) -> Unit,
    onDelete: (Int) -> Unit
) {
    if (vouchers.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No platform vouchers",
                subtitle = "Create system-wide promotional codes usable across all shops."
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

/** Modal dialog for configuring either the global platform commission rate or a single vendor's custom override. */
@Composable
private fun CommissionRateDialog(
    title: String,
    initialPercent: Double,
    allowClearToDefault: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit
) {
    var rateText by remember { mutableStateOf(String.format(Locale.US, "%.1f", initialPercent)) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it; error = null },
                    label = { Text("Commission Percentage (0 - 50%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    val parsed = rateText.trim().toDoubleOrNull()
                    if (parsed == null || parsed < 0.0 || parsed > 50.0) {
                        error = "Enter a valid number between 0 and 50"
                    } else {
                        onSave(parsed)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EcomOrange)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (allowClearToDefault) {
                    TextButton(onClick = { onSave(null) }) { Text("Use Default") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

/** Reusable decision-note modal for vendor rejections, product takedowns, payout notes, and dispute verdicts. */
@Composable
private fun ReasonInputDialog(
    title: String,
    message: String,
    confirmLabel: String,
    confirmColor: Color,
    requireNote: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = message, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it; error = null },
                    label = { Text(if (requireNote) "Note / Decision Reason (required)" else "Note (optional)") },
                    minLines = 2,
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
                    if (requireNote && note.isBlank()) {
                        error = "Please enter a reason/note"
                    } else {
                        onConfirm(note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = confirmColor)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/** Modal form allowing an admin to assign a new replacement password (minimum 8 characters) to any account. */
@Composable
private fun ResetPasswordDialog(
    account: Account,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Set a new password for ${account.fullName} (@${account.username}):",
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; error = null },
                    label = { Text("New Password (min 8 chars)") },
                    singleLine = true,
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
                    if (newPassword.length < 8) {
                        error = "Password must be at least 8 characters"
                    } else {
                        onConfirm(newPassword)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EcomOrange)
            ) {
                Text("Reset Password")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun AdminDashboardPreview() {
    ProjectTheme {
        AdminDashboardContent(
            currentAdmin = Account(
                id = 1,
                username = "admin",
                email = "admin@example.com",
                fullName = "Platform Administrator",
                role = AccountRole.ADMIN
            ),
            uiState = AdminUiState(
                financeSummary = PlatformFinanceSummary(
                    totalGmv = 25_000_000L,
                    totalCommissionEarned = 2_500_000L,
                    totalHeldEscrow = 4_200_000L,
                    totalVendorPayoutsApproved = 12_000_000L,
                    totalPendingWithdrawals = 1_500_000L,
                    defaultCommissionRate = 0.10,
                    totalOrders = 14,
                    totalVendors = 3,
                    pendingVendors = 1,
                    totalAccounts = 5,
                    openDisputes = 1
                )
            ),
            onBackToHomeClick = {},
            onLogoutClick = {},
            onClearSnackbar = {},
            onRetryLoad = {},
            onUpdateDefaultCommission = {},
            onUpdateVendorApproval = { _, _, _ -> },
            onUpdateVendorCommission = { _, _ -> },
            onModerateProduct = { _, _, _, _ -> },
            onProcessWithdrawal = { _, _, _ -> },
            onResolveDispute = { _, _, _ -> },
            onSetAccountActive = { _, _ -> },
            onResetAccountPassword = { _, _ -> },
            onCreatePlatformVoucher = { _, _, _, _, _, _, _ -> },
            onTogglePlatformVoucher = { _, _ -> },
            onDeletePlatformVoucher = {}
        )
    }
}
