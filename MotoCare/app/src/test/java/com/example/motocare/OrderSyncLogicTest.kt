package com.example.motocare

import com.example.motocare.data.NotificationHelper
import com.example.motocare.data.Order
import com.example.motocare.data.OrderStatus
import com.example.motocare.data.OrderSyncLogic
import com.example.motocare.data.QuoteItem
import com.example.motocare.data.RemoteConfigRepo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderSyncLogicTest {

    @Test
    fun calculateTotal_prefersRealQuoteItemsOverFallbackTotal() {
        val order = Order(
            id = "#MC24101",
            service = "Xe chết máy",
            isRescue = true,
            time = "Hôm nay, 14:00",
            address = "Quận 7",
            techId = 1,
            status = OrderStatus.QUOTE,
            travelFee = 24_000,
            surcharge = 10_000,
            total = 0,
            quoteItems = listOf(
                QuoteItem("TIỀN CÔNG", "Kiểm tra & thay bugi", price = 50_000, qty = 1, unitPrice = 50_000),
                QuoteItem("PHỤ TÙNG", "Bugi NGK", price = 90_000, qty = 1, unitPrice = 90_000)
            )
        )
        assertEquals(174_000, OrderSyncLogic.calculateTotal(order))
    }

    @Test
    fun calculateTotal_fallsBackToTravelAndSurchargeWhenNoQuoteYet() {
        val order = Order(
            id = "#MC24102",
            service = "Vá lốp",
            isRescue = true,
            time = "Hôm nay, 14:05",
            address = "Quận 7",
            techId = null,
            status = OrderStatus.SEARCHING,
            travelFee = 20_000,
            surcharge = 10_000,
            total = 0
        )
        assertEquals(30_000, OrderSyncLogic.calculateTotal(order))
    }

    @Test
    fun parseStatus_handlesKnownAndUnknownStringsSafely() {
        assertEquals(OrderStatus.ON_THE_WAY, OrderSyncLogic.parseStatus("ON_THE_WAY"))
        assertEquals(OrderStatus.WAIT_PAY, OrderSyncLogic.parseStatus("WAIT_PAY"))
        assertEquals(OrderStatus.SEARCHING, OrderSyncLogic.parseStatus("INVALID_STATUS"))
        assertEquals(OrderStatus.SEARCHING, OrderSyncLogic.parseStatus(null))
    }

    @Test
    fun sanitizeFee_acceptsValidRangeAndFallsBackOnInvalidValues() {
        assertEquals(25_000, RemoteConfigRepo.sanitizeFee(25_000L, 10_000))
        assertEquals(0, RemoteConfigRepo.sanitizeFee(0L, 10_000))
        assertEquals(10_000, RemoteConfigRepo.sanitizeFee(-5_000L, 10_000))
        assertEquals(10_000, RemoteConfigRepo.sanitizeFee(99_000_000L, 10_000))
    }

    @Test
    fun customerNotification_buildsMessagesOnOrderProgress() {
        val searching = Order("#MC24501", "Xe chết máy", true, "15:00", "Quận 7", null, OrderStatus.SEARCHING, 24_000, 10_000, 0)
        val onTheWay = searching.copy(status = OrderStatus.ON_THE_WAY, techId = 1, techName = "Anh Tuấn")
        val msg = NotificationHelper.buildCustomerOrderMessage(searching, onTheWay)
        assertNotNull(msg)
        assertTrue(msg!!.first.contains("Thợ đã nhận đơn"))
        assertNull(NotificationHelper.buildCustomerOrderMessage(onTheWay, onTheWay))
    }
}
