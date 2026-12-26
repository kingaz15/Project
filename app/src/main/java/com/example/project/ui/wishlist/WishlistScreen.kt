package com.example.project.ui.wishlist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.project.model.Products
import com.example.project.model.WishlistItemWithProduct
import com.example.project.ui.components.EcomOrange
import com.example.project.ui.components.EcomTopBar
import com.example.project.ui.components.NavigationAppBar
import com.example.project.ui.components.ProductCard
import com.example.project.ui.components.ProductDetailSheet
import kotlinx.coroutines.launch

@Composable
fun WishlistScreen(
    navController: NavController,
    items: List<WishlistItemWithProduct>,
    wishlistIds: Set<Int>,
    isLoading: Boolean,
    isLoggedIn: Boolean,
    isAdmin: Boolean = false,
    cartCount: Int = 0,
    onBackButtonClick: () -> Unit,
    onLoginClick: () -> Unit,
    onCartClick: () -> Unit,
    onToggleWishlist: (Products) -> Unit,
    onAddToCart: (Products, Int, String) -> Unit,
    onBuyNow: (Products, Int, String) -> Unit,
    snackbarMessage: String? = null,
    onSnackbarShown: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var selectedProduct by remember { mutableStateOf<Products?>(null) }

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onSnackbarShown()
        }
    }

    // Bỏ tim thì thẻ biến mất ngay (wishlistIds cập nhật tức thì)
    val visibleProducts = remember(items, wishlistIds) {
        items.map { it.product }.filter { it.id in wishlistIds }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            EcomTopBar(
                title = "My Favorites",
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
                    coroutineScope.launch { snackbarHostState.showSnackbar(info) }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                !isLoggedIn -> {
                    EmptyState(
                        title = "Log in to see your favorites",
                        actionLabel = "Log in",
                        onAction = onLoginClick
                    )
                }

                isLoading && visibleProducts.isEmpty() -> {
                    CircularProgressIndicator(
                        color = EcomOrange,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                visibleProducts.isEmpty() -> {
                    EmptyState(
                        title = "No favorites yet. Tap the heart on a product to save it.",
                        actionLabel = null,
                        onAction = {}
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visibleProducts, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                isFavorite = product.id in wishlistIds,
                                onToggleFavorite = { onToggleWishlist(product) },
                                onClick = { selectedProduct = product }
                            )
                        }
                    }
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
private fun BoxScope.EmptyState(
    title: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .align(Alignment.Center)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.FavoriteBorder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        if (actionLabel != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = EcomOrange)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}