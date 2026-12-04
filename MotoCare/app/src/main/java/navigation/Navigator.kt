package com.example.motocare.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** Danh sách tất cả màn hình của app */
sealed interface Screen {
    data object Splash : Screen
    data object Permission : Screen
    data object Login : Screen
    data object Otp : Screen
    data object Main : Screen            // màn chính có 4 tab
    data object IssueSelect : Screen     // chọn sự cố cứu hộ
    data object ServiceSelect : Screen   // chọn dịch vụ sửa xe
    data object BookingForm : Screen
    data object Confirm : Screen
    data object Searching : Screen
    data object NotFound : Screen
    data object Tracking : Screen
    data object Quote : Screen
    data object Repairing : Screen
    data object Payment : Screen
    data object Rating : Screen
    data object TechList : Screen
    data class TechProfile(val techId: Int) : Screen
    data class Chat(val techId: Int? = null) : Screen   // chat với 1 thợ cụ thể
    data object Notifications : Screen
    data object Support : Screen
    data object Terms : Screen           // điều khoản & chính sách
    data object Addresses : Screen       // địa chỉ đã lưu
}

/**
 * Điều hướng đơn giản bằng "ngăn xếp" màn hình.
 * Màn hình đang hiện là phần tử cuối cùng.
 */
class Navigator {
    val stack = mutableStateListOf<Screen>(Screen.Splash)
    var mainTab by mutableIntStateOf(0)   // 0 Trang chủ, 1 Đơn hàng, 2 Tin nhắn, 3 Tài khoản

    val current: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    /** Mở màn mới */
    fun go(screen: Screen) {
        stack.add(screen)
    }

    /** Quay lại màn trước */
    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    /** Thay màn hiện tại bằng màn khác (không quay lại được màn cũ) */
    fun replace(screen: Screen) {
        stack[stack.lastIndex] = screen
    }

    /** Xóa hết lịch sử và bắt đầu lại với các màn này */
    fun resetTo(vararg screens: Screen) {
        stack.clear()
        stack.addAll(screens)
    }

    /** Về màn chính ở tab chỉ định */
    fun home(tab: Int = 0) {
        mainTab = tab
        resetTo(Screen.Main)
    }
}

/** Cho mọi màn hình lấy Navigator mà không cần truyền tham số */
val LocalNav = staticCompositionLocalOf<Navigator> { error("Chưa có Navigator") }