package com.example.project.data.support

import com.example.project.model.ChatboxActionType
import com.example.project.model.Dispute
import com.example.project.model.DisputeReason
import com.example.project.model.DisputeStatus
import com.example.project.model.DiscountType
import com.example.project.model.KnowledgeChunk
import com.example.project.model.Order
import com.example.project.model.OrderItem
import com.example.project.model.OrderStatus
import com.example.project.model.OrderWithItems
import com.example.project.model.Products
import com.example.project.model.RagScoredChunk
import com.example.project.model.Voucher
import com.example.project.model.VoucherScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSupportBotEngineTest {

    private val sampleContext = LiveSupportContext(
        recentOrders = listOf(
            OrderWithItems(
                order = Order(
                    id = 10,
                    accountId = 2,
                    orderCode = "ORD-SEED-SHIPPING-02",
                    totalAmount = 650_000,
                    shippingAddress = "123 Le Loi",
                    receiverName = "Tester",
                    receiverPhone = "0901234567",
                    status = OrderStatus.SHIPPING
                ),
                items = listOf(
                    OrderItem(
                        id = 1,
                        orderId = 10,
                        productId = 1,
                        productNameSnapshot = "Áo thun cotton",
                        unitPriceSnapshot = 650_000,
                        quantity = 1
                    )
                )
            )
        ),
        openDisputes = listOf(
            Dispute(
                id = 1,
                orderId = 10,
                orderCode = "ORD-SEED-SHIPPING-02",
                buyerId = 2,
                reason = DisputeReason.DEFECTIVE_ITEM,
                description = "Broken zipper",
                status = DisputeStatus.OPEN
            )
        ),
        activeVouchers = listOf(
            Voucher(
                id = 1,
                code = "LAZADA10",
                title = "Platform 10% Off",
                scope = VoucherScope.PLATFORM,
                discountType = DiscountType.PERCENT,
                discountValue = 10,
                minOrderAmount = 200_000
            )
        ),
        matchingProducts = listOf(
            Products(
                id = 5,
                Price = 320_000,
                stockQuantity = 12,
                name = "Tai nghe Bluetooth Pro",
                isLazMall = true
            )
        ),
        totalActiveProducts = 24
    )

    @Test
    fun orderQuery_whenSignedIn_returnsLiveOrdersAndOpenOrdersAction() {
        val reply = LocalSupportBotEngine.generateReply(
            query = "Track my order",
            retrievedChunks = emptyList(),
            liveContext = sampleContext,
            isSignedIn = true
        )

        assertTrue(reply.content.contains("ORD-SEED-SHIPPING-02"))
        assertTrue(reply.content.contains(OrderStatus.SHIPPING))
        assertEquals(ChatboxActionType.OPEN_ORDERS, reply.actionType)
    }

    @Test
    fun orderQuery_whenGuest_promptsSignInWithNoOrdersAction() {
        val reply = LocalSupportBotEngine.generateReply(
            query = "Track my order",
            retrievedChunks = emptyList(),
            liveContext = LiveSupportContext(),
            isSignedIn = false
        )

        assertTrue(reply.content.contains("sign in", ignoreCase = true))
        assertEquals(ChatboxActionType.NONE, reply.actionType)
    }

    @Test
    fun voucherQuery_listsActiveVoucherCodesAndAttachesCartAction() {
        val reply = LocalSupportBotEngine.generateReply(
            query = "Available vouchers",
            retrievedChunks = emptyList(),
            liveContext = sampleContext,
            isSignedIn = true
        )

        assertTrue(reply.content.contains("LAZADA10"))
        assertEquals(ChatboxActionType.OPEN_CART, reply.actionType)
    }

    @Test
    fun productQuery_listsMatchedProductsAndAttachesSearchAction() {
        val reply = LocalSupportBotEngine.generateReply(
            query = "Tìm tai nghe bluetooth",
            retrievedChunks = emptyList(),
            liveContext = sampleContext,
            isSignedIn = false
        )

        assertTrue(reply.content.contains("Tai nghe Bluetooth Pro"))
        assertEquals(ChatboxActionType.SEARCH_PRODUCT, reply.actionType)
        assertTrue(reply.actionPayload.contains("tai nghe"))
    }

    @Test
    fun refundAndDisputeQuery_citesPolicyAndOpenDispute() {
        val reply = LocalSupportBotEngine.generateReply(
            query = "Return & refund policy",
            retrievedChunks = emptyList(),
            liveContext = sampleContext,
            isSignedIn = true
        )

        assertTrue(reply.content.contains("REFUNDED"))
        assertTrue(reply.content.contains("ORD-SEED-SHIPPING-02"))
        assertEquals(ChatboxActionType.OPEN_ORDERS, reply.actionType)
    }

    @Test
    fun unknownQuery_usesTopRetrievedChunkOrHelpfulFallback() {
        val chunk = KnowledgeChunk(
            id = "kb_custom",
            category = "ACCOUNTS",
            title = "Account Roles",
            content = "Accounts have USER, VENDOR, and ADMIN roles."
        )
        val reply = LocalSupportBotEngine.generateReply(
            query = "Explain vendor approval",
            retrievedChunks = listOf(RagScoredChunk(chunk, 0.8f)),
            liveContext = LiveSupportContext(),
            isSignedIn = false
        )

        assertTrue(reply.content.contains("Account Roles"))
        assertEquals(ChatboxActionType.NONE, reply.actionType)
    }
}
