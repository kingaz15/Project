package com.example.project.data.support

import com.example.project.model.ChatboxActionType
import com.example.project.model.OrderStatus
import com.example.project.model.RagScoredChunk
import com.example.project.model.VoucherScope
import java.text.NumberFormat
import java.util.Locale

/**
 * Deterministic 100% offline response engine backed by retrieved [KnowledgeChunk]s and
 * [LiveSupportContext] SQLite snapshots. Also provides shared UI action inference for both
 * online AI and offline fallback responses.
 */
object LocalSupportBotEngine {

    data class BotReply(
        val content: String,
        val actionType: ChatboxActionType = ChatboxActionType.NONE,
        val actionPayload: String = ""
    )

    private enum class SupportIntent {
        ORDER_STATUS,
        DISPUTE_REFUND,
        VOUCHER,
        SHOP_CHAT,
        PRODUCT_SEARCH,
        GREETING,
        GENERAL_POLICY
    }

    private val SEARCH_FILLER_TOKENS = setOf(
        "find", "search", "show", "popular", "product", "products", "item", "items",
        "recommend", "best", "buy", "price", "cost", "stock", "available", "what", "which",
        "for", "the", "me", "please", "any", "do", "you", "have",
        "tim", "kiem", "xem", "san", "pham", "mua", "gia", "bao", "nhieu", "con", "hang",
        "khong", "noi", "bat", "pho", "bien", "tot", "nhat", "cho", "toi", "minh", "co", "goi", "y"
    )

    /** Infers the best one-tap navigation action for a user query. */
    fun inferAction(
        query: String,
        liveContext: LiveSupportContext,
        isSignedIn: Boolean
    ): Pair<ChatboxActionType, String> {
        return when (detectIntent(query)) {
            SupportIntent.ORDER_STATUS,
            SupportIntent.DISPUTE_REFUND,
            SupportIntent.SHOP_CHAT -> {
                if (isSignedIn) ChatboxActionType.OPEN_ORDERS to ""
                else ChatboxActionType.NONE to ""
            }
            SupportIntent.VOUCHER -> ChatboxActionType.OPEN_CART to ""
            SupportIntent.PRODUCT_SEARCH -> {
                val searchPayload = extractProductSearchPayload(query)
                if (searchPayload.isNotBlank()) {
                    ChatboxActionType.SEARCH_PRODUCT to searchPayload
                } else {
                    val fallbackName = liveContext.matchingProducts.firstOrNull()?.name.orEmpty()
                    ChatboxActionType.SEARCH_PRODUCT to fallbackName
                }
            }
            SupportIntent.GREETING,
            SupportIntent.GENERAL_POLICY -> ChatboxActionType.NONE to ""
        }
    }

    /** Generates a grounded, deterministic offline reply in the same language as [query]. */
    fun generateReply(
        query: String,
        retrievedChunks: List<RagScoredChunk>,
        liveContext: LiveSupportContext,
        isSignedIn: Boolean
    ): BotReply {
        val isVi = VectorMath.isVietnameseText(query)
        val intent = detectIntent(query)
        val (actionType, actionPayload) = inferAction(query, liveContext, isSignedIn)

        val content = when (intent) {
            SupportIntent.ORDER_STATUS -> buildOrderReply(liveContext, isSignedIn, isVi)
            SupportIntent.DISPUTE_REFUND -> buildDisputeRefundReply(liveContext, retrievedChunks, isSignedIn, isVi)
            SupportIntent.VOUCHER -> buildVoucherReply(liveContext, isVi)
            SupportIntent.SHOP_CHAT -> buildShopChatReply(isVi)
            SupportIntent.PRODUCT_SEARCH -> buildProductReply(liveContext, isVi)
            SupportIntent.GREETING -> buildGreetingReply(isVi)
            SupportIntent.GENERAL_POLICY -> buildGeneralPolicyReply(retrievedChunks, liveContext, isVi)
        }

        return BotReply(
            content = content,
            actionType = actionType,
            actionPayload = actionPayload
        )
    }

    private fun detectIntent(query: String): SupportIntent {
        val norm = VectorMath.normalizeText(query)
        val tokens = VectorMath.tokenize(query)

        if (norm.isBlank()) return SupportIntent.GREETING

        if (containsAnyPhrase(
                norm,
                "chat shop", "contact shop", "contact a shop", "message seller", "talk to seller",
                "talk to shop", "human", "nhan tin shop", "lien he shop", "hoi shop", "nguoi ban"
            )
        ) {
            return SupportIntent.SHOP_CHAT
        }

        if (containsAnyPhrase(
                norm,
                "refund", "return", "dispute", "escrow", "broken", "damaged", "wrong item",
                "cancel", "hoan tien", "doi tra", "tranh chap", "khieu nai", "huy don", "hoan kho"
            )
        ) {
            return SupportIntent.DISPUTE_REFUND
        }

        if (containsAnyPhrase(
                norm,
                "voucher", "promo", "coupon", "discount", "code", "freeship", "lazada10",
                "tech50k", "beauty15", "ma giam gia", "khuyen mai", "uu dai"
            )
        ) {
            return SupportIntent.VOUCHER
        }

        if (containsAnyPhrase(
                norm,
                "order", "orders", "track", "tracking", "delivery", "shipping", "status",
                "don hang", "theo doi don", "kiem tra don", "trang thai don", "giao hang"
            )
        ) {
            return SupportIntent.ORDER_STATUS
        }

        if (containsAnyPhrase(
                norm,
                "product", "products", "find", "search", "popular", "price", "stock", "buy",
                "recommend", "lazmall", "san pham", "tim", "mua", "gia", "bao nhieu", "con hang"
            )
        ) {
            return SupportIntent.PRODUCT_SEARCH
        }

        if (tokens.size <= 3 && containsAnyPhrase(norm, "hi", "hello", "hey", "chao", "xin chao")) {
            return SupportIntent.GREETING
        }

        return SupportIntent.GENERAL_POLICY
    }

    private fun buildOrderReply(
        liveContext: LiveSupportContext,
        isSignedIn: Boolean,
        isVi: Boolean
    ): String {
        val fmt = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        if (!isSignedIn) {
            return if (isVi) {
                "Bạn chưa đăng nhập nên mình chưa xem được đơn hàng cá nhân. Hãy vào Account để đăng nhập, sau đó mở My Orders để theo dõi trạng thái (PENDING, CONFIRMED, SHIPPING, DELIVERED, CANCELLED)."
            } else {
                "You are currently browsing as a guest. Please sign in under Account to view your personal orders in My Orders (statuses: PENDING, CONFIRMED, SHIPPING, DELIVERED, CANCELLED)."
            }
        }

        if (liveContext.recentOrders.isEmpty()) {
            return if (isVi) {
                "Tài khoản của bạn hiện chưa có đơn hàng nào. Khi đặt hàng, bạn có thể theo dõi tiến trình tại Account -> My Orders."
            } else {
                "You do not have any orders yet. Once you place an order, you can track its status in Account -> My Orders."
            }
        }

        return buildString {
            if (isVi) {
                appendLine("Đây là các đơn hàng gần đây của bạn:")
            } else {
                appendLine("Here are your most recent orders:")
            }
            liveContext.recentOrders.take(4).forEach { owi ->
                val o = owi.order
                val firstItem = owi.items.firstOrNull()?.productNameSnapshot.orEmpty()
                val extraCount = (owi.items.size - 1).coerceAtLeast(0)
                val itemSummary = if (extraCount > 0) "$firstItem (+$extraCount)" else firstItem
                appendLine("• ${o.orderCode} — ${o.status} (${fmt.format(o.totalAmount)}đ) | $itemSummary")
            }
            val hasCancellable = liveContext.recentOrders.any {
                it.order.status in setOf(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.SHIPPING)
            }
            if (hasCancellable) {
                append(
                    if (isVi) {
                        "Đơn chưa giao (PENDING/CONFIRMED/SHIPPING) có thể hủy trong My Orders và sẽ tự động hoàn tồn kho."
                    } else {
                        "Orders not yet DELIVERED can be cancelled in My Orders, automatically restoring stock."
                    }
                )
            }
        }.trim()
    }

    private fun buildDisputeRefundReply(
        liveContext: LiveSupportContext,
        retrievedChunks: List<RagScoredChunk>,
        isSignedIn: Boolean,
        isVi: Boolean
    ): String {
        val sb = StringBuilder()
        if (isVi) {
            sb.appendLine("Chính sách hủy đơn, ký quỹ (Escrow) & hoàn tiền:")
            sb.appendLine("• Hủy đơn: Đơn chưa hoàn tất (chưa DELIVERED/CANCELLED/REFUNDED) có thể hủy; tồn kho được hoàn lại ngay và trạng thái thanh toán chuyển sang REFUNDED.")
            sb.appendLine("• Ký quỹ & Khiếu nại: Tiền thanh toán được giữ ở trạng thái HELD cho đến khi giao thành công và không có tranh chấp. Nếu hàng lỗi/sai/thiếu, bạn có thể mở Dispute trong My Orders để Admin xử lý hoàn tiền.")
        } else {
            sb.appendLine("Cancellation, Escrow & Refund Policy:")
            sb.appendLine("• Cancellation: Orders not yet DELIVERED/CANCELLED/REFUNDED can be cancelled, restoring product stock and setting settlement to REFUNDED.")
            sb.appendLine("• Escrow & Disputes: Payments stay HELD until delivery completes with no open dispute. If an item is defective, wrong, or missing, open a Dispute in My Orders for Admin arbitration and refund.")
        }

        if (isSignedIn && liveContext.openDisputes.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine(if (isVi) "Khiếu nại đang mở của bạn:" else "Your open disputes:")
            liveContext.openDisputes.take(3).forEach { d ->
                sb.appendLine("• Order ${d.orderCode}: ${d.reason} (${d.status})")
            }
        } else {
            val topPolicy = retrievedChunks.firstOrNull {
                it.chunk.category == "CANCELLATION" || it.chunk.category == "PAYMENTS_DISPUTES"
            }
            if (topPolicy != null && !isVi) {
                sb.appendLine()
                sb.append(topPolicy.chunk.content)
            }
        }
        return sb.toString().trim()
    }

    private fun buildVoucherReply(
        liveContext: LiveSupportContext,
        isVi: Boolean
    ): String {
        val fmt = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        val vouchers = liveContext.activeVouchers
        if (vouchers.isEmpty()) {
            return if (isVi) {
                "Hiện chưa có voucher nào đang hoạt động. Bạn có thể kiểm tra lại trong màn hình Cart khi thanh toán."
            } else {
                "There are no active vouchers available right now. Check the Cart checkout screen later for new promotions."
            }
        }

        return buildString {
            appendLine(
                if (isVi) "Các voucher đang hoạt động bạn có thể áp dụng:"
                else "Currently active vouchers you can apply at checkout:"
            )
            vouchers.take(6).forEach { v ->
                val scopeLabel = if (v.scope == VoucherScope.PLATFORM) "PLATFORM" else "SHOP"
                val minText = if (v.minOrderAmount > 0) "min ${fmt.format(v.minOrderAmount)}đ" else "no minimum"
                appendLine("• ${v.code} [$scopeLabel]: ${v.title} ($minText)")
            }
            append(
                if (isVi) {
                    "Lưu ý: Voucher PLATFORM áp dụng toàn sàn; voucher VENDOR chỉ áp dụng cho đơn của đúng shop đó."
                } else {
                    "Note: PLATFORM vouchers work across eligible orders; VENDOR vouchers apply only to items from that specific shop."
                }
            )
        }.trim()
    }

    private fun buildShopChatReply(isVi: Boolean): String {
        return if (isVi) {
            "Để nhắn tin trực tiếp với Shop về một đơn hàng hoặc sản phẩm cụ thể, bạn hãy mở Account -> My Orders, chọn đơn hàng của shop đó rồi bấm nút 'Chat Shop'."
        } else {
            "To chat directly with a shop about delivery timing or item details, open Account -> My Orders, select your order, and tap 'Chat Shop' to message the vendor."
        }
    }

    private fun buildProductReply(
        liveContext: LiveSupportContext,
        isVi: Boolean
    ): String {
        val fmt = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        val products = liveContext.matchingProducts
        if (products.isEmpty()) {
            return if (isVi) {
                "Mình chưa tìm thấy sản phẩm phù hợp trong kho hiện tại. Bạn thử dùng từ khóa ngắn hơn hoặc tìm trực tiếp ở trang Home nhé."
            } else {
                "I couldn't find matching active products right now. Try a shorter keyword or browse the Home catalog."
            }
        }

        return buildString {
            appendLine(
                if (isVi) "Một số sản phẩm phù hợp đang có sẵn (${liveContext.totalActiveProducts} sản phẩm đang mở bán):"
                else "Here are matching available products (${liveContext.totalActiveProducts} active listings in store):"
            )
            products.take(4).forEach { p ->
                val name = p.name.ifBlank { "Product #${p.id}" }
                val badge = if (p.isLazMall) " [LazMall]" else ""
                appendLine("• $name$badge — ${fmt.format(p.Price)}đ (Stock: ${p.stockQuantity})")
            }
            append(
                if (isVi) "Bạn có thể bấm nút bên dưới để tìm kiếm trực tiếp trong cửa hàng."
                else "Tap the button below to search these items in the store."
            )
        }.trim()
    }

    private fun buildGreetingReply(isVi: Boolean): String {
        return if (isVi) {
            "Xin chào! Mình là trợ lý CSKH 24/7. Bạn có thể hỏi mình về đơn hàng, mã giảm giá, chính sách hoàn tiền/hủy đơn, tìm sản phẩm, hoặc cách liên hệ Shop."
        } else {
            "Hello! I'm your 24/7 Customer Support assistant. Ask me about tracking your orders, available vouchers, return/refund policies, finding products, or contacting a shop."
        }
    }

    private fun buildGeneralPolicyReply(
        retrievedChunks: List<RagScoredChunk>,
        liveContext: LiveSupportContext,
        isVi: Boolean
    ): String {
        val bestChunk = retrievedChunks.firstOrNull()?.chunk
        if (bestChunk != null) {
            if (bestChunk.category == "CATALOG" && liveContext.matchingProducts.isNotEmpty()) {
                return buildProductReply(liveContext, isVi)
            }
            return if (isVi) {
                "${bestChunk.title}:\n${bestChunk.content}"
            } else {
                "${bestChunk.title}:\n${bestChunk.content}"
            }
        }

        return if (isVi) {
            "Hiện mình hỗ trợ tốt nhất các câu hỏi về: theo dõi đơn hàng, hủy đơn & hoàn tiền, voucher khuyến mãi, tìm sản phẩm và cách chat với Shop. Bạn cần mình kiểm tra mục nào?"
        } else {
            "I can help you with order tracking, cancellations & refunds, available vouchers, product lookup, and contacting a shop directly. What would you like to check?"
        }
    }

    private fun extractProductSearchPayload(query: String): String {
        val tokens = VectorMath.tokenize(query).filter { it !in SEARCH_FILLER_TOKENS && it.length >= 2 }
        return tokens.take(3).joinToString(" ")
    }

    private fun containsAnyPhrase(normalizedText: String, vararg phrases: String): Boolean {
        val tokens = normalizedText.split(' ').filter { it.isNotEmpty() }.toSet()
        return phrases.any { phrase ->
            if (' ' in phrase) {
                normalizedText.contains(phrase)
            } else {
                phrase in tokens || normalizedText.contains(phrase)
            }
        }
    }
}
