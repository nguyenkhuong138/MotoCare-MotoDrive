package com.example.motordrive.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings

/**
 * Cấu hình từ xa bằng Firebase Remote Config cho MotoDrive:
 *  - order_accept_timeout_sec: thời hạn đếm ngược phản hồi đơn mới (giây)
 *  - platform_fee_percent: % phí nền tảng khi thống kê thu nhập thực nhận
 *  - announcement_banner: thông báo động trên Trang chủ
 */
object RemoteConfigRepo {

    const val KEY_ACCEPT_TIMEOUT_SEC = "order_accept_timeout_sec"
    const val KEY_PLATFORM_FEE_PERCENT = "platform_fee_percent"
    const val KEY_ANNOUNCEMENT_BANNER = "announcement_banner"

    const val DEFAULT_ACCEPT_TIMEOUT_SEC = 60
    const val DEFAULT_PLATFORM_FEE_PERCENT = 10

    var orderAcceptTimeoutSec by mutableIntStateOf(DEFAULT_ACCEPT_TIMEOUT_SEC)
        private set
    var platformFeePercent by mutableIntStateOf(DEFAULT_PLATFORM_FEE_PERCENT)
        private set
    var announcementBanner by mutableStateOf("")
        private set

    private var initialized = false

    fun init() {
        if (initialized) return
        initialized = true
        try {
            val rc = FirebaseRemoteConfig.getInstance()
            val settings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(0L)
                .build()
            rc.setConfigSettingsAsync(settings)
            rc.setDefaultsAsync(
                mapOf(
                    KEY_ACCEPT_TIMEOUT_SEC to DEFAULT_ACCEPT_TIMEOUT_SEC.toLong(),
                    KEY_PLATFORM_FEE_PERCENT to DEFAULT_PLATFORM_FEE_PERCENT.toLong(),
                    KEY_ANNOUNCEMENT_BANNER to ""
                )
            )
            applyValues(rc)
            refresh()

            rc.addOnConfigUpdateListener(object : ConfigUpdateListener {
                override fun onUpdate(configUpdate: ConfigUpdate) {
                    rc.activate().addOnCompleteListener { applyValues(rc) }
                }

                override fun onError(error: FirebaseRemoteConfigException) {
                    // Giữ cấu hình hiện tại nếu mất mạng
                }
            })
        } catch (_: Exception) {
            // An toàn khi chạy unit test JVM không có FirebaseApp
        }
    }

    fun refresh(onDone: (Boolean) -> Unit = {}) {
        try {
            val rc = FirebaseRemoteConfig.getInstance()
            rc.fetchAndActivate().addOnCompleteListener { task ->
                applyValues(rc)
                onDone(task.isSuccessful)
            }
        } catch (_: Exception) {
            onDone(false)
        }
    }

    private fun applyValues(rc: FirebaseRemoteConfig) {
        val rawTimeout = rc.getLong(KEY_ACCEPT_TIMEOUT_SEC).toInt()
        val rawFee = rc.getLong(KEY_PLATFORM_FEE_PERCENT).toInt()
        orderAcceptTimeoutSec = if (rawTimeout in 15..600) rawTimeout else DEFAULT_ACCEPT_TIMEOUT_SEC
        platformFeePercent = rawFee.coerceIn(0, 50)
        announcementBanner = rc.getString(KEY_ANNOUNCEMENT_BANNER).trim()
    }
}
