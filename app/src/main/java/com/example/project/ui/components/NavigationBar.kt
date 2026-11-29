package com.example.project.ui.components

import androidx.compose.ui.tooling.preview.Preview
import com.example.project.ui.theme.ProjectTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.project.data.LocalDataAppProvider

@Composable
fun NavigationAppBar(
    navController: NavController
) {
    val navigationItems = LocalDataAppProvider.getBottomNavData()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    NavigationBar {

        navigationItems.forEachIndexed { index, item ->

            val route = when (index) {
                0 -> "home"
                1 -> "categories"
                2 -> "cart"
                else -> ""
            }

            NavigationBarItem(
                selected = currentRoute == route,

                onClick = {
                    if (currentRoute != route) {
                        navController.navigate(route) {
                            launchSingleTop = true
                        }
                    }
                },

                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(item.title)
                    )
                },

                label = {
                    Text(
                        text = stringResource(item.title)
                    )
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
            navController = navController
        )
    }
}