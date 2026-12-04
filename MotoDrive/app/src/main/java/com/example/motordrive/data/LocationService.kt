package com.example.motordrive.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.util.Locale

/**
 * Lấy tọa độ GPS thật và đổi sang địa chỉ tiếng Việt (Geocoder) cho MotoDrive.
 */
object LocationService {

    val PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun hasPermission(ctx: Context): Boolean =
        PERMISSIONS.any { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }

    @SuppressLint("MissingPermission")
    fun fetchAndSyncLocation(
        ctx: Context,
        onSuccess: (lat: Double, lng: Double, address: String) -> Unit = { _, _, _ -> },
        onError: (String) -> Unit = {}
    ) {
        if (!hasPermission(ctx)) {
            OrderRepo.hasLocationPermission = false
            onError("Chưa cấp quyền vị trí (GPS)")
            return
        }
        OrderRepo.hasLocationPermission = true
        val client = LocationServices.getFusedLocationProviderClient(ctx)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    reverseGeocode(ctx, loc.latitude, loc.longitude) { address ->
                        AuthRepo.updateLocation(loc.latitude, loc.longitude, address)
                        onSuccess(loc.latitude, loc.longitude, address)
                    }
                } else {
                    client.lastLocation.addOnSuccessListener { last ->
                        if (last != null) {
                            reverseGeocode(ctx, last.latitude, last.longitude) { address ->
                                AuthRepo.updateLocation(last.latitude, last.longitude, address)
                                onSuccess(last.latitude, last.longitude, address)
                            }
                        } else {
                            onError("Không xác định được vị trí GPS, hãy bật vị trí trên máy")
                        }
                    }
                }
            }
            .addOnFailureListener {
                onError("Lỗi lấy vị trí: ${it.localizedMessage}")
            }
    }

    private fun reverseGeocode(ctx: Context, lat: Double, lng: Double, done: (String) -> Unit) {
        val fallback = String.format(Locale.US, "%.5f, %.5f", lat, lng)
        if (!Geocoder.isPresent()) {
            done(fallback)
            return
        }
        val geocoder = Geocoder(ctx, Locale.forLanguageTag("vi-VN"))
        val main = Handler(Looper.getMainLooper())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    main.post { done(formatAddress(addresses.firstOrNull()) ?: fallback) }
                }

                override fun onError(errorMessage: String?) {
                    main.post { done(fallback) }
                }
            })
        } else {
            Thread {
                val text = try {
                    @Suppress("DEPRECATION")
                    formatAddress(geocoder.getFromLocation(lat, lng, 1)?.firstOrNull())
                } catch (e: Exception) {
                    null
                }
                main.post { done(text ?: fallback) }
            }.start()
        }
    }

    private fun formatAddress(a: Address?): String? {
        if (a == null) return null
        return a.getAddressLine(0)
            ?.removeSuffix(", Việt Nam")
            ?.removeSuffix(", Vietnam")
    }
}
