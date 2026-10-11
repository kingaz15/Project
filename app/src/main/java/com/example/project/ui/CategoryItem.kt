package com.example.project.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Text
import com.example.project.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.model.Categories
import com.example.project.ui.viewModel.ProjectViewModel


@Composable
fun CategorySection(
    categories: List<Categories>,
    onCategoryClick: (Categories) -> Unit
) {
    val viewModel: ProjectViewModel = viewModel()
    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        modifier = Modifier
            .padding(16.dp)
            .height(180.dp),
        userScrollEnabled = false
    ) {
        items(categories) { category ->
            CategoryItem(
                category,
                onClickButton = {
                    onCategoryClick(category)
                }
            )
        }
    }
}


@Composable
fun CategoryItem(
    categories: Categories,
    onClickButton: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clickable {
            onClickButton()
        }
    ) {
        Icon(
            imageVector = categories.icon,
            contentDescription = stringResource(
                categories.categoriesNameResource
            ),
            modifier = Modifier.size(36.dp)
        )

        Spacer(
            modifier = Modifier.height(4.dp)
        )

        Text(
            text = stringResource(
                categories.categoriesNameResource
            ),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun CategoryDetail(
    selectedCategories: Categories,
    onBackButton: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    BackHandler() {
        onBackButton()
    }
}


@Preview
@Composable
fun CategoryItemPreview() {
    CategoryItem(
        categories = Categories(
            id = 1,
            categoriesNameResource = R.string.category_durian_hunt,
            icon = Icons.Default.Storefront
        ),
        onClickButton = {}
    )
}