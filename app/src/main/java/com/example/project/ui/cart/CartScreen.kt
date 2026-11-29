package com.example.project.ui.cart

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.project.ui.components.NavigationAppBar
import com.example.project.viewModel.CartViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    cartViewModel: CartViewModel,
    onBackButtonClick: () -> Unit,
    navController: NavController
) {
    val cartItems = cartViewModel.cartItems.value
    val totalPrice = cartItems.sumOf {
        it.Price
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Cart")
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackButtonClick
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },

        bottomBar = {
            Column {
                if (cartItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Total"
                            )

                            Text(
                                text = "${"%,d".format(totalPrice).replace(",", ".")}đ"
                            )
                        }

                        Button(
                            onClick = {
                            }
                        ) {
                            Text("Buy Now")
                        }
                    }
                }
                NavigationAppBar(
                    navController = navController
                )
            }
        }
    ) { innerPadding ->

        if (cartItems.isEmpty()) {

            Text(
                text = "empty cart",
                modifier = Modifier.padding(innerPadding)
            )

        } else {

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                items(cartItems) { product ->

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {

                        Image(
                            painter = painterResource(product.imageResource),
                            contentDescription = null,
                            modifier = Modifier.size(80.dp)
                        )

                        Column(
                            modifier = Modifier.padding(start = 12.dp)
                        ) {

                            Text(
                                text = stringResource(product.nameResource)
                            )

                            Text(
                                text = "${"%,d".format(product.Price).replace(",", ".")}đ"
                            )

                            Text(
                                text = "delete",
                                modifier = Modifier.clickable {
                                    cartViewModel.removeFromCart(product)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}


@Preview
@Composable
fun CartScreenPreview() {
    val navController = rememberNavController()
    CartScreen(
        cartViewModel = viewModel(),
        onBackButtonClick = {},
        navController = navController
    )
}