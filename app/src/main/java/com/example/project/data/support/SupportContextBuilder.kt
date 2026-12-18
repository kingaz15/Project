package com.example.project.data.support

import android.content.Context
import com.example.project.data.database.DatabaseHelper
import com.example.project.model.Dispute
import com.example.project.model.DisputeStatus
import com.example.project.model.OrderWithItems
import com.example.project.model.ProductModerationStatus
import com.example.project.model.Products
import com.example.project.model.Voucher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

/**
 * Snapshot of live SQLite state gathered on demand for a user query so bot answers
 * reflect up-to-date orders, disputes, vouchers, and catalog stock/prices.
 */
data class LiveSupportContext(
    val recentOrders: List<OrderWithItems> = emptyList(),
    val openDisputes: List<Dispute> = emptyList(),
    val activeVouchers: List<Voucher> = emptyList(),
    val matchingProducts: List<Products> = emptyList(),
    val totalActiveProducts: Int = 0
) {
    /** Formats live SQLite records into a concise grounding prompt block for Gemini. */
    fun toPromptSummary(isSignedIn: Boolean): String = buildString {
        val numberFmt = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        appendLine("=== LIVE STORE DATA (SOURCE OF TRUTH) ===")
        appendLine("User signed in: $isSignedIn")

        if (isSignedIn) {
            if (recentOrders.isEmpty()) {
                appendLine("Recent orders: None.")
            } else {
                appendLine("Recent orders (up to 5):")
                recentOrders.forEach { owi ->
                    val o = owi.order
                    val itemNames = owi.items.joinToString(", ") { "${it.productNameSnapshot} x${it.quantity}" }
                    appendLine(
                        "- ${o.orderCode}: status=${o.status}, settlement=${o.settlementStatus}, " +
                            "total=${numberFmt.format(o.totalAmount)} VND, items=[$itemNames]"
                    )
                }
            }
            if (openDisputes.isNotEmpty()) {
                appendLine("Open disputes:")
                openDisputes.forEach { d ->
                    appendLine("- Order ${d.orderCode}: reason=${d.reason}, status=${d.status}")
                }
            }
        } else {
            appendLine("Recent orders: Guest user (not signed in; must sign in to view personal orders).")
        }

        if (activeVouchers.isEmpty()) {
            appendLine("Active vouchers: None.")
        } else {
            appendLine("Active vouchers:")
            activeVouchers.take(8).forEach { v ->
                appendLine(
                    "- ${v.code} (${v.scope}): ${v.title}, minOrder=${numberFmt.format(v.minOrderAmount)} VND, " +
                        "used=${v.usedCount}/${v.usageLimit}"
                )
            }
        }

        appendLine("Active catalog count: $totalActiveProducts")
        if (matchingProducts.isNotEmpty()) {
            appendLine("Matching products:")
            matchingProducts.take(5).forEach { p ->
                val name = p.name.ifBlank { "Product #${p.id}" }
                appendLine(
                    "- $name | price=${numberFmt.format(p.Price)} VND | stock=${p.stockQuantity} | lazmall=${p.isLazMall}"
                )
            }
        }
    }.trim()
}

/**
 * Reads live order, dispute, voucher, and product catalog records from Raw SQLite on [Dispatchers.IO].
 */
class SupportContextBuilder(context: Context) {

    private val dbHelper = DatabaseHelper.getInstance(context.applicationContext)
    private val orderDao = dbHelper.orderDao
    private val disputeDao = dbHelper.disputeDao
    private val voucherDao = dbHelper.voucherDao
    private val vendorDao = dbHelper.vendorDao
    private val productDao = dbHelper.productDao

    suspend fun buildContext(accountId: Int?, query: String): LiveSupportContext =
        withContext(Dispatchers.IO) {
            val recentOrders = if (accountId != null) {
                orderDao.getOrdersByAccount(accountId, limit = MAX_RECENT_ORDERS)
                    .mapNotNull { order -> orderDao.getOrderDetail(order.id) }
            } else {
                emptyList()
            }

            val openDisputes = if (accountId != null) {
                disputeDao.getDisputesByBuyer(accountId)
                    .filter { it.status == DisputeStatus.OPEN }
            } else {
                emptyList()
            }

            val approvedVendorIds = vendorDao.getApprovedVendorAccountIds().toSet()
            val activeVouchers = if (approvedVendorIds.isNotEmpty()) {
                voucherDao.getAvailableVouchersForVendors(approvedVendorIds)
            } else {
                voucherDao.getPlatformVouchers(activeOnly = true)
            }

            val matchingProducts = findMatchingProducts(query)
            val totalActiveProducts = productDao.getAllProducts(
                activeOnly = true,
                moderationStatus = ProductModerationStatus.APPROVED,
                approvedVendorsOnly = true,
                limit = 500
            ).size

            LiveSupportContext(
                recentOrders = recentOrders,
                openDisputes = openDisputes,
                activeVouchers = activeVouchers,
                matchingProducts = matchingProducts,
                totalActiveProducts = totalActiveProducts
            )
        }

    private fun findMatchingProducts(query: String): List<Products> {
        val searchTerms = VectorMath.tokenize(query)
            .filter { it !in PRODUCT_STOP_WORDS && it.length >= 2 }
            .take(4)

        val matchedById = linkedMapOf<Int, Products>()
        for (term in searchTerms) {
            val hits = productDao.getAllProducts(
                searchQuery = term,
                activeOnly = true,
                moderationStatus = ProductModerationStatus.APPROVED,
                approvedVendorsOnly = true,
                limit = 5
            )
            hits.forEach { product ->
                matchedById.putIfAbsent(product.id, product)
            }
            if (matchedById.size >= MAX_MATCHING_PRODUCTS) break
        }

        if (matchedById.isNotEmpty()) {
            return matchedById.values.take(MAX_MATCHING_PRODUCTS)
        }

        // Fall back to top popular/LazMall products when the query asks for general recommendations
        return productDao.getAllProducts(
            activeOnly = true,
            moderationStatus = ProductModerationStatus.APPROVED,
            approvedVendorsOnly = true,
            limit = MAX_MATCHING_PRODUCTS
        )
    }

    companion object {
        private const val MAX_RECENT_ORDERS = 5
        private const val MAX_MATCHING_PRODUCTS = 5

        private val PRODUCT_STOP_WORDS = setOf(
            "find", "search", "show", "popular", "product", "products", "item", "items",
            "recommend", "best", "buy", "price", "cost", "stock", "available", "what", "which",
            "the", "for", "with", "about", "please", "help", "can", "you", "have",
            "tim", "kiem", "xem", "san", "pham", "mua", "gia", "bao", "nhieu", "con", "hang",
            "khong", "noi", "bat", "pho", "bien", "tot", "nhat", "cho", "toi", "minh", "co"
        )
    }
}
