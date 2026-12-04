package com.example.motordrive.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.motordrive.data.*
import com.example.motordrive.domain.OrderLogic
import com.example.motordrive.ui.components.*
import com.example.motordrive.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream

enum class OrderMode { NEW, ACTIVE, DONE }

@Composable
fun OrderDetailScreen(
    order: Order,
    mode: OrderMode,
    onBack: () -> Unit,
    onReject: () -> Unit,
    onAccept: () -> Unit
) {
    val context = LocalContext.current
    var confirmReject by remember { mutableStateOf(false) }
    var showChat by remember { mutableStateOf(false) }
    var showQuoteDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showConfirmPayDialog by remember { mutableStateOf(false) }

    // Bộ đếm ngược thời hạn phản hồi đơn mới (đọc từ Firebase Remote Config)
    val acceptTimeoutSec = RemoteConfigRepo.orderAcceptTimeoutSec
    var remainingSec by remember(order.id, acceptTimeoutSec) {
        mutableIntStateOf(
            OrderLogic.remainingAcceptSeconds(order.createdAt, System.currentTimeMillis(), acceptTimeoutSec)
        )
    }
    LaunchedEffect(mode, order.id, acceptTimeoutSec) {
        if (mode == OrderMode.NEW) {
            while (remainingSec > 0) {
                delay(1000)
                remainingSec = OrderLogic.remainingAcceptSeconds(
                    order.createdAt,
                    System.currentTimeMillis(),
                    acceptTimeoutSec
                )
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(180.dp)) {
                val w = maxWidth
                val h = maxHeight
                MapCanvas(Modifier.fillMaxSize())
                Pin(Icons.Filled.TwoWheeler, Blue, Modifier.offset(w * 0.3f, h * 0.45f))
                Pin(Icons.Outlined.LocationOn, Orange, Modifier.offset(w * 0.75f, h * 0.12f))
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.padding(8.dp).background(Color.White, CircleShape)
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", tint = TextDark) }

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            openGoogleMaps(context, order.address, order.customerLat, order.customerLng)
                        },
                    shape = RoundedCornerShape(20.dp),
                    color = Blue,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Directions, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Chỉ đường", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Trạng thái đơn hàng
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Mã đơn ${order.id}", color = TextGray, fontSize = 12.sp)
                            Text(statusLabel(order.status), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Blue)
                        }
                        if (mode == OrderMode.NEW) {
                            val badgeText = if (remainingSec > 0) "Còn ${remainingSec}s" else "Hạn ${acceptTimeoutSec}s"
                            Text(
                                badgeText,
                                color = if (remainingSec > 10) Orange else Red,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (remainingSec > 10) OrangeLight else RedLight)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (order.status == "WAIT_PAY" || order.status == "DONE") {
                            val (pBg, pFg) = when (order.paymentStatus) {
                                "PAID" -> GreenLight to Green
                                "PENDING_VERIFY" -> OrangeLight to Orange
                                else -> RedLight to Red
                            }
                            Text(
                                paymentStatusLabel(order.paymentStatus),
                                color = pFg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pBg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Cảnh báo khách yêu cầu sửa báo giá
                if (order.status == "QUOTE" && order.quoteStatus == "REJECTED") {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RedLight)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Khách yêu cầu chỉnh sửa báo giá", color = Red, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Lý do: ${order.quoteRejectReason.ifBlank { "Khách muốn điều chỉnh hạng mục/giá" }}",
                                color = TextDark,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Thông tin hủy đơn nếu đã hủy
                if (order.status == "CANCELLED") {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RedLight)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Đơn đã hủy", color = Red, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (order.cancelReason.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Lý do: ${order.cancelReason}", color = TextDark, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // Thẻ khách hàng
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        val customerDisplay = order.customerName.ifBlank { "Khách hàng" }
                        val initials = customerDisplay.split(" ").filter { it.isNotBlank() }
                            .map { it.first().uppercaseChar() }.joinToString("").take(2).ifBlank { "KH" }
                        Box(Modifier.size(48.dp).clip(CircleShape).background(BlueLight), contentAlignment = Alignment.Center) {
                            Text(initials, color = Blue, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(customerDisplay, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            val phoneText = if (mode == OrderMode.ACTIVE && order.contactPhone.isNotBlank()) {
                                order.contactPhone
                            } else {
                                "Khách hàng MotoCare"
                            }
                            Text(phoneText, color = TextGray, fontSize = 12.sp)
                        }
                        Text(
                            order.distance,
                            color = Orange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(OrangeLight).padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Panel("Thông tin xe và sự cố") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.TwoWheeler, null, tint = Blue, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Dịch vụ & Loại xe", color = TextGray, fontSize = 11.sp)
                            Text(order.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            val vehicleInfo = listOf(order.vehicle.ifBlank { "Chưa rõ loại xe" }, order.plate)
                                .filter { it.isNotBlank() }.joinToString(" • ")
                            Text(vehicleInfo, color = TextGray, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Bg).padding(14.dp)
                    ) {
                        Text("Mô tả từ khách", color = TextGray, fontSize = 11.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "“${order.description.ifBlank { order.title }}”",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        if (order.note.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Ghi chú vị trí: ${order.note}", color = TextGray, fontSize = 12.sp)
                        }
                    }
                }

                Panel("Địa điểm") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocationOn, null, tint = Blue, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(order.address, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (order.customerLat != null && order.customerLng != null) {
                                Text(
                                    "Tọa độ GPS: ${String.format("%.5f", order.customerLat)}, ${String.format("%.5f", order.customerLng)}",
                                    color = TextGray,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                // Chi tiết báo giá (nếu đã lập báo giá)
                if (order.quoteItems.isNotEmpty()) {
                    Panel("Báo giá (lần ${order.quoteVersion.coerceAtLeast(1)})") {
                        if (order.quoteDiagnosis.isNotBlank()) {
                            Text("Chẩn đoán: ${order.quoteDiagnosis}", fontSize = 13.sp, color = TextDark)
                            Spacer(Modifier.height(8.dp))
                        }
                        order.quoteItems.forEach { item ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val label = if (item.qty > 1) "${item.name} × ${item.qty}" else item.name
                                Text(label, fontSize = 13.sp, color = TextDark, modifier = Modifier.weight(1f))
                                Text(item.price.toDong(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Divider)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Phí di chuyển", fontSize = 13.sp, color = TextGray)
                            Text(order.travelFee.toDong(), fontSize = 13.sp)
                        }
                        if (order.surcharge > 0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Phụ phí (mưa/đêm)", fontSize = 13.sp, color = TextGray)
                                Text(order.surcharge.toDong(), fontSize = 13.sp)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val total = if (order.total > 0) order.total
                        else OrderLogic.calculateQuoteTotal(order.quoteItems, order.travelFee, order.surcharge)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tổng cộng", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(total.toDong(), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Orange)
                        }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Phí di chuyển & phụ phí", color = TextGray)
                        Text(order.income, color = Orange, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                }

                // Thanh toán & Đánh giá cho đơn đã hoàn thành hoặc đang chờ thanh toán
                if (order.status == "WAIT_PAY" || order.status == "DONE") {
                    Panel("Thanh toán") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Phương thức", color = TextGray, fontSize = 13.sp)
                            Text(paymentMethodLabel(order.paymentMethod), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Trạng thái", color = TextGray, fontSize = 13.sp)
                            Text(
                                paymentStatusLabel(order.paymentStatus),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (order.paymentStatus == "PAID") Green else Orange
                            )
                        }
                        if (order.rating > 0) {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = Divider)
                            Spacer(Modifier.height(8.dp))
                            Text("Đánh giá của khách: ${order.rating}★", fontWeight = FontWeight.Bold, color = Orange, fontSize = 13.sp)
                            if (order.ratingComment.isNotBlank()) {
                                Text(order.ratingComment, color = TextGray, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Chỉ hiện thanh Chat/Gọi/Báo cáo/Hủy khi đơn đang thực hiện; đơn đã xong chỉ hiện nút Báo cáo/Khiếu nại
        if (mode == OrderMode.ACTIVE) {
            OrderActionButtons(
                customerPhone = order.contactPhone,
                canCancel = OrderLogic.canCancel(order.status),
                onChat = { showChat = true },
                onReport = { showReportDialog = true },
                onCancelClick = { showCancelDialog = true }
            )
        } else if (mode == OrderMode.DONE) {
            Surface(color = Color.White, shadowElevation = 4.dp) {
                OutlinedButton(
                    onClick = { showReportDialog = true },
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Warning, null, tint = Orange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Báo cáo vấn đề / Hỗ trợ sau đơn", color = TextDark, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Nút hành động chính phía dưới
        if (mode != OrderMode.DONE) {
            Surface(color = Color.White, shadowElevation = 8.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (mode == OrderMode.NEW) {
                        Button(
                            onClick = { confirmReject = true },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RedLight, contentColor = Red)
                        ) { Text("Từ chối", fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = onAccept,
                            modifier = Modifier.weight(1.6f).height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Blue)
                        ) { Text("Nhận đơn", fontWeight = FontWeight.Bold) }
                    } else {
                        when {
                            order.status == "ON_THE_WAY" -> {
                                Button(
                                    onClick = { showQuoteDialog = true },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                                ) { Text("Đã tới & Lập báo giá", fontWeight = FontWeight.Bold) }
                            }
                            order.status == "QUOTE" && order.quoteStatus == "REJECTED" -> {
                                Button(
                                    onClick = { showQuoteDialog = true },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Orange)
                                ) { Text("Chỉnh sửa & Gửi lại báo giá", fontWeight = FontWeight.Bold) }
                            }
                            order.status == "QUOTE" -> {
                                Button(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text("Chờ khách xác nhận báo giá (v${order.quoteVersion.coerceAtLeast(1)})", fontWeight = FontWeight.Bold) }
                            }
                            order.status == "REPAIRING" -> {
                                Button(
                                    onClick = { OrderRepo.markRepairDone(order) },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Green)
                                ) { Text("Đã sửa xong · Yêu cầu thanh toán", fontWeight = FontWeight.Bold) }
                            }
                            order.status == "WAIT_PAY" -> {
                                Button(
                                    onClick = { showConfirmPayDialog = true },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Green)
                                ) {
                                    val label = if (order.paymentStatus == "PENDING_VERIFY") {
                                        "Xác nhận đã thu tiền (${paymentMethodLabel(order.paymentMethod)})"
                                    } else {
                                        "Xác nhận khách đã thanh toán"
                                    }
                                    Text(label, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChat) {
        ChatDialog(order.id.removePrefix("#"), order.customerName.ifBlank { "Khách hàng" }) {
            showChat = false
        }
    }

    if (showQuoteDialog) {
        QuoteFormDialog(
            order = order,
            onDismiss = { showQuoteDialog = false },
            onSubmit = { diagnosis, items ->
                if (OrderRepo.submitQuote(order, diagnosis, items)) {
                    showQuoteDialog = false
                }
            }
        )
    }

    if (showCancelDialog) {
        CancelOrderDialog(
            onDismiss = { showCancelDialog = false },
            onConfirm = { reason ->
                OrderRepo.cancelOrder(order, reason) {
                    showCancelDialog = false
                    onBack()
                }
            }
        )
    }

    if (showReportDialog) {
        IncidentReportDialog(
            orderId = order.id,
            onDismiss = { showReportDialog = false },
            onSubmit = { category, desc ->
                OrderRepo.submitReport(order.id, category, desc) {
                    showReportDialog = false
                }
            }
        )
    }

    if (showConfirmPayDialog) {
        var selectedMethod by remember(order.paymentMethod) { mutableStateOf(order.paymentMethod) }
        val finalTotal = if (order.total > 0) order.total
        else OrderLogic.calculateQuoteTotal(order.quoteItems, order.travelFee, order.surcharge)
        AlertDialog(
            onDismissRequest = { showConfirmPayDialog = false },
            title = { Text("Xác nhận thanh toán", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tổng số tiền thu: ${finalTotal.toDong()}", fontWeight = FontWeight.Bold, color = Orange)
                    Text("Chọn phương thức đã đối soát:", fontSize = 13.sp, color = TextGray)
                    listOf("CASH" to "Tiền mặt (đã nhận trực tiếp)", "TRANSFER" to "Chuyển khoản (đã kiểm tra nhận tiền)").forEach { (code, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { selectedMethod = code },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedMethod == code, onClick = { selectedMethod = code })
                            Text(label, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    OrderRepo.confirmPayment(order, selectedMethod) {
                        showConfirmPayDialog = false
                    }
                }) { Text("Xác nhận hoàn tất", color = Green, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPayDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (confirmReject) {
        AlertDialog(
            onDismissRequest = { confirmReject = false },
            title = { Text("Từ chối đơn này?") },
            text = { Text("Bạn có chắc muốn từ chối đơn \"${order.title}\"?") },
            confirmButton = {
                TextButton(onClick = { confirmReject = false; onReject() }) { Text("Từ chối", color = Red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReject = false }) { Text("Hủy") }
            }
        )
    }
}

// ===== DIALOG LẬP / CHỈNH SỬA BÁO GIÁ =====

private data class EditableQuoteRow(
    val group: String,
    val name: String,
    val qtyText: String,
    val priceText: String
)

@Composable
private fun QuoteFormDialog(
    order: Order,
    onDismiss: () -> Unit,
    onSubmit: (diagnosis: String, items: List<QuoteItem>) -> Unit
) {
    var diagnosis by remember {
        mutableStateOf(
            order.quoteDiagnosis.ifBlank { "Đã kiểm tra tình trạng ${order.title.lowercase()}" }
        )
    }
    val rows = remember {
        mutableStateListOf<EditableQuoteRow>().apply {
            if (order.quoteItems.isNotEmpty()) {
                order.quoteItems.forEach {
                    add(EditableQuoteRow(it.group, it.name, it.qty.toString(), it.unitPrice.toString()))
                }
            } else {
                add(EditableQuoteRow("TIỀN CÔNG", "Công kiểm tra & sửa chữa", "1", "50000"))
                add(EditableQuoteRow("PHỤ TÙNG", "Phụ tùng thay thế", "1", "85000"))
            }
        }
    }
    var error by remember { mutableStateOf<String?>(null) }

    val parsedItems = rows.map { r ->
        QuoteItem(
            group = r.group,
            name = r.name,
            qty = r.qtyText.toIntOrNull() ?: 0,
            unitPrice = r.priceText.toIntOrNull() ?: -1
        )
    }
    val subtotal = parsedItems.sumOf { (it.qty.coerceAtLeast(0)) * (it.unitPrice.coerceAtLeast(0)) }
    val grandTotal = subtotal + order.travelFee + order.surcharge

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            Modifier.fillMaxWidth().padding(16.dp).heightIn(max = 680.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.White
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (order.quoteVersion > 0) "Chỉnh sửa báo giá (lần ${order.quoteVersion + 1})" else "Lập báo giá cho khách",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = diagnosis,
                        onValueChange = { diagnosis = it },
                        label = { Text("Chẩn đoán hư hỏng") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Các hạng mục báo giá", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    rows.forEachIndexed { idx, row ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Bg),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("TIỀN CÔNG", "PHỤ TÙNG").forEach { g ->
                                            FilterChip(
                                                selected = row.group == g,
                                                onClick = { rows[idx] = row.copy(group = g) },
                                                label = { Text(g, fontSize = 11.sp) }
                                            )
                                        }
                                    }
                                    if (rows.size > 1) {
                                        IconButton(onClick = { rows.removeAt(idx) }) {
                                            Icon(Icons.Default.Delete, "Xóa dòng", tint = Red)
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = row.name,
                                    onValueChange = { rows[idx] = row.copy(name = it) },
                                    label = { Text("Tên công việc / phụ tùng") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = row.qtyText,
                                        onValueChange = { v -> rows[idx] = row.copy(qtyText = v.filter { it.isDigit() }) },
                                        label = { Text("SL") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(0.35f)
                                    )
                                    OutlinedTextField(
                                        value = row.priceText,
                                        onValueChange = { v -> rows[idx] = row.copy(priceText = v.filter { it.isDigit() }) },
                                        label = { Text("Đơn giá (VNĐ)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(0.65f)
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { rows.add(EditableQuoteRow("PHỤ TÙNG", "", "1", "0")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Thêm hạng mục")
                    }

                    HorizontalDivider(color = Divider)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tiền công + Phụ tùng", color = TextGray, fontSize = 13.sp)
                        Text(subtotal.toDong(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Phí di chuyển + Phụ phí", color = TextGray, fontSize = 13.sp)
                        Text((order.travelFee + order.surcharge).toDong(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tổng gửi khách", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(grandTotal.toDong(), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Orange)
                    }

                    error?.let {
                        Text(it, color = Red, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Đóng")
                    }
                    Button(
                        onClick = {
                            val err = OrderLogic.validateQuoteItems(parsedItems)
                            if (err != null) {
                                error = err
                            } else {
                                error = null
                                onSubmit(diagnosis, parsedItems)
                            }
                        },
                        modifier = Modifier.weight(1.4f),
                        colors = ButtonDefaults.buttonColors(containerColor = Blue)
                    ) { Text("Gửi báo giá", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

// ===== DIALOG HỦY ĐƠN CÓ LÝ DO =====

@Composable
private fun CancelOrderDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val reasons = listOf(
        "Khách không có mặt tại vị trí",
        "Sai địa chỉ / không liên hệ được khách",
        "Thiếu phụ tùng phù hợp để sửa",
        "Khách yêu cầu hủy đơn",
        "Lý do khác"
    )
    var selected by remember { mutableStateOf(reasons[0]) }
    var extra by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hủy đơn hàng?", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Chọn lý do hủy (sẽ đồng bộ sang MotoCare):", fontSize = 13.sp, color = TextGray)
                reasons.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().clickable { selected = r },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == r, onClick = { selected = r })
                        Text(r, fontSize = 13.sp)
                    }
                }
                OutlinedTextField(
                    value = extra,
                    onValueChange = { extra = it },
                    label = { Text("Ghi chú thêm (không bắt buộc)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val fullReason = if (extra.isBlank()) selected else "$selected — ${extra.trim()}"
                onConfirm(fullReason)
            }) { Text("Xác nhận hủy", color = Red, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Quay lại") }
        }
    )
}

// ===== DIALOG BÁO CÁO SỰ CỐ =====

@Composable
private fun IncidentReportDialog(
    orderId: String,
    onDismiss: () -> Unit,
    onSubmit: (category: String, description: String) -> Unit
) {
    val categories = listOf(
        "Khách không có mặt",
        "Sai vị trí",
        "Phát sinh hỏng hóc ngoài dự kiến",
        "Tranh chấp giá / thanh toán",
        "Vấn đề khác"
    )
    var category by remember { mutableStateOf(categories[0]) }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Báo cáo sự cố ($orderId)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clickable { category = c },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = category == c, onClick = { category = c })
                        Text(c, fontSize = 13.sp)
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Mô tả chi tiết sự cố *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = Red, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (description.isBlank()) error = "Vui lòng nhập mô tả sự cố"
                else onSubmit(category, description)
            }) { Text("Gửi báo cáo", color = Orange, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

// ===== CHAT REALTIME 2 CHIỀU VỚI KHÁCH (GỬI CHỮ + ẢNH BASE64) =====

private fun toBase64(bmp: Bitmap): String {
    val r = minOf(800f / bmp.width, 800f / bmp.height, 1f)
    val small = Bitmap.createScaledBitmap(bmp, (bmp.width * r).toInt().coerceAtLeast(1), (bmp.height * r).toInt().coerceAtLeast(1), true)
    val out = ByteArrayOutputStream()
    small.compress(Bitmap.CompressFormat.JPEG, 60, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

private fun sendChat(orderId: String, text: String, image: String) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
    if (orderId.isBlank()) return
    FirebaseFirestore.getInstance().collection("orders").document(orderId)
        .collection("messages")
        .add(
            hashMapOf(
                "senderId" to uid,
                "senderRole" to "technician",
                "text" to text,
                "imageBase64" to image,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
}

@Composable
fun ChatDialog(orderId: String, customerName: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val messages = remember { mutableStateListOf<DocumentSnapshot>() }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    DisposableEffect(orderId) {
        val reg = FirebaseFirestore.getInstance().collection("orders").document(orderId)
            .collection("messages").orderBy("createdAt")
            .addSnapshotListener { snap, _ ->
                messages.clear()
                snap?.documents?.let { messages.addAll(it) }
            }
        onDispose { reg.remove() }
    }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            @Suppress("DEPRECATION")
            val bmp = MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            sendChat(orderId, "", toBase64(bmp))
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        bmp?.let { sendChat(orderId, "", toBase64(it)) }
    }
    val cameraPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) camera.launch(null)
        else Toast.makeText(context, "Cần cho phép quyền camera", Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = Color.White) {
            Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") }
                    Text(customerName.ifBlank { "Khách hàng" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = Divider)

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { m ->
                        val mine = m.getString("senderId") == myUid
                        val text = m.getString("text") ?: ""
                        val img = remember(m.id) {
                            m.getString("imageBase64")?.takeIf { it.isNotEmpty() }?.let {
                                val b = Base64.decode(it, Base64.NO_WRAP)
                                BitmapFactory.decodeByteArray(b, 0, b.size)
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (mine) Blue else Color(0xFFEDEDED),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(Modifier.padding(8.dp).widthIn(max = 240.dp)) {
                                    img?.let { Image(it.asImageBitmap(), null, Modifier.width(200.dp)) }
                                    if (text.isNotEmpty())
                                        Text(text, color = if (mine) Color.White else Color.Black)
                                }
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        val ok = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (ok) camera.launch(null) else cameraPerm.launch(Manifest.permission.CAMERA)
                    }) { Icon(Icons.Default.PhotoCamera, "Chụp ảnh") }
                    IconButton(onClick = { gallery.launch("image/*") }) { Icon(Icons.Default.Image, "Chọn ảnh") }
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Nhắn tin với khách…") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 3
                    )
                    IconButton(enabled = input.isNotBlank(), onClick = {
                        sendChat(orderId, input.trim(), "")
                        input = ""
                    }) { Icon(Icons.AutoMirrored.Filled.Send, "Gửi", tint = Blue) }
                }
            }
        }
    }
}
