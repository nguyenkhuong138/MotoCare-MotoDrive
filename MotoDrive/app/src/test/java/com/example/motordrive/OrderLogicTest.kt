package com.example.motordrive

import com.example.motordrive.data.NotificationHelper
import com.example.motordrive.data.Order
import com.example.motordrive.data.QuoteItem
import com.example.motordrive.domain.OrderLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderLogicTest {

    @Test
    fun calculateQuoteTotal_sumsLaborPartsTravelAndSurcharge() {
        val items = listOf(
            QuoteItem("TIỀN CÔNG", "Kiểm tra & thay bugi", qty = 1, unitPrice = 50_000),
            QuoteItem("PHỤ TÙNG", "Bugi NGK", qty = 2, unitPrice = 85_000)
        )
        val total = OrderLogic.calculateQuoteTotal(items, travelFee = 24_000, surcharge = 10_000)
        assertEquals(254_000, total)
    }

    @Test
    fun validateQuoteItems_rejectsEmptyList() {
        assertNotNull(OrderLogic.validateQuoteItems(emptyList()))
    }

    @Test
    fun validateQuoteItems_rejectsZeroQuantityOrNegativePrice() {
        val zeroQty = listOf(QuoteItem("PHỤ TÙNG", "Bugi", qty = 0, unitPrice = 50_000))
        val negPrice = listOf(QuoteItem("TIỀN CÔNG", "Công sửa", qty = 1, unitPrice = -10_000))
        val blankName = listOf(QuoteItem("TIỀN CÔNG", "   ", qty = 1, unitPrice = 50_000))

        assertNotNull(OrderLogic.validateQuoteItems(zeroQty))
        assertNotNull(OrderLogic.validateQuoteItems(negPrice))
        assertNotNull(OrderLogic.validateQuoteItems(blankName))
    }

    @Test
    fun validateQuoteItems_acceptsValidItems() {
        val items = listOf(
            QuoteItem("TIỀN CÔNG", "Vá lốp", qty = 1, unitPrice = 40_000),
            QuoteItem("PHỤ TÙNG", "Keo vá", qty = 1, unitPrice = 0)
        )
        assertNull(OrderLogic.validateQuoteItems(items))
    }

    @Test
    fun canGoOnline_requiresApprovedProfileAndGpsPermission() {
        assertTrue(OrderLogic.canGoOnline("APPROVED", hasLocationPermission = true))
        assertFalse(OrderLogic.canGoOnline("PENDING", hasLocationPermission = true))
        assertFalse(OrderLogic.canGoOnline("REJECTED", hasLocationPermission = true))
        assertFalse(OrderLogic.canGoOnline("APPROVED", hasLocationPermission = false))
    }

    @Test
    fun canTransition_enforcesValidOrderStateMachine() {
        assertTrue(OrderLogic.canTransition("SEARCHING", "ON_THE_WAY"))
        assertTrue(OrderLogic.canTransition("ON_THE_WAY", "QUOTE"))
        assertFalse(OrderLogic.canTransition("ON_THE_WAY", "REPAIRING"))
        assertFalse(OrderLogic.canTransition("QUOTE", "REPAIRING", quoteStatus = "PENDING"))
        assertTrue(OrderLogic.canTransition("QUOTE", "REPAIRING", quoteStatus = "APPROVED"))
        assertTrue(OrderLogic.canTransition("QUOTE", "QUOTE", quoteStatus = "REJECTED"))
        assertTrue(OrderLogic.canTransition("REPAIRING", "WAIT_PAY"))
        assertFalse(OrderLogic.canTransition("WAIT_PAY", "DONE", paymentStatus = "UNPAID"))
        assertTrue(OrderLogic.canTransition("WAIT_PAY", "DONE", paymentStatus = "PAID"))
    }

    @Test
    fun canCancel_allowsOnlyBeforeRepairing() {
        assertTrue(OrderLogic.canCancel("SEARCHING"))
        assertTrue(OrderLogic.canCancel("ON_THE_WAY"))
        assertTrue(OrderLogic.canCancel("QUOTE"))
        assertFalse(OrderLogic.canCancel("REPAIRING"))
        assertFalse(OrderLogic.canCancel("WAIT_PAY"))
        assertFalse(OrderLogic.canCancel("DONE"))
    }

    @Test
    fun calculateIncomeInRange_countsOnlyUniqueDoneOrders() {
        val dayMs = 86_400_000L
        val base = 100 * dayMs
        val orders = listOf(
            Order("A", "", "", "", "", "", id = "#MC1", status = "DONE", total = 150_000, createdAt = base + 1000),
            Order("A-dup", "", "", "", "", "", id = "#MC1", status = "DONE", total = 150_000, createdAt = base + 1000),
            Order("B", "", "", "", "", "", id = "#MC2", status = "CANCELLED", total = 200_000, createdAt = base + 2000),
            Order("C", "", "", "", "", "", id = "#MC3", status = "WAIT_PAY", total = 100_000, createdAt = base + 3000),
            Order("D", "", "", "", "", "", id = "#MC4", status = "DONE", total = 120_000, createdAt = base + 4000)
        )
        assertEquals(270_000, OrderLogic.calculateIncomeInRange(orders, base, base + dayMs))
    }

    @Test
    fun monthlyWeekBuckets_groupsLast28DaysInto4Weeks() {
        val dayMs = 86_400_000L
        val todayStart = 100 * dayMs
        val orders = listOf(
            Order("W4", "", "", "", "", "", id = "#1", status = "DONE", total = 100_000, createdAt = todayStart + 1000),
            Order("W3", "", "", "", "", "", id = "#2", status = "DONE", total = 200_000, createdAt = todayStart - 8 * dayMs),
            Order("W2", "", "", "", "", "", id = "#3", status = "DONE", total = 300_000, createdAt = todayStart - 15 * dayMs),
            Order("W1", "", "", "", "", "", id = "#4", status = "DONE", total = 400_000, createdAt = todayStart - 22 * dayMs)
        )
        val buckets = OrderLogic.monthlyWeekBuckets(orders, todayStart)
        assertEquals(listOf(400_000, 300_000, 200_000, 100_000), buckets)
    }

    @Test
    fun formatDong_formatsVietnameseCurrency() {
        assertEquals("0₫", OrderLogic.formatDong(0))
        assertEquals("180.000₫", OrderLogic.formatDong(180_000))
        assertEquals("1.250.000₫", OrderLogic.formatDong(1_250_000))
    }

    @Test
    fun platformFeeAndNetIncome_calculatesAndClampsPercent() {
        assertEquals(20_000, OrderLogic.calculatePlatformFee(200_000, 10))
        assertEquals(180_000, OrderLogic.calculateNetTechnicianIncome(200_000, 10))
        assertEquals(0, OrderLogic.calculatePlatformFee(200_000, -5))
        assertEquals(200_000, OrderLogic.calculateNetTechnicianIncome(200_000, 0))
    }

    @Test
    fun remainingAcceptSeconds_countsDownAndFloorsAtZero() {
        val created = 1_000_000L
        assertEquals(45, OrderLogic.remainingAcceptSeconds(created, created + 15_000L, 60))
        assertEquals(0, OrderLogic.remainingAcceptSeconds(created, created + 90_000L, 60))
    }

    @Test
    fun notificationBuilder_triggersOnNewOrderAndQuoteApproval() {
        val newOrder = Order("Xe chết máy", "Honda Vision", "Quận 7", "1,2 km", "34.000₫", "Vừa xong", id = "#MC24118", status = "SEARCHING")
        val newMsg = NotificationHelper.buildOrderEventMessage(null, newOrder)
        assertNotNull(newMsg)
        assertTrue(newMsg!!.first.contains("#MC24118"))

        val quoted = newOrder.copy(status = "QUOTE", quoteStatus = "PENDING", income = "180.000₫")
        val approved = quoted.copy(status = "REPAIRING", quoteStatus = "APPROVED")
        val approveMsg = NotificationHelper.buildOrderEventMessage(quoted, approved)
        assertNotNull(approveMsg)
        assertTrue(approveMsg!!.first.contains("duyệt báo giá"))

        // Không lặp lại thông báo nếu trạng thái không đổi
        assertNull(NotificationHelper.buildOrderEventMessage(approved, approved))
    }
}
