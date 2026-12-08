package com.example.project.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.project.data.LocalDataAppProvider
import com.example.project.model.Categories
import com.example.project.model.Products
import com.example.project.ui.components.CategorySection
import com.example.project.ui.components.NavigationAppBar
import com.example.project.ui.components.ProjectTopAppBar
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.displayName
import com.example.project.ui.utils.formatVnd
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onCategoryClick: (Categories) -> Unit,
    navController: NavController,
    products: List<Products> = emptyList(),
    searchText: String = "",
    onSearchTextChange: (String) -> Unit = {},
    onAddToCart: (Products) -> Unit = {},
    currentUserName: String? = null,
    isAdmin: Boolean = false,
    cartCount: Int = 0,
    snackbarMessage: String? = null,
    onSnackbarShown: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onAdminClick: () -> Unit = {}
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ProjectTopAppBar(
                onBackButtonClick = {},
                currentUserName = currentUserName,
                isAdmin = isAdmin,
                searchText = searchText,
                onSearchTextChange = onSearchTextChange,
                onLoginClick = onLoginClick,
                onLogoutClick = onLogoutClick,
                onAdminClick = onAdminClick
            )
        },
        bottomBar = {
            NavigationAppBar(
                navController = navController,
                cartCount = cartCount,
                isLoggedIn = currentUserName != null,
                isAdmin = isAdmin,
                onUnsupportedTabClick = { info ->
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(info)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item {
                CategorySection(
                    categories = LocalDataAppProvider.getCategoriesData(),
                    onCategoryClick = onCategoryClick
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Text(
                    text = if (searchText.isBlank()) "Featured Products" else "Search Results (${products.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            if (products.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchText.isBlank()) "Loading products..." else "No matching products found",
                            color = Color.Gray
                        )
                    }
                }
            } else {
                items(products, key = { it.id }) { product ->
                    HomeProductCard(
                        product = product,
                        onAddToCart = onAddToCart
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeProductCard(
    product: Products,
    onAddToCart: (Products) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductThumbnail(
                product = product,
                modifier = Modifier.size(72.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.displayName(),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatVnd(product.Price),
                    color = Color(0xFFEE4D2D),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (product.stockQuantity > 0) "In stock: ${product.stockQuantity}" else "Out of stock",
                    fontSize = 12.sp,
                    color = if (product.stockQuantity > 0) Color.Gray else MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = { onAddToCart(product) },
                enabled = product.stockQuantity > 0,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (product.stockQuantity > 0) "Add to Cart" else "Out",
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Preview
@Composable
fun HomeScreenPreview() {
    val navController = rememberNavController()
    HomeScreen(
        onCategoryClick = {},
        navController = navController,
        products = LocalDataAppProvider.getProductData().take(3)
    )
}
