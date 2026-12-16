package com.example.project.ui

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.project.model.AccountRole
import com.example.project.model.CollectionCode
import com.example.project.model.Products
import com.example.project.ui.cart.CartScreen
import com.example.project.ui.features.LazMallScreen
import com.example.project.ui.home.HomeScreen
import com.example.project.ui.wishlist.WishlistScreen
import com.example.project.viewModel.AccountViewModel
import com.example.project.viewModel.CartViewModel
import com.example.project.viewModel.ProductViewModel
import com.example.project.viewModel.WishlistViewModel

/*
 * Bottom navigation: Home ("home"), Categories ("collection/{code}"),
 * Cart ("cart"), Wishlist ("wishlist").
 * Route "login" và "admin" vẫn giữ để TopAppBar điều hướng tới.
 */
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val accountViewModel: AccountViewModel = viewModel()
    val productViewModel: ProductViewModel = viewModel()
    val cartViewModel: CartViewModel = viewModel()
    val wishlistViewModel: WishlistViewModel = viewModel()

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

    LaunchedEffect(currentAccount?.id) {
        cartViewModel.bindAccount(currentAccount?.id)
        wishlistViewModel.bindAccount(currentAccount?.id)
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

    // variantLabel (ví dụ "Size: M, Color: Black") được lưu xuống cột CartItems.variant_label.
    val addToCartWithOptions: (Products, Int, String) -> Unit = { product, quantity, variantLabel ->
        cartViewModel.addToCart(
            product = product,
            quantity = quantity,
            variantLabel = variantLabel,
            onRequireLogin = navigateToLogin
        )
    }

    // Mua ngay: thêm đúng dòng (sản phẩm + phân loại + số lượng), bỏ chọn các dòng khác,
    // chỉ chọn dòng vừa thêm rồi mới chuyển sang giỏ hàng. Thất bại thì ở lại và hiện thông báo.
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

            // Đổi danh mục bằng chip chỉ đổi state này, không điều hướng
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
            // Làm mới danh sách mỗi khi mở tab Wishlist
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
                productViewModel = productViewModel,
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