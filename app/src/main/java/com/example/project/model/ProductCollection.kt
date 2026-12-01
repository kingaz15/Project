package com.example.project.model

object CollectionCode {
    const val LAZMALL = "LAZMALL"
    const val EVERYDAY = "EVERYDAY"
    const val GROCERY = "GROCERY"
    const val FREE_SHIPPING = "FREE_SHIPPING"
    const val DAILY = "DAILY"
    const val TAOBAO = "TAOBAO"
}

data class ProductCollection(
    val id: Int = 0,
    val code: String,
    val title: String,
    val titleResKey: String = "",
    val iconKey: String = "",
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = 0L
)
