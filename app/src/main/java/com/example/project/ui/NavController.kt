package com.example.project.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.project.ui.viewModel.AuthViewModel
import com.example.project.ui.viewModel.CartViewModel

@Composable
fun AppNavigation() {

    val navController = rememberNavController()
    val cartViewModel: CartViewModel = viewModel()
    val authViewModel: AuthViewModel = viewModel() // Thêm dòng này

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {

        composable("home") {
            HomeScreen(
                navController = navController,
                authViewModel = authViewModel,
                onCategoryClick = { category ->
                    when (category.id) {
                        1 -> navController.navigate("lazmall")
                        2 -> navController.navigate("everyday")
                        3 -> navController.navigate("coins")
                        4 -> navController.navigate("grocery")
                        5 -> navController.navigate("topup")
                    }
                }
            )
        }

        composable("lazmall") {
            LazMallScreen(
                onBackButtonClick = { navController.popBackStack() },
                onAddToCart = { products -> cartViewModel.addToCart(products) },
                navController = navController
            )
        }

        composable("cart") {
            CartScreen(
                cartViewModel = cartViewModel,
                onBackButtonClick = { navController.popBackStack() },
                navController = navController
            )
        }

        // Thêm 2 màn hình mới dưới đây:
        composable("login") {
            LoginScreen(
                authViewModel = authViewModel,
                onBackClick = { navController.popBackStack() },
                onLoginSuccessUser = {
                    navController.navigate("home") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onLoginSuccessAdmin = {
                    navController.navigate("admin") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("admin") {
            AdminScreen(
                authViewModel = authViewModel,
                onLogoutClick = {
                    navController.navigate("home") {
                        popUpTo("admin") { inclusive = true }
                    }
                }
            )
        }
    }
}