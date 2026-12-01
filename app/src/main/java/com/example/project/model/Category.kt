package com.example.project.model

data class Category(
    val id: Int = 0,
    val name: String,
    val nameResKey: String = "",
    val iconKey: String = "",
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = 0L
)
