package com.example.motocare.data

import androidx.compose.runtime.mutableStateListOf
import com.example.motocare.R

/**
 * Dữ liệu mẫu để chạy giao diện.
 * Sau này thay bằng dữ liệu từ server / Firebase.
 */
object MockData {

    /** Dữ liệu thợ mẫu: lần đầu chạy sẽ được đẩy lên Firestore */
    val defaultTechnicians = listOf(
        Technician(
            id = 1, initials = "AT", name = "Anh Tuấn", type = "Thợ lưu động",
            rating = 4.9, reviews = 328, distanceKm = 1.2, etaMin = 8,
            services = listOf("Cứu hộ", "Vá lốp", "Bugi"),
            about = "8 năm kinh nghiệm sửa xe số và xe tay ga. Nhận cứu hộ tận nơi khu vực Quận 7 – Nhà Bè, có xe kéo khi cần.",
            area = "Quận 7, Quận 4, Nhà Bè", hours = "06:00 – 22:00, hằng ngày",
            completed = 1248, vehicle = "Honda Wave · 59K1 – 678.90", phone = "0912000001",
            isActive = true,
            prices = listOf(
                "Vá lốp không ruột" to "30.000 – 50.000đ",
                "Thay nhớt (gồm nhớt)" to "120.000 – 180.000đ",
                "Thay bugi" to "80.000 – 150.000đ",
                "Cứu hộ xe chết máy" to "từ 100.000đ"
            ),
            colorIndex = 0,
            lat = 10.7327, lng = 106.7219
        ),
        Technician(
            id = 2, initials = "MH", name = "Minh Hùng Moto", type = "Cửa hàng",
            rating = 4.8, reviews = 512, distanceKm = 2.0, etaMin = 12,
            services = listOf("Thay nhớt", "Bảo dưỡng", "Thay lốp"),
            about = "Cửa hàng sửa xe máy uy tín, đầy đủ phụ tùng chính hãng Honda, Yamaha. Nhận sửa tại nhà trong bán kính 5 km.",
            area = "Quận 7, Quận 8", hours = "07:00 – 21:00, hằng ngày",
            completed = 2310, vehicle = "Cửa hàng · 21 Lê Văn Lương", phone = "0912000002",
            isActive = true,
            prices = listOf(
                "Thay nhớt Motul" to "150.000đ",
                "Bảo dưỡng định kỳ" to "250.000 – 400.000đ",
                "Thay lốp sau" to "350.000 – 600.000đ"
            ),
            colorIndex = 1,
            lat = 10.7214, lng = 106.7058
        ),
        Technician(
            id = 3, initials = "QB", name = "Quốc Bảo", type = "Thợ lưu động",
            rating = 4.7, reviews = 96, distanceKm = 2.6, etaMin = 15,
            services = listOf("Ắc quy", "Bugi", "Cứu hộ"),
            about = "Chuyên sự cố điện, ắc quy, bugi. Có mặt nhanh khu vực Quận 7 và Quận 4.",
            area = "Quận 4, Quận 7", hours = "08:00 – 23:00, hằng ngày",
            completed = 412, vehicle = "Yamaha Sirius · 59H2 – 112.33", phone = "0912000003",
            isActive = true,
            prices = listOf(
                "Thay ắc quy GS" to "350.000 – 550.000đ",
                "Kích bình ắc quy" to "60.000đ",
                "Thay bugi" to "80.000đ"
            ),
            colorIndex = 2,
            lat = 10.7578, lng = 106.7013
        ),
        Technician(
            id = 4, initials = "LP", name = "Tiệm Lộc Phát", type = "Cửa hàng",
            rating = 4.4, reviews = 61, distanceKm = 3.8, etaMin = 20,
            services = listOf("Sửa điện", "Kéo xe"),
            about = "Nhận kéo xe về tiệm và sửa điện xe máy.",
            area = "Nhà Bè", hours = "07:30 – 20:00, nghỉ Chủ nhật",
            completed = 180, vehicle = "Cửa hàng · 88 Huỳnh Tấn Phát", phone = "0912000004",
            isActive = false,
            prices = listOf("Kéo xe dưới 5 km" to "150.000đ", "Sửa điện" to "từ 80.000đ"),
            colorIndex = 0,
            lat = 10.6953, lng = 106.7049
        )
    )

    /**
     * Danh sách thợ đang hiển thị. Ban đầu là dữ liệu mẫu,
     * sau khi đăng nhập sẽ được thay bằng dữ liệu đọc từ Firestore (FirebaseRepo).
     */
    val technicians = mutableStateListOf<Technician>().apply { addAll(defaultTechnicians) }

    fun tech(id: Int?): Technician? = technicians.firstOrNull { it.id == id }

    /** Luôn trả về 1 thợ (không bao giờ lỗi khi danh sách rỗng) */
    fun techOrFirst(id: Int?): Technician =
        tech(id) ?: technicians.firstOrNull() ?: defaultTechnicians.first()

    /** Mục 4: danh mục cứu hộ */
    val rescueIssues = listOf(
        ServiceOption(R.drawable.ic_power, "Xe chết máy"),
        ServiceOption(R.drawable.ic_key, "Không khởi động được"),
        ServiceOption(R.drawable.ic_tire, "Thủng, xì lốp"),
        ServiceOption(R.drawable.ic_battery, "Hết bình ắc quy"),
        ServiceOption(R.drawable.ic_cog, "Đứt dây curoa"),
        ServiceOption(R.drawable.ic_zap, "Hỏng bugi"),
        ServiceOption(R.drawable.ic_fuel, "Hết xăng"),
        ServiceOption(R.drawable.ic_lock, "Mất chìa / sự cố khóa"),
        ServiceOption(R.drawable.ic_plug, "Sự cố điện"),
        ServiceOption(R.drawable.ic_truck, "Kéo xe về tiệm"),
        ServiceOption(R.drawable.ic_more, "Sự cố khác")
    )

    /** Mục 4: sửa chữa và bảo dưỡng */
    val repairServices = listOf(
        ServiceOption(R.drawable.ic_droplet, "Thay nhớt"),
        ServiceOption(R.drawable.ic_tire, "Vá lốp"),
        ServiceOption(R.drawable.ic_battery, "Ắc quy"),
        ServiceOption(R.drawable.ic_zap, "Bugi"),
        ServiceOption(R.drawable.ic_calendar, "Bảo dưỡng"),
        ServiceOption(R.drawable.ic_clipboard, "Kiểm tra xe"),
        ServiceOption(R.drawable.ic_home, "Sửa tại nhà"),
        ServiceOption(R.drawable.ic_truck, "Kéo xe")
    )

    val vehicleTypes = listOf("Xe số", "Xe tay ga", "Xe côn tay", "Xe điện")

    /** Báo giá mẫu thợ gửi sau khi kiểm tra xe */
    val sampleQuote = listOf(
        QuoteItem("TIỀN CÔNG", "Kiểm tra & thay bugi", 50_000),
        QuoteItem("PHỤ TÙNG", "Bugi NGK CPR8EA × 1", 85_000)
    )

    val chatSeed = listOf(
        ChatMessage("Chào anh, em đang trên đường tới, khoảng 6 phút nữa nha.", false, "10:03"),
        ChatMessage("Ok em, xe anh đậu trước nhà thuốc ngay đầu hẻm.", true, "10:04"),
        ChatMessage("vitri-xe.jpg", true, "10:05", isImage = true),
        ChatMessage("Em thấy rồi, tới liền ạ. Anh đứng chỗ có bóng mát chờ em chút nhé.", false, "10:06")
    )

    val notifications = listOf(
        AppNotification(R.drawable.ic_clipboard, NotiType.ORDER, "Báo giá cần xác nhận", "Anh Tuấn đã gửi báo giá 169.000đ cho đơn #MC24118.", "10:24", true, true),
        AppNotification(R.drawable.ic_moto, NotiType.ORDER, "Thợ đang di chuyển", "Anh Tuấn đang đến vị trí của bạn, dự kiến 6 phút.", "10:08", true, true),
        AppNotification(R.drawable.ic_check, NotiType.ORDER, "Thợ đã nhận đơn", "Đơn #MC24118 đã được Anh Tuấn tiếp nhận.", "10:02", true, false),
        AppNotification(R.drawable.ic_star, NotiType.ORDER, "Đánh giá dịch vụ", "Bạn thấy dịch vụ thay nhớt của Minh Hùng Moto thế nào?", "18:30", false, false),
        AppNotification(R.drawable.ic_tag, NotiType.PROMO, "Giảm 20% phí di chuyển", "Áp dụng cho mọi đơn cứu hộ vào cuối tuần này.", "09:00", false, false),
        AppNotification(R.drawable.ic_info, NotiType.SYSTEM, "Cập nhật điều khoản sử dụng", "MotoCare đã cập nhật chính sách bảo mật từ 25/11/2026.", "08:00", false, false)
    )
}