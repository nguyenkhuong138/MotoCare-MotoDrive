package com.example.motocare.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Lấy vị trí GPS hiện tại và đổi ra địa chỉ chữ (số nhà, đường, phường, quận...).
 * Chỉ dùng thư viện có sẵn của Android (LocationManager + Geocoder), không cần API key.
 */
object LocationHelper {

    val PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun hasPermission(ctx: Context): Boolean =
        PERMISSIONS.any { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }

    /**
     * onSuccess(address, lat, lng) – address là địa chỉ chữ, nếu không đổi được thì là tọa độ.
     * onError(message) – lỗi để hiện cho người dùng.
     */
    @SuppressLint("MissingPermission")
    fun getCurrentAddress(
        ctx: Context,
        onSuccess: (address: String, lat: Double, lng: Double) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!hasPermission(ctx)) {
            onError("Bạn chưa cho phép quyền vị trí")
            return
        }
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = when {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> {
                onError("Hãy bật Vị trí (GPS) trên điện thoại rồi thử lại")
                return
            }
        }

        // Hỏi vị trí mới nhất (API 30+). Nếu không có thì dùng vị trí gần nhất máy còn nhớ.
        lm.getCurrentLocation(provider, null, ContextCompat.getMainExecutor(ctx)) { loc: Location? ->
            val l = loc
                ?: lm.getLastKnownLocation(provider)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            if (l == null) {
                onError("Chưa lấy được vị trí, hãy thử lại sau vài giây")
            } else {
                reverseGeocode(ctx, l.latitude, l.longitude) { text -> onSuccess(text, l.latitude, l.longitude) }
            }
        }
    }

    /** Đổi tọa độ -> địa chỉ chữ tiếng Việt */
    private fun reverseGeocode(ctx: Context, lat: Double, lng: Double, done: (String) -> Unit) {
        val fallback = String.format(Locale.US, "Vị trí: %.5f, %.5f", lat, lng)
        if (!Geocoder.isPresent()) {
            done(fallback)
            return
        }
        val geocoder = Geocoder(ctx, Locale.forLanguageTag("vi-VN"))
        val main = Handler(Looper.getMainLooper())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    main.post { done(format(addresses.firstOrNull()) ?: fallback) }
                }

                override fun onError(errorMessage: String?) {
                    main.post { done(fallback) }
                }
            })
        } else {
            // Android 11–12: hàm cũ chạy chậm nên đưa ra luồng phụ
            Thread {
                val text = try {
                    @Suppress("DEPRECATION")
                    format(geocoder.getFromLocation(lat, lng, 1)?.firstOrNull())
                } catch (e: Exception) {
                    null
                }
                main.post { done(text ?: fallback) }
            }.start()
        }
    }

    /**
     * Đổi địa chỉ chữ khách nhập -> tọa độ (lat, lng) thật bằng Android Geocoder miễn phí.
     * Thử truy vấn theo Việt Nam trước (để hỗ trợ đúng mọi tỉnh/TP như Đồng Nai, Bình Dương, Long An...),
     * nếu không có kết quả (VD chỉ gõ tên đường ngắn) mới thử thêm TP. Hồ Chí Minh.
     */
    fun geocodeAddress(
        ctx: Context,
        rawAddress: String,
        onResult: (lat: Double?, lng: Double?) -> Unit
    ) {
        val clean = rawAddress.trim()
        if (clean.length < 4 || !Geocoder.isPresent()) {
            onResult(null, null)
            return
        }
        val primaryQuery = if (clean.contains("việt nam", ignoreCase = true) ||
            clean.contains("vietnam", ignoreCase = true)
        ) clean else "$clean, Việt Nam"

        val fallbackQuery = if (clean.contains("hồ chí minh", ignoreCase = true) ||
            clean.contains("ho chi minh", ignoreCase = true) ||
            clean.contains("hcm", ignoreCase = true)
        ) null else "$clean, TP. Hồ Chí Minh, Việt Nam"

        val geocoder = Geocoder(ctx, Locale.forLanguageTag("vi-VN"))
        val main = Handler(Looper.getMainLooper())

        fun validAddress(a: Address?): Pair<Double, Double>? {
            if (a == null) return null
            if (a.latitude == 0.0 && a.longitude == 0.0) return null
            return a.latitude to a.longitude
        }

        fun runQuery(query: String, onDone: (Pair<Double, Double>?) -> Unit) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                try {
                    geocoder.getFromLocationName(query, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            main.post { onDone(validAddress(addresses.firstOrNull())) }
                        }

                        override fun onError(errorMessage: String?) {
                            main.post { onDone(null) }
                        }
                    })
                } catch (_: Exception) {
                    main.post { onDone(null) }
                }
            } else {
                Thread {
                    val res = try {
                        @Suppress("DEPRECATION")
                        validAddress(geocoder.getFromLocationName(query, 1)?.firstOrNull())
                    } catch (_: Exception) {
                        null
                    }
                    main.post { onDone(res) }
                }.start()
            }
        }

        runQuery(primaryQuery) { first ->
            if (first != null || fallbackQuery == null) {
                onResult(first?.first, first?.second)
            } else {
                runQuery(fallbackQuery) { second ->
                    onResult(second?.first, second?.second)
                }
            }
        }
    }

    private fun format(a: Address?): String? {
        if (a == null) return null
        // Dòng địa chỉ đầy đủ, bỏ chữ ", Việt Nam" ở cuối cho gọn
        return a.getAddressLine(0)?.removeSuffix(", Việt Nam")?.removeSuffix(", Vietnam")
    }
}