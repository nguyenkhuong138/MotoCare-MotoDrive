package com.example.motocare.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motocare.R
import com.example.motocare.data.*
import com.example.motocare.navigation.LocalNav
import com.example.motocare.navigation.Screen
import com.example.motocare.ui.components.*
import com.example.motocare.ui.theme.*
import kotlinx.coroutines.delay

// ============================================================
// 1. CHỌN SỰ CỐ CỨU HỘ  /  CHỌN DỊCH VỤ SỬA XE
// ============================================================

@Composable
fun IssueSelectScreen() {
    OptionSelectScreen(
        title = "Bạn gặp sự cố gì?",
        note = "Nếu có người bị thương, hãy gọi 115 trước. MotoCare chỉ hỗ trợ sự cố về xe.",
        noteDanger = true,
        options = MockData.rescueIssues,
        isRescue = true
    )
}

@Composable
fun ServiceSelectScreen() {
    OptionSelectScreen(
        title = "Chọn dịch vụ",
        note = "Thợ sẽ kiểm tra xe và gửi báo giá trước khi sửa. Bạn chỉ trả tiền khi đồng ý.",
        noteDanger = false,
        options = MockData.repairServices,
        isRescue = false
    )
}

@Composable
private fun OptionSelectScreen(
    title: String,
    note: String,
    noteDanger: Boolean,
    options: List<ServiceOption>,
    isRescue: Boolean
) {
    val nav = LocalNav.current
    var selected by remember { mutableStateOf<String?>(null) }

    Page {
        TopBar(title, onBack = { nav.back() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (noteDanger) NoteBox(note, R.drawable.ic_alert, RedSoft, Red) else NoteBox(note)

            // Lưới 2 cột
            options.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { opt ->
                        OptionTile(
                            opt = opt,
                            selected = selected == opt.label,
                            danger = isRescue,
                            modifier = Modifier.weight(1f)
                        ) { selected = opt.label }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        BottomBar {
            Text(
                if (selected == null) "Chưa chọn mục nào" else "Đã chọn: $selected",
                fontSize = 13.sp, color = Ink2
            )
            PrimaryButton(
                text = "Tiếp tục",
                enabled = selected != null,
                color = if (isRescue) Red else Brand,
                onClick = {
                    AppState.isRescue = isRescue
                    AppState.service = selected ?: ""
                    nav.go(Screen.BookingForm)
                }
            )
        }
    }
}

@Composable
private fun OptionTile(
    opt: ServiceOption,
    selected: Boolean,
    danger: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val accent = if (danger) Red else Brand
    val soft = if (danger) RedSoft else BrandSoft
    Column(
        modifier = modifier
            .height(110.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) soft else White)
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Line, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconBox(opt.icon, if (selected) White else soft, accent)
            if (selected) IconCircle(R.drawable.ic_check, accent, White, size = 22.dp, iconSize = 14.dp)
        }
        Text(opt.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink, lineHeight = 18.sp)
    }
}

// ============================================================
// 2. FORM ĐẶT DỊCH VỤ
// ============================================================

@Composable
fun BookingFormScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val s = AppState
    var photos by remember { mutableIntStateOf(1) }
    var locating by remember { mutableStateOf(false) }

    // Lấy GPS -> đổi ra địa chỉ thật -> điền vào ô Địa chỉ và cập nhật khoảng cách tức thì
    fun fetchMyLocation() {
        locating = true
        LocationHelper.getCurrentAddress(
            ctx,
            onSuccess = { addr, lat, lng ->
                s.applyDirectGpsLocation(addr, lat, lng)
                locating = false
                toast(ctx, "Đã lấy vị trí hiện tại (${s.estimatedDistanceKm()} km)")
            },
            onError = { msg ->
                locating = false
                toast(ctx, msg)
            }
        )
    }

    // Khi khách nhập tay hoặc chọn địa chỉ đã lưu: tự động định vị Geocoder (debounce 600ms) để tính khoảng cách chính xác
    LaunchedEffect(s.address, s.isDirectGps) {
        if (!s.isDirectGps && s.address.trim().length >= 5) {
            val targetAddr = s.address
            delay(600)
            LocationHelper.geocodeAddress(ctx, targetAddr) { lat, lng ->
                if (s.address == targetAddr && !s.isDirectGps && lat != null && lng != null) {
                    s.customerLat = lat
                    s.customerLng = lng
                }
            }
        }
    }

    // Hộp thoại xin quyền vị trí của Android
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) fetchMyLocation()
        else toast(ctx, "Cần cho phép quyền vị trí để lấy địa chỉ hiện tại")
    }

    Page {
        TopBar(if (s.isRescue) "Yêu cầu cứu hộ" else "Đặt dịch vụ", onBack = { nav.back() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dịch vụ đã chọn
            MotoCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBox(
                        if (s.isRescue) R.drawable.ic_siren else R.drawable.ic_wrench,
                        if (s.isRescue) RedSoft else BrandSoft,
                        if (s.isRescue) Red else Brand
                    )
                    Column(Modifier.weight(1f)) {
                        Text(if (s.isRescue) "Sự cố" else "Dịch vụ", fontSize = 12.sp, color = Ink3)
                        Text(s.service, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    }
                    Text("Đổi", color = Brand, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        modifier = Modifier.clickable { nav.back() })
                }
                MockData.tech(s.preferredTechId)?.let { t ->
                    HorizontalDivider(color = Line)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Avatar(t.initials, 32.dp, t.colorIndex)
                        Text("Ưu tiên gửi cho: ${t.name}", fontSize = 13.sp, color = Ink2, modifier = Modifier.weight(1f))
                        Text("Bỏ", color = Ink3, fontSize = 13.sp, modifier = Modifier.clickable { s.preferredTechId = null })
                    }
                }
            }

            // Thông tin xe
            SectionTitle("Thông tin xe")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MockData.vehicleTypes.forEach { type ->
                    Chip(type, s.vehicleType == type, onClick = { s.vehicleType = type })
                }
            }
            LabeledField("Dòng xe *", s.vehicleModel, { s.vehicleModel = it }, "VD: Honda Vision")
            LabeledField("Biển số", s.plate, { s.plate = it }, "VD: 59X1 – 123.45")
            LabeledField(
                "Mô tả tình trạng", s.description, { s.description = it },
                "VD: Xe đang chạy thì tắt máy, đề không lên…", singleLine = false, minLines = 3
            )
            LabeledField("Số điện thoại liên hệ", s.contactPhone, { s.contactPhone = it }, "09xx xxx xxx",
                keyboardType = KeyboardType.Phone)

            // Ảnh
            Text("Ảnh tình trạng xe (không bắt buộc)", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink2)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(photos) {
                    Box(
                        Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)).background(MapBlock),
                        contentAlignment = Alignment.Center
                    ) { Ic(R.drawable.ic_image, Ink3, 26.dp) }
                }
                Box(
                    Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)).background(White)
                        .border(1.dp, Line, RoundedCornerShape(12.dp))
                        .clickable {
                            if (photos < 3) photos++ else toast(ctx, "Tối đa 4 ảnh")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Ic(R.drawable.ic_camera, Ink3, 22.dp)
                        Text("Thêm", fontSize = 11.sp, color = Ink3)
                    }
                }
            }

            // Vị trí
            SectionTitle("Vị trí xe", "Địa chỉ đã lưu", onAction = { nav.go(Screen.Addresses) })
            if (s.savedAddresses.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    s.savedAddresses.forEach { a ->
                        Chip(a.label, s.address == a.address, onClick = { s.useAddress(a) })
                    }
                }
            }
            MotoCard(padding = 0.dp, spacing = 0.dp) {
                Box(Modifier.fillMaxWidth().height(120.dp)) {
                    FakeMap(Modifier.matchParentSize(), MapMode.PICK)
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(10.dp).clip(RoundedCornerShape(10.dp))
                            .background(White).clickable(enabled = !locating) {
                                if (LocationHelper.hasPermission(ctx)) fetchMyLocation()
                                else permissionLauncher.launch(LocationHelper.PERMISSIONS)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Ic(R.drawable.ic_navigation, Blue, 14.dp)
                            Text(if (locating) "Đang lấy vị trí…" else "Vị trí của tôi", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Blue)
                        }
                    }
                }
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledField("Địa chỉ *", s.address, { s.updateTypedAddress(it) }, "Nhập địa chỉ hoặc chọn trên bản đồ")
                    val distInfo = s.distanceDetail()
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BlueSoft)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Khoảng cách (${s.distanceSourceLabel()}): ${distInfo.km} km",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Blue
                            )
                            Text(
                                s.travelFee().vnd(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Blue
                            )
                        }
                        if (!distInfo.techName.isNullOrBlank()) {
                            Text(
                                "Tính từ vị trí thợ: ${distInfo.techName}",
                                fontSize = 11.sp,
                                color = Ink2
                            )
                        }
                    }
                }
            }
            LabeledField("Ghi chú cho thợ", s.note, { s.note = it }, "VD: Xe đậu trước nhà thuốc đầu hẻm")

            // Thời gian
            SectionTitle("Thời gian")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Ngay bây giờ", s.scheduleNow, onClick = { s.scheduleNow = true })
                Chip("Đặt lịch", !s.scheduleNow, onClick = {
                    if (s.isRescue) toast(ctx, "Cứu hộ chỉ hỗ trợ đặt ngay") else s.scheduleNow = false
                })
            }
            if (!s.scheduleNow) {
                NoteBox("Lịch hẹn mẫu: 09:00 sáng mai. (Có thể thêm DatePicker để chọn ngày giờ.)", R.drawable.ic_calendar)
            }
        }
        BottomBar {
            PrimaryButton(
                text = "Tiếp tục",
                color = if (s.isRescue) Red else Brand,
                onClick = {
                    when {
                        s.vehicleModel.isBlank() -> toast(ctx, "Vui lòng nhập dòng xe")
                        s.address.isBlank() -> toast(ctx, "Vui lòng nhập địa chỉ")
                        else -> nav.go(Screen.Confirm)
                    }
                }
            )
        }
    }
}

// ============================================================
// 3. XÁC NHẬN YÊU CẦU
// ============================================================

@Composable
fun ConfirmScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val s = AppState
    // Tự động lấy bảng giá mới nhất từ Firebase Remote Config & định vị tọa độ địa chỉ (nếu chưa có)
    LaunchedEffect(Unit) { RemoteConfigRepo.refresh() }
    LaunchedEffect(s.address, s.isDirectGps) {
        if (!s.isDirectGps && s.customerLat == null && s.address.trim().length >= 5) {
            val targetAddr = s.address
            LocationHelper.geocodeAddress(ctx, targetAddr) { lat, lng ->
                if (s.address == targetAddr && !s.isDirectGps && lat != null && lng != null) {
                    s.customerLat = lat
                    s.customerLng = lng
                }
            }
        }
    }
    val travel = s.travelFee()
    val rain = s.rainFee()
    val night = s.nightFee()
    val estimate = travel + rain + night

    Page {
        TopBar("Xác nhận yêu cầu", onBack = { nav.back() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MotoCard {
                SummaryRow(if (s.isRescue) R.drawable.ic_siren else R.drawable.ic_wrench,
                    if (s.isRescue) "Sự cố" else "Dịch vụ", s.service,
                    "${s.vehicleType} · ${s.vehicleModel}" + if (s.plate.isNotBlank()) " · ${s.plate}" else "")
                HorizontalDivider(color = Line)
                SummaryRow(R.drawable.ic_pin, "Vị trí", s.address, s.note.ifBlank { null })
                HorizontalDivider(color = Line)
                SummaryRow(R.drawable.ic_phone, "Liên hệ", s.userName, s.contactPhone.ifBlank { s.phone }.ifBlank { null })
                HorizontalDivider(color = Line)
                SummaryRow(R.drawable.ic_clock, "Thời gian", if (s.scheduleNow) "Ngay bây giờ" else "09:00 sáng mai", null)
            }

            MotoCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Chi phí tạm tính", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                    Text(
                        "Làm mới giá",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Brand,
                        modifier = Modifier.clickable {
                            RemoteConfigRepo.refresh { ok ->
                                toast(ctx, if (ok) "Đã cập nhật bảng giá mới nhất" else "Dùng bảng giá hiện tại")
                            }
                        }
                    )
                }
                KeyValue("Phí di chuyển (${s.estimatedDistanceKm()} km × ${s.pricePerKm().vnd()})", travel.vnd())
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Phụ phí thời tiết", fontSize = 14.sp, color = Ink2)
                    Spacer(Modifier.width(8.dp))
                    if (s.isRaining) Pill("Đang mưa", BlueSoft, Blue)
                    Spacer(Modifier.weight(1f))
                    Text(rain.vnd(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                }
                KeyValue("Phụ phí ban đêm (22h – 6h)", night.vnd())
                KeyValue("Tiền công & phụ tùng", "Báo giá sau khi kiểm tra", valueColor = Ink3)
                HorizontalDivider(color = Line)
                KeyValue("Tạm tính", estimate.vnd(), big = true)
            }

            NoteBox("Bạn chỉ thanh toán tiền sửa sau khi đồng ý với báo giá của thợ. Giá được MotoCare kiểm soát.")

            MotoCard(onClick = { s.payMethod = if (s.payMethod == 0) 1 else 0 }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBox(if (s.payMethod == 0) R.drawable.ic_cash else R.drawable.ic_card, GreenSoft, Green)
                    Column(Modifier.weight(1f)) {
                        Text("Thanh toán", fontSize = 12.sp, color = Ink3)
                        Text(if (s.payMethod == 0) "Tiền mặt" else "Chuyển khoản", fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold, color = Ink)
                    }
                    Text("Đổi", color = Brand, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
        BottomBar {
            PrimaryButton(
                text = if (s.isRescue) "Gửi yêu cầu cứu hộ" else "Đặt dịch vụ",
                color = if (s.isRescue) Red else Brand,
                onClick = {
                    s.createOrder()
                    nav.resetTo(Screen.Main, Screen.Searching)
                }
            )
        }
    }
}

@Composable
private fun SummaryRow(icon: Int, label: String, value: String, sub: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBox(icon, Bg, Ink2, size = 36.dp, iconSize = 18.dp, radius = 10.dp)
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 12.sp, color = Ink3)
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            if (sub != null) Text(sub, fontSize = 13.sp, color = Ink2)
        }
    }
}

// ============================================================
// 4. ĐANG TÌM THỢ  /  KHÔNG TÌM THẤY THỢ
// ============================================================

@Composable
fun SearchingScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val order = AppState.activeOrder
    var showCancel by remember { mutableStateOf(false) }

    // Lắng nghe realtime từ Firestore: tự chuyển màn ngay khi thợ trên MotoDrive nhận đơn
    LaunchedEffect(order?.status, AppState.ratingOrder?.id) {
        when (order?.status) {
            OrderStatus.ON_THE_WAY -> nav.replace(Screen.Tracking)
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
                else nav.home(1)
            }
            OrderStatus.SEARCHING -> Unit
        }
    }

    Box(Modifier.fillMaxSize().background(MapBg)) {
        FakeMap(Modifier.fillMaxSize(), MapMode.SEARCH)

        Box(Modifier.statusBarsPadding().padding(16.dp)) {
            IconCircle(R.drawable.ic_back, White, Ink, size = 44.dp, onClick = { nav.home() })
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(White)
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Đang tìm thợ gần bạn…", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(
                "Yêu cầu đã được gửi trực tiếp lên hệ thống MotoDrive. Màn hình sẽ tự chuyển ngay khi có thợ nhận đơn.",
                fontSize = 14.sp, color = Ink2, textAlign = TextAlign.Center
            )
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = Brand, trackColor = BrandSoft
            )
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Bg).padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Mã đơn", fontSize = 13.sp, color = Ink3)
                Text(order?.id ?: "—", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order?.service ?: "", fontSize = 13.sp, color = Ink2)
                Text("Tạm tính ${((order?.travelFee ?: 0) + (order?.surcharge ?: 0)).vnd()}", fontSize = 13.sp, color = Ink2)
            }
            SecondaryButton("Hủy yêu cầu", onClick = { showCancel = true }, textColor = Red)
        }
    }

    if (showCancel) {
        CancelDialog(
            onDismiss = { showCancel = false },
            onConfirm = { reason ->
                AppState.cancelOrder(reason)
                nav.home(1)
            }
        )
    }
}

@Composable
fun NotFoundScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    var radius by remember { mutableIntStateOf(5) }

    Page(bg = White) {
        TopBar("Không tìm thấy thợ", onBack = { nav.home() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.size(120.dp).clip(CircleShape).background(BrandSoft), contentAlignment = Alignment.Center) {
                Ic(R.drawable.ic_search, Brand, 52.dp)
            }
            Text("Chưa có thợ nhận đơn", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(
                "Hiện các thợ trong bán kính $radius km đều đang bận. Bạn có thể mở rộng khu vực tìm hoặc gọi tổng đài để được hỗ trợ.",
                fontSize = 14.sp, color = Ink2, textAlign = TextAlign.Center, lineHeight = 20.sp
            )
            MotoCard(modifier = Modifier.border(1.dp, Line, RoundedCornerShape(16.dp)), onClick = {
                radius = if (radius < 10) 10 else 15
                toast(ctx, "Đã mở rộng bán kính lên $radius km")
            }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBox(R.drawable.ic_route, BrandSoft, Brand)
                    Column(Modifier.weight(1f)) {
                        Text("Mở rộng khu vực tìm", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("Hiện tại: $radius km · Phí di chuyển có thể tăng", fontSize = 13.sp, color = Ink3)
                    }
                    Ic(R.drawable.ic_chevron_right, Ink3, 18.dp)
                }
            }
            MotoCard(modifier = Modifier.border(1.dp, Line, RoundedCornerShape(16.dp)), onClick = { dial(ctx, "19006868") }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBox(R.drawable.ic_headset, GreenSoft, Green)
                    Column(Modifier.weight(1f)) {
                        Text("Gọi tổng đài 1900 6868", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("Nhân viên sẽ điều phối thợ cho bạn", fontSize = 13.sp, color = Ink3)
                    }
                    Ic(R.drawable.ic_chevron_right, Ink3, 18.dp)
                }
            }
        }
        BottomBar {
            PrimaryButton("Thử tìm lại", onClick = { nav.replace(Screen.Searching) })
            SecondaryButton("Hủy yêu cầu", onClick = {
                AppState.cancelOrder()
                nav.home(1)
            }, textColor = Red)
        }
    }
}

/** Hộp thoại xác nhận hủy đơn – dùng chung cho nhiều màn */
@Composable
fun CancelDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val reasons = listOf("Tôi đã tự sửa được xe", "Thợ đến quá lâu", "Tôi đặt nhầm dịch vụ", "Lý do khác")
    var reason by remember { mutableStateOf(reasons[0]) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text("Hủy yêu cầu?", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Chọn lý do hủy:", fontSize = 14.sp, color = Ink2)
                Spacer(Modifier.height(8.dp))
                reasons.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().clickable { reason = r },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = reason == r, onClick = { reason = r },
                            colors = RadioButtonDefaults.colors(selectedColor = Brand))
                        Text(r, fontSize = 14.sp, color = Ink)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason) }) { Text("Hủy đơn", color = Red, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Không", color = Ink2) }
        }
    )
}