package com.example.project.ui.components

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.project.ui.features.LazMallScreen
import com.example.project.ui.cart.CartScreen
import com.example.project.ui.home.HomeScreen
import com.example.project.viewModel.CartViewModel

@Composable
fun AppNavigation() {

    val navController = rememberNavController()
    val cartViewModel: CartViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {

        composable("home") {
            HomeScreen(
                navController = navController,
                onCategoryClick = { category ->

                    when (category.id) {

                        1 -> {
                            navController.navigate("lazmall")
                        }

                        2 -> {
                            navController.navigate("everyday")
                        }

                        3 -> {
                            navController.navigate("coins")
                        }

                        4 -> {
                            navController.navigate("grocery")
                        }

                        5 -> {
                            navController.navigate("topup")
                        }
                    }
                }
            )
        }

        composable("lazmall") {
            LazMallScreen(
                onBackButtonClick = {
                    navController.popBackStack()
                },
                onAddToCart = { products ->
                    cartViewModel.addToCart(products)
                },
                navController = navController
            )
        }
        composable("cart") {
            CartScreen(
                cartViewModel = cartViewModel,
                onBackButtonClick = {
                    navController.popBackStack()
                },
                navController = navController
            )
        }

    }
}