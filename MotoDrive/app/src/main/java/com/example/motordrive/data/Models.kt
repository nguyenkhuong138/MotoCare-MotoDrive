package com.example.motordrive.data

/** Một hạng mục trong báo giá (tiền công hoặc phụ tùng) */
data class QuoteItem(
    val group: String = "PHỤ TÙNG", // "TIỀN CÔNG" hoặc "PHỤ TÙNG"
    val name: String = "",
    val qty: Int = 1,
    val unitPrice: Int = 0
) {
    val price: Int get() = qty * unitPrice
}

/** Hồ sơ thợ lưu đồng bộ trên users/{uid} và technicians/tech_{techId} */
data class TechnicianProfile(
    val uid: String = "",
    val techId: Int = 1,
    val name: String = "Anh Tuấn",
    val phone: String = "0912000001",
    val email: String = "",
    val area: String = "Quận 7, Quận 4, Nhà Bè",
    val services: List<String> = listOf("Cứu hộ", "Vá lốp", "Bugi"),
    val vehicle: String = "Honda Wave · 59K1 – 678.90",
    val experience: String = "5 năm kinh nghiệm",
    val verificationStatus: String = "APPROVED", // PENDING, APPROVED, REJECTED
    val active: Boolean = true,
    val lat: Double? = null,
    val lng: Double? = null,
    val currentAddress: String = "Đang xác định vị trí…"
)

/** Báo cáo sự cố / hỗ trợ lưu trong collection reports */
data class IncidentReport(
    val id: String = "",
    val orderId: String = "",
    val reporterUid: String = "",
    val reporterRole: String = "technician",
    val category: String = "",
    val description: String = "",
    val status: String = "RECEIVED",
    val createdAt: Long = 0L
)

/**
 * Đơn hàng đọc/ghi realtime với Firestore (collection "orders", dùng chung với MotoCare).
 */
data class Order(
    val title: String,
    val vehicle: String,
    val address: String,
    val distance: String,
    val income: String,
    val timeAgo: String,
    // ---- dữ liệu thật từ Firestore ----
    val id: String = "",              // "#MC24118"
    val status: String = "SEARCHING", // SEARCHING, ON_THE_WAY, QUOTE, REPAIRING, WAIT_PAY, DONE, CANCELLED
    val techId: Int? = null,
    val techUid: String? = null,
    val techName: String? = null,
    val customerName: String = "",
    val contactPhone: String = "",
    val plate: String = "",
    val description: String = "",
    val note: String = "",
    val customerLat: Double? = null,
    val customerLng: Double? = null,
    val travelFee: Int = 0,
    val surcharge: Int = 0,
    val quoteDiagnosis: String = "",
    val quoteItems: List<QuoteItem> = emptyList(),
    val quoteStatus: String = "",     // "", PENDING, APPROVED, REJECTED
    val quoteVersion: Int = 0,
    val quoteRejectReason: String = "",
    val paymentMethod: String = "CASH",      // CASH, TRANSFER
    val paymentStatus: String = "UNPAID",    // UNPAID, PENDING_VERIFY, PAID
    val cancelReason: String = "",
    val cancelledBy: String = "",
    val rating: Int = 0,
    val ratingComment: String = "",
    val total: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class Transaction(
    val title: String,
    val code: String,
    val time: String,
    val amount: String
)
