package com.example.project.data.support

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.KnowledgeChunk
import com.example.project.model.ProductModerationStatus
import com.example.project.model.Products
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.NumberFormat
import java.util.Locale

/**
 * Loads static FAQ/policy chunks from `assets/support_kb.json` and merges them with
 * lightweight summaries of active, approved catalog items from `ProductDao`.
 */
class KnowledgeBaseLoader(context: Context) {

    private val appContext: Context = context.applicationContext
    private val productDao = DatabaseHelper.getInstance(appContext).productDao
    private val gson = Gson()

    @Volatile
    private var cachedStaticChunks: List<KnowledgeChunk>? = null

    private data class StaticKbEntry(
        val id: String = "",
        val category: String = "",
        val title: String = "",
        val content: String = "",
        val keywords: List<String> = emptyList()
    )

    /** Returns all static policy chunks plus up to [maxCatalogProducts] active catalog chunks. */
    fun loadAllChunks(maxCatalogProducts: Int = DEFAULT_MAX_CATALOG_PRODUCTS): List<KnowledgeChunk> {
        val staticChunks = loadStaticChunks()
        val catalogChunks = loadCatalogChunks(maxCatalogProducts)
        return staticChunks + catalogChunks
    }

    /** Loads and caches static chunks from `assets/support_kb.json`, returning empty on I/O error. */
    fun loadStaticChunks(): List<KnowledgeChunk> {
        cachedStaticChunks?.let { return it }
        return synchronized(this) {
            cachedStaticChunks?.let { return@synchronized it }
            val loaded = try {
                val jsonText = appContext.assets.open(KB_ASSET_FILE)
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val listType = object : TypeToken<List<StaticKbEntry>>() {}.type
                val entries: List<StaticKbEntry> = gson.fromJson(jsonText, listType) ?: emptyList()
                entries.mapNotNull { entry ->
                    if (entry.id.isBlank() || entry.content.isBlank()) return@mapNotNull null
                    buildHashedChunk(
                        id = entry.id.trim(),
                        category = entry.category.ifBlank { "GENERAL" }.trim(),
                        title = entry.title.trim(),
                        content = entry.content.trim(),
                        keywords = entry.keywords
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
            if (loaded.isNotEmpty()) {
                cachedStaticChunks = loaded
            }
            loaded
        }
    }

    private fun loadCatalogChunks(limit: Int): List<KnowledgeChunk> {
        return try {
            val products = productDao.getAllProducts(
                activeOnly = true,
                moderationStatus = ProductModerationStatus.APPROVED,
                approvedVendorsOnly = true,
                limit = limit.coerceIn(1, 100)
            )
            products.map { it.toKnowledgeChunk() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun Products.toKnowledgeChunk(): KnowledgeChunk {
        val displayName = name.ifBlank { "Product #$id" }.trim()
        val firstDescLine = description
            .lineSequence()
            .firstOrNull { it.isNotBlank() && !it.trim().startsWith("variants:", ignoreCase = true) }
            ?.trim()
            ?.take(160)
            .orEmpty()
        val badge = if (isLazMall) "LazMall Official. " else ""
        val priceFormatted = formatVnd(Price)
        val summary = buildString {
            append(displayName)
            append(". Price: ")
            append(priceFormatted)
            append(" VND. Stock: ")
            append(stockQuantity)
            append(". ")
            append(badge)
            if (firstDescLine.isNotEmpty()) {
                append(firstDescLine)
            }
        }.trim()

        val tokens = (VectorMath.tokenize(displayName) + listOf("product", "san pham", "price", "gia"))
            .distinct()

        return buildHashedChunk(
            id = "catalog_product_$id",
            category = "CATALOG",
            title = displayName,
            content = summary,
            keywords = tokens
        )
    }

    private fun buildHashedChunk(
        id: String,
        category: String,
        title: String,
        content: String,
        keywords: List<String>
    ): KnowledgeChunk {
        val hashInput = "$category|$title|$content|${keywords.joinToString(",")}"
        return KnowledgeChunk(
            id = id,
            category = category,
            title = title,
            content = content,
            keywords = keywords,
            contentHash = VectorMath.sha256(hashInput)
        )
    }

    private fun formatVnd(amount: Int): String {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount)
    }

    companion object {
        private const val KB_ASSET_FILE = "support_kb.json"
        private const val DEFAULT_MAX_CATALOG_PRODUCTS = 60
    }
}
