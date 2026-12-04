package com.example.motordrive.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

/**
 * Quản lý xác thực Firebase Auth và hồ sơ thợ đồng bộ giữa:
 *  - users/{uid} (ánh xạ uid -> techId, role = "technician", verificationStatus)
 *  - technicians/tech_{techId} (thông tin hiển thị bên MotoCare + active + GPS)
 */
object AuthRepo {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    var profile by mutableStateOf(TechnicianProfile())
        private set

    fun isLoggedIn(): Boolean = auth.currentUser != null

    fun signIn(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener {
                loadProfile { onSuccess() }
            }
            .addOnFailureListener { e -> onError(mapAuthError(e)) }
    }

    fun register(
        email: String,
        password: String,
        name: String,
        phone: String,
        area: String,
        services: List<String>,
        vehicle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        val cleanArea = area.trim().ifBlank { "Quận 7, TP.HCM" }
        val cleanVehicle = vehicle.trim().ifBlank { "Xe máy lưu động" }
        val cleanServices = services.ifEmpty { listOf("Cứu hộ", "Vá lốp") }

        auth.createUserWithEmailAndPassword(cleanEmail, password)
            .addOnSuccessListener { res ->
                val uid = res.user?.uid ?: ""
                val newTechId = (100..999).random()
                val newProfile = TechnicianProfile(
                    uid = uid,
                    techId = newTechId,
                    name = cleanName,
                    phone = cleanPhone,
                    email = cleanEmail,
                    area = cleanArea,
                    services = cleanServices,
                    vehicle = cleanVehicle,
                    experience = "Thợ mới đăng ký",
                    verificationStatus = "PENDING", // Chờ duyệt -> chưa được bật nhận đơn
                    active = false
                )
                profile = newProfile
                applyProfileToOrderRepo(newProfile)
                saveProfileToFirestore(newProfile, isNew = true) {
                    onSuccess()
                }
            }
            .addOnFailureListener { e -> onError(mapAuthError(e)) }
    }

    fun resetPassword(email: String, onDone: (String) -> Unit) {
        val e = email.trim()
        if (e.isBlank()) {
            onDone("Vui lòng nhập email để đặt lại mật khẩu")
            return
        }
        auth.sendPasswordResetEmail(e)
            .addOnSuccessListener { onDone("Đã gửi email đặt lại mật khẩu tới $e") }
            .addOnFailureListener { err -> onDone(mapAuthError(err)) }
    }

    fun loadProfile(onLoaded: () -> Unit = {}) {
        val user = auth.currentUser
        if (user == null) {
            onLoaded()
            return
        }
        val uid = user.uid
        val email = user.email ?: ""
        NotificationHelper.syncFcmToken()
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (doc.exists() && doc.getString("role") == "technician") {
                    val loaded = TechnicianProfile(
                        uid = uid,
                        techId = (doc.get("techId") as? Number)?.toInt() ?: 1,
                        name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: "Anh Tuấn",
                        phone = doc.getString("phone") ?: "0912000001",
                        email = doc.getString("email")?.takeIf { it.isNotBlank() } ?: email,
                        area = doc.getString("area")?.takeIf { it.isNotBlank() } ?: "Quận 7, Quận 4, Nhà Bè",
                        services = (doc.get("services") as? List<*>)?.map { it.toString() }
                            ?.takeIf { it.isNotEmpty() } ?: listOf("Cứu hộ", "Vá lốp", "Bugi"),
                        vehicle = doc.getString("vehicle")?.takeIf { it.isNotBlank() } ?: "Honda Wave · 59K1 – 678.90",
                        experience = doc.getString("experience")?.takeIf { it.isNotBlank() } ?: "5 năm kinh nghiệm",
                        verificationStatus = doc.getString("verificationStatus") ?: "APPROVED",
                        active = doc.getBoolean("active") ?: true,
                        lat = (doc.get("lat") as? Number)?.toDouble(),
                        lng = (doc.get("lng") as? Number)?.toDouble(),
                        currentAddress = doc.getString("currentAddress")?.takeIf { it.isNotBlank() }
                            ?: profile.currentAddress
                    )
                    profile = loaded
                    applyProfileToOrderRepo(loaded)
                } else {
                    // Tài khoản demo có sẵn trên Firebase Auth -> gắn mặc định tech_1 (APPROVED) khớp MotoCare
                    val fallback = TechnicianProfile(
                        uid = uid,
                        techId = 1,
                        name = "Anh Tuấn",
                        phone = "0912000001",
                        email = email,
                        area = "Quận 7, Quận 4, Nhà Bè",
                        services = listOf("Cứu hộ", "Vá lốp", "Bugi"),
                        vehicle = "Honda Wave · 59K1 – 678.90",
                        experience = "8 năm kinh nghiệm",
                        verificationStatus = "APPROVED",
                        active = true
                    )
                    profile = fallback
                    applyProfileToOrderRepo(fallback)
                    saveProfileToFirestore(fallback, isNew = false)
                }
                onLoaded()
            }
            .addOnFailureListener {
                applyProfileToOrderRepo(profile.copy(uid = uid, email = email))
                onLoaded()
            }
    }

    fun updateProfile(
        name: String,
        phone: String,
        area: String,
        vehicle: String,
        experience: String,
        services: List<String>
    ) {
        val updated = profile.copy(
            name = name.trim().ifBlank { profile.name },
            phone = phone.trim().ifBlank { profile.phone },
            area = area.trim().ifBlank { profile.area },
            vehicle = vehicle.trim().ifBlank { profile.vehicle },
            experience = experience.trim().ifBlank { profile.experience },
            services = services.ifEmpty { profile.services }
        )
        profile = updated
        applyProfileToOrderRepo(updated)
        saveProfileToFirestore(updated, isNew = false) {
            OrderRepo.message = "Đã cập nhật hồ sơ thợ"
        }
    }

    fun setVerificationStatus(newStatus: String) {
        val updated = profile.copy(
            verificationStatus = newStatus,
            active = if (newStatus == "APPROVED") profile.active else false
        )
        profile = updated
        applyProfileToOrderRepo(updated)
        if (newStatus != "APPROVED") {
            OrderRepo.updateOnline(false)
        }
        saveProfileToFirestore(updated, isNew = false) {
            OrderRepo.message = "Đã cập nhật trạng thái hồ sơ: ${verificationLabel(newStatus)}"
        }
    }

    fun updateLocation(lat: Double, lng: Double, address: String) {
        val updated = profile.copy(lat = lat, lng = lng, currentAddress = address)
        profile = updated
        val uid = auth.currentUser?.uid ?: return
        val locData = mapOf(
            "uid" to uid,
            "lat" to lat,
            "lng" to lng,
            "currentAddress" to address,
            "updatedAt" to System.currentTimeMillis()
        )
        db.collection("users").document(uid).set(locData, SetOptions.merge())
        db.collection("technicians").document("tech_${updated.techId}").set(locData, SetOptions.merge())
    }

    fun signOut() {
        OrderRepo.stop()
        auth.signOut()
        profile = TechnicianProfile()
    }

    fun initials(name: String = profile.name): String {
        val words = name.trim().split(" ").filter { it.isNotBlank() }
        return when {
            words.isEmpty() -> "TH"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> (words[words.size - 2].take(1) + words.last().take(1)).uppercase()
        }
    }

    fun verificationLabel(status: String): String = when (status) {
        "APPROVED" -> "Hồ sơ đã xác minh"
        "REJECTED" -> "Hồ sơ bị từ chối"
        else -> "Đang chờ duyệt"
    }

    private fun applyProfileToOrderRepo(p: TechnicianProfile) {
        OrderRepo.currentTechId = p.techId
        OrderRepo.currentTechName = p.name
        OrderRepo.verificationStatus = p.verificationStatus
        OrderRepo.syncOnlineState(p.active)
    }

    private fun saveProfileToFirestore(p: TechnicianProfile, isNew: Boolean, onDone: () -> Unit = {}) {
        val uid = p.uid.ifBlank { auth.currentUser?.uid ?: return }
        val userMap = mapOf(
            "role" to "technician",
            "techId" to p.techId,
            "name" to p.name,
            "phone" to p.phone,
            "email" to p.email,
            "area" to p.area,
            "services" to p.services,
            "vehicle" to p.vehicle,
            "experience" to p.experience,
            "verificationStatus" to p.verificationStatus,
            "active" to p.active,
            "updatedAt" to System.currentTimeMillis()
        )
        db.collection("users").document(uid).set(userMap, SetOptions.merge())

        val techMap = mutableMapOf<String, Any>(
            "id" to p.techId,
            "uid" to uid,
            "initials" to initials(p.name),
            "name" to p.name,
            "phone" to p.phone,
            "area" to p.area,
            "services" to p.services,
            "vehicle" to p.vehicle,
            "about" to p.experience,
            "verificationStatus" to p.verificationStatus,
            "active" to (p.active && p.verificationStatus == "APPROVED"),
            "updatedAt" to System.currentTimeMillis()
        )
        if (isNew) {
            techMap["type"] = "Thợ lưu động"
            techMap["rating"] = 5.0
            techMap["reviews"] = 0
            techMap["distanceKm"] = 1.5
            techMap["etaMin"] = 10
            techMap["hours"] = "07:00 – 22:00, hằng ngày"
            techMap["completed"] = 0
            techMap["colorIndex"] = p.techId % 3
            techMap["prices"] = listOf(
                mapOf("name" to "Kiểm tra & sửa chữa", "price" to "từ 50.000đ"),
                mapOf("name" to "Vá lốp lưu động", "price" to "40.000đ")
            )
        }
        db.collection("technicians").document("tech_${p.techId}")
            .set(techMap, SetOptions.merge())
            .addOnSuccessListener { onDone() }
            .addOnFailureListener { onDone() }
    }

    private fun mapAuthError(e: Exception): String {
        val code = (e as? FirebaseAuthException)?.errorCode ?: ""
        return when (code) {
            "ERROR_INVALID_EMAIL" -> "Email không hợp lệ"
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Sai email hoặc mật khẩu"
            "ERROR_USER_NOT_FOUND" -> "Tài khoản không tồn tại"
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Email này đã được đăng ký"
            "ERROR_WEAK_PASSWORD" -> "Mật khẩu phải có ít nhất 6 ký tự"
            "ERROR_TOO_MANY_REQUESTS" -> "Thử quá nhiều lần, vui lòng đợi một lát"
            else -> e.localizedMessage ?: "Thao tác thất bại, vui lòng thử lại"
        }
    }
}
