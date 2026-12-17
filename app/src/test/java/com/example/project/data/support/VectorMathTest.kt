package com.example.project.data.support

import com.example.project.model.KnowledgeChunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VectorMathTest {

    @Test
    fun cosineSimilarity_handlesNormalAndEdgeCases() {
        assertEquals(1.0f, VectorMath.cosineSimilarity(floatArrayOf(1f, 2f, 3f), floatArrayOf(2f, 4f, 6f)), 1e-5f)
        assertEquals(0.0f, VectorMath.cosineSimilarity(floatArrayOf(1f, 0f), floatArrayOf(0f, 1f)), 1e-5f)
        assertEquals(-1.0f, VectorMath.cosineSimilarity(floatArrayOf(1f, -2f), floatArrayOf(-1f, 2f)), 1e-5f)
        assertEquals(0.0f, VectorMath.cosineSimilarity(floatArrayOf(), floatArrayOf(1f)), 1e-5f)
        assertEquals(0.0f, VectorMath.cosineSimilarity(floatArrayOf(1f, 2f), floatArrayOf(1f)), 1e-5f)
        assertEquals(0.0f, VectorMath.cosineSimilarity(floatArrayOf(0f, 0f), floatArrayOf(1f, 2f)), 1e-5f)
        assertEquals(0.0f, VectorMath.cosineSimilarity(floatArrayOf(Float.NaN, 1f), floatArrayOf(1f, 1f)), 1e-5f)
    }

    @Test
    fun normalizeText_foldsVietnameseDiacriticsAndPunctuation() {
        val normalized = VectorMath.normalizeText("Hủy đơn hàng Đã Giao - Hoàn tiền 100%!")
        assertEquals("huy don hang da giao hoan tien 100", normalized)
    }

    @Test
    fun lexicalScore_ranksMatchingChunkAboveUnrelatedChunks() {
        val voucherChunk = KnowledgeChunk(
            id = "kb_vouchers",
            category = "VOUCHERS",
            title = "Platform and Vendor Vouchers",
            content = "Use LAZADA10 or FREESHIP50K at checkout.",
            keywords = listOf("voucher", "discount", "ma giam gia", "khuyen mai")
        )
        val cancelChunk = KnowledgeChunk(
            id = "kb_cancel",
            category = "CANCELLATION",
            title = "Order Cancellation and Stock Restoration",
            content = "Cancel pending orders to restore stock.",
            keywords = listOf("cancel", "huy don", "hoan kho")
        )

        val viVoucherScore = VectorMath.lexicalScore("Có mã giảm giá voucher nào không?", voucherChunk)
        val viCancelScore = VectorMath.lexicalScore("Có mã giảm giá voucher nào không?", cancelChunk)

        assertTrue(viVoucherScore > 0.3f)
        assertTrue(viVoucherScore > viCancelScore)
    }

    @Test
    fun isVietnameseText_distinguishesVietnameseAndEnglishQueries() {
        assertTrue(VectorMath.isVietnameseText("Kiểm tra đơn hàng của tôi"))
        assertTrue(VectorMath.isVietnameseText("huy don hang"))
        assertFalse(VectorMath.isVietnameseText("Track my recent order status"))
        assertFalse(VectorMath.isVietnameseText("Available vouchers"))
    }
}
