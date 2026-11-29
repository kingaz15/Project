package com.example.project.ui.features

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.project.R
import com.example.project.data.LocalDataAppProvider
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.Products
import com.example.project.ui.components.NavigationAppBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LazMallScreen(
    onBackButtonClick: () -> Unit,
    onAddToCart: (Products) -> Unit,
    navController: NavController
) {
    val context = LocalContext.current

    val dbHelper = remember {
        DatabaseHelper(context)
    }

    var products by remember {
        mutableStateOf<List<Products>>(emptyList())
    }

    LaunchedEffect(Unit) {
        products = withContext(Dispatchers.IO) {

            var savedProducts = dbHelper.getAllProducts()

            // Insert initial products only if database is empty
            if (savedProducts.isEmpty()) {
                LocalDataAppProvider.getProductData().forEach {
                    dbHelper.insertProduct(it)
                }

                savedProducts = dbHelper.getAllProducts()
            }

            savedProducts
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("LazMall")
                },
                navigationIcon = {
                    IconButton(onClick = onBackButtonClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationAppBar(navController = navController)
        }
    ) { innerPadding ->

        LazMallListProduct(
            products = products,
            contentPadding = innerPadding,
            onAddToCart = onAddToCart
        )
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
        contentPadding = contentPadding
    ) {
        items(products) { product ->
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
    Row(
        modifier = modifier.padding(8.dp)
    ) {
        Image(
            painter = painterResource(products.imageResource),
            contentDescription = null,
            modifier = Modifier.size(64.dp)
        )

        Column(
            modifier = Modifier.padding(8.dp)
        ) {
            Text(
                text = stringResource(products.nameResource)
            )

            Text(
                text = "${"%,d".format(products.Price).replace(",", ".")}đ",
                modifier = Modifier.align(Alignment.End)
            )

            Text(
                text = "Stock: ${products.stockQuantity}"
            )

            Text(
                text = products.description
            )

            Text(
                text = stringResource(R.string.Add_to_cart),
                modifier = Modifier
                    .align(Alignment.End)
                    .clickable {
                        if (products.stockQuantity > 0) {
                            onAddToCart(products)
                        }
                    }
            )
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
        navController = navController
    )
}
