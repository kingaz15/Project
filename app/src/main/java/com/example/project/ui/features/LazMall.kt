package com.example.project.ui.features

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
import com.example.project.ui.components.EcomTopBar
import com.example.project.ui.components.NavigationAppBar
import com.example.project.ui.components.ProductCard
import com.example.project.ui.components.ProductDetailSheet
import kotlinx.coroutines.launch

/** Danh sách danh mục hiển thị trên thanh chip (code -> tiêu đề). */
val LazMallCollectionTabs: List<Pair<String, String>> = listOf(
    CollectionCode.LAZMALL to "LazMall",
    CollectionCode.EVERYDAY to "Everyday",
    CollectionCode.DAILY to "Today's Picks",
    CollectionCode.FREE_SHIPPING to "Free Shipping",
    CollectionCode.TAOBAO to "Taobao"
)

@Composable
fun LazMallScreen(
    onBackButtonClick: () -> Unit,
    onAddToCart: (Products, Int, String) -> Unit,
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
    onCartClick: () -> Unit = {},
    onBuyNow: (Products, Int, String) -> Unit = { _, _, _ -> },
    wishlistIds: Set<Int> = emptySet(),
    onToggleWishlist: (Products) -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var selectedProduct by remember { mutableStateOf<Products?>(null) }

    val gridState = rememberLazyGridState()
    val showBackToTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 2 }
    }

    // Đổi tab thì về đầu danh sách
    LaunchedEffect(selectedCollectionCode) {
        gridState.scrollToItem(0)
    }

    // Nhãn đỏ LazMall chỉ hiện khi đang xem tab LazMall
    val showLazMallBadge = selectedCollectionCode.equals(CollectionCode.LAZMALL, ignoreCase = true)

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onSnackbarShown()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            EcomTopBar(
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
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showBackToTop,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        coroutineScope.launch { gridState.animateScrollToItem(0) }
                    },
                    containerColor = EcomOrange,
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Back to top"
                    )
                }
            }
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
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No products in this category",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    else -> {
                        LazMallListProduct(
                            products = products,
                            contentPadding = PaddingValues(0.dp),
                            wishlistIds = wishlistIds,
                            onToggleWishlist = onToggleWishlist,
                            onProductClick = { selectedProduct = it },
                            gridState = gridState,
                            showLazMallBadge = showLazMallBadge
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

    selectedProduct?.let { product ->
        ProductDetailSheet(
            product = product,
            isFavorite = product.id in wishlistIds,
            onToggleFavorite = { onToggleWishlist(product) },
            onDismiss = { selectedProduct = null },
            onAddToCart = { quantity, variant ->
                onAddToCart(product, quantity, variant)
                selectedProduct = null
            },
            onBuyNow = { quantity, variant ->
                onBuyNow(product, quantity, variant)
                selectedProduct = null
            }
        )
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

    val unselectedChipBg = MaterialTheme.colorScheme.surfaceVariant
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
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
                                Brush.horizontalGradient(listOf(unselectedChipBg, unselectedChipBg))
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(50)
                        )
                        .clickable(enabled = enabled) { onSelected(code) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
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
    wishlistIds: Set<Int> = emptySet(),
    onToggleWishlist: (Products) -> Unit = {},
    onProductClick: (Products) -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
    showLazMallBadge: Boolean = true
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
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
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        items(products, key = { it.id }) { product ->
            LazMallProduct(
                products = product,
                isFavorite = product.id in wishlistIds,
                onToggleFavorite = { onToggleWishlist(product) },
                onClick = { onProductClick(product) },
                showLazMallBadge = showLazMallBadge
            )
        }
    }
}

@Composable
fun LazMallProduct(
    products: Products,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onClick: () -> Unit = {},
    showLazMallBadge: Boolean = true
) {
    ProductCard(
        product = products,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onClick = onClick,
        modifier = modifier,
        showLazMallBadge = showLazMallBadge
    )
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
        ),
        isFavorite = true
    )
}

@Preview
@Composable
fun LazMallScreenPreview() {
    val navController = rememberNavController()

    LazMallScreen(
        onBackButtonClick = {},
        onAddToCart = { _, _, _ -> },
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