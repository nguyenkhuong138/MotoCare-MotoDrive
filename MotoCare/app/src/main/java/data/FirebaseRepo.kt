package com.example.motocare.data

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import java.util.concurrent.TimeUnit

/**
 * Mọi thao tác với Firebase của MotoCare:
 *  - Đăng nhập/Đăng ký bằng email + mật khẩu (Firebase Authentication)
 *  - Danh sách thợ realtime (Firestore, collection "technicians")
 *  - Đơn hàng của khách realtime 2 chiều với MotoDrive (Firestore, collection "orders")
 *  - Chat realtime theo đơn (orders/{id}/messages) và Khiếu nại (reports)
 */
object FirebaseRepo {

    private const val TEST_MODE = true

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    private var verificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var techListener: ListenerRegistration? = null
    private var ordersListener: ListenerRegistration? = null
    private var reportsListener: ListenerRegistration? = null

    val uid: String? get() = auth.currentUser?.uid
    fun isLoggedIn(): Boolean = auth.currentUser != null

    fun toE164(phone: String): String = "+84" + phone.trim().trimStart('0')

    // =====================================================================
    // ĐĂNG NHẬP BẰNG EMAIL + MẬT KHẨU
    // =====================================================================

    fun signInEmail(email: String, password: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener {
                onLoggedIn()
                onSuccess()
            }
            .addOnFailureListener { e -> onError(authError(e)) }
    }

    fun registerEmail(email: String, password: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener {
                saveUser()
                onLoggedIn()
                onSuccess()
            }
            .addOnFailureListener { e -> onError(authError(e)) }
    }

    fun resetPassword(email: String, onDone: (String) -> Unit) {
        auth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener { onDone("Đã gửi email đặt lại mật khẩu") }
            .addOnFailureListener { e -> onDone(authError(e)) }
    }

    private fun authError(e: Exception): String {
        val code = (e as? com.google.firebase.auth.FirebaseAuthException)?.errorCode ?: ""
        return when (code) {
            "ERROR_INVALID_EMAIL" -> "Email không hợp lệ"
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Sai email hoặc mật khẩu"
            "ERROR_USER_NOT_FOUND" -> "Tài khoản không tồn tại"
            "ERROR_USER_DISABLED" -> "Tài khoản đã bị khóa"
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Email này đã được đăng ký"
            "ERROR_WEAK_PASSWORD" -> "Mật khẩu phải có ít nhất 6 ký tự"
            "ERROR_TOO_MANY_REQUESTS" -> "Thử quá nhiều lần, vui lòng đợi một lát"
            else -> e.localizedMessage ?: "Đăng nhập thất bại"
        }
    }

    // =====================================================================
    // (DỰ PHÒNG) ĐĂNG NHẬP BẰNG OTP
    // =====================================================================

    fun sendOtp(
        activity: Activity,
        phone: String,
        resend: Boolean = false,
        onCodeSent: () -> Unit,
        onAutoVerified: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.setLanguageCode("vi")
        if (TEST_MODE) auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signIn(credential, onAutoVerified, onError)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                onError(e.localizedMessage ?: "Không gửi được mã OTP")
            }

            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                verificationId = id
                resendToken = token
                onCodeSent()
            }
        }

        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(toE164(phone))
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resend) resendToken?.let { builder.setForceResendingToken(it) }

        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    fun verifyOtp(code: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val id = verificationId
        if (id == null) {
            onError("Bạn chưa gửi mã OTP")
            return
        }
        signIn(PhoneAuthProvider.getCredential(id, code), onSuccess, onError)
    }

    private fun signIn(credential: PhoneAuthCredential, onSuccess: () -> Unit, onError: (String) -> Unit) {
        auth.signInWithCredential(credential)
            .addOnSuccessListener {
                onLoggedIn()
                onSuccess()
            }
            .addOnFailureListener { e ->
                onError(
                    if (e is FirebaseAuthInvalidCredentialsException) "Mã OTP không đúng"
                    else e.localizedMessage ?: "Đăng nhập thất bại"
                )
            }
    }

    /** Gọi sau khi đăng nhập (hoặc mở app khi đã đăng nhập từ trước) */
    fun onLoggedIn() {
        val user = auth.currentUser ?: return
        user.email?.let { AppState.email = it }
        user.phoneNumber?.let { AppState.phone = it.removePrefix("+84") }
        if (AppState.contactPhone.isBlank() && AppState.phone.isNotBlank()) {
            AppState.contactPhone = "0" + AppState.phone.trimStart('0')
        }
        loadUser()
        NotificationHelper.syncFcmToken()
        listenTechnicians()
        listenOrders()
        listenSupportReports()
    }

    fun signOut() {
        techListener?.remove(); techListener = null
        ordersListener?.remove(); ordersListener = null
        reportsListener?.remove(); reportsListener = null
        auth.signOut()
    }

    // =====================================================================
    // HỒ SƠ KHÁCH HÀNG (users/{uid})
    // =====================================================================

    private fun loadUser() {
        val id = uid ?: return
        val ref = db.collection("users").document(id)
        ref.get().addOnSuccessListener { doc ->
            if (doc.exists()) {
                doc.getString("name")?.let { AppState.userName = it }
                doc.getString("phone")?.let { p ->
                    if (p.isNotBlank()) {
                        AppState.phone = p.removePrefix("+84")
                        AppState.contactPhone = "0" + AppState.phone.trimStart('0')
                    }
                }
                val list = (doc.get("addresses") as? List<*>)?.mapNotNull { item ->
                    val m = item as? Map<*, *> ?: return@mapNotNull null
                    SavedAddress(
                        id = m["id"]?.toString() ?: return@mapNotNull null,
                        label = m["label"]?.toString() ?: "Khác",
                        address = m["address"]?.toString() ?: "",
                        note = m["note"]?.toString() ?: ""
                    )
                } ?: emptyList()
                AppState.savedAddresses.clear()
                AppState.savedAddresses.addAll(list)
                AppState.defaultAddressId = doc.getString("defaultAddressId")
                list.firstOrNull { it.id == AppState.defaultAddressId }?.let { AppState.updateTypedAddress(it.address) }
            } else {
                saveUser()
            }
        }
    }

    fun saveUser() {
        val id = uid ?: return
        db.collection("users").document(id).set(
            mapOf(
                "phone" to AppState.phone,
                "name" to AppState.userName,
                "email" to (auth.currentUser?.email ?: AppState.email),
                "addresses" to AppState.savedAddresses.map {
                    mapOf("id" to it.id, "label" to it.label, "address" to it.address, "note" to it.note)
                },
                "defaultAddressId" to AppState.defaultAddressId,
                "role" to "customer",
                "updatedAt" to System.currentTimeMillis()
            ),
            SetOptions.merge()
        )
    }

    // =====================================================================
    // DANH SÁCH THỢ (technicians/tech_{id})
    // =====================================================================

    private fun listenTechnicians() {
        techListener?.remove()
        techListener = db.collection("technicians").addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            if (snap.isEmpty) {
                if (!snap.metadata.isFromCache) seedTechnicians()
                return@addSnapshotListener
            }
            val list = snap.documents.mapNotNull { techFromMap(it.data) }.sortedBy { it.id }
            if (list.isEmpty()) return@addSnapshotListener
            MockData.technicians.clear()
            MockData.technicians.addAll(list)
        }
    }

    private fun seedTechnicians() {
        val batch = db.batch()
        MockData.defaultTechnicians.forEach { t ->
            batch.set(db.collection("technicians").document("tech_${t.id}"), techToMap(t))
        }
        batch.commit()
    }

    private fun techToMap(t: Technician): Map<String, Any> = mapOf(
        "id" to t.id,
        "initials" to t.initials,
        "name" to t.name,
        "type" to t.type,
        "rating" to t.rating,
        "reviews" to t.reviews,
        "distanceKm" to t.distanceKm,
        "etaMin" to t.etaMin,
        "services" to t.services,
        "about" to t.about,
        "area" to t.area,
        "hours" to t.hours,
        "completed" to t.completed,
        "vehicle" to t.vehicle,
        "phone" to t.phone,
        "active" to t.isActive,
        "verificationStatus" to "APPROVED",
        "prices" to t.prices.map { mapOf("name" to it.first, "price" to it.second) },
        "colorIndex" to t.colorIndex
    ) + listOfNotNull(
        t.lat?.let { "lat" to it },
        t.lng?.let { "lng" to it }
    ).toMap()

    private fun techFromMap(m: Map<String, Any>?): Technician? {
        if (m == null) return null
        return try {
            Technician(
                id = (m["id"] as Number).toInt(),
                initials = m["initials"] as? String ?: "",
                name = m["name"] as? String ?: "",
                type = m["type"] as? String ?: "",
                rating = (m["rating"] as? Number)?.toDouble() ?: 0.0,
                reviews = (m["reviews"] as? Number)?.toInt() ?: 0,
                distanceKm = (m["distanceKm"] as? Number)?.toDouble() ?: 0.0,
                etaMin = (m["etaMin"] as? Number)?.toInt() ?: 0,
                services = (m["services"] as? List<*>)?.map { it.toString() } ?: emptyList(),
                about = m["about"] as? String ?: "",
                area = m["area"] as? String ?: "",
                hours = m["hours"] as? String ?: "",
                completed = (m["completed"] as? Number)?.toInt() ?: 0,
                vehicle = m["vehicle"] as? String ?: "",
                phone = m["phone"] as? String ?: "",
                isActive = m["active"] as? Boolean ?: true,
                prices = (m["prices"] as? List<*>)?.mapNotNull { p ->
                    val pm = p as? Map<*, *> ?: return@mapNotNull null
                    (pm["name"]?.toString() ?: "") to (pm["price"]?.toString() ?: "")
                } ?: emptyList(),
                colorIndex = (m["colorIndex"] as? Number)?.toInt() ?: 0,
                lat = (m["lat"] as? Number)?.toDouble(),
                lng = (m["lng"] as? Number)?.toDouble(),
                uid = m["uid"] as? String ?: ""
            )
        } catch (e: Exception) {
            null
        }
    }

    // =====================================================================
    // ĐƠN HÀNG REALTIME 2 CHIỀU (orders/{id})
    // =====================================================================

    /** Tạo đơn mới (ghi đầy đủ thông tin để MotoDrive nhận realtime) */
    fun saveOrder(o: Order) {
        val id = uid ?: return
        db.collection("orders")
            .document(o.id.removePrefix("#"))
            .set(orderToMap(o, id), SetOptions.merge())
    }

    /** Cập nhật từng trường cụ thể trên đơn hàng (không ghi đè dữ liệu thợ đã ghi) */
    fun updateOrderFields(orderId: String, fields: Map<String, Any?>) {
        db.collection("orders")
            .document(orderId.removePrefix("#"))
            .set(fields, SetOptions.merge())
    }

    /** Lắng nghe realtime mọi đơn hàng của khách đang đăng nhập */
    private fun listenOrders() {
        val id = uid ?: return
        ordersListener?.remove()
        ordersListener = db.collection("orders")
            .whereEqualTo("userId", id)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val all = snap.documents
                    .mapNotNull { orderFromMap(it.data) }
                    .sortedByDescending { it.createdAt }
                val finished = all.filter { it.status == OrderStatus.DONE || it.status == OrderStatus.CANCELLED }
                val running = all.firstOrNull { it.status != OrderStatus.DONE && it.status != OrderStatus.CANCELLED }

                val prevActive = AppState.activeOrder
                AppState.history.clear()
                AppState.history.addAll(finished)

                // Phát thông báo hệ thống khi đơn đang theo dõi có cập nhật mới từ MotoDrive
                if (prevActive != null) {
                    val latest = all.firstOrNull { it.id == prevActive.id }
                    if (latest != null) {
                        NotificationHelper.buildCustomerOrderMessage(prevActive, latest)?.let { (title, body) ->
                            NotificationHelper.showAndRecord(title, body, NotiType.ORDER, latest.id.hashCode())
                        }
                    }
                }

                // Nếu đơn đang theo dõi vừa chuyển sang DONE (thợ xác nhận đã thu tiền) -> giữ lại để mở RatingScreen
                if (prevActive != null && running == null) {
                    val justDone = finished.firstOrNull { it.id == prevActive.id && it.status == OrderStatus.DONE }
                    if (justDone != null) {
                        AppState.ratingOrder = justDone
                    }
                }
                AppState.activeOrder = running
            }
    }

    // =====================================================================
    // CHAT REALTIME 2 CHIỀU (orders/{id}/messages)
    // =====================================================================

    fun sendChatMessage(orderId: String, text: String, imageBase64: String = "") {
        val senderUid = uid ?: return
        val docId = orderId.removePrefix("#")
        if (docId.isBlank()) return
        db.collection("orders").document(docId)
            .collection("messages")
            .add(
                hashMapOf(
                    "senderId" to senderUid,
                    "senderRole" to "customer",
                    "text" to text,
                    "imageBase64" to imageBase64,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
    }

    fun listenChatMessages(
        orderId: String,
        onUpdate: (List<ChatMessage>) -> Unit
    ): ListenerRegistration? {
        val docId = orderId.removePrefix("#")
        if (docId.isBlank()) return null
        val myUid = uid ?: ""
        val timeFmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        return db.collection("orders").document(docId)
            .collection("messages")
            .orderBy("createdAt")
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.map { doc ->
                    val senderId = doc.getString("senderId") ?: ""
                    val text = doc.getString("text") ?: ""
                    val img = doc.getString("imageBase64") ?: ""
                    val ts = doc.getTimestamp("createdAt")?.toDate()
                    ChatMessage(
                        id = doc.id,
                        text = text,
                        fromMe = senderId == myUid,
                        time = if (ts != null) timeFmt.format(ts) else "",
                        isImage = img.isNotEmpty(),
                        imageBase64 = img
                    )
                }
                onUpdate(list)
            }
    }

    // =====================================================================
    // KHIẾU NẠI / BÁO CÁO SỰ CỐ (reports/{id})
    // =====================================================================

    fun submitSupportReport(
        orderId: String,
        category: String,
        description: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val reporterUid = uid
        if (reporterUid == null) {
            onError("Vui lòng đăng nhập để gửi yêu cầu hỗ trợ")
            return
        }
        val code = "HT" + (1000..9999).random()
        val data = hashMapOf(
            "id" to "#$code",
            "orderId" to orderId,
            "reporterUid" to reporterUid,
            "reporterRole" to "customer",
            "category" to category,
            "description" to description.trim(),
            "status" to "RECEIVED",
            "createdAt" to System.currentTimeMillis()
        )
        db.collection("reports").document(code)
            .set(data)
            .addOnSuccessListener { onSuccess("#$code") }
            .addOnFailureListener { onError(it.localizedMessage ?: "Không gửi được khiếu nại") }
    }

    private fun listenSupportReports() {
        val reporterUid = uid ?: return
        reportsListener?.remove()
        reportsListener = db.collection("reports")
            .whereEqualTo("reporterUid", reporterUid)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull { doc ->
                    val id = doc.getString("id") ?: "#${doc.id}"
                    SupportReport(
                        id = id,
                        orderId = doc.getString("orderId") ?: "",
                        category = doc.getString("category") ?: "",
                        description = doc.getString("description") ?: "",
                        status = doc.getString("status") ?: "RECEIVED",
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                }.sortedByDescending { it.createdAt }
                AppState.supportReports.clear()
                AppState.supportReports.addAll(list)
            }
    }

    // =====================================================================
    // MAP <-> ORDER
    // =====================================================================

    fun orderToMap(o: Order, userId: String): Map<String, Any?> = mapOf(
        "id" to o.id,
        "userId" to userId,
        "customerName" to o.customerName,
        "contactPhone" to o.contactPhone,
        "service" to o.service,
        "isRescue" to o.isRescue,
        "vehicle" to o.vehicle,
        "plate" to o.plate,
        "description" to o.description,
        "note" to o.note,
        "time" to o.time,
        "address" to o.address,
        "distanceKm" to o.distanceKm,
        "customerLat" to o.customerLat,
        "customerLng" to o.customerLng,
        "techId" to o.techId,
        "techUid" to o.techUid,
        "techName" to o.techName,
        "status" to o.status.name,
        "travelFee" to o.travelFee,
        "surcharge" to o.surcharge,
        "quoteDiagnosis" to o.quoteDiagnosis,
        "quoteItems" to o.quoteItems.map {
            mapOf(
                "group" to it.group,
                "name" to it.name,
                "qty" to it.qty,
                "unitPrice" to it.unitPrice,
                "price" to it.price
            )
        },
        "quoteStatus" to o.quoteStatus,
        "quoteVersion" to o.quoteVersion,
        "quoteRejectReason" to o.quoteRejectReason,
        "paymentMethod" to o.paymentMethod,
        "paymentStatus" to o.paymentStatus,
        "cancelReason" to o.cancelReason,
        "cancelledBy" to o.cancelledBy,
        "total" to o.total,
        "rating" to o.rating,
        "ratingComment" to o.ratingComment,
        "createdAt" to o.createdAt,
        "updatedAt" to System.currentTimeMillis()
    )

    fun orderFromMap(m: Map<String, Any>?): Order? {
        if (m == null) return null
        return try {
            val rawQuote = (m["quoteItems"] as? List<*>)?.mapNotNull { item ->
                val qm = item as? Map<*, *> ?: return@mapNotNull null
                val qty = (qm["qty"] as? Number)?.toInt() ?: 1
                val unitPrice = (qm["unitPrice"] as? Number)?.toInt()
                    ?: (qm["price"] as? Number)?.toInt() ?: 0
                val price = (qm["price"] as? Number)?.toInt() ?: (qty * unitPrice)
                QuoteItem(
                    group = qm["group"]?.toString() ?: "PHỤ TÙNG",
                    name = qm["name"]?.toString() ?: "",
                    price = price,
                    qty = qty,
                    unitPrice = unitPrice
                )
            } ?: emptyList()

            Order(
                id = m["id"] as? String ?: return null,
                service = m["service"] as? String ?: "",
                isRescue = m["isRescue"] as? Boolean ?: false,
                time = m["time"] as? String ?: "",
                address = m["address"] as? String ?: "",
                techId = (m["techId"] as? Number)?.toInt(),
                status = OrderSyncLogic.parseStatus(m["status"] as? String),
                travelFee = (m["travelFee"] as? Number)?.toInt() ?: 0,
                surcharge = (m["surcharge"] as? Number)?.toInt() ?: 0,
                total = (m["total"] as? Number)?.toInt() ?: 0,
                rating = (m["rating"] as? Number)?.toInt() ?: 0,
                createdAt = (m["createdAt"] as? Number)?.toLong() ?: 0L,
                customerName = m["customerName"] as? String ?: "",
                contactPhone = m["contactPhone"] as? String ?: "",
                vehicle = m["vehicle"] as? String ?: "",
                plate = m["plate"] as? String ?: "",
                description = m["description"] as? String ?: "",
                note = m["note"] as? String ?: "",
                distanceKm = (m["distanceKm"] as? Number)?.toDouble() ?: 0.0,
                customerLat = (m["customerLat"] as? Number)?.toDouble(),
                customerLng = (m["customerLng"] as? Number)?.toDouble(),
                techUid = m["techUid"] as? String,
                techName = m["techName"] as? String,
                quoteDiagnosis = m["quoteDiagnosis"] as? String ?: "",
                quoteItems = rawQuote,
                quoteStatus = m["quoteStatus"] as? String ?: "",
                quoteVersion = (m["quoteVersion"] as? Number)?.toInt() ?: 0,
                quoteRejectReason = m["quoteRejectReason"] as? String ?: "",
                paymentMethod = m["paymentMethod"] as? String ?: "CASH",
                paymentStatus = m["paymentStatus"] as? String ?: "UNPAID",
                cancelReason = m["cancelReason"] as? String ?: "",
                cancelledBy = m["cancelledBy"] as? String ?: "",
                ratingComment = m["ratingComment"] as? String ?: ""
            )
        } catch (e: Exception) {
            null
        }
    }
}
