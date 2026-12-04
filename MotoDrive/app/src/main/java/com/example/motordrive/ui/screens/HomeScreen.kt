package com.example.motordrive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motordrive.data.AuthRepo
import com.example.motordrive.data.Order
import com.example.motordrive.data.OrderRepo
import com.example.motordrive.data.RemoteConfigRepo
import com.example.motordrive.domain.OrderLogic
import com.example.motordrive.ui.components.MapCanvas
import com.example.motordrive.ui.components.OrderCard
import com.example.motordrive.ui.components.Pin
import com.example.motordrive.ui.theme.*

@Composable
fun HomeScreen(
    newOrders: List<Order>,
    onOrderClick: (Order) -> Unit,
    onRefreshLocation: () -> Unit,
    onRequestLocationPermission: () -> Unit
) {
    val online = OrderRepo.online
    val profile = AuthRepo.profile
    val blocker = OrderLogic.onlineBlockerReason(profile.verificationStatus, OrderRepo.hasLocationPermission)

    Column(Modifier.fillMaxSize().background(Bg)) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(0.9f)) {
            val w = maxWidth
            val h = maxHeight
            MapCanvas(Modifier.fillMaxSize())

            Card(
                Modifier.align(Alignment.TopStart).padding(16.dp).fillMaxWidth(0.86f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocationOn, null, tint = Blue)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Vị trí hiện tại", color = TextGray, fontSize = 11.sp)
                        Text(
                            profile.currentAddress,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Pin(Icons.Filled.TwoWheeler, Blue, Modifier.offset(w * 0.28f, h * 0.5f))
            Pin(Icons.Outlined.LocationOn, Orange, Modifier.offset(w * 0.72f, h * 0.2f))

            Surface(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 72.dp)
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (OrderRepo.hasLocationPermission) onRefreshLocation()
                        else onRequestLocationPermission()
                    },
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 4.dp,
                color = Color.White
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.MyLocation, "Cập nhật vị trí GPS", tint = Blue)
                }
            }

            Card(
                Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp).padding(bottom = 8.dp).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (online) Green else TextGray))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (online) "Sẵn sàng nhận đơn" else "Tạm nghỉ nhận đơn",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = online,
                        onCheckedChange = { wantOnline ->
                            if (wantOnline && !OrderRepo.hasLocationPermission) {
                                onRequestLocationPermission()
                            } else {
                                OrderRepo.updateOnline(wantOnline)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Orange)
                    )
                }
            }
        }

        Surface(
            Modifier.fillMaxWidth().weight(1.1f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Bg,
            shadowElevation = 12.dp
        ) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Box(
                    Modifier.padding(top = 10.dp).align(Alignment.CenterHorizontally)
                        .width(40.dp).height(4.dp).clip(CircleShape).background(Divider)
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Yêu cầu gần bạn", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (online) "${newOrders.size} yêu cầu đang chờ" else "Đang tắt chế độ nhận đơn",
                            color = TextGray,
                            fontSize = 12.sp
                        )
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (online) GreenLight else Divider)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(if (online) Green else TextGray))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (online) "Đang tìm đơn" else "Tạm nghỉ",
                            color = if (online) Green else TextGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (RemoteConfigRepo.announcementBanner.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = OrangeLight)
                    ) {
                        Text(
                            RemoteConfigRepo.announcementBanner,
                            color = Orange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (blocker != null) {
                    Spacer(Modifier.height(10.dp))
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = RedLight)
                    ) {
                        Text(
                            blocker,
                            color = Red,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                val first = if (online && blocker == null) newOrders.firstOrNull() else null
                if (first != null) {
                    OrderCard(first, "Đơn mới") { onOrderClick(first) }
                } else {
                    Text(
                        when {
                            blocker != null -> "Vui lòng hoàn tất điều kiện trên để nhận đơn từ MotoCare."
                            online -> "Chưa có yêu cầu mới. Khi khách đặt cứu hộ trên MotoCare, đơn sẽ hiện ngay tại đây."
                            else -> "Bạn đang tạm nghỉ. Bật \"Sẵn sàng nhận đơn\" để thấy yêu cầu mới."
                        },
                        color = TextGray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        }
    }
}
