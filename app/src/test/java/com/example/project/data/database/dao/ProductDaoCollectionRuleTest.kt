package com.example.project.data.database.dao

import com.example.project.model.CollectionCode
import com.example.project.model.Products
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductDaoCollectionRuleTest {

    @Test
    fun resolveCollectionCodes_assignsLazMallEverydayFreeShipDailyAndTaobao() {
        val beautyLazMallProduct = Products(
            id = 20,
            Price = 500_000,
            stockQuantity = 10,
            categoryId = 3,
            name = "Son môi",
            isLazMall = true
        )

        val codes = ProductDao.resolveCollectionCodesForProduct(
            product = beautyLazMallProduct,
            index = 0,
            groceryId = 5,
            beautyId = 3,
            fashionId = 4
        )

        assertEquals(
            listOf(
                CollectionCode.LAZMALL,
                CollectionCode.EVERYDAY,
                CollectionCode.FREE_SHIPPING,
                CollectionCode.DAILY,
                CollectionCode.TAOBAO
            ),
            codes
        )
    }

    @Test
    fun resolveCollectionCodes_assignsGroceryOnlyWhenMatchingGroceryCategory() {
        val groceryProduct = Products(
            id = 21,
            Price = 200_000,
            stockQuantity = 50,
            categoryId = 5,
            name = "Sữa tươi",
            isLazMall = false
        )

        val codes = ProductDao.resolveCollectionCodesForProduct(
            product = groceryProduct,
            index = 1,
            groceryId = 5,
            beautyId = 3,
            fashionId = 4
        )

        assertTrue(codes.contains(CollectionCode.EVERYDAY))
        assertTrue(codes.contains(CollectionCode.GROCERY))
        assertFalse(codes.contains(CollectionCode.LAZMALL))
        assertFalse(codes.contains(CollectionCode.FREE_SHIPPING))
        assertFalse(codes.contains(CollectionCode.DAILY))
        assertFalse(codes.contains(CollectionCode.TAOBAO))
    }
}
