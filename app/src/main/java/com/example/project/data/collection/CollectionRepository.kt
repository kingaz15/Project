package com.example.project.data.collection

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.ProductCollection

class CollectionRepository(context: Context) {

    private val collectionDao = DatabaseHelper.getInstance(context).collectionDao

    fun insertCollection(collection: ProductCollection): Long =
        collectionDao.insertCollection(collection)

    fun insertCollections(collections: List<ProductCollection>) =
        collectionDao.insertCollections(collections)

    fun getAllCollections(activeOnly: Boolean = true): List<ProductCollection> =
        collectionDao.getAllCollections(activeOnly = activeOnly)

    fun getCollectionByCode(code: String): ProductCollection? =
        collectionDao.getCollectionByCode(code)

    fun updateCollection(collection: ProductCollection): Int =
        collectionDao.updateCollection(collection)

    fun deleteCollection(collectionId: Int): Int =
        collectionDao.deleteCollection(collectionId)

    fun addProductToCollection(
        productId: Int,
        collectionId: Int,
        sortOrder: Int = 0
    ): Boolean = collectionDao.addProductToCollection(productId, collectionId, sortOrder)

    fun addProductToCollectionByCode(
        productId: Int,
        collectionCode: String,
        sortOrder: Int = 0
    ): Boolean = collectionDao.addProductToCollectionByCode(productId, collectionCode, sortOrder)

    fun removeProductFromCollection(productId: Int, collectionId: Int): Int =
        collectionDao.removeProductFromCollection(productId, collectionId)

    fun setProductCollections(productId: Int, collectionIds: List<Int>) =
        collectionDao.setProductCollections(productId, collectionIds)

    fun getCollectionsForProduct(productId: Int, activeOnly: Boolean = true): List<ProductCollection> =
        collectionDao.getCollectionsForProduct(productId, activeOnly = activeOnly)
}
