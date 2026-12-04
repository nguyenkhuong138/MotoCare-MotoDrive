package com.example.motocare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motocare.R
import com.example.motocare.data.*
import com.example.motocare.navigation.LocalNav
import com.example.motocare.navigation.Screen
import com.example.motocare.ui.components.*
import com.example.motocare.ui.theme.*

// ============================================================
// 1. THEO DÕI THỢ ĐANG ĐẾN (REALTIME FIRESTORE)
// ============================================================

@Composable
fun TrackingScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val order = AppState.activeOrder
    val tech = MockData.techOrFirst(order?.techId)
    val techDisplayName = order?.techName?.takeIf { it.isNotBlank() } ?: tech.name
    var showCancel by remember { mutableStateOf(false) }

    // Tự động chuyển màn theo trạng thái Firestore từ MotoDrive
    LaunchedEffect(order?.status, AppState.ratingOrder?.id) {
        when (order?.status) {
            OrderStatus.QUOTE -> nav.replace(Screen.Quote)
            OrderStatus.REPAIRING -> nav.replace(Screen.Repairing)
            OrderStatus.WAIT_PAY -> nav.replace(Screen.Payment)
            OrderStatus.DONE -> nav.replace(Screen.Rating)
            OrderStatus.CANCELLED -> {
                toast(ctx, "Đơn hàng đã bị hủy")
                nav.home(1)
            }
            null -> {
                if (AppState.ratingOrder != null) nav.replace(Screen.Rating)
                else {
                    toast(ctx, "Đơn hàng đã bị hủy")
                    nav.home(1)
                }
            }
            OrderStatus.SEARCHING, OrderStatus.ON_THE_WAY -> Unit
        }
    }

    Box(Modifier.fillMaxSize().background(MapBg)) {
        FakeMap(Modifier.fillMaxWidth().fillMaxHeight(0.5f), MapMode.TRACK)

        Row(
            Modifier.statusBarsPadding().padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircle(R.drawable.ic_back, White, Ink, size = 44.dp, onClick = { nav.home() })
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.shadow(4.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Ink)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Ic(R.drawable.ic_clock, White, 16.dp)
                Text("Đến trong ${tech.etaMin} phút", color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.58f)
                .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(White)
        ) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Line))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Thợ đang đến", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("${order?.id ?: ""} · ${order?.service ?: ""}", fontSize = 13.sp, color = Ink3)
                    }
                    Pill("${tech.distanceKm} km", BrandSoft, Brand)
                }

                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Bg)
                        .clickable { nav.go(Screen.TechProfile(tech.id)) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Avatar(tech.initials, 48.dp, tech.colorIndex)
                    Column(Modifier.weight(1f)) {
                        Text(techDisplayName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        RatingText(tech.rating, tech.reviews)
                        Text(tech.vehicle, fontSize = 12.sp, color = Ink3)
                    }
                    IconCircle(R.drawable.ic_chat, White, Brand, onClick = { nav.go(Screen.Chat(tech.id)) })
                    IconCircle(R.drawable.ic_phone, Green, White, onClick = { dial(ctx, tech.phone) })
                }

                Text("Tiến trình", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                val steps = listOf(
                    "Đã gửi yêu cầu" to "Hệ thống đã nhận đơn",
                    "Thợ đã nhận đơn" to "$techDisplayName xác nhận hỗ trợ",
                    "Thợ đang đến" to "Dự kiến ${tech.etaMin} phút",
                    "Kiểm tra & báo giá" to "Bạn xác nhận trước khi sửa",
                    "Sửa chữa" to "Thợ tiến hành sửa xe",
                    "Thanh toán & đánh giá" to "Hoàn tất đơn"
                )
                Column {
                    steps.forEachIndexed { i, (title, sub) ->
                        TimelineStep(title, sub, done = i < 2, current = i == 2, last = i == steps.lastIndex)
                    }
                }

                NoteBox("Đang đồng bộ trực tiếp với ứng dụng thợ MotoDrive. Khi thợ tới nơi và gửi báo giá, màn hình sẽ tự động chuyển sang Báo giá.")
            }
            BottomBar {
                Text(
                    "Hủy yêu cầu", color = Red, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterHorizontally).clickable { showCancel = true }
                )
            }
        }
    }

    if (showCancel) {
        CancelDialog(onDismiss = { showCancel = false }, onConfirm = { reason ->
            AppState.cancelOrder(reason)
            nav.home(1)
        })
    }
}

@Composable
private fun TimelineStep(title: String, sub: String, done: Boolean, current: Boolean, last: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val color = when {
                done -> Green
                current -> Brand
                else -> Line
            }
            Box(Modifier.size(22.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                if (done) Ic(R.drawable.ic_check, White, 13.dp)
                else if (current) Box(Modifier.size(8.dp).clip(CircleShape).background(White))
            }
            if (!last) Box(Modifier.width(2.dp).height(30.dp).background(if (done) Green else Line))
        }
        Column(Modifier.padding(bottom = if (last) 0.dp else 8.dp)) {
            Text(
                title, fontSize = 14.sp,
                fontWeight = if (current) FontWeight.Bold else FontWeight.SemiBold,
                color = if (done || current) Ink else Ink3
            )
            Text(sub, fontSize = 12.sp, color = Ink3)
        }
    }
}

// ============================================================
// 2. BÁO GIÁ THẬT TỪ FIRESTORE (+ YÊU CẦU SỬA BÁO GIÁ)
// ============================================================

@Composable
fun QuoteScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val order = AppState.activeOrder
    val tech = MockData.techOrFirst(order?.techId)
    val techDisplayName = order?.techName?.takeIf { it.isNotBlank() } ?: tech.name
    var showRejectCancel by remember { mutableStateOf(false) }
    var showRequestEdit by remember { mutableStateOf(false) }
    var editReason by remember { mutableStateOf("") }

    LaunchedEffect(order?.status, AppState.ratingOrder?.id) {
        when (order?.status) {
            OrderStatus.REPAIRING -> nav.resetTo(Screen.Main, Screen.Repairing)
            OrderStatus.WAIT_PAY -> nav.replace(Screen.Payment)
            OrderStatus.DONE -> nav.replace(Screen.Rating)
            OrderStatus.CANCELLED -> {
                toast(ctx, "Đơn hàng đã bị hủy")
                nav.home(1)
            }
            null -> {
                if (AppState.ratingOrder != null) nav.replace(Screen.Rating)
                else nav.home(1)
            }
            OrderStatus.SEARCHING, OrderStatus.ON_THE_WAY, OrderStatus.QUOTE -> Unit
        }
    }

    val quoteItems = order?.quoteItems.orEmpty()
    val isWaitingRevision = order?.quoteStatus == "REJECTED"
    val total = AppState.quoteTotal(order)

    Page {
        TopBar("Báo giá sửa chữa", onBack = { nav.home() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MotoCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(tech.initials, 44.dp, tech.colorIndex)
                    Column(Modifier.weight(1f)) {
                        Text(techDisplayName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        val ver = if ((order?.quoteVersion ?: 0) > 0) "Báo giá lần ${order?.quoteVersion} · " else ""
                        Text("$ver${order?.id ?: ""}", fontSize = 12.sp, color = Ink3)
                    }
                    if (isWaitingRevision) {
                        Pill("Chờ thợ sửa giá", RedSoft, Red)
                    } else {
                        Pill("Chờ xác nhận", BrandSoft, Brand)
                    }
                }
                HorizontalDivider(color = Line)
                Text("Chẩn đoán từ thợ", fontSize = 12.sp, color = Ink3)
                Text(
                    order?.quoteDiagnosis?.takeIf { it.isNotBlank() }
                        ?: "Thợ đã kiểm tra xe và gửi chi tiết báo giá bên dưới.",
                    fontSize = 14.sp, color = Ink, lineHeight = 20.sp
                )
            }

            if (isWaitingRevision) {
                NoteBox(
                    "Bạn đã yêu cầu thợ chỉnh lại báo giá (\"${order?.quoteRejectReason}\"). Vui lòng chờ thợ cập nhật báo giá mới.",
                    R.drawable.ic_alert, RedSoft, Red
                )
            }

            MotoCard {
                Text("Chi tiết báo giá", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                if (quoteItems.isEmpty()) {
                    Text("Đang chờ thợ gửi chi tiết hạng mục…", fontSize = 13.sp, color = Ink3)
                } else {
                    quoteItems.groupBy { it.group }.forEach { (group, items) ->
                        Text(group, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ink3)
                        items.forEach { item ->
                            val label = if (item.qty > 1) "${item.name} × ${item.qty}" else item.name
                            KeyValue(label, item.price.vnd())
                        }
                    }
                }
                Text("PHÍ KHÁC", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ink3)
                KeyValue("Phí di chuyển", (order?.travelFee ?: 0).vnd())
                KeyValue("Phụ phí (mưa / ban đêm)", (order?.surcharge ?: 0).vnd())
                HorizontalDivider(color = Line)
                KeyValue("Tổng cộng", total.vnd(), big = true)
            }

            NoteBox("Thợ chỉ được sửa sau khi bạn bấm Đồng ý sửa. Nếu thấy giá chưa hợp lý, bạn có thể nhắn/gọi thợ hoặc bấm Yêu cầu sửa giá.")

            Row(
                Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.clickable { nav.go(Screen.Chat(tech.id)) }.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ic(R.drawable.ic_chat, Brand, 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Nhắn thợ", color = Brand, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    Modifier.clickable { dial(ctx, tech.phone) }.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ic(R.drawable.ic_phone, Green, 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Gọi thợ", color = Green, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        BottomBar {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    "Sửa giá",
                    onClick = { editReason = ""; showRequestEdit = true },
                    enabled = !isWaitingRevision,
                    modifier = Modifier.weight(1f),
                    textColor = Brand
                )
                PrimaryButton(
                    "Đồng ý sửa",
                    enabled = !isWaitingRevision && quoteItems.isNotEmpty(),
                    onClick = {
                        AppState.approveQuote()
                        nav.resetTo(Screen.Main, Screen.Repairing)
                    },
                    modifier = Modifier.weight(1.4f)
                )
            }
            Text(
                "Từ chối & Hủy đơn",
                color = Red,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable { showRejectCancel = true }
            )
        }
    }

    if (showRequestEdit) {
        AlertDialog(
            onDismissRequest = { showRequestEdit = false },
            containerColor = White,
            title = { Text("Yêu cầu chỉnh sửa báo giá", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nhập lý do hoặc hạng mục bạn muốn thợ điều chỉnh:", fontSize = 13.sp, color = Ink2)
                    OutlinedTextField(
                        value = editReason,
                        onValueChange = { editReason = it },
                        placeholder = { Text("VD: Chỉ thay bugi, chưa cần thay lọc gió…", color = Ink3) },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (editReason.isBlank()) {
                        toast(ctx, "Vui lòng nhập lý do cần chỉnh sửa")
                    } else {
                        AppState.requestQuoteRevision(editReason)
                        showRequestEdit = false
                        toast(ctx, "Đã gửi yêu cầu sửa báo giá tới thợ")
                    }
                }) { Text("Gửi yêu cầu", color = Brand, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showRequestEdit = false }) { Text("Đóng", color = Ink2) }
            }
        )
    }

    if (showRejectCancel) {
        AlertDialog(
            onDismissRequest = { showRejectCancel = false },
            containerColor = White,
            title = { Text("Từ chối báo giá & Hủy đơn?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Bạn chỉ cần trả phí di chuyển ${(order?.travelFee ?: 0).vnd()} cho thợ. Đơn sẽ được hủy và đồng bộ ngay sang MotoDrive.",
                    fontSize = 14.sp, color = Ink2
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    AppState.cancelOrder("Khách từ chối báo giá")
                    showRejectCancel = false
                    nav.home(1)
                }) { Text("Từ chối & Hủy", color = Red, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { showRejectCancel = false }) { Text("Xem lại", color = Ink2) } }
        )
    }
}

// ============================================================
// 3. ĐANG SỬA CHỮA (REALTIME FIRESTORE)
// ============================================================

@Composable
fun RepairingScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val order = AppState.activeOrder
    val tech = MockData.techOrFirst(order?.techId)
    val techDisplayName = order?.techName?.takeIf { it.isNotBlank() } ?: tech.name

    LaunchedEffect(order?.status, AppState.ratingOrder?.id) {
        when (order?.status) {
            OrderStatus.WAIT_PAY -> nav.replace(Screen.Payment)
            OrderStatus.DONE -> nav.replace(Screen.Rating)
            OrderStatus.CANCELLED -> {
                toast(ctx, "Đơn hàng đã bị hủy")
                nav.home(1)
            }
            null -> {
                if (AppState.ratingOrder != null) nav.replace(Screen.Rating)
                else nav.home(1)
            }
            else -> Unit
        }
    }

    val quoteItems = order?.quoteItems.orEmpty()
    val total = AppState.quoteTotal(order)

    Page {
        TopBar("Đang sửa chữa", onBack = { nav.home() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MotoCard(padding = 24.dp) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(Modifier.size(96.dp).clip(CircleShape).background(BrandSoft), contentAlignment = Alignment.Center) {
                        Ic(R.drawable.ic_wrench, Brand, 44.dp)
                    }
                    Text("Thợ đang sửa xe của bạn", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(
                        "Màn hình sẽ tự chuyển sang bước Thanh toán ngay khi thợ xác nhận đã sửa xong trên MotoDrive.",
                        fontSize = 13.sp, color = Ink2, textAlign = TextAlign.Center
                    )
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Brand, trackColor = BrandSoft
                    )
                }
            }

            MotoCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(tech.initials, 44.dp, tech.colorIndex)
                    Column(Modifier.weight(1f)) {
                        Text(techDisplayName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text(tech.type, fontSize = 12.sp, color = Ink3)
                    }
                    IconCircle(R.drawable.ic_chat, BrandSoft, Brand, onClick = { nav.go(Screen.Chat(tech.id)) })
                    IconCircle(R.drawable.ic_phone, GreenSoft, Green, onClick = { dial(ctx, tech.phone) })
                }
            }

            MotoCard {
                Text("Công việc đã đồng ý", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                quoteItems.forEach { item ->
                    val label = if (item.qty > 1) "${item.name} × ${item.qty}" else item.name
                    KeyValue(label, item.price.vnd())
                }
                KeyValue("Phí di chuyển", (order?.travelFee ?: 0).vnd())
                if ((order?.surcharge ?: 0) > 0) {
                    KeyValue("Phụ phí", (order?.surcharge ?: 0).vnd())
                }
                HorizontalDivider(color = Line)
                KeyValue("Tổng cộng", total.vnd(), big = true)
            }

            NoteBox("Không có chi phí phát sinh ngoài báo giá bạn đã đồng ý.")
        }
    }
}

// ============================================================
// 4. THANH TOÁN & ĐỐI SOÁT HAI CHIỀU
// ============================================================

@Composable
fun PaymentScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val order = AppState.activeOrder
    val total = AppState.quoteTotal(order)
    var method by remember(order?.paymentMethod) {
        mutableIntStateOf(if (order?.paymentMethod == "TRANSFER") 1 else 0)
    }

    // Tự chuyển sang Đánh giá ngay khi thợ trên MotoDrive xác nhận đã nhận tiền (DONE)
    LaunchedEffect(order?.status, AppState.ratingOrder?.id) {
        if (order?.status == OrderStatus.DONE || (order == null && AppState.ratingOrder != null)) {
            nav.replace(Screen.Rating)
        }
    }

    val paymentStatus = order?.paymentStatus ?: "UNPAID"
    val isPendingVerify = paymentStatus == "PENDING_VERIFY"

    Page {
        TopBar("Thanh toán", onBack = { nav.home() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MotoCard(padding = 24.dp) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconCircle(R.drawable.ic_check, GreenSoft, Green, size = 64.dp, iconSize = 32.dp)
                    Text("Sửa xe hoàn tất!", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("Số tiền cần thanh toán", fontSize = 13.sp, color = Ink3)
                    Text(total.vnd(), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Brand)
                    when (paymentStatus) {
                        "PAID" -> Pill("Đã thanh toán", GreenSoft, Green)
                        "PENDING_VERIFY" -> Pill("Chờ thợ xác nhận thanh toán", BlueSoft, Blue)
                        else -> Pill("Đã sửa xong · Chưa thanh toán", RedSoft, Red)
                    }
                }
            }

            MotoCard {
                Text("Chi tiết thanh toán", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                order?.quoteItems.orEmpty().forEach { item ->
                    val label = if (item.qty > 1) "${item.name} × ${item.qty}" else item.name
                    KeyValue(label, item.price.vnd())
                }
                KeyValue("Phí di chuyển", (order?.travelFee ?: 0).vnd())
                KeyValue("Phụ phí", (order?.surcharge ?: 0).vnd())
                HorizontalDivider(color = Line)
                KeyValue("Tổng cộng", total.vnd(), big = true)
            }

            Text("Phương thức thanh toán", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
            PayOption(R.drawable.ic_cash, "Tiền mặt", "Trả trực tiếp cho thợ", method == 0, enabled = !isPendingVerify) { method = 0 }
            PayOption(R.drawable.ic_qr, "Chuyển khoản / QR", "Chuyển khoản cho thợ và chờ đối soát", method == 1, enabled = !isPendingVerify) { method = 1 }
            if (method == 1) {
                MotoCard {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            Modifier.size(160.dp).clip(RoundedCornerShape(12.dp)).background(Bg)
                                .border(1.dp, Line, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) { Ic(R.drawable.ic_qr, Ink, 110.dp) }
                        Text("Vietcombank · 0123 456 789", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("Nội dung: ${order?.id ?: ""}", fontSize = 12.sp, color = Ink3)
                    }
                }
            }
            if (isPendingVerify) {
                NoteBox("Bạn đã báo thanh toán (${if (method == 0) "Tiền mặt" else "Chuyển khoản"}). Đang chờ thợ xác nhận đã nhận tiền trên MotoDrive để kết thúc đơn.")
            }
        }
        BottomBar {
            PrimaryButton(
                text = if (isPendingVerify) "Đang chờ thợ xác nhận…" else "Xác nhận đã trả ${total.vnd()}",
                enabled = !isPendingVerify,
                onClick = {
                    AppState.submitPaymentRequest(method)
                    toast(ctx, "Đã gửi xác nhận thanh toán, chờ thợ đối soát")
                }
            )
        }
    }
}

@Composable
private fun PayOption(
    icon: Int, title: String, sub: String, selected: Boolean,
    enabled: Boolean = true, onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(White)
            .border(if (selected) 2.dp else 1.dp, if (selected) Brand else Line, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconBox(icon, if (enabled) BrandSoft else Bg, if (enabled) Brand else Ink3)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (enabled) Ink else Ink3)
            Text(sub, fontSize = 12.sp, color = Ink3)
        }
        RadioButton(
            selected = selected, onClick = onClick, enabled = enabled,
            colors = RadioButtonDefaults.colors(selectedColor = Brand)
        )
    }
}

// ============================================================
// 5. ĐÁNH GIÁ
// ============================================================

@Composable
fun RatingScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val order = AppState.ratingOrder ?: AppState.activeOrder
    val tech = MockData.techOrFirst(order?.techId)
    val techDisplayName = order?.techName?.takeIf { it.isNotBlank() } ?: tech.name

    var overall by remember { mutableIntStateOf(5) }
    val subKeys = listOf("Chất lượng sửa chữa", "Thái độ phục vụ", "Thời gian đến", "Chi phí hợp lý")
    val subs = remember { mutableStateMapOf("Chất lượng sửa chữa" to 5, "Thái độ phục vụ" to 5, "Thời gian đến" to 4, "Chi phí hợp lý" to 5) }
    val tags = listOf("Đến nhanh", "Thân thiện", "Giá hợp lý", "Sửa kỹ", "Giải thích rõ", "Chuyên nghiệp")
    val chosen = remember { mutableStateListOf("Đến nhanh", "Thân thiện") }
    var comment by remember { mutableStateOf("") }

    fun finish(send: Boolean) {
        val fullComment = buildString {
            if (chosen.isNotEmpty()) append(chosen.joinToString(", "))
            if (comment.isNotBlank()) {
                if (isNotEmpty()) append(" — ")
                append(comment.trim())
            }
        }
        AppState.submitRating(if (send) overall else 0, if (send) fullComment else "")
        if (send) toast(ctx, "Cảm ơn bạn đã đánh giá!")
        nav.home(1)
    }

    Page {
        TopBar("Đánh giá dịch vụ", onBack = { finish(false) })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MotoCard(padding = 24.dp) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Avatar(tech.initials, 72.dp, tech.colorIndex)
                    Text(techDisplayName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("${order?.service ?: ""} · ${order?.id ?: ""}", fontSize = 13.sp, color = Ink3)
                    Spacer(Modifier.height(4.dp))
                    Stars(overall, size = 40.dp, gap = 8.dp, onRate = { overall = it })
                    Text(
                        when (overall) { 5 -> "Tuyệt vời"; 4 -> "Hài lòng"; 3 -> "Bình thường"; 2 -> "Chưa tốt"; else -> "Rất tệ" },
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Brand
                    )
                }
            }

            MotoCard {
                subKeys.forEach { key ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(key, fontSize = 14.sp, color = Ink2, modifier = Modifier.weight(1f))
                        Stars(subs[key] ?: 0, size = 22.dp, gap = 4.dp, onRate = { subs[key] = it })
                    }
                }
            }

            Text("Điều bạn thích", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
            tags.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { t ->
                        Chip(t, t in chosen, onClick = { if (t in chosen) chosen.remove(t) else chosen.add(t) })
                    }
                }
            }

            LabeledField("Nhận xét", comment, { comment = it }, "Chia sẻ trải nghiệm của bạn…", singleLine = false, minLines = 3)

            Row(
                Modifier.fillMaxWidth().clickable { nav.go(Screen.Support) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ic(R.drawable.ic_flag, Red, 16.dp)
                Spacer(Modifier.width(6.dp))
                Text("Báo cáo sự cố với thợ", color = Red, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        BottomBar {
            PrimaryButton("Gửi đánh giá", onClick = { finish(true) })
            Text(
                "Để sau", color = Ink3, fontSize = 14.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable { finish(false) }
            )
        }
    }
}
