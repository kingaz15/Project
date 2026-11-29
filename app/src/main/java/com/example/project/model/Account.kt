package com.example.project.model

data class Account(
    val id: Int,
    val username: String,
    val email: String,
    val fullName: String,
    val role: String = "USER"
)