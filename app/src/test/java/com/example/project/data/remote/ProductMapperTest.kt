package com.example.project.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductMapperTest {

    private val categoryMap = mapOf(
        "cat_electronics" to 10,
        "cat_home_appliances" to 20,
        "cat_beauty" to 30,
        "cat_fashion" to 40,
        "cat_grocery" to 50
    )

    @Test
    fun toProduct_mapsFieldsPriceLazMallAndCategoryCorrectly() {
        val dto = DummyProductDto(
            id = 7,
            title = "Essence Mascara",
            description = "Long lasting mascara",
            category = "beauty",
            price = 10.0,
            rating = 4.6,
            stock = 25,
            brand = "Essence",
            thumbnail = "https://cdn.dummyjson.com/products/7/thumbnail.webp"
        )

        val product = ProductMapper.toProduct(dto, categoryMap)

        assertEquals("Essence Mascara", product.name)
        assertEquals("dummyjson_7", product.nameResKey)
        assertEquals(250_000, product.Price)
        assertEquals(25, product.stockQuantity)
        assertEquals(30, product.categoryId)
        assertEquals("https://cdn.dummyjson.com/products/7/thumbnail.webp", product.imageKey)
        assertTrue(product.isLazMall)
        assertTrue(product.description.contains("Thương hiệu: Essence"))
        assertTrue(product.description.contains("Đánh giá: 4.6/5"))
    }

    @Test
    fun toProduct_unmappedCategoryFallsBackAndNullBrandHandledGracefully() {
        val dto = DummyProductDto(
            id = 99,
            title = "Mountain Bike",
            description = "Sport gear",
            category = "sports-accessories",
            price = 2.0,
            rating = 4.49,
            stock = -5,
            brand = null,
            thumbnail = null
        )

        val product = ProductMapper.toProduct(dto, emptyMap())

        assertEquals(50_000, product.Price)
        assertEquals(0, product.stockQuantity)
        assertEquals(1, product.categoryId)
        assertEquals("", product.imageKey)
        assertFalse(product.isLazMall)
        assertFalse(product.description.contains("Thương hiệu:"))
        assertTrue(product.description.contains("Đánh giá: 4.5/5") || product.description.contains("Đánh giá: 4.4/5"))
    }
}
