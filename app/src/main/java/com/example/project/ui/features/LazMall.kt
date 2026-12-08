package com.example.project.ui.features

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.project.R
import com.example.project.model.Products
import com.example.project.ui.components.NavigationAppBar
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.displayName
import com.example.project.ui.utils.formatVnd
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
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
    onSnackbarShown: () -> Unit = {}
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
            TopAppBar(
                title = { Text(screenTitle) },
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
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            products.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No products in this category",
                        color = Color.Gray
                    )
                }
            }
            else -> {
                LazMallListProduct(
                    products = products,
                    contentPadding = innerPadding,
                    onAddToCart = onAddToCart
                )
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
            bottom = contentPadding.calculateBottomPadding() + 8.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            ProductThumbnail(
                product = products,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = products.displayName(),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = formatVnd(products.Price),
                color = Color(0xFFEE4D2D),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )

            Text(
                text = if (products.stockQuantity > 0) "In stock: ${products.stockQuantity}" else "Out of stock",
                fontSize = 12.sp,
                color = if (products.stockQuantity > 0) Color.Gray else MaterialTheme.colorScheme.error
            )

            if (products.description.isNotBlank()) {
                Text(
                    text = products.description,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { onAddToCart(products) },
                enabled = products.stockQuantity > 0,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                Text(
                    text = if (products.stockQuantity > 0) {
                        stringResource(R.string.Add_to_cart)
                    } else {
                        "Out of stock"
                    },
                    fontSize = 12.sp
                )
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
            description = "Samsung Galaxy A56"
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
        products = listOf(
            Products(
                id = 1,
                nameResource = R.string.product_samsung_galaxy_a56,
                imageResource = R.drawable.dien_thoai,
                Price = 9499000,
                stockQuantity = 20,
                description = "Samsung Galaxy A56"
            )
        )
    )
}
