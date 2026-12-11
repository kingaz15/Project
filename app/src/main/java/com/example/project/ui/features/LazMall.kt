package com.example.project.ui.features

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.project.R
import com.example.project.model.CollectionCode
import com.example.project.model.Products
import com.example.project.ui.components.EcomOrange
import com.example.project.ui.components.EcomOrangeLight
import com.example.project.ui.components.NavigationAppBar
import com.example.project.ui.home.displayDiscountPercent
import com.example.project.ui.home.displayOriginalPrice
import com.example.project.ui.home.displayRating
import com.example.project.ui.home.displaySoldCount
import com.example.project.ui.home.formatSoldCount
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.displayName
import com.example.project.ui.utils.formatVnd
import kotlinx.coroutines.launch
import java.util.Locale

private val ScreenBackground = Color(0xFFF5F5F5)
private val StarYellow = Color(0xFFFFC107)

/** Danh sách danh mục hiển thị trên thanh chip (code -> tiêu đề). */
val LazMallCollectionTabs: List<Pair<String, String>> = listOf(
    CollectionCode.LAZMALL to "LazMall",
    CollectionCode.EVERYDAY to "Everyday",
    CollectionCode.GROCERY to "Grocery",
    CollectionCode.FREE_SHIPPING to "Free Shipping",
    CollectionCode.DAILY to "Daily",
    CollectionCode.TAOBAO to "Taobao"
)

@Composable
fun LazMallScreen(
    onBackButtonClick: () -> Unit,
    onAddToCart: (Products) -> Unit,
    navController: NavController,
    products: List<Products> = emptyList(),
    isLoading: Boolean = false,
    screenTitle: String = "LazMall",
    cartCount: Int = 0,
    isLoggedIn: Boolean = false,
    isAdmin: Boolean = false,
    snackbarMessage: String? = null,
    onSnackbarShown: () -> Unit = {},
    selectedCollectionCode: String? = null,
    onCollectionSelected: (String) -> Unit = {},
    onCartClick: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onSnackbarShown()
        }
    }

    Scaffold(
        containerColor = ScreenBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LazMallTopBar(
                title = screenTitle,
                cartCount = cartCount,
                onBackClick = onBackButtonClick,
                onCartClick = onCartClick
            )
        },
        bottomBar = {
            NavigationAppBar(
                navController = navController,
                cartCount = cartCount,
                isLoggedIn = isLoggedIn,
                isAdmin = isAdmin,
                onUnsupportedTabClick = { info ->
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(info)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CollectionChipsRow(
                selectedCode = selectedCollectionCode,
                enabled = true,
                onSelected = { code ->
                    if (!code.equals(selectedCollectionCode, ignoreCase = true)) {
                        onCollectionSelected(code)
                    }
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    isLoading && products.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = EcomOrange)
                        }
                    }

                    products.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = Color.LightGray,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No products in this category",
                                color = Color.Gray
                            )
                        }
                    }

                    else -> {
                        LazMallListProduct(
                            products = products,
                            contentPadding = PaddingValues(0.dp),
                            onAddToCart = onAddToCart
                        )
                    }
                }

                if (isLoading && products.isNotEmpty()) {
                    LinearProgressIndicator(
                        color = EcomOrange,
                        trackColor = EcomOrange.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                    )
                }
            }
        }
    }
}

@Composable
private fun LazMallTopBar(
    title: String,
    cartCount: Int,
    onBackClick: () -> Unit,
    onCartClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(EcomOrange, EcomOrangeLight)))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCartClick) {
                BadgedBox(
                    badge = {
                        if (cartCount > 0) {
                            Badge(
                                containerColor = Color.White,
                                contentColor = EcomOrange
                            ) {
                                Text(
                                    text = if (cartCount > 99) "99+" else cartCount.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = "Cart",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionChipsRow(
    selectedCode: String?,
    enabled: Boolean,
    onSelected: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val selectedIndex = LazMallCollectionTabs.indexOfFirst {
        it.first.equals(selectedCode, ignoreCase = true)
    }

    // Tự cuộn chip đang chọn vào tầm nhìn
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    Surface(color = Color.White, shadowElevation = 1.dp) {
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(LazMallCollectionTabs, key = { _, item -> item.first }) { index, (code, label) ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) {
                                Brush.horizontalGradient(listOf(EcomOrange, EcomOrangeLight))
                            } else {
                                Brush.horizontalGradient(listOf(Color.White, Color.White))
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) Color.Transparent else Color(0xFFE0E0E0),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable(enabled = enabled) { onSelected(code) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else Color(0xFF444444),
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun LazMallListProduct(
    products: List<Products>,
    contentPadding: PaddingValues,
    onAddToCart: (Products) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 8.dp,
            end = 8.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .background(EcomOrange, RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${products.size} products",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF222222)
                )
            }
        }

        items(products, key = { it.id }) { product ->
            LazMallProduct(
                products = product,
                onAddToCart = onAddToCart
            )
        }
    }
}

@Composable
fun LazMallProduct(
    products: Products,
    modifier: Modifier = Modifier,
    onAddToCart: (Products) -> Unit = {}
) {
    val inStock = products.stockQuantity > 0

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Box {
                ProductThumbnail(
                    product = products,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )

                // Nhãn % giảm giá
                Surface(
                    color = Color(0xFFFFE97A),
                    shape = RoundedCornerShape(bottomStart = 6.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "-${products.displayDiscountPercent()}%",
                        color = EcomOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                if (products.isLazMall) {
                    Surface(
                        color = Color(0xFFD0011B),
                        shape = RoundedCornerShape(bottomEnd = 6.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "LazMall",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (!inStock) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(color = Color.Black.copy(alpha = 0.6f), shape = CircleShape) {
                            Text(
                                text = "SOLD OUT",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = products.displayName(),
                    fontSize = 13.sp,
                    color = Color(0xFF222222),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.heightIn(min = 36.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = formatVnd(products.Price),
                    color = EcomOrange,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = formatVnd(products.displayOriginalPrice()),
                    color = Color.Gray,
                    fontSize = 11.sp,
                    textDecoration = TextDecoration.LineThrough,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = StarYellow,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", products.displayRating()),
                        fontSize = 11.sp,
                        color = Color(0xFF555555)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Sold ${formatSoldCount(products.displaySoldCount())}",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        maxLines = 1
                    )
                }

                Text(
                    text = if (inStock) "In stock: ${products.stockQuantity}" else "Out of stock",
                    fontSize = 11.sp,
                    color = if (inStock) Color.Gray else MaterialTheme.colorScheme.error
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { onAddToCart(products) },
                    enabled = inStock,
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(0.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (inStock) EcomOrange else Color(0xFFE0E0E0)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EcomOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (inStock) stringResource(R.string.Add_to_cart) else "Out of stock",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun LazMallProductPreview() {
    LazMallProduct(
        products = Products(
            id = 1,
            nameResource = R.string.product_samsung_galaxy_a56,
            imageResource = R.drawable.dien_thoai,
            Price = 9499000,
            stockQuantity = 20,
            description = "Samsung Galaxy A56",
            isLazMall = true
        )
    )
}

@Preview
@Composable
fun LazMallScreenPreview() {
    val navController = rememberNavController()

    LazMallScreen(
        onBackButtonClick = {},
        onAddToCart = {},
        navController = navController,
        selectedCollectionCode = CollectionCode.LAZMALL,
        cartCount = 2,
        products = listOf(
            Products(
                id = 1,
                nameResource = R.string.product_samsung_galaxy_a56,
                imageResource = R.drawable.dien_thoai,
                Price = 9499000,
                stockQuantity = 20,
                description = "Samsung Galaxy A56"
            ),
            Products(
                id = 2,
                nameResource = R.string.product_samsung_galaxy_a56,
                imageResource = R.drawable.dien_thoai,
                Price = 7990000,
                stockQuantity = 0,
                description = "Samsung Galaxy A56"
            )
        )
    )
}