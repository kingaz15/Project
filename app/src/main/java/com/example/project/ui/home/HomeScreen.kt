package com.example.project.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.project.data.LocalDataAppProvider
import com.example.project.model.Categories
import com.example.project.ui.components.CategorySection
import com.example.project.ui.components.NavigationAppBar
import com.example.project.ui.components.ProjectTopAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCategoryClick: (Categories) -> Unit,
    navController: NavController
) {
    Scaffold(
        topBar = {
            ProjectTopAppBar(
                onBackButtonClick = {}
            )
        },
        bottomBar = {
            NavigationAppBar(navController = navController)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                CategorySection(
                    categories = LocalDataAppProvider.getCategoriesData(),
                    onCategoryClick = onCategoryClick
                )
            }
        }
    }
}

@Preview
@Composable
fun HomeScreenPreview() {
    val navController = rememberNavController()
    HomeScreen(
        onCategoryClick = {},
        navController = navController
    )
}