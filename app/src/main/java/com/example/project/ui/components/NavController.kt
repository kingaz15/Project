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
import com.example.project.ui.support.SupportChatboxScreen
import com.example.project.ui.vendor.VendorScreen
import com.example.project.ui.wishlist.WishlistScreen
import com.example.project.viewModel.AccountViewModel
import com.example.project.viewModel.CartViewModel
import com.example.project.viewModel.ProductViewModel
import com.example.project.viewModel.SupportChatboxViewModel
import com.example.project.viewModel.WishlistViewModel

/**
 * Root Compose navigation host wiring shared ViewModels and routing across storefront (`home`,
 * `lazmall`, `collection/{code}`), shopping (`wishlist`, `cart`, `orders`), authentication (`login`),
 * and role-specific dashboards (`vendor`, `admin`).
 */
@Composable
fun AppNavigation(
    isDarkTheme: Boolean = false,
    onToggleDarkMode: () -> Unit = {}
) {
    val navController = rememberNavController()
    val accountViewModel: AccountViewModel = viewModel()
    val productViewModel: ProductViewModel = viewModel()
    val cartViewModel: CartViewModel = viewModel()
    val wishlistViewModel: WishlistViewModel = viewModel()
    val supportChatboxViewModel: SupportChatboxViewModel = viewModel()

    val currentAccount by accountViewModel.account.collectAsState()
    val allProducts by productViewModel.products.collectAsState()
    val filteredProducts by productViewModel.filteredProducts.collectAsState()
    val searchQuery by productViewModel.searchQuery.collectAsState()
    val isProductsLoading by productViewModel.isLoading.collectAsState()
    val cartCount by cartViewModel.totalQuantity.collectAsState()
    val cartMessage by cartViewModel.message.collectAsState()

    val wishlistItems by wishlistViewModel.items.collectAsState()
    val wishlistIds by wishlistViewModel.wishlistIds.collectAsState()
    val isWishlistLoading by wishlistViewModel.isLoading.collectAsState()
    val wishlistMessage by wishlistViewModel.message.collectAsState()

    var homeInfoMessage by remember { mutableStateOf<String?>(null) }

    val isAdmin = currentAccount?.role == AccountRole.ADMIN
    val isVendor = currentAccount?.role == AccountRole.VENDOR

    LaunchedEffect(currentAccount?.id) {
        cartViewModel.bindAccount(currentAccount?.id)
        wishlistViewModel.bindAccount(currentAccount?.id)
        supportChatboxViewModel.bindAccount(currentAccount?.id)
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

    // Stores selected variant label (e.g., "Size: M, Color: Black") into CartItems.variant_label
    val addToCartWithOptions: (Products, Int, String) -> Unit = { product, quantity, variantLabel ->
        cartViewModel.addToCart(
            product = product,
            quantity = quantity,
            variantLabel = variantLabel,
            onRequireLogin = navigateToLogin
        )
    }

    // Buy Now: adds the chosen variant/quantity, selects only that cart line, then navigates to cart
    val buyNow: (Products, Int, String) -> Unit = { product, quantity, variantLabel ->
        cartViewModel.buyNow(
            product = product,
            quantity = quantity,
            variantLabel = variantLabel,
            onRequireLogin = navigateToLogin,
            onReady = navigateToCart
        )
    }

    val toggleWishlist: (Products) -> Unit = { product ->
        wishlistViewModel.toggleWishlist(
            product = product,
            onRequireLogin = navigateToLogin
        )
    }

    val clearAllMessages: () -> Unit = {
        cartViewModel.clearMessage()
        wishlistViewModel.clearMessage()
        homeInfoMessage = null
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
                onAddToCart = addToCartWithOptions,
                onBuyNow = buyNow,
                wishlistIds = wishlistIds,
                onToggleWishlist = toggleWishlist,
                currentUserName = currentAccount?.fullName,
                isAdmin = isAdmin,
                isVendor = isVendor,
                isDarkTheme = isDarkTheme,
                onToggleDarkMode = onToggleDarkMode,
                cartCount = cartCount,
                snackbarMessage = cartMessage ?: wishlistMessage ?: homeInfoMessage,
                onSnackbarShown = clearAllMessages,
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
                onSupportClick = {
                    navController.navigate("support_chatbox") {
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
            var selectedCode by rememberSaveable { mutableStateOf(CollectionCode.LAZMALL) }

            LaunchedEffect(selectedCode) {
                productViewModel.loadProducts(collectionCode = selectedCode)
            }

            LazMallScreen(
                onBackButtonClick = { navController.popBackStack() },
                onAddToCart = addToCartWithOptions,
                onBuyNow = buyNow,
                navController = navController,
                products = allProducts,
                isLoading = isProductsLoading,
                screenTitle = collectionTitleFor(selectedCode),
                cartCount = cartCount,
                isLoggedIn = currentAccount != null,
                isAdmin = isAdmin,
                snackbarMessage = cartMessage ?: wishlistMessage,
                onSnackbarShown = clearAllMessages,
                selectedCollectionCode = selectedCode,
                onCollectionSelected = { code -> selectedCode = code },
                onCartClick = navigateToCart,
                wishlistIds = wishlistIds,
                onToggleWishlist = toggleWishlist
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
                onAddToCart = addToCartWithOptions,
                onBuyNow = buyNow,
                navController = navController,
                products = allProducts,
                isLoading = isProductsLoading,
                screenTitle = collectionTitleFor(selectedCode),
                cartCount = cartCount,
                isLoggedIn = currentAccount != null,
                isAdmin = isAdmin,
                snackbarMessage = cartMessage ?: wishlistMessage,
                onSnackbarShown = clearAllMessages,
                selectedCollectionCode = selectedCode,
                onCollectionSelected = { code -> selectedCode = code },
                onCartClick = navigateToCart,
                wishlistIds = wishlistIds,
                onToggleWishlist = toggleWishlist
            )
        }

        composable("wishlist") {
            LaunchedEffect(Unit) {
                wishlistViewModel.loadWishlist()
            }

            WishlistScreen(
                navController = navController,
                items = wishlistItems,
                wishlistIds = wishlistIds,
                isLoading = isWishlistLoading,
                isLoggedIn = currentAccount != null,
                isAdmin = isAdmin,
                cartCount = cartCount,
                onBackButtonClick = {
                    val popped = navController.popBackStack()
                    if (!popped) {
                        navController.navigate("home") { launchSingleTop = true }
                    }
                },
                onLoginClick = navigateToLogin,
                onCartClick = navigateToCart,
                onToggleWishlist = toggleWishlist,
                onAddToCart = addToCartWithOptions,
                onBuyNow = buyNow,
                snackbarMessage = cartMessage ?: wishlistMessage,
                onSnackbarShown = clearAllMessages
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

        // Automated 24/7 CSKH chatbox powered by Hybrid Vector RAG and offline fallback
        composable("support_chatbox") {
            val chatboxUiState by supportChatboxViewModel.uiState.collectAsState()
            SupportChatboxScreen(
                uiState = chatboxUiState,
                onBackClick = { navController.popBackStack() },
                onSendMessage = { message -> supportChatboxViewModel.sendMessage(message) },
                onQuickReplyClick = { chip -> supportChatboxViewModel.onQuickReplyClick(chip) },
                onClearChat = { supportChatboxViewModel.clearChat() },
                onSnackbarShown = { supportChatboxViewModel.clearSnackbar() },
                onOpenOrders = {
                    navController.navigate("orders") {
                        launchSingleTop = true
                    }
                },
                onOpenCart = navigateToCart,
                onSearchProduct = { query ->
                    productViewModel.searchProducts(query)
                    navController.popBackStack("home", inclusive = false)
                }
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
