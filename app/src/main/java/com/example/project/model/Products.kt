//Products.kt
package com.example.project.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

data class Products(
    val id: Int = 0,
    @StringRes val nameResource: Int = 0,
    @DrawableRes val imageResource: Int = 0,
    val Price: Int,
    val stockQuantity: Int,
    val description: String = "",
    val categoryId: Int? = null,
    val name: String = "",
    val nameResKey: String = "",
    val imageKey: String = "",
    val isLazMall: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = 0L
)

