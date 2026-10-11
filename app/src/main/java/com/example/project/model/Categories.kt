package com.example.project.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector

data class Categories(
    val id: Int,
    @StringRes val categoriesNameResource: Int,
    val icon: ImageVector
)