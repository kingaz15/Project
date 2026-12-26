package com.example.project.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.project.data.LocalDataAppProvider
import com.example.project.model.CollectionCode
import com.example.project.ui.theme.ProjectTheme

/** Số tab hiển thị: Home, Categories, Cart, Wishlist. */
private const val BOTTOM_TAB_COUNT = 4

private const val TAB_HOME = 0
private const val TAB_CATEGORIES = 1
private const val TAB_CART = 2
private const val TAB_WISHLIST = 3

/**
 * isLoggedIn / isAdmin / onUnsupportedTabClick được giữ lại trong chữ ký hàm để các màn
 * đang gọi (HomeScreen, LazMallScreen, CartScreen...) không bị lỗi biên dịch.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun NavigationAppBar(
    navController: NavController,
    cartCount: Int = 0,
    isLoggedIn: Boolean = false,
    isAdmin: Boolean = false,
    onUnsupportedTabClick: (String) -> Unit = {}
) {
    val navigationItems = LocalDataAppProvider.getBottomNavData().take(BOTTOM_TAB_COUNT)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column {
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            navigationItems.forEachIndexed { index, item ->
                val targetRoute = when (index) {
                    TAB_HOME -> "home"
                    TAB_CATEGORIES -> "collection/${CollectionCode.LAZMALL}"
                    TAB_CART -> "cart"
                    TAB_WISHLIST -> "wishlist"
                    else -> null
                }

                val isSelected = when (index) {
                    TAB_HOME -> currentRoute == "home"
                    TAB_CATEGORIES -> currentRoute?.startsWith("collection") == true ||
                            currentRoute == "lazmall"
                    TAB_CART -> currentRoute == "cart"
                    TAB_WISHLIST -> currentRoute == "wishlist"
                    else -> false
                }

                NavigationBarItem(
                    selected = isSelected,
                    onClick = {
                        if (targetRoute != null && !isSelected) {
                            navController.navigate(targetRoute) {
                                popUpTo("home") { saveState = false }
                                launchSingleTop = true
                            }
                        }
                    },
                    icon = {
                        if (index == TAB_CART && cartCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = EcomOrange,
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = if (cartCount > 99) "99+" else cartCount.toString(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = stringResource(item.title)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = stringResource(item.title)
                            )
                        }
                    },
                    label = {
                        Text(
                            text = stringResource(item.title),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EcomOrange,
                        selectedTextColor = EcomOrange,
                        indicatorColor = EcomOrange.copy(alpha = 0.12f),
                        unselectedIconColor = unselectedColor,
                        unselectedTextColor = unselectedColor
                    )
                )
            }
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun NavigationAppBarPreview() {
    ProjectTheme {
        val navController = rememberNavController()
        NavigationAppBar(
            navController = navController,
            cartCount = 3
        )
    }
}