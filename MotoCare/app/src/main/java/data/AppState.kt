package com.example.motocare.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Kho dữ liệu dùng chung cho mọi màn hình của MotoCare.
 * Đồng bộ realtime với Firestore (và ứng dụng thợ MotoDrive).
 */
object AppState {

    // ---- Tài khoản ----
    var phone by mutableStateOf("")
    var userName by mutableStateOf("Nguyễn Minh Anh")
    var email by mutableStateOf("minhanh@gmail.com")

    // ---- Địa chỉ đã lưu (lưu theo tài khoản trên Firestore) ----
    val savedAddresses = mutableStateListOf<SavedAddress>()
    var defaultAddressId by mutableStateOf<String?>(null)

    // ---- Thông tin đang đặt dịch vụ ----
    var isRescue by mutableStateOf(true)
    var service by mutableStateOf("Xe chết máy")
    var vehicleType by mutableStateOf("Xe tay ga")
    var vehicleModel by mutableStateOf("Honda Vision")
    var plate by mutableStateOf("")
    var description by mutableStateOf("")
    var contactPhone by mutableStateOf("")
    var address by mutableStateOf("456 Nguyễn Thị Thập, P. Tân Phú, Quận 7")
    var customerLat by mutableStateOf<Double?>(null)
    var customerLng by mutableStateOf<Double?>(null)
    /** true nếu tọa độ hiện tại được lấy trực tiếp từ nút 'Vị trí của tôi' (GPS) */
    var isDirectGps by mutableStateOf(false)
    var note by mutableStateOf("")
    var scheduleNow by mutableStateOf(true)
    var preferredTechId by mutableStateOf<Int?>(null)
    var payMethod by mutableIntStateOf(0) // 0 tiền mặt, 1 chuyển khoản

    // Giả lập thời tiết: đang mưa thì cộng phụ phí
    var isRaining by mutableStateOf(true)

    // ---- Đơn hàng & Khiếu nại ----
    var activeOrder by mutableStateOf<Order?>(null)
    /** Giữ đơn vừa hoàn tất để màn RatingScreen vẫn có thông tin khi activeOrder chuyển sang lịch sử */
    var ratingOrder by mutableStateOf<Order?>(null)
    val history = mutableStateListOf<Order>()
    val supportReports = mutableStateListOf<SupportReport>()
    val liveNotifications = mutableStateListOf<AppNotification>()

    // ---- Phí (đọc động từ Firebase Remote Config, có mặc định an toàn) ----
    fun pricePerKm(): Int = RemoteConfigRepo.pricePerKm
    fun rainFeeConfig(): Int = RemoteConfigRepo.rainFee
    fun nightFeeConfig(): Int = RemoteConfigRepo.nightFee

    /** Cập nhật địa chỉ khi khách tự nhập tay hoặc chọn địa chỉ đã lưu (xóa GPS cũ để tính lại) */
    fun updateTypedAddress(newAddress: String) {
        if (address != newAddress) {
            address = newAddress
            customerLat = null
            customerLng = null
            isDirectGps = false
        }
    }

    /** Cập nhật vị trí trực tiếp từ GPS điện thoại */
    fun applyDirectGpsLocation(addr: String, lat: Double, lng: Double) {
        address = addr
        customerLat = lat
        customerLng = lng
        isDirectGps = true
    }

    /** Tính khoảng cách động kèm tên thợ đang lấy làm mốc đối chiếu */
    fun distanceDetail(): OrderSyncLogic.DistanceEstimate = OrderSyncLogic.estimateDistanceDetail(
        customerLat = customerLat,
        customerLng = customerLng,
        address = address,
        preferredTech = MockData.tech(preferredTechId),
        allTechs = MockData.technicians
    )

    fun estimatedDistanceKm(): Double = distanceDetail().km

    fun distanceSourceLabel(): String = when {
        isDirectGps && customerLat != null && customerLng != null -> "GPS trực tiếp"
        customerLat != null && customerLng != null -> "Định vị theo địa chỉ"
        OrderSyncLogic.fallbackCoordsForAddress(address) != null -> "Ước tính theo địa chỉ"
        else -> "Tạm tính"
    }

    fun travelFee(): Int = (estimatedDistanceKm() * pricePerKm()).toInt()

    fun isNight(): Boolean {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return h >= 22 || h < 6
    }

    fun rainFee(): Int = if (isRaining) rainFeeConfig() else 0
    fun nightFee(): Int = if (isNight()) nightFeeConfig() else 0

    fun quoteTotal(order: Order? = activeOrder): Int {
        val o = order ?: return 0
        return OrderSyncLogic.calculateTotal(o)
    }

    private fun now(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    /** Gửi yêu cầu: tạo đơn mới đẩy đầy đủ thông tin lên Firestore để MotoDrive nhận realtime */
    fun createOrder(): Order {
        val id = "#MC" + (24000 + (100..999).random())
        val effectivePhone = contactPhone.ifBlank {
            if (phone.isBlank()) "" else "0" + phone.trimStart('0')
        }
        val vehicleSummary = listOf(vehicleType, vehicleModel)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        val order = Order(
            id = id,
            service = service,
            isRescue = isRescue,
            time = "Hôm nay, " + now(),
            address = address.trim(),
            techId = null,
            status = OrderStatus.SEARCHING,
            travelFee = travelFee(),
            surcharge = rainFee() + nightFee(),
            total = 0,
            customerName = userName.trim().ifBlank { "Khách hàng" },
            contactPhone = effectivePhone,
            vehicle = vehicleSummary,
            plate = plate.trim(),
            description = description.trim(),
            note = note.trim(),
            distanceKm = estimatedDistanceKm(),
            customerLat = customerLat ?: OrderSyncLogic.fallbackCoordsForAddress(address)?.first,
            customerLng = customerLng ?: OrderSyncLogic.fallbackCoordsForAddress(address)?.second,
            paymentMethod = if (payMethod == 0) "CASH" else "TRANSFER",
            paymentStatus = "UNPAID"
        )
        activeOrder = order
        ratingOrder = null
        FirebaseRepo.saveOrder(order)
        return order
    }

    /** Khách đồng ý báo giá -> chuyển trạng thái sang REPAIRING để thợ bắt đầu sửa */
    fun approveQuote() {
        val o = activeOrder ?: return
        val total = quoteTotal(o)
        val updated = o.copy(status = OrderStatus.REPAIRING, quoteStatus = "APPROVED", total = total)
        activeOrder = updated
        FirebaseRepo.updateOrderFields(
            o.id,
            mapOf(
                "status" to OrderStatus.REPAIRING.name,
                "quoteStatus" to "APPROVED",
                "total" to total,
                "updatedAt" to System.currentTimeMillis()
            )
        )
    }

    /** Khách yêu cầu thợ chỉnh sửa lại báo giá (giữ trạng thái QUOTE, đặt quoteStatus = REJECTED) */
    fun requestQuoteRevision(reason: String) {
        val o = activeOrder ?: return
        val cleanReason = reason.trim().ifBlank { "Khách muốn xem lại chi phí báo giá" }
        activeOrder = o.copy(quoteStatus = "REJECTED", quoteRejectReason = cleanReason)
        FirebaseRepo.updateOrderFields(
            o.id,
            mapOf(
                "quoteStatus" to "REJECTED",
                "quoteRejectReason" to cleanReason,
                "updatedAt" to System.currentTimeMillis()
            )
        )
    }

    /** Khách gửi xác nhận đã thanh toán (tiền mặt hoặc chuyển khoản) -> chờ thợ đối soát xác nhận PAID */
    fun submitPaymentRequest(method: Int) {
        val o = activeOrder ?: return
        payMethod = method
        val methodStr = if (method == 0) "CASH" else "TRANSFER"
        val total = quoteTotal(o)
        activeOrder = o.copy(paymentMethod = methodStr, paymentStatus = "PENDING_VERIFY", total = total)
        FirebaseRepo.updateOrderFields(
            o.id,
            mapOf(
                "paymentMethod" to methodStr,
                "paymentStatus" to "PENDING_VERIFY",
                "total" to total,
                "updatedAt" to System.currentTimeMillis()
            )
        )
    }

    /** Hủy đơn phía khách -> đồng bộ ngay sang MotoDrive */
    fun cancelOrder(reason: String = "Khách hàng hủy đơn") {
        val o = activeOrder ?: return
        val cleanReason = reason.trim().ifBlank { "Khách hàng hủy đơn" }
        val cancelled = o.copy(
            status = OrderStatus.CANCELLED,
            total = 0,
            cancelReason = cleanReason,
            cancelledBy = "customer"
        )
        history.removeAll { it.id == cancelled.id }
        history.add(0, cancelled)
        activeOrder = null
        FirebaseRepo.updateOrderFields(
            o.id,
            mapOf(
                "status" to OrderStatus.CANCELLED.name,
                "total" to 0,
                "cancelReason" to cleanReason,
                "cancelledBy" to "customer",
                "updatedAt" to System.currentTimeMillis()
            )
        )
    }

    /** Gửi đánh giá sau khi đơn đã hoàn tất (DONE) */
    fun submitRating(rating: Int, comment: String) {
        val target = ratingOrder ?: activeOrder ?: return
        val total = quoteTotal(target)
        FirebaseRepo.updateOrderFields(
            target.id,
            mapOf(
                "rating" to rating,
                "ratingComment" to comment.trim(),
                "total" to total,
                "updatedAt" to System.currentTimeMillis()
            )
        )
        val idx = history.indexOfFirst { it.id == target.id }
        val updated = target.copy(status = OrderStatus.DONE, total = total, rating = rating, ratingComment = comment.trim())
        if (idx >= 0) history[idx] = updated else history.add(0, updated)
        if (activeOrder?.id == target.id) activeOrder = null
        ratingOrder = null
        preferredTechId = null
    }

    // ---- Hồ sơ ----

    fun updateProfile(newName: String, newPhone: String) {
        userName = newName.trim()
        phone = newPhone.trim()
        contactPhone = if (phone.isBlank()) "" else "0" + phone.trimStart('0')
        FirebaseRepo.saveUser()
    }

    fun initials(): String {
        val words = userName.trim().split(" ").filter { it.isNotBlank() }
        return when {
            words.isEmpty() -> "?"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> (words[words.size - 2].take(1) + words.last().take(1)).uppercase()
        }
    }

    // ---- Địa chỉ ----

    fun addAddress(label: String, addr: String, addrNote: String) {
        val a = SavedAddress(System.currentTimeMillis().toString(), label.trim(), addr.trim(), addrNote.trim())
        savedAddresses.add(a)
        if (savedAddresses.size == 1) setDefaultAddress(a.id) else FirebaseRepo.saveUser()
    }

    fun updateAddress(updated: SavedAddress) {
        val i = savedAddresses.indexOfFirst { it.id == updated.id }
        if (i >= 0) savedAddresses[i] = updated
        if (updated.id == defaultAddressId) updateTypedAddress(updated.address)
        FirebaseRepo.saveUser()
    }

    fun removeAddress(id: String) {
        savedAddresses.removeAll { it.id == id }
        if (defaultAddressId == id) defaultAddressId = savedAddresses.firstOrNull()?.id
        FirebaseRepo.saveUser()
    }

    fun setDefaultAddress(id: String) {
        defaultAddressId = id
        savedAddresses.firstOrNull { it.id == id }?.let { updateTypedAddress(it.address); if (it.note.isNotBlank()) note = it.note }
        FirebaseRepo.saveUser()
    }

    fun useAddress(a: SavedAddress) {
        updateTypedAddress(a.address)
        if (a.note.isNotBlank()) note = a.note
    }

    fun logout() {
        FirebaseRepo.signOut()
        phone = ""
        contactPhone = ""
        activeOrder = null
        ratingOrder = null
        history.clear()
        supportReports.clear()
        savedAddresses.clear()
        defaultAddressId = null
    }
}
