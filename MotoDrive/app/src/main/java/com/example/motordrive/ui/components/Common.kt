package com.example.motordrive.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.motordrive.data.Order
import com.example.motordrive.data.OrderRepo
import com.example.motordrive.data.statusLabel
import com.example.motordrive.ui.theme.*

@Composable
fun MessageToast() {
    val ctx = LocalContext.current
    val msg = OrderRepo.message
    LaunchedEffect(msg) {
        if (msg != null) {
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
            OrderRepo.message = null
        }
    }
}

@Composable
fun IconBox(icon: ImageVector, tint: Color, bg: Color, size: Int = 44) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)).background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size((size / 2).dp))
    }
}

@Composable
fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun OrderCard(order: Order, badge: String? = null, onClick: () -> Unit = {}) {
    val displayBadge = badge ?: statusLabel(order.status)
    val (badgeBg, badgeFg) = when (order.status) {
        "DONE" -> GreenLight to Green
        "CANCELLED" -> RedLight to Red
        "QUOTE", "WAIT_PAY" -> OrangeLight to Orange
        else -> BlueLight to Blue
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    displayBadge,
                    color = badgeFg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Text("${order.id} · ${order.timeAgo}", color = TextGray, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBox(Icons.Filled.TwoWheeler, Orange, OrangeLight, 48)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(order.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextDark)
                    val sub = listOf(
                        order.vehicle.ifBlank { "Xe máy" },
                        order.plate
                    ).filter { it.isNotBlank() }.joinToString(" • ")
                    Text(sub, color = TextGray, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, null, tint = TextGray, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(order.address, color = TextGray, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(order.distance, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextDark)
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Divider)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        if (order.total > 0) "Tổng giá trị đơn" else "Phí di chuyển dự kiến",
                        color = TextGray,
                        fontSize = 11.sp
                    )
                    Text(order.income, color = Orange, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) { Text("Xem đơn", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun MapCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier.background(Color(0xFFE4EADB))) {
        val road = Color.White
        drawLine(road, Offset(size.width * 0.55f, 0f), Offset(size.width * 0.35f, size.height), 60f)
        drawLine(road, Offset(0f, size.height * 0.35f), Offset(size.width, size.height * 0.2f), 50f)
        drawLine(road, Offset(0f, size.height * 0.75f), Offset(size.width, size.height * 0.85f), 40f)
        val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
        drawLine(Blue, Offset(size.width * 0.36f, size.height * 0.5f), Offset(size.width * 0.78f, size.height * 0.46f), 8f, pathEffect = dash)
        drawLine(Blue, Offset(size.width * 0.34f, size.height * 0.3f), Offset(size.width * 0.34f, size.height * 0.5f), 8f, pathEffect = dash)
    }
}

@Composable
fun Pin(icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.size(40.dp).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
}

fun openGoogleMaps(context: Context, address: String, lat: Double? = null, lng: Double? = null) {
    val destination = if (lat != null && lng != null) "$lat,$lng"
    else Uri.encode("$address, TP. Hồ Chí Minh")
    try {
        val navIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$destination&mode=d"))
        navIntent.setPackage("com.google.android.apps.maps")
        context.startActivity(navIntent)
    } catch (e: ActivityNotFoundException) {
        try {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$destination&travelmode=driving")
            )
            context.startActivity(webIntent)
        } catch (e2: ActivityNotFoundException) {
            Toast.makeText(context, "Không mở được Google Maps", Toast.LENGTH_SHORT).show()
        }
    }
}

fun callCustomerNow(context: Context, phone: String) {
    if (phone.isBlank()) {
        Toast.makeText(context, "Đơn này chưa có số điện thoại khách", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$phone")))
    } catch (e: SecurityException) {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    }
}

@Composable
private fun ActionItem(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    color: Color = TextDark,
    borderColor: Color = Color(0xFFD0D0D0),
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (enabled) borderColor else Divider),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Hàng nút thao tác trong đơn đang thực hiện: Chat | Gọi khách | Báo cáo | Hủy đơn */
@Composable
fun OrderActionButtons(
    customerPhone: String,
    canCancel: Boolean,
    onChat: () -> Unit,
    onReport: () -> Unit,
    onCancelClick: () -> Unit
) {
    val context = LocalContext.current
    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) callCustomerNow(context, customerPhone)
        else {
            Toast.makeText(context, "Mở bàn phím gọi điện", Toast.LENGTH_SHORT).show()
            if (customerPhone.isNotBlank()) {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$customerPhone")))
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionItem(Icons.AutoMirrored.Filled.Chat, "Chat", Modifier.weight(1f), color = Blue, onClick = onChat)

        ActionItem(Icons.Default.Call, "Gọi khách", Modifier.weight(1f), color = Green, onClick = {
            val hasPermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.CALL_PHONE
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) callCustomerNow(context, customerPhone)
            else callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        })

        ActionItem(Icons.Default.Warning, "Báo cáo", Modifier.weight(1f), color = Orange, onClick = onReport)

        ActionItem(
            Icons.Default.Close,
            "Hủy đơn",
            Modifier.weight(1f),
            color = Red,
            borderColor = Red,
            enabled = canCancel,
            onClick = onCancelClick
        )
    }
}
