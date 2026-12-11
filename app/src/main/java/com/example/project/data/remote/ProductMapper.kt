package com.example.project.data.remote

import com.example.project.model.Products
import java.util.Locale

object ProductMapper {

    private const val USD_TO_VND_RATE = 25_000
    private const val LAZMALL_RATING_THRESHOLD = 4.5

    private const val KEY_ELECTRONICS = "cat_electronics"
    private const val KEY_HOME_APPLIANCES = "cat_home_appliances"
    private const val KEY_BEAUTY = "cat_beauty"
    private const val KEY_FASHION = "cat_fashion"
    private const val KEY_GROCERY = "cat_grocery"

    private const val DEFAULT_ELECTRONICS_ID = 1
    private const val DEFAULT_HOME_APPLIANCES_ID = 2
    private const val DEFAULT_BEAUTY_ID = 3
    private const val DEFAULT_FASHION_ID = 4
    private const val DEFAULT_GROCERY_ID = 5

    fun toProduct(
        dto: DummyProductDto,
        categoryIdsByKey: Map<String, Int> = emptyMap()
    ): Products {
        val ratingValue = (dto.rating ?: 0.0).coerceIn(0.0, 5.0)
        val priceVnd = ((dto.price ?: 0.0) * USD_TO_VND_RATE).toInt().coerceAtLeast(0)
        val productName = dto.title?.trim().orEmpty().ifBlank { "Sản phẩm #${dto.id}" }

        return Products(
            id = 0,
            nameResource = 0,
            imageResource = 0,
            Price = priceVnd,
            stockQuantity = (dto.stock ?: 0).coerceAtLeast(0),
            description = buildDescription(dto, ratingValue),
            categoryId = mapCategoryId(dto.category, categoryIdsByKey),
            name = productName,
            nameResKey = if (dto.id > 0) "dummyjson_${dto.id}" else "",
            imageKey = dto.thumbnail?.trim().orEmpty(),
            isLazMall = ratingValue >= LAZMALL_RATING_THRESHOLD,
            isActive = true
        )
    }

    fun toProductList(
        dtos: List<DummyProductDto>,
        categoryIdsByKey: Map<String, Int> = emptyMap()
    ): List<Products> = dtos.map { toProduct(it, categoryIdsByKey) }

    private fun buildDescription(dto: DummyProductDto, ratingValue: Double): String {
        val baseDescription = dto.description?.trim().orEmpty()
        val brandName = dto.brand?.trim().orEmpty()
        val metaParts = buildList {
            if (brandName.isNotEmpty()) {
                add("Thương hiệu: $brandName")
            }
            if (dto.rating != null) {
                add("Đánh giá: ${String.format(Locale.US, "%.1f", ratingValue)}/5")
            }
        }

        return when {
            baseDescription.isNotEmpty() && metaParts.isNotEmpty() ->
                "$baseDescription\n${metaParts.joinToString(" • ")}"
            baseDescription.isNotEmpty() -> baseDescription
            else -> metaParts.joinToString(" • ")
        }
    }

    private fun mapCategoryId(
        rawCategory: String?,
        categoryIdsByKey: Map<String, Int>
    ): Int {
        val normalized = rawCategory?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val targetKey = when (normalized) {
            "smartphones", "laptops", "tablets", "mobile-accessories" -> KEY_ELECTRONICS
            "home-decoration", "furniture", "kitchen-accessories" -> KEY_HOME_APPLIANCES
            "beauty", "fragrances", "skin-care" -> KEY_BEAUTY
            "mens-shirts", "mens-shoes", "mens-watches",
            "womens-bags", "womens-dresses", "womens-jewellery",
            "womens-shoes", "womens-watches", "sunglasses", "tops" -> KEY_FASHION
            "groceries" -> KEY_GROCERY
            else -> KEY_ELECTRONICS
        }
        return categoryIdsByKey[targetKey] ?: defaultIdForKey(targetKey)
    }

    private fun defaultIdForKey(key: String): Int = when (key) {
        KEY_ELECTRONICS -> DEFAULT_ELECTRONICS_ID
        KEY_HOME_APPLIANCES -> DEFAULT_HOME_APPLIANCES_ID
        KEY_BEAUTY -> DEFAULT_BEAUTY_ID
        KEY_FASHION -> DEFAULT_FASHION_ID
        KEY_GROCERY -> DEFAULT_GROCERY_ID
        else -> DEFAULT_ELECTRONICS_ID
    }
}
