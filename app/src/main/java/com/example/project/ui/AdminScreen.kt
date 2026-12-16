package com.example.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RemoveShoppingCart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.model.Products
import com.example.project.ui.components.EcomOrange
import com.example.project.ui.components.EcomOrangeLight
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.descriptionWithVariants
import com.example.project.ui.utils.displayName
import com.example.project.ui.utils.formatVnd
import com.example.project.ui.utils.normalizeVariantsInput
import com.example.project.ui.utils.shortDescription
import com.example.project.ui.utils.variantsInputOf
import com.example.project.viewModel.AccountViewModel
import com.example.project.viewModel.ProductViewModel

/**
 * orderCount / accountCount: repository hiện chưa có hàm đếm đơn hàng và tài khoản.
 * Khi bổ sung, truyền giá trị vào đây; nếu null, thẻ hiển thị "—".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    accountViewModel: AccountViewModel,
    productViewModel: ProductViewModel,
    onBackToHomeClick: () -> Unit,
    onLogoutClick: () -> Unit,
    orderCount: Int? = null,
    accountCount: Int? = null
) {
    val currentAccount by accountViewModel.account.collectAsState()
    val products by productViewModel.products.collectAsState()
    val isLoading by productViewModel.isLoading.collectAsState()
    val productMessage by productViewModel.message.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }
    var productPendingEdit by remember { mutableStateOf<Products?>(null) }
    var productPendingDelete by remember { mutableStateOf<Products?>(null) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        productViewModel.loadProducts()
    }

    LaunchedEffect(productMessage) {
        if (productMessage.isNotBlank()) {
            snackbarHostState.showSnackbar(productMessage)
            productViewModel.clearMessage()
        }
    }

    val filteredProducts = remember(products, query) {
        val q = query.trim()
        if (q.isEmpty()) products
        else products.filter {
            it.name.contains(q, ignoreCase = true) || it.description.contains(q, ignoreCase = true)
        }
    }
    val outOfStockCount = products.count { it.stockQuantity <= 0 }
    val lazMallCount = products.count { it.isLazMall }

    Scaffold(
        containerColor = Color(0xFFF5F5F5),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackToHomeClick) {
                        Icon(imageVector = Icons.Default.Home, contentDescription = "Store home")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        accountViewModel.logout()
                        onLogoutClick()
                    }) {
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
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = EcomOrange,
                contentColor = Color.White,
                icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
                text = { Text("Add product") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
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
                            text = "Hello, ${currentAccount?.fullName ?: "Admin"}!",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!currentAccount?.email.isNullOrBlank()) {
                            Text(
                                text = currentAccount?.email.orEmpty(),
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Manage your store's products and see an overview here.",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(
                            title = "Total products",
                            value = products.size.toString(),
                            icon = Icons.Default.Inventory2,
                            accent = EcomOrange,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "Orders",
                            value = orderCount?.toString() ?: "—",
                            icon = Icons.Default.ReceiptLong,
                            accent = Color(0xFF1E88E5),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(
                            title = "Accounts",
                            value = accountCount?.toString() ?: "—",
                            icon = Icons.Default.People,
                            accent = Color(0xFF43A047),
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "Out of stock",
                            value = outOfStockCount.toString(),
                            icon = Icons.Default.RemoveShoppingCart,
                            accent = Color(0xFFE53935),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Product management",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${filteredProducts.size} items · $lazMallCount LazMall",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search by name or description") },
                        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EcomOrange,
                            cursorColor = EcomOrange,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (isLoading && products.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EcomOrange)
                    }
                }
            } else if (filteredProducts.isEmpty()) {
                item {
                    Text(
                        text = if (query.isBlank()) "No products in database yet" else "No matching products",
                        color = Color.Gray,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            } else {
                items(filteredProducts, key = { it.id }) { product ->
                    AdminProductRow(
                        product = product,
                        onEditClick = { productPendingEdit = product },
                        onDeleteClick = { productPendingDelete = product }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        ProductFormDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { newProduct ->
                productViewModel.addProduct(newProduct)
                showAddDialog = false
            }
        )
    }

    productPendingEdit?.let { product ->
        ProductFormDialog(
            initial = product,
            onDismiss = { productPendingEdit = null },
            onConfirm = { updated ->
                productViewModel.updateProduct(updated)
                productPendingEdit = null
            }
        )
    }

    productPendingDelete?.let { product ->
        AlertDialog(
            onDismissRequest = { productPendingDelete = null },
            icon = { Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = Color(0xFFE53935)) },
            title = { Text("Delete product?") },
            text = { Text("\"${product.displayName()}\" will be removed from the store.") },
            confirmButton = {
                Button(
                    onClick = {
                        productViewModel.deleteProduct(product.id)
                        productPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { productPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF222222))
            Text(text = title, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
private fun AdminProductRow(
    product: Products,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductThumbnail(
                product = product,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.displayName(),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatVnd(product.Price),
                    color = EcomOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val inStock = product.stockQuantity > 0
                    Text(
                        text = if (inStock) "Stock: ${product.stockQuantity}" else "Out of stock",
                        fontSize = 12.sp,
                        color = if (inStock) Color.Gray else Color(0xFFE53935)
                    )
                    if (product.isLazMall) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(color = Color(0xFFD0011B), shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "LazMall",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "#${product.id}", fontSize = 11.sp, color = Color.LightGray)
                }
            }
            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit product",
                    tint = Color(0xFF1E88E5)
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete product",
                    tint = Color(0xFFE53935)
                )
            }
        }
    }
}

/**
 * Hộp thoại dùng chung cho Thêm (initial = null) và Sửa (initial = sản phẩm hiện tại).
 * Khi Sửa: mô tả hiển thị và chuỗi "variants:" được tách ra hai ô riêng;
 * khi lưu, dòng "variants:" được ghép lại vào description. Các cột không có trên form
 * (nameResource, imageResource, imageKey, createdAt...) giữ nguyên nhờ product.copy(...).
 */
@Composable
private fun ProductFormDialog(
    initial: Products?,
    onDismiss: () -> Unit,
    onConfirm: (Products) -> Unit
) {
    val isEdit = initial != null
    val key = initial?.id ?: 0
    val initialName = initial?.displayName().orEmpty()

    var name by remember(key) { mutableStateOf(initialName) }
    var price by remember(key) { mutableStateOf(initial?.Price?.toString().orEmpty()) }
    var stock by remember(key) { mutableStateOf(initial?.stockQuantity?.toString().orEmpty()) }
    var description by remember(key) { mutableStateOf(initial?.shortDescription().orEmpty()) }
    var variants by remember(key) {
        mutableStateOf(initial?.let { variantsInputOf(it.description) }.orEmpty())
    }
    var categoryId by remember(key) { mutableStateOf(initial?.categoryId?.toString().orEmpty()) }
    var isLazMall by remember(key) { mutableStateOf(initial?.isLazMall ?: false) }
    var error by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EcomOrange,
        focusedLabelColor = EcomOrange,
        cursorColor = EcomOrange
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEdit) "Edit product" else "Add new product", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Product name *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { input -> price = input.filter { it.isDigit() }; error = null },
                    label = { Text("Price (VND) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stock,
                    onValueChange = { input -> stock = input.filter { it.isDigit() }; error = null },
                    label = { Text("Stock quantity *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = categoryId,
                    onValueChange = { input -> categoryId = input.filter { it.isDigit() }; error = null },
                    label = { Text("Category ID (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    maxLines = 4,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = variants,
                    onValueChange = { variants = it; error = null },
                    label = { Text("Variants (optional)") },
                    placeholder = { Text("Size=S,M,L; Color=Black,White") },
                    supportingText = {
                        Text("Groups separated by \";\", options by \",\". Leave empty to use automatic variants.")
                    },
                    minLines = 1,
                    maxLines = 3,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "LazMall product", modifier = Modifier.weight(1f))
                    Switch(
                        checked = isLazMall,
                        onCheckedChange = { isLazMall = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = EcomOrange
                        )
                    )
                }
                error?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val priceValue = price.toIntOrNull()
                    val stockValue = stock.toIntOrNull()
                    val normalizedVariants: String? =
                        if (variants.isBlank()) "" else normalizeVariantsInput(variants)

                    error = when {
                        name.isBlank() -> "Please enter product name"
                        priceValue == null || priceValue <= 0 -> "Price must be greater than 0"
                        stockValue == null || stockValue < 0 -> "Invalid stock quantity"
                        normalizedVariants == null ->
                            "Invalid variants. Example: Size=S,M,L; Color=Black,White"
                        else -> null
                    }
                    if (error == null && priceValue != null && stockValue != null && normalizedVariants != null) {
                        val finalDescription = descriptionWithVariants(description, normalizedVariants)
                        val result = if (initial != null) {
                            initial.copy(
                                name = name.trim(),
                                Price = priceValue,
                                stockQuantity = stockValue,
                                description = finalDescription,
                                categoryId = categoryId.toIntOrNull(),
                                isLazMall = isLazMall
                            )
                        } else {
                            Products(
                                Price = priceValue,
                                stockQuantity = stockValue,
                                description = finalDescription,
                                categoryId = categoryId.toIntOrNull(),
                                name = name.trim(),
                                isLazMall = isLazMall
                            )
                        }
                        onConfirm(result)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EcomOrange)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        }
    )
}