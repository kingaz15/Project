package com.example.project.model

import androidx.annotation.DrawableRes
import androidx.annotation.IntegerRes
import androidx.annotation.StringRes

data class Products(
    val id: Int,
    @StringRes val nameResource: Int,
    @DrawableRes val imageResource: Int,
    val Price: Int,
    val stockQuantity: Int,
    val description: String
)
