package com.example.project.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.project.model.AccountRole
import com.example.project.model.CollectionCode
import com.example.project.model.Products
import com.example.project.ui.AdminScreen
import com.example.project.ui.LoginScreen
import com.example.project.ui.buyer.BuyerOrdersScreen
import com.example.project.ui.cart.CartScreen
import com.example.project.ui.features.LazMallScreen
import com.example.project.ui.home.HomeScreen
import com.example.project.ui.vendor.VendorScreen
import com.example.project.viewModel.AccountViewModel
import com.example.project.viewModel.CartViewModel
import com.example.project.viewModel.ProductViewModel

/**
 * Root Compose navigation host wiring shared ViewModels and routing across storefront (`home`,
 * `lazmall`, `collection/{code}`), shopping (`cart`, `orders`), authentication (`login`),
 * and role-specific dashboards (`vendor`, `admin`).
 */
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
    val isVendor = currentAccount?.role == AccountRole.VENDOR

    LaunchedEffect(currentAccount?.id) {
        cartViewModel.bindAccount(currentAccount?.id)
    }

    val navigateToLogin: () -> Unit = {
        navController.navigate("login") {
            launchSingleTop = true
        }
    }

    val navigateToCart: () -> Unit = {
        navController.navigate("cart") {
            launchSingleTop = true
        }
    }

    val addToCart: (Products) -> Unit = { product ->
        cartViewModel.addToCart(
            product = product,
            onRequireLogin = navigateToLogin
        )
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
                onAddToCart = addToCart,
                currentUserName = currentAccount?.fullName,
                isAdmin = isAdmin,
                isVendor = isVendor,
                cartCount = cartCount,
                snackbarMessage = cartMessage ?: homeInfoMessage,
                onSnackbarShown = {
                    if (cartMessage != null) cartViewModel.clearMessage()
                    homeInfoMessage = null
                },
                onLoginClick = navigateToLogin,
                onLogoutClick = {
                    accountViewModel.logout()
                    homeInfoMessage = "Logged out"
                },
                onAdminClick = {
                    navController.navigate("admin") {
                        launchSingleTop = true
                    }
                },
                onVendorClick = {
                    navController.navigate("vendor") {
                        launchSingleTop = true
                    }
                },
                onOrdersClick = {
                    navController.navigate("orders") {
                        launchSingleTop = true
                    }
                },
                onCartClick = navigateToCart,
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
            var selectedCode by rememberSaveable { mutableStateOf(CollectionCode.LAZMALL) }

            LaunchedEffect(selectedCode) {
                productViewModel.loadProducts(collectionCode = selectedCode)
            }

            LazMallScreen(
                onBackButtonClick = { navController.popBackStack() },
                onAddToCart = addToCart,
                navController = navController,
                products = allProducts,
                isLoading = isProductsLoading,
                screenTitle = collectionTitleFor(selectedCode),
                cartCount = cartCount,
                isLoggedIn = currentAccount != null,
                isAdmin = isAdmin,
                snackbarMessage = cartMessage,
                onSnackbarShown = { cartViewModel.clearMessage() },
                selectedCollectionCode = selectedCode,
                onCollectionSelected = { code -> selectedCode = code },
                onCartClick = navigateToCart
            )
        }

        composable(
            route = "collection/{code}",
            arguments = listOf(navArgument("code") { type = NavType.StringType })
        ) { backStackEntry ->
            val initialCode = backStackEntry.arguments?.getString("code") ?: CollectionCode.LAZMALL
            var selectedCode by rememberSaveable(initialCode) { mutableStateOf(initialCode) }

            LaunchedEffect(selectedCode) {
                productViewModel.loadProducts(collectionCode = selectedCode)
            }

            LazMallScreen(
                onBackButtonClick = { navController.popBackStack() },
                onAddToCart = addToCart,
                navController = navController,
                products = allProducts,
                isLoading = isProductsLoading,
                screenTitle = collectionTitleFor(selectedCode),
                cartCount = cartCount,
                isLoggedIn = currentAccount != null,
                isAdmin = isAdmin,
                snackbarMessage = cartMessage,
                onSnackbarShown = { cartViewModel.clearMessage() },
                selectedCollectionCode = selectedCode,
                onCollectionSelected = { code -> selectedCode = code },
                onCartClick = navigateToCart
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
                onLoginClick = navigateToLogin,
                onOrderPlaced = {
                    productViewModel.refreshProducts()
                },
                navController = navController
            )
        }

        // Buyer post-purchase screen: order history, cancellations, disputes, and shop support chat
        composable("orders") {
            BuyerOrdersScreen(
                currentAccount = currentAccount,
                onBackClick = { navController.popBackStack() },
                onLoginClick = navigateToLogin
            )
        }

        // Authentication screen redirecting each account role to its dedicated destination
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
                onLoginSuccessVendor = {
                    navController.navigate("vendor") {
                        popUpTo("login") { inclusive = true }
                        launchSingleTop = true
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

        // Seller dashboard for VENDOR accounts (inventory, orders, shop profile, vouchers, payouts, chat)
        composable("vendor") {
            VendorScreen(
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

        // Platform governance dashboard for ADMIN accounts; triggers catalog refresh on moderation edits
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
                },
                onDataChanged = {
                    productViewModel.refreshProducts()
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
