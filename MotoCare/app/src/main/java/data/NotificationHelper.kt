package com.example.motocare.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.motocare.MainActivity
import com.example.motocare.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Thông báo hệ thống Android + Firebase Cloud Messaging (FCM) cho MotoCare.
 * - Nhận thông báo đẩy từ Firebase Console (Messaging -> New campaign).
 * - Lưu fcmToken vào device_tokens/{uid} & users/{uid}.
 * - Phát Local Notification + thêm vào màn hình Thông báo khi đơn hàng đổi trạng thái.
 */
object NotificationHelper {

    const val CHANNEL_ID = "motocare_updates_channel"
    private const val CHANNEL_NAME = "Cập nhật đơn hàng MotoCare"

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
                description = "Thông báo thợ nhận đơn, báo giá mới, hoàn thành sửa chữa và khuyến mãi"
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun syncFcmToken() {
        try {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) saveTokenToFirestore(token)
            }
        } catch (_: Exception) {
            // Bỏ qua trong môi trường Unit Test JVM
        }
    }

    fun saveTokenToFirestore(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseFirestore.getInstance()
        val now = System.currentTimeMillis()
        db.collection("device_tokens").document(uid).set(
            mapOf(
                "uid" to uid,
                "token" to token,
                "app" to "MotoCare",
                "role" to "customer",
                "updatedAt" to now
            ),
            SetOptions.merge()
        )
        db.collection("users").document(uid).set(
            mapOf("fcmToken" to token, "updatedAt" to now),
            SetOptions.merge()
        )
    }

    fun showAndRecord(
        title: String,
        body: String,
        type: NotiType = NotiType.ORDER,
        notificationId: Int = (System.currentTimeMillis() % 100_000).toInt()
    ) {
        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val iconRes = when (type) {
            NotiType.ORDER -> R.drawable.ic_moto
            NotiType.PROMO -> R.drawable.ic_tag
            NotiType.SYSTEM -> R.drawable.ic_info
        }
        AppState.liveNotifications.add(
            0,
            AppNotification(
                icon = iconRes,
                type = type,
                title = title,
                body = body,
                time = timeText,
                today = true,
                unread = true
            )
        )

        val ctx = appContext ?: return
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
            // Chưa cấp quyền POST_NOTIFICATIONS
        }
    }

    /** Tạo thông báo thuần khi trạng thái đơn của khách thay đổi từ MotoDrive */
    fun buildCustomerOrderMessage(prev: Order?, curr: Order): Pair<String, String>? {
        if (prev == null) return null
        val techName = curr.techName?.takeIf { it.isNotBlank() } ?: "Thợ sửa xe"
        return when {
            prev.status != OrderStatus.ON_THE_WAY && curr.status == OrderStatus.ON_THE_WAY ->
                "Thợ đã nhận đơn ${curr.id}" to "$techName đang di chuyển tới vị trí của bạn."
            (prev.status != OrderStatus.QUOTE && curr.status == OrderStatus.QUOTE) ||
                (curr.status == OrderStatus.QUOTE && curr.quoteVersion > prev.quoteVersion) ->
                "Báo giá mới cho đơn ${curr.id}" to "$techName đã gửi báo giá ${OrderSyncLogic.calculateTotal(curr).vnd()}. Vui lòng xác nhận."
            prev.status != OrderStatus.WAIT_PAY && curr.status == OrderStatus.WAIT_PAY ->
                "Xe đã sửa xong (${curr.id})" to "Vui lòng kiểm tra xe và thực hiện thanh toán."
            prev.status != OrderStatus.DONE && curr.status == OrderStatus.DONE ->
                "Hoàn tất đơn ${curr.id}" to "Thanh toán đã được xác nhận. Hãy đánh giá dịch vụ nhé!"
            prev.status != OrderStatus.CANCELLED && curr.status == OrderStatus.CANCELLED && curr.cancelledBy == "technician" ->
                "Đơn ${curr.id} đã bị hủy" to (curr.cancelReason.ifBlank { "Thợ đã hủy đơn hàng này." })
            else -> null
        }
    }
}

class MotoCareMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        NotificationHelper.saveTokenToFirestore(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        NotificationHelper.init(applicationContext)
        val title = message.notification?.title ?: message.data["title"] ?: "Thông báo MotoCare"
        val body = message.notification?.body ?: message.data["body"] ?: "Bạn có thông báo mới từ MotoCare."
        NotificationHelper.showAndRecord(title, body, NotiType.SYSTEM)
    }
}
