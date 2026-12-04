package com.example.motordrive.domain

import com.example.motordrive.data.Order
import com.example.motordrive.data.QuoteItem

/**
 * Logic nghiệp vụ thuần (không phụ thuộc Android SDK) cho MotoDrive.
 * Được kiểm thử bằng JUnit 4 tại OrderLogicTest.kt.
 */
object OrderLogic {

    private const val MAX_ITEM_PRICE = 50_000_000
    private const val DAY_MS = 86_400_000L

    /** Định dạng tiền VNĐ: 180000 -> "180.000₫" */
    fun formatDong(amount: Int): String {
        val sign = if (amount < 0) "-" else ""
        val abs = kotlin.math.abs(amount)
        return sign + abs.toString().reversed().chunked(3).joinToString(".").reversed() + "₫"
    }

    /** Kiểm tra danh sách hạng mục báo giá. Trả về chuỗi lỗi tiếng Việt hoặc null nếu hợp lệ. */
    fun validateQuoteItems(items: List<QuoteItem>): String? {
        if (items.isEmpty()) return "Vui lòng thêm ít nhất 1 hạng mục báo giá"
        for (item in items) {
            if (item.name.isBlank()) return "Tên hạng mục không được để trống"
            if (item.qty <= 0) return "Số lượng của \"${item.name}\" phải lớn hơn 0"
            if (item.unitPrice < 0) return "Đơn giá của \"${item.name}\" không được âm"
            if (item.unitPrice > MAX_ITEM_PRICE) return "Đơn giá của \"${item.name}\" vượt giới hạn hợp lý"
        }
        return null
    }

    fun calculateQuoteSubtotal(items: List<QuoteItem>): Int =
        items.sumOf { it.qty * it.unitPrice }

    /** Tổng báo giá = tiền công + phụ tùng + phí di chuyển + phụ phí */
    fun calculateQuoteTotal(items: List<QuoteItem>, travelFee: Int, surcharge: Int): Int =
        calculateQuoteSubtotal(items) + travelFee.coerceAtLeast(0) + surcharge.coerceAtLeast(0)

    /** Chỉ cho phép thợ đã duyệt hồ sơ VÀ đã cấp quyền GPS bật nhận đơn */
    fun canGoOnline(verificationStatus: String, hasLocationPermission: Boolean): Boolean =
        verificationStatus == "APPROVED" && hasLocationPermission

    fun onlineBlockerReason(verificationStatus: String, hasLocationPermission: Boolean): String? = when {
        verificationStatus == "PENDING" -> "Hồ sơ đang chờ duyệt, chưa thể bật nhận đơn"
        verificationStatus == "REJECTED" -> "Hồ sơ bị từ chối, vui lòng cập nhật lại giấy tờ xác minh"
        verificationStatus != "APPROVED" -> "Hồ sơ chưa được duyệt, không thể bật nhận đơn"
        !hasLocationPermission -> "Cần cấp quyền vị trí (GPS) để bật trạng thái nhận đơn"
        else -> null
    }

    /** Kiểm tra bước chuyển trạng thái hợp lệ theo máy trạng thái MotoDrive ↔ MotoCare */
    fun canTransition(
        fromStatus: String,
        toStatus: String,
        quoteStatus: String = "",
        paymentStatus: String = ""
    ): Boolean = when (fromStatus) {
        "SEARCHING" -> toStatus in setOf("ON_THE_WAY", "CANCELLED")
        "ON_THE_WAY" -> toStatus in setOf("QUOTE", "CANCELLED")
        "QUOTE" -> when (toStatus) {
            "REPAIRING" -> quoteStatus == "APPROVED"
            "QUOTE" -> quoteStatus == "REJECTED"
            "CANCELLED" -> true
            else -> false
        }
        "REPAIRING" -> toStatus == "WAIT_PAY"
        "WAIT_PAY" -> toStatus == "DONE" && paymentStatus == "PAID"
        else -> false
    }

    /** Chỉ cho phép hủy đơn trước khi bắt đầu sửa chữa */
    fun canCancel(status: String): Boolean = status in setOf("SEARCHING", "ON_THE_WAY", "QUOTE")

    /** Tính tổng thu nhập trong khoảng [fromMillis, toMillis) chỉ từ đơn DONE và không cộng trùng id */
    fun calculateIncomeInRange(orders: List<Order>, fromMillis: Long, toMillis: Long): Int =
        orders
            .asSequence()
            .filter { it.status == "DONE" && it.createdAt in fromMillis until toMillis }
            .distinctBy { it.id }
            .sumOf { it.total.coerceAtLeast(0) }

    /** Nhóm thu nhập 7 ngày gần nhất (cũ -> mới, phần tử cuối là hôm nay) */
    fun weeklyBuckets(orders: List<Order>, todayStartMillis: Long): List<Int> =
        (6 downTo 0).map { daysAgo ->
            val from = todayStartMillis - daysAgo * DAY_MS
            val to = if (daysAgo == 0) Long.MAX_VALUE else todayStartMillis - (daysAgo - 1) * DAY_MS
            calculateIncomeInRange(orders, from, to)
        }

    /** Nhóm thu nhập 28 ngày gần nhất thành 4 tuần (Tuần 1 cũ nhất -> Tuần 4 tuần hiện tại) */
    fun monthlyWeekBuckets(orders: List<Order>, todayStartMillis: Long): List<Int> =
        (3 downTo 0).map { weeksAgo ->
            val from = todayStartMillis - (weeksAgo * 7 + 6) * DAY_MS
            val to = if (weeksAgo == 0) Long.MAX_VALUE else todayStartMillis - ((weeksAgo - 1) * 7 + 6) * DAY_MS
            calculateIncomeInRange(orders, from, to)
        }

    /** Tính phí nền tảng dựa trên % Remote Config (giới hạn an toàn 0%..50%) */
    fun calculatePlatformFee(grossTotal: Int, feePercent: Int): Int {
        val safeTotal = grossTotal.coerceAtLeast(0)
        val safePercent = feePercent.coerceIn(0, 50)
        return (safeTotal.toLong() * safePercent / 100L).toInt()
    }

    /** Thu nhập thực nhận của thợ sau khi trừ phí nền tảng */
    fun calculateNetTechnicianIncome(grossTotal: Int, feePercent: Int): Int =
        (grossTotal.coerceAtLeast(0) - calculatePlatformFee(grossTotal, feePercent)).coerceAtLeast(0)

    /** Số giây còn lại để phản hồi đơn mới theo timeout cấu hình từ Remote Config */
    fun remainingAcceptSeconds(createdAtMillis: Long, nowMillis: Long, timeoutSeconds: Int): Int {
        val safeTimeout = timeoutSeconds.coerceIn(15, 600)
        if (createdAtMillis <= 0L) return safeTimeout
        val elapsedSec = ((nowMillis - createdAtMillis) / 1000L).coerceAtLeast(0L)
        return (safeTimeout - elapsedSec).coerceAtLeast(0L).toInt()
    }
}
