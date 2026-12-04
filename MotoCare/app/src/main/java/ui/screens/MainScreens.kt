package com.example.motocare.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import com.example.motocare.navigation.Navigator
import com.example.motocare.navigation.Screen
import com.example.motocare.ui.components.*
import com.example.motocare.ui.theme.*

/** Mở đúng màn của đơn đang thực hiện theo trạng thái */
fun openActiveOrder(nav: Navigator) {
    val o = AppState.activeOrder ?: return
    when (o.status) {
        OrderStatus.SEARCHING -> nav.go(Screen.Searching)
        OrderStatus.ON_THE_WAY -> nav.go(Screen.Tracking)
        OrderStatus.QUOTE -> nav.go(Screen.Quote)
        OrderStatus.REPAIRING -> nav.go(Screen.Repairing)
        OrderStatus.WAIT_PAY -> nav.go(Screen.Payment)
        else -> {}
    }
}

// ============ Màn chính có 4 tab ============
@Composable
fun MainScreen() {
    val nav = LocalNav.current
    // Đang ở tab khác thì bấm Back sẽ về Trang chủ
    BackHandler(enabled = nav.mainTab != 0) { nav.mainTab = 0 }

    val tabs = listOf(
        R.drawable.ic_home to "Trang chủ",
        R.drawable.ic_receipt to "Đơn hàng",
        R.drawable.ic_chat to "Tin nhắn",
        R.drawable.ic_user to "Tài khoản"
    )
    Page {
        Box(Modifier.weight(1f)) {
            when (nav.mainTab) {
                0 -> HomeTab()
                1 -> OrdersTab()
                2 -> MessagesTab()
                else -> AccountTab()
            }
        }
        HorizontalDivider(color = Line)
        NavigationBar(containerColor = White, tonalElevation = 0.dp) {
            tabs.forEachIndexed { i, (icon, label) ->
                NavigationBarItem(
                    selected = nav.mainTab == i,
                    onClick = { nav.mainTab = i },
                    icon = { Ic(icon, size = 24.dp, tint = if (nav.mainTab == i) Brand else Ink3) },
                    label = { Text(label, fontSize = 11.sp, fontWeight = if (nav.mainTab == i) FontWeight.SemiBold else FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedTextColor = Brand,
                        unselectedTextColor = Ink3,
                        indicatorColor = BrandSoft
                    )
                )
            }
        }
    }
}

// ============ 05. Trang chủ ============
@Composable
fun HomeTab() {
    val nav = LocalNav.current
    val active = AppState.activeOrder

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Header cam
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(Brand)
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Ic(R.drawable.ic_pin, White, 14.dp)
                        Text("Vị trí hiện tại", color = White.copy(alpha = .85f), fontSize = 13.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            AppState.address, color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, modifier = Modifier.weight(1f, fill = false)
                        )
                        Ic(R.drawable.ic_chevron_down, White, 18.dp)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Box {
                    IconCircle(R.drawable.ic_bell, White.copy(alpha = .18f), White, size = 44.dp, iconSize = 22.dp) {
                        nav.go(Screen.Notifications)
                    }
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 9.dp).size(9.dp).clip(CircleShape).background(Red))
                }
            }
            // Thanh tìm kiếm
            Row(
                Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(White)
                    .clickable { nav.go(Screen.TechList) }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Ic(R.drawable.ic_search, Ink3, 20.dp)
                Text("Tìm dịch vụ: thay nhớt, vá lốp…", color = Ink3, fontSize = 15.sp)
            }
        }

        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            if (RemoteConfigRepo.announcementBanner.isNotBlank()) {
                NoteBox(RemoteConfigRepo.announcementBanner, R.drawable.ic_tag, BrandSoft, Brand)
            }
            // 2 nút lớn: Cứu hộ và Đặt sửa xe
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigAction(
                    Modifier.weight(1f), Red, White, R.drawable.ic_siren,
                    "Cứu hộ xe máy", "Chết máy, thủng lốp… thợ đến trong ~15 phút"
                ) {
                    AppState.isRescue = true
                    AppState.preferredTechId = null
                    nav.go(Screen.IssueSelect)
                }
                BigAction(
                    Modifier.weight(1f), White, Ink, R.drawable.ic_wrench,
                    "Đặt sửa xe", "Bảo dưỡng, thay nhớt, sửa tại nhà"
                ) {
                    AppState.isRescue = false
                    AppState.preferredTechId = null
                    nav.go(Screen.ServiceSelect)
                }
            }

            // Lối tắt đơn đang thực hiện
            if (active != null) {
                val tech = MockData.tech(active.techId)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink)
                        .clickable { openActiveOrder(nav) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconCircle(R.drawable.ic_moto, Brand, White)
                    Column(Modifier.weight(1f)) {
                        Text("Đơn ${active.id} · ${active.status.label}", color = White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (tech != null) "${tech.name} · ${active.service}" else active.service,
                            color = White.copy(alpha = .7f), fontSize = 12.sp
                        )
                    }
                    Ic(R.drawable.ic_chevron_right, White, 20.dp)
                }
            }

            // Dịch vụ phổ biến
            SectionTitle("Dịch vụ phổ biến", "Xem tất cả") {
                AppState.isRescue = false
                nav.go(Screen.ServiceSelect)
            }
            MockData.repairServices.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { s ->
                        Column(
                            Modifier.width(76.dp).clip(RoundedCornerShape(12.dp)).clickable {
                                AppState.isRescue = false
                                AppState.service = s.label
                                AppState.preferredTechId = null
                                nav.go(Screen.BookingForm)
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconBox(s.icon, White, Brand, size = 56.dp, iconSize = 24.dp, radius = 16.dp)
                            Text(s.label, fontSize = 12.sp, color = Ink2, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                        }
                    }
                }
            }

            // Thợ gần bạn
            SectionTitle("Thợ gần bạn", "Xem tất cả") { nav.go(Screen.TechList) }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MockData.technicians.filter { it.isActive }.forEach { t ->
                    Column(
                        Modifier.width(170.dp).shadow(2.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
                            .background(White).clickable { nav.go(Screen.TechProfile(t.id)) }.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Avatar(t.initials, 40.dp, t.colorIndex)
                            Column {
                                Text(t.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                RatingText(t.rating)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(Green))
                            Text("Đang hoạt động · ${t.distanceKm} km", fontSize = 12.sp, color = Ink3)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BigAction(
    modifier: Modifier,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    icon: Int,
    title: String,
    sub: String,
    onClick: () -> Unit
) {
    val dark = fg == White
    Column(
        modifier.shadow(4.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(bg)
            .clickable { onClick() }.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IconCircle(icon, if (dark) White.copy(alpha = .2f) else BrandSoft, if (dark) White else Brand, size = 44.dp, iconSize = 22.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = fg)
            Text(sub, fontSize = 12.sp, lineHeight = 16.sp, color = if (dark) White.copy(alpha = .9f) else Ink3)
        }
    }
}

// ============ 17. Đơn hàng ============
@Composable
fun OrdersTab() {
    val nav = LocalNav.current
    var tab by remember { mutableIntStateOf(0) }
    val active = AppState.activeOrder
    val list: List<Order> = when (tab) {
        0 -> listOfNotNull(active)
        1 -> AppState.history.filter { it.status == OrderStatus.DONE }
        else -> AppState.history.filter { it.status == OrderStatus.CANCELLED }
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().background(White).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Đơn hàng", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Bg).padding(4.dp)) {
                listOf("Đang thực hiện", "Hoàn thành", "Đã hủy").forEachIndexed { i, t ->
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                            .background(if (tab == i) White else Bg).clickable { tab = i }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(t, fontSize = 13.sp, fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Medium, color = if (tab == i) Ink else Ink3)
                    }
                }
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (list.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    IconCircle(R.drawable.ic_receipt, White, Ink3, size = 80.dp, iconSize = 36.dp)
                    Spacer(Modifier.height(16.dp))
                    Text("Chưa có đơn hàng", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Các đơn của bạn sẽ hiện tại đây", fontSize = 13.sp, color = Ink3)
                }
            }
            list.forEach { o -> OrderCard(o, isActive = o == active) }
        }
    }
}

@Composable
private fun OrderCard(o: Order, isActive: Boolean) {
    val nav = LocalNav.current
    val tech = MockData.tech(o.techId)
    val (bg, fg) = when (o.status) {
        OrderStatus.DONE -> GreenSoft to Green
        OrderStatus.CANCELLED -> Bg to Ink3
        else -> BrandSoft to Brand
    }
    MotoCard(onClick = if (isActive) ({ openActiveOrder(nav) }) else null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(o.id, fontSize = 12.sp, color = Ink3, fontWeight = FontWeight.Medium)
            Pill(o.status.label, bg, fg)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBox(if (o.isRescue) R.drawable.ic_siren else R.drawable.ic_wrench, BrandSoft, Brand, size = 44.dp, iconSize = 22.dp)
            Column(Modifier.weight(1f)) {
                Text(o.service, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(o.time + (tech?.let { " · ${it.name}" } ?: ""), fontSize = 12.sp, color = Ink3)
            }
            Text(if (o.total > 0) o.total.vnd() else "—", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        if (isActive) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Bg).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Ic(R.drawable.ic_moto, Brand, 16.dp)
                Text(
                    if (tech != null) "${tech.name} · ${o.status.label}" else "Đang tìm thợ phù hợp…",
                    fontSize = 13.sp, color = Ink2, modifier = Modifier.weight(1f)
                )
                Text("Theo dõi", fontSize = 13.sp, color = Brand, fontWeight = FontWeight.SemiBold)
            }
        }
        if (o.status == OrderStatus.DONE) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Bạn đã đánh giá", fontSize = 13.sp, color = Ink3)
                Stars(o.rating, 14.dp)
                Spacer(Modifier.weight(1f))
                SmallButton("Đặt lại", onClick = {
                    AppState.service = o.service
                    AppState.isRescue = o.isRescue
                    AppState.preferredTechId = o.techId
                    nav.go(Screen.BookingForm)
                }, bg = BrandSoft, fg = Brand)
            }
        }
    }
}

// ============ Tin nhắn ============
@Composable
fun MessagesTab() {
    val nav = LocalNav.current
    val active = AppState.activeOrder
    val tech = MockData.tech(active?.techId)

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(White).statusBarsPadding().padding(20.dp)) {
            Text("Tin nhắn", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            if (tech != null && active != null) {
                val techDisplayName = active.techName?.takeIf { it.isNotBlank() } ?: tech.name
                ChatRow(tech.initials, tech.colorIndex, techDisplayName, "Nhắn tin trực tiếp với thợ…", active.time, "Đơn ${active.id}", true) {
                    nav.go(Screen.Chat(tech.id))
                }
            }
            ChatRow("MC", 2, "Hỗ trợ MotoCare", "Gửi yêu cầu hỗ trợ / khiếu nại", "24/7", null, false) {
                nav.go(Screen.Support)
            }
            AppState.history.mapNotNull { o -> o.techId?.let { id -> o to MockData.tech(id) } }
                .distinctBy { it.first.techId }
                .filter { it.first.techId != active?.techId }
                .take(3)
                .forEach { (o, pastTech) ->
                    if (pastTech != null) {
                        ChatRow(pastTech.initials, pastTech.colorIndex, o.techName ?: pastTech.name, o.service, o.time, "Đơn ${o.id}", false) {
                            nav.go(Screen.Chat(pastTech.id))
                        }
                    }
                }
        }
    }
}

@Composable
private fun ChatRow(ini: String, color: Int, name: String, last: String, time: String, order: String?, unread: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(if (unread) White else Bg).clickable { onClick() }.padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Avatar(ini, 48.dp, color)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row {
                Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(time, fontSize = 12.sp, color = Ink3)
            }
            Text(last, fontSize = 13.sp, color = if (unread) Ink else Ink3, maxLines = 1, fontWeight = if (unread) FontWeight.Medium else FontWeight.Normal)
            if (order != null) Text(order, fontSize = 11.sp, color = Brand, fontWeight = FontWeight.Medium)
        }
        if (unread) Box(Modifier.size(10.dp).clip(CircleShape).background(Brand))
    }
}

// ============ 20. Tài khoản ============
@Composable
fun AccountTab() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    var showLogout by remember { mutableStateOf(false) }
    var showProfile by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(Brand)
                .statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 56.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(White), contentAlignment = Alignment.Center) {
                    Text(AppState.initials(), color = Brand, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text(AppState.userName, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        (if (AppState.phone.isNotBlank()) "0${AppState.phone.trimStart('0')}" else "Chưa có số") + " · " + AppState.email,
                        color = White.copy(alpha = .85f), fontSize = 13.sp
                    )
                }
                IconCircle(R.drawable.ic_edit, White.copy(alpha = .2f), White, size = 40.dp, iconSize = 18.dp) {
                    showProfile = true
                }
            }
        }
        Column(Modifier.offset(y = (-36).dp).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(White).padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                val done = AppState.history.count { it.status == OrderStatus.DONE }
                listOf("${AppState.history.size + if (AppState.activeOrder != null) 1 else 0}" to "Đơn đã đặt", "$done" to "Đánh giá", "${AppState.savedAddresses.size}" to "Địa chỉ")
                    .forEach { (v, l) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(v, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(l, fontSize = 12.sp, color = Ink3)
                        }
                    }
            }
            MenuGroup {
                MenuRow(R.drawable.ic_pin, "Địa chỉ đã lưu", "${AppState.savedAddresses.size}") { nav.go(Screen.Addresses) }
                MenuRow(R.drawable.ic_card, "Phương thức thanh toán", "Tiền mặt") { toast(ctx, "Quản lý thanh toán (làm sau)") }
                MenuRow(R.drawable.ic_receipt, "Lịch sử đơn hàng") { nav.mainTab = 1 }
                MenuRow(R.drawable.ic_star, "Lịch sử đánh giá") { nav.mainTab = 1 }
            }
            MenuGroup {
                MenuRow(R.drawable.ic_bell, "Thông báo") { nav.go(Screen.Notifications) }
                MenuRow(
                    R.drawable.ic_phone,
                    if (AppState.phone.isBlank()) "Thêm số điện thoại" else "Đổi số điện thoại",
                    if (AppState.phone.isBlank()) null else "0" + AppState.phone.trimStart('0')
                ) { showProfile = true }
                MenuRow(R.drawable.ic_headset, "Trung tâm trợ giúp") { nav.go(Screen.Support) }
                MenuRow(R.drawable.ic_file, "Điều khoản & chính sách") { nav.go(Screen.Terms) }
            }
            MenuGroup {
                MenuRow(R.drawable.ic_logout, "Đăng xuất", danger = true) { showLogout = true }
            }
            Text(
                "Yêu cầu xóa tài khoản", fontSize = 13.sp, color = Ink3,
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable { toast(ctx, "Đã gửi yêu cầu xóa tài khoản") }
            )
        }
    }

    if (showProfile) ProfileDialog(onDismiss = { showProfile = false })

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            title = { Text("Đăng xuất?") },
            text = { Text("Bạn sẽ cần nhập lại email và mật khẩu để đăng nhập.") },
            confirmButton = {
                TextButton(onClick = {
                    showLogout = false
                    AppState.logout()
                    nav.mainTab = 0
                    nav.resetTo(Screen.Login)
                }) { Text("Đăng xuất", color = Red) }
            },
            dismissButton = { TextButton(onClick = { showLogout = false }) { Text("Hủy", color = Ink2) } },
            containerColor = White
        )
    }
}

@Composable
private fun MenuGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(White).padding(vertical = 4.dp), content = content)
}