package com.example.motocare.data

import androidx.annotation.DrawableRes
import java.text.Normalizer
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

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
    val colorIndex: Int,         // dùng để chọn màu ảnh đại diện
    val lat: Double? = null,     // tọa độ GPS thật từ MotoDrive / Firestore
    val lng: Double? = null,
    val uid: String = ""         // UID thật của tài khoản thợ đã đăng nhập trên MotoDrive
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

    data class DistanceEstimate(
        val km: Double,
        val techName: String? = null
    )

    private const val EARTH_RADIUS_KM = 6371.0
    private const val URBAN_ROAD_FACTOR = 1.25
    private const val MIN_DISTANCE_KM = 0.5
    private const val DEFAULT_FALLBACK_KM = 2.4
    // Tọa độ trung tâm cứu hộ mặc định (Quận 7, TP.HCM) khi thợ chưa có GPS
    private val DEFAULT_HUB_COORDS = 10.7327 to 106.7219

    /**
     * Bảng tọa độ các quận/tuyến đường TP.HCM & các tỉnh/TP lân cận.
     * Lưu ý: quận 2 chữ số (10, 11, 12) đặt TRƯỚC quận 1 chữ số và so khớp có ranh giới từ
     * để tuyệt đối không khớp nhầm "Quận 12" vào "Quận 1".
     */
    private val HCMC_LANDMARKS: List<Pair<List<String>, Pair<Double, Double>>> = listOf(
        listOf("vo oanh", "uth", "dai hoc giao thong") to (10.8045 to 106.7176),
        listOf("nguyen thi thap") to (10.7406 to 106.7107),
        listOf("nguyen van linh") to (10.7289 to 106.7055),
        listOf("le van luong") to (10.7214 to 106.7058),
        listOf("huynh tan phat") to (10.7192 to 106.7366),
        listOf("quan 12", "q.12", "q12", "to ky", "ha huy giap", "le van khuong") to (10.8671 to 106.6413),
        listOf("quan 11", "q.11", "q11", "dam sen") to (10.7629 to 106.6501),
        listOf("quan 10", "q.10", "q10", "su van hanh", "3 thang 2") to (10.7746 to 106.6680),
        listOf("quan 1", "q.1", "q1", "ben nghe", "ben thanh") to (10.7769 to 106.7009),
        listOf("quan 2", "q.2", "q2", "thao dien", "thu thiem") to (10.7872 to 106.7498),
        listOf("quan 3", "q.3", "q3") to (10.7844 to 106.6844),
        listOf("quan 4", "q.4", "q4", "khanh hoi", "ben van don") to (10.7578 to 106.7013),
        listOf("quan 5", "q.5", "q5", "an duong vuong") to (10.7540 to 106.6634),
        listOf("quan 6", "q.6", "q6", "hau giang") to (10.7481 to 106.6352),
        listOf("quan 7", "q.7", "q7", "phu my hung", "tan phong") to (10.7340 to 106.7218),
        listOf("quan 8", "q.8", "q8", "pham the hien") to (10.7241 to 106.6286),
        listOf("quan 9", "q.9", "q9", "le van viet") to (10.8428 to 106.8287),
        listOf("binh thanh", "hang xanh", "dien bien phu", "xo viet nghe tinh") to (10.8038 to 106.7091),
        listOf("thu duc", "pham van dong", "vo van ngan", "linh trung") to (10.8494 to 106.7537),
        listOf("go vap", "quang trung", "phan van tri", "nguyen oanh") to (10.8387 to 106.6653),
        listOf("tan binh", "cong hoa", "truong chinh", "tan son nhat") to (10.8015 to 106.6526),
        listOf("phu nhuan", "phan xich long", "nguyen van troi") to (10.7992 to 106.6803),
        listOf("tan phu", "luy ban bich", "aeon tan phu") to (10.7901 to 106.6282),
        listOf("binh tan", "ten lua", "kinh duong vuong") to (10.7652 to 106.6038),
        listOf("nha be") to (10.6953 to 106.7049),
        listOf("binh chanh", "vinh loc") to (10.6874 to 106.5939),
        listOf("hoc mon") to (10.8839 to 106.5956),
        listOf("cu chi") to (11.0067 to 106.5132),
        listOf("can gio") to (10.4112 to 106.9547),
        // Khu vực lân cận TP.HCM
        listOf("bien hoa", "dong nai") to (10.9574 to 106.8426),
        listOf("di an") to (10.9068 to 106.7694),
        listOf("thuan an") to (10.9163 to 106.7056),
        listOf("thu dau mot", "binh duong") to (10.9804 to 106.6519),
        listOf("nhon trach") to (10.7130 to 106.8855),
        listOf("long thanh") to (10.7907 to 106.9497),
        listOf("trang bom") to (10.9498 to 107.0040),
        listOf("ben luc", "duc hoa", "long an", "tan an") to (10.6407 to 106.4892),
        listOf("vung tau", "ba ria") to (10.3460 to 107.0843),
        listOf("tay ninh") to (11.3352 to 106.1099)
    )

    private fun isValidCoord(lat: Double?, lng: Double?): Boolean =
        lat != null && lng != null &&
            lat in -90.0..90.0 && lng in -180.0..180.0 &&
            !(lat == 0.0 && lng == 0.0)

    private fun normalizeText(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun containsWholePhrase(text: String, phrase: String): Boolean {
        val escaped = Regex.escape(phrase)
        return Regex("(?<![a-z0-9])$escaped(?![a-z0-9])").containsMatchIn(text)
    }

    /** Tính khoảng cách đường bộ ước tính (km) từ 2 cặp tọa độ GPS bằng công thức Haversine */
    fun haversineRoadKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        val roadKm = EARTH_RADIUS_KM * c * URBAN_ROAD_FACTOR
        val rounded = round(roadKm * 10.0) / 10.0
        return rounded.coerceAtLeast(MIN_DISTANCE_KM)
    }

    /** Suy ra tọa độ khu vực từ chuỗi địa chỉ nhập tay (dùng khi Geocoder chưa kịp trả về hoặc ngoại tuyến) */
    fun fallbackCoordsForAddress(address: String): Pair<Double, Double>? {
        val norm = normalizeText(address)
        if (norm.isBlank()) return null
        return HCMC_LANDMARKS.firstOrNull { (keys, _) ->
            keys.any { containsWholePhrase(norm, it) }
        }?.second
    }

    /**
     * Tính khoảng cách thực tế (km) kèm tên thợ đối chiếu:
     *  1. Ưu tiên tọa độ GPS trực tiếp / Geocoder của khách; fallback sang tọa độ khu vực theo địa chỉ.
     *  2. Nếu khách chọn sẵn thợ -> tính tới thợ đó.
     *  3. Nếu đặt tự do -> ƯU TIÊN thợ THẬT đã đăng nhập trên MotoDrive (uid != blank, đang online và có GPS thật)
     *     thay vì lấy nhầm thợ mẫu seed đứng gần địa chỉ khách nhập.
     */
    fun estimateDistanceDetail(
        customerLat: Double?,
        customerLng: Double?,
        address: String,
        preferredTech: Technician?,
        allTechs: List<Technician>
    ): DistanceEstimate {
        val customerCoords: Pair<Double, Double>? =
            if (isValidCoord(customerLat, customerLng)) customerLat!! to customerLng!!
            else fallbackCoordsForAddress(address)

        if (customerCoords == null) {
            return DistanceEstimate(preferredTech?.distanceKm ?: DEFAULT_FALLBACK_KM, preferredTech?.name)
        }

        val (cLat, cLng) = customerCoords

        if (preferredTech != null) {
            val tCoords = if (isValidCoord(preferredTech.lat, preferredTech.lng)) {
                preferredTech.lat!! to preferredTech.lng!!
            } else {
                fallbackCoordsForAddress(preferredTech.area)
            }
            val km = if (tCoords != null) haversineRoadKm(cLat, cLng, tCoords.first, tCoords.second)
            else preferredTech.distanceKm
            return DistanceEstimate(km, preferredTech.name)
        }

        // Ưu tiên 1: Thợ thật đang đăng nhập MotoDrive (uid != blank), đang online và có tọa độ GPS thật
        val realOnline = allTechs.filter { it.uid.isNotBlank() && it.isActive && isValidCoord(it.lat, it.lng) }
        // Ưu tiên 2: Bất kỳ thợ thật nào có GPS trên Firestore
        val realAny = allTechs.filter { it.uid.isNotBlank() && isValidCoord(it.lat, it.lng) }
        // Ưu tiên 3: Thợ mẫu online có tọa độ
        val activeAny = allTechs.filter { it.isActive && isValidCoord(it.lat, it.lng) }
        val candidates = when {
            realOnline.isNotEmpty() -> realOnline
            realAny.isNotEmpty() -> realAny
            activeAny.isNotEmpty() -> activeAny
            else -> allTechs.filter { isValidCoord(it.lat, it.lng) }
        }

        if (candidates.isNotEmpty()) {
            var bestDist = Double.MAX_VALUE
            var bestName: String? = null
            for (t in candidates) {
                val d = haversineRoadKm(cLat, cLng, t.lat!!, t.lng!!)
                if (d < bestDist) {
                    bestDist = d
                    bestName = t.name
                }
            }
            return DistanceEstimate(bestDist, bestName)
        }

        return DistanceEstimate(
            haversineRoadKm(cLat, cLng, DEFAULT_HUB_COORDS.first, DEFAULT_HUB_COORDS.second),
            null
        )
    }

    fun estimateDistanceKm(
        customerLat: Double?,
        customerLng: Double?,
        address: String,
        preferredTech: Technician?,
        allTechs: List<Technician>
    ): Double = estimateDistanceDetail(customerLat, customerLng, address, preferredTech, allTechs).km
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
