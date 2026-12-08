package com.example.project.ui

import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.project.model.AccountRole
import com.example.project.model.CollectionCode
import com.example.project.ui.cart.CartScreen
import com.example.project.ui.features.LazMallScreen
import com.example.project.ui.home.HomeScreen
import com.example.project.viewModel.AccountViewModel
import com.example.project.viewModel.CartViewModel
import com.example.project.viewModel.ProductViewModel

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val accountViewModel: AccountViewModel = viewModel()
    val productViewModel: ProductViewModel = viewModel()
    val cartViewModel: CartViewModel = viewModel()

    val currentAccount by accountViewModel.account.collectAsState()
    val allProducts by productViewModel.products.collectAsState()
    val filteredProducts by productViewModel.filteredProducts.collectAsState()
    val searchQuery by productViewModel.searchQuery.collectAsState()
    val isProductsLoading by productViewModel.isLoading.collectAsState()
    val cartCount by cartViewModel.totalQuantity.collectAsState()
    val cartMessage by cartViewModel.message.collectAsState()

    var homeInfoMessage by remember { mutableStateOf<String?>(null) }

    val isAdmin = currentAccount?.role == AccountRole.ADMIN

    LaunchedEffect(currentAccount?.id) {
        cartViewModel.bindAccount(currentAccount?.id)
    }

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            LaunchedEffect(Unit) {
                productViewModel.loadProducts()
            }

            HomeScreen(
                navController = navController,
                products = filteredProducts,
                searchText = searchQuery,
                onSearchTextChange = { query ->
                    productViewModel.searchProducts(query)
                },
                onAddToCart = { product ->
                    cartViewModel.addToCart(
                        product = product,
                        onRequireLogin = {
                            navController.navigate("login") {
                                launchSingleTop = true
                            }
                        }
                    )
                },
                currentUserName = currentAccount?.fullName,
                isAdmin = isAdmin,
                cartCount = cartCount,
                snackbarMessage = cartMessage ?: homeInfoMessage,
                onSnackbarShown = {
                    if (cartMessage != null) cartViewModel.clearMessage()
                    homeInfoMessage = null
                },
                onLoginClick = {
                    navController.navigate("login") {
                        launchSingleTop = true
                    }
                },
                onLogoutClick = {
                    accountViewModel.logout()
                    homeInfoMessage = "Logged out"
                },
                onAdminClick = {
                    navController.navigate("admin") {
                        launchSingleTop = true
                    }
                },
                onCategoryClick = { category ->
                    val collectionCode = when (category.id) {
                        1 -> CollectionCode.LAZMALL
                        2 -> CollectionCode.EVERYDAY
                        4 -> CollectionCode.GROCERY
                        6 -> CollectionCode.FREE_SHIPPING
                        7 -> CollectionCode.DAILY
                        8 -> CollectionCode.TAOBAO
                        else -> null
                    }

                    if (collectionCode != null) {
                        navController.navigate("collection/$collectionCode") {
                            launchSingleTop = true
                        }
                    } else {
                        homeInfoMessage = "This feature is under development"
                    }
                }
            )
        }

        composable("lazmall") {
            LaunchedEffect(Unit) {
                productViewModel.loadProducts(collectionCode = CollectionCode.LAZMALL)
            }

            LazMallScreen(
                onBackButtonClick = { navController.popBackStack() },
                onAddToCart = { product ->
                    cartViewModel.addToCart(
                        product = product,
                        onRequireLogin = {
                            navController.navigate("login") {
                                launchSingleTop = true
                            }
                        }
                    )
                },
                navController = navController,
                products = allProducts,
                isLoading = isProductsLoading,
                screenTitle = "LazMall",
                cartCount = cartCount,
                isLoggedIn = currentAccount != null,
                isAdmin = isAdmin,
                snackbarMessage = cartMessage,
                onSnackbarShown = { cartViewModel.clearMessage() }
            )
        }

        composable(
            route = "collection/{code}",
            arguments = listOf(navArgument("code") { type = NavType.StringType })
        ) { backStackEntry ->
            val code = backStackEntry.arguments?.getString("code") ?: CollectionCode.LAZMALL
            val title = collectionTitleFor(code)

            LaunchedEffect(code) {
                productViewModel.loadProducts(collectionCode = code)
            }

            LazMallScreen(
                onBackButtonClick = { navController.popBackStack() },
                onAddToCart = { product ->
                    cartViewModel.addToCart(
                        product = product,
                        onRequireLogin = {
                            navController.navigate("login") {
                                launchSingleTop = true
                            }
                        }
                    )
                },
                navController = navController,
                products = allProducts,
                isLoading = isProductsLoading,
                screenTitle = title,
                cartCount = cartCount,
                isLoggedIn = currentAccount != null,
                isAdmin = isAdmin,
                snackbarMessage = cartMessage,
                onSnackbarShown = { cartViewModel.clearMessage() }
            )
        }

        composable("cart") {
            LaunchedEffect(currentAccount?.id) {
                if (currentAccount != null) {
                    cartViewModel.loadCart()
                }
            }

            CartScreen(
                cartViewModel = cartViewModel,
                currentAccount = currentAccount,
                onBackButtonClick = { navController.popBackStack() },
                onLoginClick = {
                    navController.navigate("login") {
                        launchSingleTop = true
                    }
                },
                onOrderPlaced = {
                    productViewModel.refreshProducts()
                },
                navController = navController
            )
        }

        composable("login") {
            LoginScreen(
                accountViewModel = accountViewModel,
                onBackClick = { navController.popBackStack() },
                onLoginSuccessUser = {
                    val popped = navController.popBackStack()
                    if (!popped) {
                        navController.navigate("home") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                },
                onLoginSuccessAdmin = {
                    navController.navigate("admin") {
                        popUpTo("login") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable("admin") {
            AdminScreen(
                accountViewModel = accountViewModel,
                onBackToHomeClick = {
                    navController.navigate("home") {
                        launchSingleTop = true
                    }
                },
                onLogoutClick = {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

private fun collectionTitleFor(code: String): String {
    return when (code.uppercase()) {
        CollectionCode.LAZMALL -> "LazMall"
        CollectionCode.EVERYDAY -> "Everyday"
        CollectionCode.GROCERY -> "Grocery"
        CollectionCode.FREE_SHIPPING -> "Free Shipping"
        CollectionCode.DAILY -> "Daily"
        CollectionCode.TAOBAO -> "Taobao"
        else -> code
    }
}
