package com.example.project.ui.components

import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.project.data.LocalDataAppProvider
import com.example.project.model.CollectionCode
import com.example.project.ui.theme.ProjectTheme

@Composable
fun NavigationAppBar(
    navController: NavController,
    cartCount: Int = 0,
    isLoggedIn: Boolean = false,
    isAdmin: Boolean = false,
    onUnsupportedTabClick: (String) -> Unit = {}
) {
    val navigationItems = LocalDataAppProvider.getBottomNavData()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    NavigationBar {
        navigationItems.forEachIndexed { index, item ->
            val targetRoute = when (index) {
                0 -> "home"
                1 -> "collection/${CollectionCode.LAZMALL}"
                2 -> "cart"
                3 -> null
                4 -> when {
                    !isLoggedIn -> "login"
                    isAdmin -> "admin"
                    else -> null
                }
                else -> null
            }

            val isSelected = when (index) {
                0 -> currentRoute == "home"
                1 -> currentRoute?.startsWith("collection") == true || currentRoute == "lazmall"
                2 -> currentRoute == "cart"
                4 -> currentRoute == "login" || currentRoute == "admin"
                else -> false
            }

            NavigationBarItem(
                selected = isSelected,
                onClick = {
                    if (targetRoute != null) {
                        if (currentRoute != targetRoute) {
                            navController.navigate(targetRoute) {
                                launchSingleTop = true
                            }
                        }
                    } else if (index == 3) {
                        onUnsupportedTabClick("Wishlist feature is under development")
                    } else if (index == 4) {
                        onUnsupportedTabClick("Logged in as customer account")
                    }
                },
                icon = {
                    if (index == 2 && cartCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge {
                                    Text(if (cartCount > 99) "99+" else cartCount.toString())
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
                    Text(text = stringResource(item.title))
                },
                alwaysShowLabel = true
            )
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
