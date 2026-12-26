package com.example.project.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.R
import com.example.project.model.Categories

private const val CATEGORY_COLUMNS = 3

/**
 * Lưới danh mục 3 cột đều nhau. [labelOverrides] cho phép đổi nhãn theo id
 * (ví dụ id 7 -> "Today's Picks") mà không phải sửa string resource.
 */
@Composable
fun CategorySection(
    categories: List<Categories>,
    onCategoryClick: (Categories) -> Unit,
    modifier: Modifier = Modifier,
    labelOverrides: Map<Int, String> = emptyMap()
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        categories.chunked(CATEGORY_COLUMNS).forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                rowItems.forEach { category ->
                    CategoryItem(
                        categories = category,
                        label = labelOverrides[category.id],
                        onClickButton = { onCategoryClick(category) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Hàng cuối thiếu ô thì chèn ô trống để các cột vẫn đều nhau
                repeat(CATEGORY_COLUMNS - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun CategoryItem(
    categories: Categories,
    onClickButton: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    val text = label ?: stringResource(categories.categoriesNameResource)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable { onClickButton() }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(EcomOrange.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categories.icon,
                contentDescription = text,
                tint = EcomOrange,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = text,
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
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
            categoriesNameResource = R.string.category_lazmall,
            icon = Icons.Default.Storefront
        ),
        onClickButton = {}
    )
}