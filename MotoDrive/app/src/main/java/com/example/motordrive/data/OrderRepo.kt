package com.example.motordrive.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.motordrive.domain.OrderLogic
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 169000 -> "169.000₫" */
fun Int.toDong(): String = OrderLogic.formatDong(this)

/** Nhãn trạng thái tiếng Việt (khớp 100% với OrderStatus bên MotoCare) */
fun statusLabel(status: String): String = when (status) {
    "SEARCHING" -> "Đang tìm thợ"
    "ON_THE_WAY" -> "Đang đến chỗ khách"
    "QUOTE" -> "Chờ khách xác nhận báo giá"
    "REPAIRING" -> "Đang sửa chữa"
    "WAIT_PAY" -> "Đã sửa xong · Chờ thanh toán"
    "DONE" -> "Hoàn thành"
    "CANCELLED" -> "Đã hủy"
    else -> status
}

fun paymentStatusLabel(status: String): String = when (status) {
    "PAID" -> "Đã thanh toán"
    "PENDING_VERIFY" -> "Khách báo đã trả · Chờ xác nhận"
    else -> "Chưa thanh toán"
}

fun paymentMethodLabel(method: String): String = when (method) {
    "TRANSFER" -> "Chuyển khoản / QR"
    else -> "Tiền mặt"
}

/**
 * Đồng bộ REALTIME 2 chiều với app MotoCare qua Firestore (cùng project Firebase motodrive-784f4).
 */
object OrderRepo {

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private var listener: ListenerRegistration? = null

    /** Thông tin thợ đang đăng nhập (mặc định tech_1 để tương thích dữ liệu mẫu MotoCare) */
    var currentTechId by mutableIntStateOf(1)
    var currentTechName by mutableStateOf("Anh Tuấn")
    var verificationStatus by mutableStateOf("APPROVED")
    var hasLocationPermission by mutableStateOf(false)

    /** Đơn khách vừa gửi, chưa ai nhận */
    val pending = mutableStateListOf<Order>()
    /** Đơn thợ này đã nhận và đang thực hiện */
    val active = mutableStateListOf<Order>()
    /** Đơn thợ này đã hoàn thành hoặc bị hủy */
    val finished = mutableStateListOf<Order>()
    /** Đơn thợ đã bấm "Từ chối": chỉ ẩn trên máy này, khách vẫn tìm thợ khác */
    val rejected = mutableStateListOf<String>()

    var online by mutableStateOf(true)
        private set

    /** Thông báo lỗi/kết quả ngắn để MessageToast hiện lên UI */
    var message by mutableStateOf<String?>(null)

    /** Trạng thái kết nối Firestore (dùng kiểm tra nội bộ, không hiển thị thô lên giao diện chính) */
    var connectionOk by mutableStateOf(true)
        private set

    private var initialSnapshotLoaded = false
    private val lastOrderSnapshots = mutableMapOf<String, Order>()

    fun reject(orderId: String) {
        if (orderId !in rejected) rejected.add(orderId)
    }

    fun start() {
        if (listener != null) return
        if (auth.currentUser != null) {
            listen()
        }
    }

    fun stop() {
        listener?.remove()
        listener = null
        initialSnapshotLoaded = false
        lastOrderSnapshots.clear()
        pending.clear()
        active.clear()
        finished.clear()
        rejected.clear()
    }

    private fun listen() {
        listener?.remove()
        initialSnapshotLoaded = false
        lastOrderSnapshots.clear()
        val myUid = auth.currentUser?.uid
        listener = db.collection("orders").addSnapshotListener { snap, err ->
            if (err != null || snap == null) {
                connectionOk = false
                message = "Không thể kết nối máy chủ đơn hàng: ${err?.localizedMessage ?: "lỗi mạng"}"
                return@addSnapshotListener
            }
            connectionOk = true
            val all = snap.documents
                .mapNotNull { fromMap(it.data) }
                .sortedByDescending { it.createdAt }
            val closed = setOf("DONE", "CANCELLED")
            fun belongsToMe(o: Order): Boolean {
                if (myUid != null && !o.techUid.isNullOrBlank()) return o.techUid == myUid
                return o.techId == currentTechId
            }

            // Chỉ phát thông báo cho các sự kiện mới phát sinh SAU lần tải đầu tiên
            if (initialSnapshotLoaded) {
                val canReceiveNew = online &&
                    OrderLogic.canGoOnline(verificationStatus, hasLocationPermission)
                all.forEach { curr ->
                    val prev = lastOrderSnapshots[curr.id]
                    val relevant = (curr.status == "SEARCHING" && canReceiveNew && curr.id !in rejected) ||
                        belongsToMe(curr)
                    if (relevant) {
                        NotificationHelper.buildOrderEventMessage(prev, curr)?.let { (title, body) ->
                            NotificationHelper.show(title, body, curr.id.hashCode())
                        }
                    }
                }
            }
            lastOrderSnapshots.clear()
            all.forEach { lastOrderSnapshots[it.id] = it }
            initialSnapshotLoaded = true

            pending.clear()
            pending.addAll(all.filter { it.status == "SEARCHING" })
            active.clear()
            active.addAll(all.filter { belongsToMe(it) && it.status !in closed })
            finished.clear()
            finished.addAll(all.filter { belongsToMe(it) && it.status in closed })
        }
    }

    // ------------------------------------------------------------------
    // Thao tác của thợ trên Firestore
    // ------------------------------------------------------------------

    /** Nhận đơn bằng Firestore Transaction nguyên tử (chống 2 thợ cùng nhận 1 đơn) */
    fun accept(orderId: String, onSuccess: () -> Unit = {}) {
        val blocker = OrderLogic.onlineBlockerReason(verificationStatus, hasLocationPermission)
        if (blocker != null) {
            message = blocker
            return
        }
        val uid = auth.currentUser?.uid
        val docId = orderId.removePrefix("#")
        val ref = db.collection("orders").document(docId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val status = snap.getString("status")
            val assignedTech = snap.get("techId")
            if (status != "SEARCHING" || assignedTech != null) {
                throw FirebaseFirestoreException(
                    "Đơn đã có thợ khác nhận hoặc đã bị hủy",
                    FirebaseFirestoreException.Code.ABORTED
                )
            }
            tx.update(
                ref,
                mapOf(
                    "status" to "ON_THE_WAY",
                    "techId" to currentTechId,
                    "techUid" to uid,
                    "techName" to currentTechName,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            null
        }.addOnSuccessListener {
            message = "Đã nhận đơn $orderId"
            onSuccess()
        }.addOnFailureListener {
            message = it.localizedMessage ?: "Nhận đơn thất bại"
        }
    }

    /** Gửi báo giá (hoặc chỉnh sửa & gửi lại khi khách từ chối) */
    fun submitQuote(
        order: Order,
        diagnosis: String,
        items: List<QuoteItem>,
        onSuccess: () -> Unit = {}
    ): Boolean {
        val validationError = OrderLogic.validateQuoteItems(items)
        if (validationError != null) {
            message = validationError
            return false
        }
        val canSend = order.status == "ON_THE_WAY" ||
            (order.status == "QUOTE" && order.quoteStatus == "REJECTED")
        if (!canSend) {
            message = "Trạng thái đơn hiện tại không cho phép gửi báo giá"
            return false
        }

        val total = OrderLogic.calculateQuoteTotal(items, order.travelFee, order.surcharge)
        val nextVersion = order.quoteVersion + 1
        val itemMaps = items.map {
            mapOf(
                "group" to it.group,
                "name" to it.name.trim(),
                "qty" to it.qty,
                "unitPrice" to it.unitPrice,
                "price" to it.price
            )
        }

        db.collection("orders")
            .document(order.id.removePrefix("#"))
            .update(
                mapOf(
                    "status" to "QUOTE",
                    "quoteDiagnosis" to diagnosis.trim(),
                    "quoteItems" to itemMaps,
                    "quoteStatus" to "PENDING",
                    "quoteVersion" to nextVersion,
                    "quoteRejectReason" to "",
                    "total" to total,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                message = "Đã gửi báo giá lần $nextVersion (${total.toDong()})"
                onSuccess()
            }
            .addOnFailureListener {
                message = "Gửi báo giá thất bại: ${it.localizedMessage}"
            }
        return true
    }

    /** Báo đã sửa xong -> chuyển sang WAIT_PAY (tách biệt với Đã thanh toán) */
    fun markRepairDone(order: Order, onSuccess: () -> Unit = {}) {
        if (!OrderLogic.canTransition(order.status, "WAIT_PAY")) {
            message = "Chỉ có thể hoàn tất sửa chữa khi đơn đang sửa"
            return
        }
        val total = if (order.total > 0) order.total
        else OrderLogic.calculateQuoteTotal(order.quoteItems, order.travelFee, order.surcharge)

        db.collection("orders")
            .document(order.id.removePrefix("#"))
            .update(
                mapOf(
                    "status" to "WAIT_PAY",
                    "paymentStatus" to "UNPAID",
                    "total" to total,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                message = "Đã báo sửa xong. Chờ thanh toán với khách"
                onSuccess()
            }
            .addOnFailureListener {
                message = "Cập nhật thất bại: ${it.localizedMessage}"
            }
    }

    /** Xác nhận đã nhận thanh toán (tiền mặt hoặc đối soát chuyển khoản) -> kết thúc đơn DONE */
    fun confirmPayment(order: Order, method: String, onSuccess: () -> Unit = {}) {
        if (order.status != "WAIT_PAY") {
            message = "Đơn chưa ở trạng thái chờ thanh toán"
            return
        }
        val finalTotal = if (order.total > 0) order.total
        else OrderLogic.calculateQuoteTotal(order.quoteItems, order.travelFee, order.surcharge)

        db.collection("orders")
            .document(order.id.removePrefix("#"))
            .update(
                mapOf(
                    "paymentMethod" to method,
                    "paymentStatus" to "PAID",
                    "status" to "DONE",
                    "total" to finalTotal,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                message = "Đã xác nhận thanh toán ${finalTotal.toDong()} và hoàn tất đơn"
                onSuccess()
            }
            .addOnFailureListener {
                message = "Xác nhận thanh toán thất bại: ${it.localizedMessage}"
            }
    }

    /** Hủy đơn có lý do -> đồng bộ sang MotoCare */
    fun cancelOrder(order: Order, reason: String, onSuccess: () -> Unit = {}) {
        if (!OrderLogic.canCancel(order.status)) {
            message = "Không thể hủy đơn khi đã bắt đầu sửa chữa hoặc hoàn tất"
            return
        }
        val cleanReason = reason.trim().ifBlank { "Thợ hủy đơn" }
        db.collection("orders")
            .document(order.id.removePrefix("#"))
            .update(
                mapOf(
                    "status" to "CANCELLED",
                    "cancelReason" to cleanReason,
                    "cancelledBy" to "technician",
                    "total" to 0,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                message = "Đã hủy đơn ${order.id}"
                onSuccess()
            }
            .addOnFailureListener {
                message = "Hủy đơn thất bại: ${it.localizedMessage}"
            }
    }

    /** Gửi báo cáo sự cố / khiếu nại lên collection reports */
    fun submitReport(orderId: String, category: String, description: String, onSuccess: () -> Unit = {}) {
        val uid = auth.currentUser?.uid ?: return
        val code = "RP" + (1000..9999).random()
        val data = hashMapOf(
            "id" to "#$code",
            "orderId" to orderId,
            "reporterUid" to uid,
            "reporterRole" to "technician",
            "category" to category,
            "description" to description.trim(),
            "status" to "RECEIVED",
            "createdAt" to System.currentTimeMillis()
        )
        db.collection("reports").document(code)
            .set(data)
            .addOnSuccessListener {
                message = "Đã gửi báo cáo sự cố (#$code)"
                onSuccess()
            }
            .addOnFailureListener {
                message = "Gửi báo cáo thất bại: ${it.localizedMessage}"
            }
    }

    /** Bật/tắt "Đang nhận đơn" -> đồng bộ vào đúng 1 document technicians/tech_{currentTechId} */
    fun updateOnline(value: Boolean): Boolean {
        if (value) {
            val blocker = OrderLogic.onlineBlockerReason(verificationStatus, hasLocationPermission)
            if (blocker != null) {
                online = false
                message = blocker
                return false
            }
        }
        online = value
        db.collection("technicians")
            .document("tech_$currentTechId")
            .set(
                mapOf(
                    "active" to value,
                    "updatedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            .addOnFailureListener {
                message = "Không thể đồng bộ trạng thái hoạt động: ${it.localizedMessage}"
            }
        return true
    }

    /** Đồng bộ trạng thái online từ hồ sơ Firestore khi mở app */
    fun syncOnlineState(value: Boolean) {
        online = value && OrderLogic.canGoOnline(verificationStatus, hasLocationPermission)
    }

    // ------------------------------------------------------------------
    // Thu nhập (tính thuần từ đơn DONE qua OrderLogic)
    // ------------------------------------------------------------------

    private fun done() = finished.filter { it.status == "DONE" }

    private fun dayStart(daysAgo: Int): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        c.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return c.timeInMillis
    }

    fun todayIncome(): Int = OrderLogic.calculateIncomeInRange(finished, dayStart(0), Long.MAX_VALUE)

    fun todayCount(): Int = done().distinctBy { it.id }.count { it.createdAt >= dayStart(0) }

    fun changeVsYesterday(): Int? {
        val y = OrderLogic.calculateIncomeInRange(finished, dayStart(1), dayStart(0))
        if (y <= 0) return null
        return ((todayIncome() - y) * 100L / y).toInt()
    }

    fun weekTotals(): List<Int> = OrderLogic.weeklyBuckets(finished, dayStart(0))

    fun weekLabels(): List<String> = (6 downTo 0).map { i ->
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -i) }
        when (c.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "T2"
            Calendar.TUESDAY -> "T3"
            Calendar.WEDNESDAY -> "T4"
            Calendar.THURSDAY -> "T5"
            Calendar.FRIDAY -> "T6"
            Calendar.SATURDAY -> "T7"
            else -> "CN"
        }
    }

    fun monthWeekTotals(): List<Int> = OrderLogic.monthlyWeekBuckets(finished, dayStart(0))

    fun monthWeekLabels(): List<String> = listOf("Tuần 1", "Tuần 2", "Tuần 3", "Tuần này")

    fun transactions(): List<Transaction> {
        val fmt = SimpleDateFormat("dd/MM, HH:mm", Locale.getDefault())
        return done().distinctBy { it.id }.map {
            Transaction(it.title, it.id, fmt.format(Date(it.createdAt)), "+" + it.total.toDong())
        }
    }

    // ------------------------------------------------------------------
    // Firestore -> Order
    // ------------------------------------------------------------------

    private fun fromMap(m: Map<String, Any>?): Order? {
        if (m == null) return null
        return try {
            val travel = (m["travelFee"] as? Number)?.toInt() ?: 0
            val surcharge = (m["surcharge"] as? Number)?.toInt() ?: 0
            val km = (m["distanceKm"] as? Number)?.toDouble()
            val createdAt = (m["createdAt"] as? Number)?.toLong() ?: 0L
            val total = (m["total"] as? Number)?.toInt() ?: 0
            val rawQuote = (m["quoteItems"] as? List<*>)?.mapNotNull { item ->
                val qm = item as? Map<*, *> ?: return@mapNotNull null
                val qty = (qm["qty"] as? Number)?.toInt() ?: 1
                val unitPrice = (qm["unitPrice"] as? Number)?.toInt()
                    ?: (qm["price"] as? Number)?.toInt() ?: 0
                QuoteItem(
                    group = qm["group"]?.toString() ?: "PHỤ TÙNG",
                    name = qm["name"]?.toString() ?: "",
                    qty = qty,
                    unitPrice = unitPrice
                )
            } ?: emptyList()

            val displayAmount = if (total > 0) total else (travel + surcharge)
            Order(
                title = m["service"] as? String ?: "",
                vehicle = m["vehicle"] as? String ?: "",
                address = m["address"] as? String ?: "",
                distance = if (km != null && km > 0.0) String.format(Locale.forLanguageTag("vi-VN"), "%.1f km", km) else "Gần bạn",
                income = displayAmount.toDong(),
                timeAgo = timeAgo(createdAt),
                id = m["id"] as? String ?: return null,
                status = m["status"] as? String ?: "SEARCHING",
                techId = (m["techId"] as? Number)?.toInt(),
                techUid = m["techUid"] as? String,
                techName = m["techName"] as? String,
                customerName = m["customerName"] as? String ?: "",
                contactPhone = m["contactPhone"] as? String ?: "",
                plate = m["plate"] as? String ?: "",
                description = m["description"] as? String ?: "",
                note = m["note"] as? String ?: "",
                customerLat = (m["customerLat"] as? Number)?.toDouble(),
                customerLng = (m["customerLng"] as? Number)?.toDouble(),
                travelFee = travel,
                surcharge = surcharge,
                quoteDiagnosis = m["quoteDiagnosis"] as? String ?: "",
                quoteItems = rawQuote,
                quoteStatus = m["quoteStatus"] as? String ?: "",
                quoteVersion = (m["quoteVersion"] as? Number)?.toInt() ?: 0,
                quoteRejectReason = m["quoteRejectReason"] as? String ?: "",
                paymentMethod = m["paymentMethod"] as? String ?: "CASH",
                paymentStatus = m["paymentStatus"] as? String ?: "UNPAID",
                cancelReason = m["cancelReason"] as? String ?: "",
                cancelledBy = m["cancelledBy"] as? String ?: "",
                rating = (m["rating"] as? Number)?.toInt() ?: 0,
                ratingComment = m["ratingComment"] as? String ?: "",
                total = total,
                createdAt = createdAt,
                updatedAt = (m["updatedAt"] as? Number)?.toLong() ?: createdAt
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun timeAgo(createdAt: Long): String {
        if (createdAt <= 0) return ""
        val min = ((System.currentTimeMillis() - createdAt) / 60_000).toInt()
        return when {
            min < 1 -> "Vừa xong"
            min < 60 -> "$min phút trước"
            min < 24 * 60 -> "${min / 60} giờ trước"
            else -> "${min / (24 * 60)} ngày trước"
        }
    }
}
