package com.example.motocare.data

import androidx.annotation.DrawableRes

/** Thợ sửa xe hoặc cửa hàng */
data class Technician(
    val id: Int,
    val initials: String,
    val name: String,
    val type: String,            // "Thợ lưu động" hoặc "Cửa hàng"
    val rating: Double,
    val reviews: Int,
    val distanceKm: Double,
    val etaMin: Int,
    val services: List<String>,
    val about: String,
    val area: String,
    val hours: String,
    val completed: Int,
    val vehicle: String,
    val phone: String,
    val isActive: Boolean,
    val prices: List<Pair<String, String>>,
    val colorIndex: Int          // dùng để chọn màu ảnh đại diện
)

/** Trạng thái đơn hàng – dùng chung 2 chiều giữa MotoCare và MotoDrive */
enum class OrderStatus(val label: String) {
    SEARCHING("Đang tìm thợ"),
    ON_THE_WAY("Thợ đang đến"),
    QUOTE("Chờ xác nhận báo giá"),
    REPAIRING("Đang sửa chữa"),
    WAIT_PAY("Chờ thanh toán"),
    DONE("Hoàn thành"),
    CANCELLED("Đã hủy")
}

data class Order(
    val id: String,
    val service: String,
    val isRescue: Boolean,
    val time: String,
    val address: String,
    val techId: Int?,
    val status: OrderStatus,
    val travelFee: Int,
    val surcharge: Int,
    val total: Int,
    val rating: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    // ---- các trường đồng bộ 2 chiều với MotoDrive ----
    val customerName: String = "",
    val contactPhone: String = "",
    val vehicle: String = "",
    val plate: String = "",
    val description: String = "",
    val note: String = "",
    val distanceKm: Double = 0.0,
    val customerLat: Double? = null,
    val customerLng: Double? = null,
    val techUid: String? = null,
    val techName: String? = null,
    val quoteDiagnosis: String = "",
    val quoteItems: List<QuoteItem> = emptyList(),
    val quoteStatus: String = "",       // "", PENDING, APPROVED, REJECTED
    val quoteVersion: Int = 0,
    val quoteRejectReason: String = "",
    val paymentMethod: String = "CASH", // CASH, TRANSFER
    val paymentStatus: String = "UNPAID", // UNPAID, PENDING_VERIFY, PAID
    val cancelReason: String = "",
    val cancelledBy: String = "",
    val ratingComment: String = ""
)

/** Một dòng trong báo giá của thợ */
data class QuoteItem(
    val group: String,
    val name: String,
    val price: Int,
    val qty: Int = 1,
    val unitPrice: Int = price
)

/** Logic tính toán thuần cho đồng bộ đơn hàng bên MotoCare */
object OrderSyncLogic {
    fun calculateTotal(order: Order): Int {
        if (order.quoteItems.isNotEmpty()) {
            return order.quoteItems.sumOf { it.price } +
                order.travelFee.coerceAtLeast(0) +
                order.surcharge.coerceAtLeast(0)
        }
        return if (order.total > 0) order.total
        else order.travelFee.coerceAtLeast(0) + order.surcharge.coerceAtLeast(0)
    }

    fun parseStatus(raw: String?): OrderStatus =
        OrderStatus.entries.firstOrNull { it.name == raw } ?: OrderStatus.SEARCHING
}

/** Sự cố / dịch vụ có icon */
data class ServiceOption(@DrawableRes val icon: Int, val label: String)

data class ChatMessage(
    val text: String,
    val fromMe: Boolean,
    val time: String,
    val isImage: Boolean = false,
    val imageBase64: String = "",
    val id: String = ""
)

enum class NotiType { ORDER, PROMO, SYSTEM }

data class AppNotification(
    @DrawableRes val icon: Int,
    val type: NotiType,
    val title: String,
    val body: String,
    val time: String,
    val today: Boolean,
    val unread: Boolean
)

/** Địa chỉ khách đã lưu (Nhà, Công ty...) */
data class SavedAddress(
    val id: String,
    val label: String,
    val address: String,
    val note: String = ""
)

/** Báo cáo / Khiếu nại lưu trên Firestore */
data class SupportReport(
    val id: String,
    val orderId: String,
    val category: String,
    val description: String,
    val status: String,
    val createdAt: Long
)

/** Định dạng tiền: 169000 -> "169.000đ" */
fun Int.vnd(): String {
    val s = this.toString().reversed().chunked(3).joinToString(".").reversed()
    return s + "đ"
}
