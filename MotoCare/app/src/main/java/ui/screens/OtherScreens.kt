package com.example.motocare.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.MediaStore
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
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
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ============================================================
// 1. DANH SÁCH THỢ GẦN ĐÂY
// ============================================================

@Composable
fun TechListScreen() {
    val nav = LocalNav.current
    var query by remember { mutableStateOf("") }
    var near by remember { mutableStateOf(false) }
    var topRated by remember { mutableStateOf(false) }
    var activeOnly by remember { mutableStateOf(false) }

    val list = MockData.technicians.filter { t ->
        (query.isBlank() || t.name.contains(query, true) || t.services.any { it.contains(query, true) }) &&
                (!near || t.distanceKm < 3) &&
                (!topRated || t.rating >= 4.5) &&
                (!activeOnly || t.isActive)
    }

    Page {
        TopBar("Thợ gần bạn", onBack = { nav.back() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Tìm tên thợ, dịch vụ…", color = Ink3) },
                leadingIcon = { Ic(R.drawable.ic_search, Ink3, 20.dp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Dưới 3 km", near, onClick = { near = !near }, dark = true)
                Chip("Từ 4.5★", topRated, onClick = { topRated = !topRated }, dark = true)
                Chip("Đang hoạt động", activeOnly, onClick = { activeOnly = !activeOnly }, dark = true)
            }
            Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(16.dp))) {
                FakeMap(Modifier.matchParentSize(), MapMode.NEARBY)
            }
            Text("${list.size} kết quả", fontSize = 13.sp, color = Ink3)
            if (list.isEmpty()) {
                Text(
                    "Không có thợ phù hợp. Thử bỏ bớt bộ lọc.", fontSize = 14.sp, color = Ink2,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp)
                )
            }
            list.forEach { t -> TechCard(t) }
        }
    }
}

@Composable
private fun TechCard(t: Technician) {
    val nav = LocalNav.current
    MotoCard(onClick = { nav.go(Screen.TechProfile(t.id)) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box {
                Avatar(t.initials, 52.dp, t.colorIndex)
                Box(
                    Modifier.align(Alignment.BottomEnd).size(14.dp).clip(CircleShape).background(White).padding(2.dp)
                ) { Box(Modifier.fillMaxSize().clip(CircleShape).background(if (t.isActive) Green else Ink3)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
                    Text("${t.distanceKm} km", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Brand)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RatingText(t.rating, t.reviews)
                    Text("· ${t.type}", fontSize = 13.sp, color = Ink3)
                }
                Text(t.services.joinToString(" · "), fontSize = 13.sp, color = Ink2)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (t.isActive) "Có thể đến trong ~${t.etaMin} phút" else "Đang nghỉ",
                fontSize = 12.sp, color = if (t.isActive) Green else Ink3, modifier = Modifier.weight(1f)
            )
            if (t.isActive) SmallButton("Đặt", onClick = { bookTech(t); nav.go(Screen.BookingForm) })
        }
    }
}

/** Chuẩn bị dữ liệu đặt dịch vụ với một thợ cụ thể */
private fun bookTech(t: Technician) {
    AppState.preferredTechId = t.id
    AppState.isRescue = false
    AppState.service = t.services.first()
}

// ============================================================
// 2. HỒ SƠ THỢ
// ============================================================

@Composable
fun TechProfileScreen(techId: Int) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val t = MockData.techOrFirst(techId)

    Page {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // Header cam
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brand)
                    .statusBarsPadding()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth()) {
                    IconCircle(R.drawable.ic_back, White.copy(alpha = .2f), White, onClick = { nav.back() })
                    Spacer(Modifier.weight(1f))
                    IconCircle(R.drawable.ic_flag, White.copy(alpha = .2f), White, onClick = { nav.go(Screen.Support) })
                }
                Box(Modifier.clip(CircleShape).background(White).padding(4.dp)) { Avatar(t.initials, 80.dp, t.colorIndex) }
                Text(t.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = White)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(t.type, White.copy(alpha = .2f), White)
                    Pill(if (t.isActive) "● Đang hoạt động" else "Đang nghỉ", White, if (t.isActive) Green else Ink3)
                }
                Spacer(Modifier.height(4.dp))
            }

            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Thống kê
                MotoCard {
                    Row(Modifier.fillMaxWidth()) {
                        Stat("${t.rating}★", "${t.reviews} đánh giá", Modifier.weight(1f))
                        Stat("${t.completed}", "Đơn hoàn thành", Modifier.weight(1f))
                        Stat("${t.distanceKm} km", "Cách bạn", Modifier.weight(1f))
                    }
                }

                MotoCard {
                    Text("Giới thiệu", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(t.about, fontSize = 14.sp, color = Ink2, lineHeight = 20.sp)
                    InfoLine(R.drawable.ic_location, "Khu vực: ${t.area}")
                    InfoLine(R.drawable.ic_clock, "Giờ làm: ${t.hours}")
                    InfoLine(R.drawable.ic_moto, t.vehicle)
                    InfoLine(R.drawable.ic_badge, "Đã xác minh CCCD & tay nghề")
                }

                MotoCard {
                    Text("Bảng giá tham khảo", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                    t.prices.forEach { (name, price) -> KeyValue(name, price) }
                    Text("Giá thực tế được báo sau khi kiểm tra xe.", fontSize = 12.sp, color = Ink3)
                }

                MotoCard {
                    SectionTitle("Đánh giá", "Xem tất cả", onAction = { toast(ctx, "Đang phát triển") })
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Avatar("TL", 36.dp, 2)
                        Column(Modifier.weight(1f)) {
                            Text("Trần Long", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                            Stars(5, size = 12.dp)
                        }
                        Text("2 ngày trước", fontSize = 12.sp, color = Ink3)
                    }
                    Text(
                        "Thợ đến nhanh, kiểm tra kỹ và báo giá rõ ràng trước khi sửa. Rất hài lòng!",
                        fontSize = 14.sp, color = Ink2, lineHeight = 20.sp
                    )
                }
            }
        }
        BottomBar {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircle(R.drawable.ic_phone, GreenSoft, Green, size = 52.dp, iconSize = 22.dp, onClick = { dial(ctx, t.phone) })
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(BlueSoft).clickable { openZalo(ctx, t.phone) },
                    contentAlignment = Alignment.Center
                ) { Text("Zalo", color = Blue, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                PrimaryButton(
                    "Đặt dịch vụ",
                    enabled = t.isActive,
                    modifier = Modifier.weight(1f),
                    onClick = { bookTech(t); nav.go(Screen.BookingForm) }
                )
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(label, fontSize = 12.sp, color = Ink3)
    }
}

@Composable
private fun InfoLine(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Ic(icon, Ink3, 16.dp)
        Text(text, fontSize = 13.sp, color = Ink2)
    }
}

// ============================================================
// 3. CHAT REALTIME 2 CHIỀU VỚI THỢ (FIRESTORE)
// ============================================================

private fun bitmapToBase64(bmp: Bitmap): String {
    val r = minOf(800f / bmp.width, 800f / bmp.height, 1f)
    val small = Bitmap.createScaledBitmap(
        bmp,
        (bmp.width * r).toInt().coerceAtLeast(1),
        (bmp.height * r).toInt().coerceAtLeast(1),
        true
    )
    val out = ByteArrayOutputStream()
    small.compress(Bitmap.CompressFormat.JPEG, 60, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

@Composable
fun ChatScreen(techId: Int? = null) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val tech = MockData.techOrFirst(techId ?: AppState.activeOrder?.techId)
    val order = AppState.activeOrder?.takeIf { techId == null || it.techId == tech.id }
        ?: AppState.history.firstOrNull { it.techId == tech.id }
    val techDisplayName = order?.techName?.takeIf { it.isNotBlank() } ?: tech.name
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val quick = listOf("Anh tới chưa?", "Em đang đứng đợi", "Gửi vị trí", "Cảm ơn anh")

    DisposableEffect(order?.id) {
        val reg = order?.id?.let { orderId ->
            FirebaseRepo.listenChatMessages(orderId) { list ->
                messages.clear()
                messages.addAll(list)
            }
        }
        onDispose { reg?.remove() }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size)
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val orderId = order?.id ?: return@rememberLauncherForActivityResult
        uri?.let {
            @Suppress("DEPRECATION")
            val bmp = MediaStore.Images.Media.getBitmap(ctx.contentResolver, it)
            FirebaseRepo.sendChatMessage(orderId, "", bitmapToBase64(bmp))
        }
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val orderId = order?.id
        if (orderId == null) {
            toast(ctx, "Chỉ nhắn tin được khi đã có đơn hàng được thợ tiếp nhận")
            return
        }
        FirebaseRepo.sendChatMessage(orderId, clean, "")
        input = ""
    }

    Page {
        Row(
            Modifier.fillMaxWidth().background(White).statusBarsPadding().height(64.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconCircle(R.drawable.ic_back, Bg, Ink, onClick = { nav.back() })
            Avatar(tech.initials, 40.dp, tech.colorIndex)
            Column(Modifier.weight(1f)) {
                Text(techDisplayName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text(
                    if (tech.isActive) "● Đang hoạt động" else "Tạm nghỉ",
                    fontSize = 12.sp,
                    color = if (tech.isActive) Green else Ink3
                )
            }
            IconCircle(R.drawable.ic_phone, GreenSoft, Green, onClick = { dial(ctx, tech.phone) })
        }
        if (order != null) {
            Row(
                Modifier.fillMaxWidth().background(BrandSoft).clickable {
                    if (AppState.activeOrder?.id == order.id) openActiveOrder(nav)
                }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ic(R.drawable.ic_receipt, Brand, 16.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "${order.id} · ${order.status.label}", fontSize = 13.sp, color = Brand,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
                )
                Ic(R.drawable.ic_chevron_right, Brand, 16.dp)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    if (order != null) "Hội thoại trực tiếp · ${order.id}" else "Chưa có đơn hàng liên kết",
                    fontSize = 12.sp,
                    color = Ink3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (messages.isEmpty()) {
                item {
                    Text(
                        if (order != null) "Chưa có tin nhắn nào. Hãy nhắn tin để trao đổi trực tiếp với thợ MotoDrive."
                        else "Đặt đơn và chờ thợ tiếp nhận để bắt đầu nhắn tin realtime.",
                        fontSize = 13.sp,
                        color = Ink3,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp)
                    )
                }
            }
            items(messages, key = { it.id.ifBlank { "${it.time}-${it.text.hashCode()}" } }) { m -> Bubble(m) }
        }

        Column(Modifier.fillMaxWidth().background(White).navigationBarsPadding().imePadding()) {
            HorizontalDivider(color = Line)
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quick.forEach { q -> Chip(q, false, onClick = { send(q) }) }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconCircle(R.drawable.ic_image, Bg, Ink2, onClick = {
                    if (order != null) gallery.launch("image/*")
                    else toast(ctx, "Chỉ gửi ảnh được khi có đơn đang liên kết")
                })
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Nhập tin nhắn…", color = Ink3) },
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    colors = fieldColors(),
                    modifier = Modifier.weight(1f)
                )
                IconCircle(R.drawable.ic_send, Brand, White, size = 44.dp, onClick = { send(input) })
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMessage) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromMe) Arrangement.End else Arrangement.Start) {
        Column(horizontalAlignment = if (m.fromMe) Alignment.End else Alignment.Start) {
            val shape = RoundedCornerShape(
                topStart = 16.dp, topEnd = 16.dp,
                bottomStart = if (m.fromMe) 16.dp else 4.dp,
                bottomEnd = if (m.fromMe) 4.dp else 16.dp
            )
            val decodedBmp = remember(m.id, m.imageBase64) {
                m.imageBase64.takeIf { it.isNotEmpty() }?.let {
                    try {
                        val b = Base64.decode(it, Base64.NO_WRAP)
                        BitmapFactory.decodeByteArray(b, 0, b.size)
                    } catch (e: Exception) {
                        null
                    }
                }
            }
            if (decodedBmp != null) {
                Box(Modifier.clip(shape).background(if (m.fromMe) Brand else White).padding(4.dp)) {
                    Image(decodedBmp.asImageBitmap(), contentDescription = null, modifier = Modifier.width(200.dp).clip(shape))
                }
            } else if (m.isImage) {
                Box(
                    Modifier.size(160.dp, 120.dp).clip(shape).background(MapBlock),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Ic(R.drawable.ic_image, Ink3, 28.dp)
                        Text(m.text.ifBlank { "Hình ảnh" }, fontSize = 11.sp, color = Ink3)
                    }
                }
            }
            if (m.text.isNotBlank()) {
                Text(
                    m.text,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = if (m.fromMe) White else Ink,
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .clip(shape)
                        .background(if (m.fromMe) Brand else White)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            if (m.time.isNotBlank()) {
                Text(m.time, fontSize = 11.sp, color = Ink3, modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp))
            }
        }
    }
}

// ============================================================
// 4. THÔNG BÁO
// ============================================================

@Composable
fun NotificationsScreen() {
    val nav = LocalNav.current
    var filter by remember { mutableIntStateOf(0) }
    val items = remember(AppState.liveNotifications.size) {
        mutableStateListOf<AppNotification>().apply {
            addAll(AppState.liveNotifications)
            addAll(MockData.notifications)
        }
    }
    val filters = listOf("Tất cả", "Đơn hàng", "Khuyến mãi", "Hệ thống")

    val shown = items.filter {
        when (filter) {
            1 -> it.type == NotiType.ORDER
            2 -> it.type == NotiType.PROMO
            3 -> it.type == NotiType.SYSTEM
            else -> true
        }
    }

    Page {
        TopBar("Thông báo", onBack = { nav.back() }) {
            Text(
                "Đọc hết", color = Brand, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable {
                    for (i in items.indices) items[i] = items[i].copy(unread = false)
                }
            )
        }
        Row(
            Modifier.fillMaxWidth().background(White).horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEachIndexed { i, f -> Chip(f, filter == i, onClick = { filter = i }, dark = true) }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (shown.isEmpty()) {
                Text("Không có thông báo", color = Ink3, fontSize = 14.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(32.dp))
            }
            listOf(true to "Hôm nay", false to "Hôm qua").forEach { (today, label) ->
                val group = shown.filter { it.today == today }
                if (group.isNotEmpty()) {
                    Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink3)
                    group.forEach { n ->
                        NotiRow(n) {
                            val idx = items.indexOf(n)
                            if (idx >= 0) items[idx] = n.copy(unread = false)
                            if (n.type == NotiType.ORDER && AppState.activeOrder != null) openActiveOrder(nav)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotiRow(n: AppNotification, onClick: () -> Unit) {
    val (bg, fg) = when (n.type) {
        NotiType.ORDER -> BrandSoft to Brand
        NotiType.PROMO -> GreenSoft to Green
        NotiType.SYSTEM -> BlueSoft to Blue
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (n.unread) White else White.copy(alpha = .6f))
            .clickable { onClick() }.padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconBox(n.icon, bg, fg)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(n.title, fontSize = 14.sp, fontWeight = if (n.unread) FontWeight.Bold else FontWeight.SemiBold,
                    color = Ink, modifier = Modifier.weight(1f))
                Text(n.time, fontSize = 12.sp, color = Ink3)
            }
            Text(n.body, fontSize = 13.sp, color = Ink2, lineHeight = 18.sp)
        }
        if (n.unread) Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(Brand))
    }
}

// ============================================================
// 5. HỖ TRỢ & KHIẾU NẠI
// ============================================================

@Composable
fun SupportScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var complaint by remember { mutableStateOf<String?>(null) }
    var content by remember { mutableStateOf("") }

    val categories = listOf(
        R.drawable.ic_coins to "Chi phí không đúng báo giá",
        R.drawable.ic_clock to "Thợ đến trễ / không đến",
        R.drawable.ic_wrench to "Chất lượng sửa chữa",
        R.drawable.ic_user to "Thái độ của thợ",
        R.drawable.ic_wallet to "Vấn đề thanh toán",
        R.drawable.ic_more to "Vấn đề khác"
    )

    Page {
        TopBar("Hỗ trợ", onBack = { nav.back() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Bạn cần hỗ trợ gì?", color = Ink3) },
                leadingIcon = { Ic(R.drawable.ic_search, Ink3, 20.dp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickContact(R.drawable.ic_phone, "Gọi tổng đài", "1900 6868", GreenSoft, Green, Modifier.weight(1f)) {
                    dial(ctx, "19006868")
                }
                QuickContact(R.drawable.ic_chat, "Chat với CSKH", "Phản hồi ~2 phút", BlueSoft, Blue, Modifier.weight(1f)) {
                    toast(ctx, "Đang kết nối nhân viên CSKH…")
                }
            }

            MotoCard(modifier = Modifier.border(1.dp, Brand, RoundedCornerShape(16.dp))) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBox(R.drawable.ic_shield, BrandSoft, Brand)
                    Column(Modifier.weight(1f)) {
                        Text("Nhờ MotoCare kiểm tra giá", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("Thấy báo giá cao bất thường? Chúng tôi sẽ đối chiếu với khung giá chuẩn.",
                            fontSize = 13.sp, color = Ink2, lineHeight = 18.sp)
                    }
                }
                SmallButton("Gửi yêu cầu kiểm tra", onClick = { toast(ctx, "Đã gửi, MotoCare sẽ phản hồi trong 15 phút") })
            }

            Text("Gửi khiếu nại", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
            MotoCard(padding = 0.dp, spacing = 0.dp) {
                categories.filter { query.isBlank() || it.second.contains(query, true) }.forEach { (icon, title) ->
                    MenuRow(icon, title) { complaint = title; content = "" }
                }
            }

            Text("Yêu cầu của bạn", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
            if (AppState.supportReports.isEmpty()) {
                MotoCard {
                    Text("Bạn chưa gửi yêu cầu hỗ trợ/khiếu nại nào.", fontSize = 13.sp, color = Ink3)
                }
            } else {
                val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
                AppState.supportReports.forEach { rp ->
                    val statusText = when (rp.status) {
                        "RESOLVED" -> "Đã giải quyết"
                        "PROCESSING" -> "Đang xử lý"
                        else -> "Tiếp nhận"
                    }
                    MotoCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconBox(R.drawable.ic_file, Bg, Ink2)
                            Column(Modifier.weight(1f)) {
                                Text("${rp.id} · ${rp.category}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                                Text("Đơn ${rp.orderId.ifBlank { "—" }} · ${fmt.format(Date(rp.createdAt))}", fontSize = 12.sp, color = Ink3)
                            }
                            Pill(statusText, BrandSoft, Brand)
                        }
                    }
                }
            }
        }
    }

    complaint?.let { title ->
        val relatedOrderId = AppState.activeOrder?.id ?: AppState.history.firstOrNull()?.id ?: ""
        AlertDialog(
            onDismissRequest = { complaint = null },
            containerColor = White,
            title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Đơn liên quan: ${relatedOrderId.ifBlank { "—" }}", fontSize = 13.sp, color = Ink2)
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        placeholder = { Text("Mô tả chi tiết vấn đề…", color = Ink3) },
                        minLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (content.isBlank()) {
                        toast(ctx, "Vui lòng nhập nội dung")
                    } else {
                        FirebaseRepo.submitSupportReport(
                            orderId = relatedOrderId,
                            category = title,
                            description = content,
                            onSuccess = { code ->
                                toast(ctx, "Đã gửi khiếu nại lên hệ thống ($code)")
                                complaint = null
                            },
                            onError = { err -> toast(ctx, err) }
                        )
                    }
                }) { Text("Gửi", color = Brand, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { complaint = null }) { Text("Hủy", color = Ink2) } }
        )
    }
}

@Composable
private fun QuickContact(
    icon: Int, title: String, sub: String,
    bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier, onClick: () -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(White).clickable { onClick() }.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconBox(icon, bg, fg)
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Text(sub, fontSize = 12.sp, color = Ink3)
    }
}