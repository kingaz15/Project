//ProductRepository
package com.example.project.data.product

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.data.remote.DummyJsonApi
import com.example.project.data.remote.ProductMapper
import com.example.project.data.remote.RetrofitClient
import com.example.project.model.ProductModerationStatus
import com.example.project.model.Products
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository coordinating local SQLite catalog queries, DummyJSON remote synchronization
 * (distributing synced items across approved vendors), vendor inventory queries, and admin moderation.
 */
class ProductRepository(
    context: Context,
    private val dummyJsonApi: DummyJsonApi = RetrofitClient.dummyJsonApi
) {

    private val dbHelper = DatabaseHelper.getInstance(context)
    private val productDao = dbHelper.productDao

    fun insertProduct(product: Products): Long {
        val categoryIdsByKey = dbHelper.categoryDao
            .getAllCategories(activeOnly = false)
            .associate { it.nameResKey to it.id }
        return productDao.insertProductWithCollections(product, categoryIdsByKey)
    }

    fun insertProducts(products: List<Products>) = productDao.insertProducts(products)

    /**
     * Fetches remote products from DummyJSON on [Dispatchers.IO], assigns them round-robin to
     * approved vendors with APPROVED status, and upserts them without overwriting existing vendor/moderation edits.
     */
    suspend fun syncProductsFromApi(limit: Int = 0): Boolean = withContext(Dispatchers.IO) {
        try {
            val response = dummyJsonApi.getProducts(limit = limit)
            if (response.products.isEmpty()) return@withContext false

            val categoryIdsByKey = dbHelper.categoryDao
                .getAllCategories(activeOnly = false)
                .associate { it.nameResKey to it.id }

            val approvedVendorIds = dbHelper.vendorDao.getApprovedVendorAccountIds()

            val mappedProducts = ProductMapper.toProductList(
                dtos = response.products,
                categoryIdsByKey = categoryIdsByKey
            ).mapIndexed { index, product ->
                val assignedVendorId = if (approvedVendorIds.isNotEmpty()) {
                    approvedVendorIds[index % approvedVendorIds.size]
                } else {
                    null
                }
                product.copy(
                    vendorId = assignedVendorId,
                    moderationStatus = ProductModerationStatus.APPROVED
                )
            }
            if (mappedProducts.isEmpty()) return@withContext false

            val upsertedCount = productDao.upsertProducts(mappedProducts)
            val assignedLinks = productDao.assignCollectionsForSyncedProducts(
                categoryIdsByKey = categoryIdsByKey,
                forceResync = upsertedCount > 0
            )
            upsertedCount > 0 || assignedLinks > 0
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun getAllProducts(
        categoryId: Int? = null,
        collectionCode: String? = null,
        searchQuery: String = "",
        lazMallOnly: Boolean = false,
        activeOnly: Boolean = true,
        limit: Int = 500,
        offset: Int = 0
    ): List<Products> = productDao.getAllProducts(
        categoryId = categoryId,
        collectionCode = collectionCode,
        searchQuery = searchQuery,
        lazMallOnly = lazMallOnly,
        activeOnly = activeOnly,
        moderationStatus = ProductModerationStatus.APPROVED,
        approvedVendorsOnly = true,
        limit = limit,
        offset = offset
    )

    /** Returns all products owned by [vendorId], including pending, rejected, and inactive listings. */
    fun getProductsByVendor(vendorId: Int, limit: Int = 500): List<Products> =
        productDao.getAllProducts(
            vendorId = vendorId,
            activeOnly = false,
            moderationStatus = null,
            approvedVendorsOnly = false,
            limit = limit
        )

    /** Returns catalog listings across all vendors for the Admin content-moderation queue. */
    fun getProductsForModeration(
        moderationStatus: String? = null,
        limit: Int = 500
    ): List<Products> = productDao.getAllProducts(
        activeOnly = false,
        moderationStatus = moderationStatus,
        approvedVendorsOnly = false,
        limit = limit
    )

    /** Applies an admin moderation verdict (APPROVED / REJECTED) and updates storefront visibility. */
    fun moderateProduct(
        productId: Int,
        status: String,
        note: String = "",
        isActive: Boolean = (status == ProductModerationStatus.APPROVED)
    ): Boolean = productDao.moderateProduct(productId, status, note, isActive)

    fun getProductsByCollection(
        collectionCode: String,
        searchQuery: String = "",
        limit: Int = 500,
        offset: Int = 0
    ): List<Products> = productDao.getAllProducts(
        collectionCode = collectionCode,
        searchQuery = searchQuery,
        moderationStatus = ProductModerationStatus.APPROVED,
        approvedVendorsOnly = true,
        limit = limit,
        offset = offset
    )

    fun getProductById(id: Int): Products? = productDao.getProductById(id)

    fun updateProduct(product: Products): Int = productDao.updateProduct(product)

    fun updateStock(productId: Int, newStockQuantity: Int): Int =
        productDao.updateStock(productId, newStockQuantity)

    fun softDeleteProduct(id: Int): Int = productDao.softDeleteProduct(id)

    fun deleteProduct(id: Int): Int = productDao.deleteProduct(id)

    fun getProductCount(activeOnly: Boolean = true): Int =
        productDao.getProductCount(activeOnly = activeOnly)

    fun close() {
        // Shared singleton DatabaseHelper lifecycle is managed by the application process
    }
}
