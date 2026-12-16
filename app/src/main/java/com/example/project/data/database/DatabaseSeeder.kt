//DatabaseSeeder
package com.example.project.data.database

import android.content.Context
import com.example.project.R
import com.example.project.model.Category
import com.example.project.model.CollectionCode
import com.example.project.model.ProductCollection
import com.example.project.model.Products

object DatabaseSeeder {

    @Volatile
    private var isSeeded: Boolean = false

    fun seedIfNeeded(context: Context) {
        if (isSeeded) return
        synchronized(this) {
            if (isSeeded) return
            val appContext = context.applicationContext
            val dbHelper = DatabaseHelper.getInstance(appContext)

            seedAccounts(dbHelper)
            val categoryIdsByKey = seedCategories(dbHelper)
            seedCollections(dbHelper)
            seedProductsAndCollections(appContext, dbHelper, categoryIdsByKey)

            isSeeded = true
        }
    }

    private fun seedAccounts(dbHelper: DatabaseHelper) {
        val accountDao = dbHelper.accountDao
        val existingAccounts = accountDao.getAllAccounts(limit = 50)

        val hasAdmin = existingAccounts.any { it.username.equals("admin", ignoreCase = true) }
        if (!hasAdmin) {
            accountDao.createFirstAdmin(
                username = "admin",
                email = "admin@example.com",
                password = "admin123",
                fullName = "Quản Trị Viên"
            )
        }

        val hasDemoUser = existingAccounts.any { it.username.equals("user", ignoreCase = true) }
        if (!hasDemoUser) {
            accountDao.registerAccount(
                username = "user",
                email = "user@example.com",
                password = "user1234",
                fullName = "Nguyễn Văn Khách",
                phone = "0901234567",
                defaultAddress = "123 Lê Lợi, Quận 1, TP.HCM"
            )
        }
    }

    private fun seedCategories(dbHelper: DatabaseHelper): Map<String, Int> {
        val categoryDao = dbHelper.categoryDao
        if (categoryDao.getAllCategories(activeOnly = false).isEmpty()) {
            categoryDao.insertCategories(
                listOf(
                    Category(
                        name = "Electronics",
                        nameResKey = "cat_electronics",
                        iconKey = "electronics",
                        sortOrder = 1
                    ),
                    Category(
                        name = "Home Appliances",
                        nameResKey = "cat_home_appliances",
                        iconKey = "home_appliances",
                        sortOrder = 2
                    ),
                    Category(
                        name = "Beauty",
                        nameResKey = "cat_beauty",
                        iconKey = "beauty",
                        sortOrder = 3
                    ),
                    Category(
                        name = "Fashion & Accessories",
                        nameResKey = "cat_fashion",
                        iconKey = "fashion",
                        sortOrder = 4
                    ),
                    Category(
                        name = "Grocery",
                        nameResKey = "cat_grocery",
                        iconKey = "grocery",
                        sortOrder = 5
                    )
                )
            )
        }

        return categoryDao.getAllCategories(activeOnly = false)
            .associate { it.nameResKey to it.id }
    }

    private fun seedCollections(dbHelper: DatabaseHelper) {
        dbHelper.collectionDao.insertCollections(
            listOf(
                ProductCollection(
                    code = CollectionCode.LAZMALL,
                    title = "LazMall",
                    titleResKey = "category_lazmall",
                    iconKey = "storefront",
                    sortOrder = 1
                ),
                ProductCollection(
                    code = CollectionCode.EVERYDAY,
                    title = "Everyday",
                    titleResKey = "category_everyday",
                    iconKey = "local_offer",
                    sortOrder = 2
                ),
                ProductCollection(
                    code = CollectionCode.GROCERY,
                    title = "Grocery",
                    titleResKey = "category_grocery",
                    iconKey = "shopping_cart",
                    sortOrder = 3
                ),
                ProductCollection(
                    code = CollectionCode.FREE_SHIPPING,
                    title = "Free Shipping",
                    titleResKey = "category_free_shipping",
                    iconKey = "local_shipping",
                    sortOrder = 4
                ),
                ProductCollection(
                    code = CollectionCode.DAILY,
                    title = "Daily",
                    titleResKey = "category_daily",
                    iconKey = "calendar_today",
                    sortOrder = 5
                ),
                ProductCollection(
                    code = CollectionCode.TAOBAO,
                    title = "Taobao",
                    titleResKey = "category_taobao",
                    iconKey = "store",
                    sortOrder = 6
                )
            )
        )
    }

    private fun seedProductsAndCollections(
        context: Context,
        dbHelper: DatabaseHelper,
        categoryIdsByKey: Map<String, Int>
    ) {
        val productDao = dbHelper.productDao
        val collectionDao = dbHelper.collectionDao

        val electronicsId = categoryIdsByKey["cat_electronics"]
        val appliancesId = categoryIdsByKey["cat_home_appliances"]
        val beautyId = categoryIdsByKey["cat_beauty"]
        val fashionId = categoryIdsByKey["cat_fashion"]
        val groceryId = categoryIdsByKey["cat_grocery"]

        if (productDao.getProductCount(activeOnly = false) == 0) {
            val initialProducts = listOf(
                Products(
                    nameResource = R.string.product_samsung_galaxy_a56,
                    imageResource = R.drawable.dien_thoai,
                    Price = 9490000,
                    stockQuantity = 20,
                    description = "Samsung Galaxy A56 smartphone",
                    categoryId = electronicsId,
                    name = context.getString(R.string.product_samsung_galaxy_a56),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_sony_wh_ch520,
                    imageResource = R.drawable.tai_nghe,
                    Price = 1190000,
                    stockQuantity = 35,
                    description = "Sony WH-CH520 wireless headphones",
                    categoryId = electronicsId,
                    name = context.getString(R.string.product_sony_wh_ch520),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_xiaomi_robot_vacuum,
                    imageResource = R.drawable.may_hut_bui,
                    Price = 4290000,
                    stockQuantity = 12,
                    description = "Xiaomi robot vacuum cleaner",
                    categoryId = appliancesId,
                    name = context.getString(R.string.product_xiaomi_robot_vacuum),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_anessa_sunscreen,
                    imageResource = R.drawable.kem_chong_nang,
                    Price = 389000,
                    stockQuantity = 50,
                    description = "Anessa sunscreen protection",
                    categoryId = beautyId,
                    name = context.getString(R.string.product_anessa_sunscreen),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_bioderma_micellar,
                    imageResource = R.drawable.nuoc_tay_trang,
                    Price = 489000,
                    stockQuantity = 40,
                    description = "Bioderma micellar cleansing water",
                    categoryId = beautyId,
                    name = context.getString(R.string.product_bioderma_micellar),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_adidas_basic_tshirt,
                    imageResource = R.drawable.ao_thun,
                    Price = 599000,
                    stockQuantity = 25,
                    description = "Adidas basic T-shirt",
                    categoryId = fashionId,
                    name = context.getString(R.string.product_adidas_basic_tshirt),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_xiaomi_backpack,
                    imageResource = R.drawable.ba_lo,
                    Price = 549000,
                    stockQuantity = 18,
                    description = "Xiaomi everyday backpack",
                    categoryId = fashionId,
                    name = context.getString(R.string.product_xiaomi_backpack),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_huawei_watch_fit,
                    imageResource = R.drawable.dong_ho,
                    Price = 1890000,
                    stockQuantity = 15,
                    description = "Huawei Watch Fit smartwatch",
                    categoryId = electronicsId,
                    name = context.getString(R.string.product_huawei_watch_fit),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_bluestone_blender,
                    imageResource = R.drawable.may_xay,
                    Price = 799000,
                    stockQuantity = 22,
                    description = "Bluestone electric blender",
                    categoryId = appliancesId,
                    name = context.getString(R.string.product_bluestone_blender),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_trung_nguyen_coffee,
                    imageResource = R.drawable.ca_phe,
                    Price = 159000,
                    stockQuantity = 60,
                    description = "Trung Nguyen coffee",
                    categoryId = groceryId,
                    name = context.getString(R.string.product_trung_nguyen_coffee),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_vinamilk_milk,
                    imageResource = R.drawable.sua_tiet_trung,
                    Price = 39000,
                    stockQuantity = 100,
                    description = "Vinamilk fresh milk",
                    categoryId = groceryId,
                    name = context.getString(R.string.product_vinamilk_milk),
                    isLazMall = true
                ),
                Products(
                    nameResource = R.string.product_panasonic_hair_dryer,
                    imageResource = R.drawable.may_say_toc,
                    Price = 699000,
                    stockQuantity = 16,
                    description = "Panasonic hair dryer",
                    categoryId = appliancesId,
                    name = context.getString(R.string.product_panasonic_hair_dryer),
                    isLazMall = true
                )
            )
            productDao.insertProducts(initialProducts)
        }

        val hasLazMallLinks = productDao.getAllProducts(
            collectionCode = CollectionCode.LAZMALL,
            activeOnly = false,
            limit = 1
        ).isNotEmpty()

        if (!hasLazMallLinks) {
            val allProducts = productDao.getAllProducts(activeOnly = false, limit = 200)
            allProducts.forEachIndexed { index, product ->
                collectionDao.addProductToCollectionByCode(
                    productId = product.id,
                    collectionCode = CollectionCode.LAZMALL,
                    sortOrder = index
                )

                val key = product.nameResKey.ifBlank { product.description.lowercase() }
                if (product.Price <= 700_000) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.EVERYDAY, index)
                }
                if (product.categoryId == groceryId || key.contains("coffee") || key.contains("milk")) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.GROCERY, index)
                }
                if (product.Price >= 300_000) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.FREE_SHIPPING, index)
                }
                if (index % 2 == 0) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.DAILY, index)
                }
                if (product.categoryId == fashionId || product.categoryId == beautyId || key.contains("xiaomi") || key.contains("adidas")) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.TAOBAO, index)
                }
            }
        }
    }
}
