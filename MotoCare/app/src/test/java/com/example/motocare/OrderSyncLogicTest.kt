package com.example.motocare

import com.example.motocare.data.NotificationHelper
import com.example.motocare.data.Order
import com.example.motocare.data.OrderStatus
import com.example.motocare.data.OrderSyncLogic
import com.example.motocare.data.QuoteItem
import com.example.motocare.data.RemoteConfigRepo
import com.example.motocare.data.Technician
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

    @Test
    fun haversineRoadKm_calculatesRealDistanceAndEnforcesMinimum() {
        // Cùng tọa độ (2 máy đặt cạnh nhau) -> tối thiểu 0.5 km
        assertEquals(0.5, OrderSyncLogic.haversineRoadKm(10.7327, 106.7219, 10.7327, 106.7219), 0.01)

        // Quận 7 (10.7327, 106.7219) -> Bình Thạnh / UTH (10.8045, 106.7176) ~ 8km đường chim bay -> ~10.0 km đường bộ
        val dist = OrderSyncLogic.haversineRoadKm(10.7327, 106.7219, 10.8045, 106.7176)
        assertTrue("Expected ~9-11 km road distance, got $dist", dist in 8.5..11.5)
    }

    @Test
    fun estimateDistanceKm_changesBasedOnDirectGpsOrTypedAddress() {
        val techQ7 = Technician(
            id = 1, initials = "AT", name = "Anh Tuấn", type = "Thợ lưu động",
            rating = 4.9, reviews = 100, distanceKm = 1.2, etaMin = 8,
            services = listOf("Cứu hộ"), about = "", area = "Quận 7", hours = "",
            completed = 10, vehicle = "", phone = "", isActive = true,
            prices = emptyList(), colorIndex = 0, lat = 10.7327, lng = 106.7219
        )
        val techBinhThanh = techQ7.copy(id = 2, name = "Thợ Bình Thạnh", lat = 10.8045, lng = 106.7176)

        // 1. Lấy GPS trực tiếp gần Quận 1 (10.7769, 106.7009) -> chọn thợ gần nhất (Bình Thạnh ~4.5 km)
        val gpsDist = OrderSyncLogic.estimateDistanceKm(
            customerLat = 10.7769,
            customerLng = 106.7009,
            address = "Quận 1, TP.HCM",
            preferredTech = null,
            allTechs = listOf(techQ7, techBinhThanh)
        )
        assertTrue("Expected GPS distance in 3.0..6.5 km, got $gpsDist", gpsDist in 3.0..6.5)

        // 2. Nhập địa chỉ khác (Gò Vấp vs Quận 7) khi chưa có GPS -> khoảng cách phải đổi theo địa chỉ
        val addrNear = OrderSyncLogic.estimateDistanceKm(
            customerLat = null, customerLng = null,
            address = "123 Nguyễn Thị Thập, Quận 7",
            preferredTech = null, allTechs = listOf(techQ7)
        )
        val addrFar = OrderSyncLogic.estimateDistanceKm(
            customerLat = null, customerLng = null,
            address = "50 Quang Trung, Gò Vấp",
            preferredTech = null, allTechs = listOf(techQ7)
        )
        assertTrue("Expected Gò Vấp ($addrFar km) to be farther from Q7 tech than Q7 ($addrNear km)", addrFar > addrNear + 5.0)
    }

    @Test
    fun fallbackCoords_distinguishesQuan10_11_12FromQuan1AndSupportsNeighborProvinces() {
        val q1 = OrderSyncLogic.fallbackCoordsForAddress("12 Lê Lợi, Quận 1")!!
        val q10 = OrderSyncLogic.fallbackCoordsForAddress("200 Sư Vạn Hạnh, Quận 10")!!
        val q12 = OrderSyncLogic.fallbackCoordsForAddress("55 Lê Văn Khương, Quận 12")!!
        val bienHoa = OrderSyncLogic.fallbackCoordsForAddress("Biên Hòa, Đồng Nai")!!

        // Quận 12 phải cách Quận 1 trên 10 km (không được khớp nhầm chuỗi con "quan 1")
        val q1ToQ12 = OrderSyncLogic.haversineRoadKm(q1.first, q1.second, q12.first, q12.second)
        assertTrue("Expected Q1 -> Q12 > 10 km, got $q1ToQ12", q1ToQ12 > 10.0)

        // Quận 10 khác Quận 1
        assertTrue(q10 != q1)

        // Biên Hòa cách Quận 7 > 20 km
        val q7ToBienHoa = OrderSyncLogic.haversineRoadKm(10.7327, 106.7219, bienHoa.first, bienHoa.second)
        assertTrue("Expected Q7 -> Biên Hòa > 20 km, got $q7ToBienHoa", q7ToBienHoa > 20.0)
    }

    @Test
    fun estimateDistanceKm_prefersRealOnlineMotoDriveTechOverFakeSeedTech() {
        val fakeSeedQ7 = Technician(
            id = 2, initials = "MH", name = "Minh Hùng Moto", type = "Cửa hàng",
            rating = 4.8, reviews = 512, distanceKm = 2.0, etaMin = 12,
            services = listOf("Cứu hộ"), about = "", area = "Quận 7", hours = "",
            completed = 200, vehicle = "", phone = "", isActive = true,
            prices = emptyList(), colorIndex = 1, lat = 10.7340, lng = 106.7218, uid = ""
        )
        val realOnlineBinhThanh = fakeSeedQ7.copy(
            id = 1, name = "Anh Tuấn", area = "Bình Thạnh",
            lat = 10.8045, lng = 106.7176, uid = "real_firebase_uid_123"
        )

        // Khách nhập địa chỉ Quận 7 -> phải tính theo thợ THẬT đang online ở Bình Thạnh (~10 km), KHÔNG tính 0.5 km tới thợ mẫu fake
        val dist = OrderSyncLogic.estimateDistanceKm(
            customerLat = 10.7340,
            customerLng = 106.7218,
            address = "Phú Mỹ Hưng, Quận 7",
            preferredTech = null,
            allTechs = listOf(fakeSeedQ7, realOnlineBinhThanh)
        )
        assertTrue("Expected ~9-11 km to real online tech in Binh Thanh, got $dist", dist in 8.5..11.5)
    }
}
