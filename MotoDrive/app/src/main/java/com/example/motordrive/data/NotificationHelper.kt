package com.example.motordrive.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.motordrive.MainActivity
import com.example.motordrive.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Thông báo hệ thống Android + Firebase Cloud Messaging (FCM) cho MotoDrive.
 * - Nhận thông báo đẩy từ Firebase Console (Messaging -> New campaign) kể cả khi mở hoặc ẩn app.
 * - Lưu fcmToken lên Firestore (device_tokens/{uid} & users/{uid}).
 * - Phát Local Notification tức thì khi Firestore có đơn mới / khách duyệt giá / báo thanh toán.
 */
object NotificationHelper {

    const val CHANNEL_ID = "motodrive_orders_channel"
    private const val CHANNEL_NAME = "Đơn cứu hộ & Cập nhật MotoDrive"

    var enabled by mutableStateOf(true)
    var currentFcmToken by mutableStateOf("")
        private set

    private var appContext: Context? = null

    fun init(ctx: Context) {
        appContext = ctx.applicationContext
        ensureChannel(ctx.applicationContext)
        syncFcmToken()
    }

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo đơn cứu hộ mới, xác nhận báo giá và thanh toán"
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun syncFcmToken() {
        try {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    saveTokenToFirestore(token)
                }
            }
        } catch (_: Exception) {
            // Bỏ qua nếu môi trường test JVM không có Play Services
        }
    }

    fun saveTokenToFirestore(token: String) {
        currentFcmToken = token
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseFirestore.getInstance()
        val now = System.currentTimeMillis()
        db.collection("device_tokens").document(uid).set(
            mapOf(
                "uid" to uid,
                "token" to token,
                "app" to "MotoDrive",
                "role" to "technician",
                "updatedAt" to now
            ),
            SetOptions.merge()
        )
        db.collection("users").document(uid).set(
            mapOf("fcmToken" to token, "updatedAt" to now),
            SetOptions.merge()
        )
    }

    fun show(title: String, body: String, notificationId: Int = (System.currentTimeMillis() % 100_000).toInt()) {
        val ctx = appContext ?: return
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                ctx, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(ctx)
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Người dùng chưa cấp quyền POST_NOTIFICATIONS
        }
    }

    /** Tạo tiêu đề & nội dung thông báo thuần (dễ viết Unit Test) khi đơn thay đổi */
    fun buildOrderEventMessage(prev: Order?, curr: Order): Pair<String, String>? {
        if (prev == null && curr.status == "SEARCHING") {
            return "Đơn cứu hộ mới ${curr.id}" to "${curr.title} · ${curr.address}"
        }
        if (prev == null) return null
        return when {
            prev.status != "REPAIRING" && curr.status == "REPAIRING" ->
                "Khách đã duyệt báo giá ${curr.id}" to "Khách đồng ý báo giá ${curr.income}. Bạn có thể bắt đầu sửa chữa."
            prev.quoteStatus != "REJECTED" && curr.quoteStatus == "REJECTED" ->
                "Khách yêu cầu sửa báo giá ${curr.id}" to (curr.quoteRejectReason.ifBlank { "Vui lòng kiểm tra và gửi lại báo giá mới." })
            prev.paymentStatus != "PENDING_VERIFY" && curr.paymentStatus == "PENDING_VERIFY" ->
                "Khách báo đã thanh toán ${curr.id}" to "Phương thức: ${paymentMethodLabel(curr.paymentMethod)}. Hãy kiểm tra và xác nhận."
            prev.status != "CANCELLED" && curr.status == "CANCELLED" && curr.cancelledBy == "customer" ->
                "Khách đã hủy đơn ${curr.id}" to (curr.cancelReason.ifBlank { "Đơn hàng đã bị khách hàng hủy." })
            else -> null
        }
    }
}

class MotoDriveMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        NotificationHelper.saveTokenToFirestore(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        NotificationHelper.init(applicationContext)
        val title = message.notification?.title ?: message.data["title"] ?: "Thông báo MotoDrive"
        val body = message.notification?.body ?: message.data["body"] ?: "Bạn có cập nhật mới từ hệ thống MotoDrive."
        NotificationHelper.show(title, body)
    }
}
