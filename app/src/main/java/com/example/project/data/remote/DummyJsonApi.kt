package com.example.project.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface DummyJsonApi {
    @GET("products")
    suspend fun getProducts(
        @Query("limit") limit: Int = 50
    ): DummyProductsResponse
}
