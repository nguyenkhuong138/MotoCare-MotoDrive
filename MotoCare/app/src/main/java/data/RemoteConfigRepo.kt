package com.example.motocare.data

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
 * Cấu hình từ xa bằng Firebase Remote Config (gói Spark miễn phí).
 * Cho phép thay đổi bảng giá phí di chuyển, phụ phí mưa/đêm, chế độ trời mưa
 * và banner thông báo ngay trên Firebase Console mà không cần build lại app.
 */
object RemoteConfigRepo {

    const val KEY_PRICE_PER_KM = "price_per_km"
    const val KEY_RAIN_FEE = "rain_fee"
    const val KEY_NIGHT_FEE = "night_fee"
    const val KEY_IS_RAINING_MODE = "is_raining_mode"
    const val KEY_ANNOUNCEMENT_BANNER = "announcement_banner"

    const val DEFAULT_PRICE_PER_KM = 10_000
    const val DEFAULT_RAIN_FEE = 10_000
    const val DEFAULT_NIGHT_FEE = 15_000

    var pricePerKm by mutableIntStateOf(DEFAULT_PRICE_PER_KM)
        private set
    var rainFee by mutableIntStateOf(DEFAULT_RAIN_FEE)
        private set
    var nightFee by mutableIntStateOf(DEFAULT_NIGHT_FEE)
        private set
    var isRainingMode by mutableStateOf(true)
        private set
    var announcementBanner by mutableStateOf("")
        private set

    private var initialized = false

    fun sanitizeFee(raw: Long, fallback: Int): Int =
        if (raw in 0L..5_000_000L) raw.toInt() else fallback

    fun init() {
        if (initialized) return
        initialized = true
        try {
            val rc = FirebaseRemoteConfig.getInstance()
            val settings = FirebaseRemoteConfigSettings.Builder()
                // 0 giây để tiện demo trực tiếp: đổi giá trên Console là app nhận ngay
                .setMinimumFetchIntervalInSeconds(0L)
                .build()
            rc.setConfigSettingsAsync(settings)
            rc.setDefaultsAsync(
                mapOf(
                    KEY_PRICE_PER_KM to DEFAULT_PRICE_PER_KM.toLong(),
                    KEY_RAIN_FEE to DEFAULT_RAIN_FEE.toLong(),
                    KEY_NIGHT_FEE to DEFAULT_NIGHT_FEE.toLong(),
                    KEY_IS_RAINING_MODE to true,
                    KEY_ANNOUNCEMENT_BANNER to ""
                )
            )
            applyValues(rc)
            refresh()

            // Lắng nghe cập nhật realtime từ Firebase Remote Config
            rc.addOnConfigUpdateListener(object : ConfigUpdateListener {
                override fun onUpdate(configUpdate: ConfigUpdate) {
                    rc.activate().addOnCompleteListener { applyValues(rc) }
                }

                override fun onError(error: FirebaseRemoteConfigException) {
                    // Giữ nguyên giá trị hiện tại / mặc định nếu mất mạng
                }
            })
        } catch (_: Exception) {
            // Phòng trường hợp chạy môi trường test không có FirebaseApp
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
        pricePerKm = sanitizeFee(rc.getLong(KEY_PRICE_PER_KM), DEFAULT_PRICE_PER_KM)
        rainFee = sanitizeFee(rc.getLong(KEY_RAIN_FEE), DEFAULT_RAIN_FEE)
        nightFee = sanitizeFee(rc.getLong(KEY_NIGHT_FEE), DEFAULT_NIGHT_FEE)
        isRainingMode = rc.getBoolean(KEY_IS_RAINING_MODE)
        announcementBanner = rc.getString(KEY_ANNOUNCEMENT_BANNER).trim()
        AppState.isRaining = isRainingMode
    }
}
