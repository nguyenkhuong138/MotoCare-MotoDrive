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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motocare.R
import com.example.motocare.data.AppState
import com.example.motocare.data.SavedAddress
import com.example.motocare.navigation.LocalNav
import com.example.motocare.ui.components.*
import com.example.motocare.ui.theme.*

// ============================================================
// 1. HỘP THOẠI SỬA HỒ SƠ (tên + số điện thoại)
// ============================================================

@Composable
fun ProfileDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(AppState.userName) }
    var phone by remember {
        mutableStateOf(if (AppState.phone.isBlank()) "" else "0" + AppState.phone.trimStart('0'))
    }
    val phoneOk = phone.isBlank() || (phone.length == 10 && phone.startsWith("0"))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text("Thông tin tài khoản", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledField("Họ và tên", name, { name = it }, "VD: Nguyễn Minh Anh")
                LabeledField(
                    "Số điện thoại", phone,
                    { s -> if (s.length <= 10 && s.all { it.isDigit() }) phone = s },
                    "09xx xxx xxx", keyboardType = KeyboardType.Phone
                )
                if (!phoneOk) Text("Số điện thoại gồm 10 số, bắt đầu bằng 0", color = Red, fontSize = 12.sp)
                Text("Email: ${AppState.email}", fontSize = 13.sp, color = Ink3)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && phoneOk,
                onClick = {
                    AppState.updateProfile(name, phone)
                    toast(ctx, "Đã lưu thông tin")
                    onDismiss()
                }
            ) { Text("Lưu", color = Brand, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy", color = Ink2) } }
    )
}

// ============================================================
// 2. ĐỊA CHỈ ĐÃ LƯU
// ============================================================

@Composable
fun AddressesScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    var editing by remember { mutableStateOf<SavedAddress?>(null) }   // địa chỉ đang sửa
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SavedAddress?>(null) }

    Page {
        TopBar("Địa chỉ đã lưu", onBack = { nav.back() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (AppState.savedAddresses.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(Modifier.size(96.dp).clip(CircleShape).background(BrandSoft), contentAlignment = Alignment.Center) {
                        Ic(R.drawable.ic_pin, Brand, 44.dp)
                    }
                    Text("Chưa có địa chỉ nào", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(
                        "Lưu địa chỉ nhà, công ty… để đặt thợ nhanh hơn.",
                        fontSize = 14.sp, color = Ink2, textAlign = TextAlign.Center
                    )
                }
            }

            AppState.savedAddresses.forEach { a ->
                val isDefault = a.id == AppState.defaultAddressId
                MotoCard(modifier = if (isDefault) Modifier.border(1.5.dp, Brand, RoundedCornerShape(16.dp)) else Modifier) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconBox(
                            when (a.label) {
                                "Nhà" -> R.drawable.ic_home
                                "Công ty" -> R.drawable.ic_badge
                                else -> R.drawable.ic_pin
                            },
                            BrandSoft, Brand
                        )
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(a.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                                if (isDefault) Pill("Mặc định", BrandSoft, Brand)
                            }
                            Text(a.address, fontSize = 14.sp, color = Ink2, lineHeight = 20.sp)
                            if (a.note.isNotBlank()) Text(a.note, fontSize = 12.sp, color = Ink3)
                        }
                    }
                    HorizontalDivider(color = Line)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!isDefault) {
                            Text("Đặt mặc định", color = Brand, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    AppState.setDefaultAddress(a.id)
                                    toast(ctx, "Đã đặt làm địa chỉ mặc định")
                                })
                        }
                        Spacer(Modifier.weight(1f))
                        Text("Sửa", color = Ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { editing = a })
                        Text("Xóa", color = Red, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { deleting = a })
                    }
                }
            }
        }
        BottomBar {
            PrimaryButton("+ Thêm địa chỉ mới", onClick = { adding = true })
        }
    }

    if (adding) {
        AddressDialog(null, onDismiss = { adding = false }) { label, addr, note ->
            AppState.addAddress(label, addr, note)
            adding = false
            toast(ctx, "Đã lưu địa chỉ")
        }
    }
    editing?.let { a ->
        AddressDialog(a, onDismiss = { editing = null }) { label, addr, note ->
            AppState.updateAddress(a.copy(label = label, address = addr, note = note))
            editing = null
            toast(ctx, "Đã cập nhật địa chỉ")
        }
    }
    deleting?.let { a ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = White,
            title = { Text("Xóa địa chỉ?", fontWeight = FontWeight.Bold) },
            text = { Text("${a.label}: ${a.address}", fontSize = 14.sp, color = Ink2) },
            confirmButton = {
                TextButton(onClick = {
                    AppState.removeAddress(a.id)
                    deleting = null
                }) { Text("Xóa", color = Red, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Hủy", color = Ink2) } }
        )
    }
}

/** Hộp thoại thêm / sửa địa chỉ. old = null là thêm mới */
@Composable
fun AddressDialog(
    old: SavedAddress?,
    onDismiss: () -> Unit,
    onSave: (label: String, address: String, note: String) -> Unit
) {
    val labels = listOf("Nhà", "Công ty", "Khác")
    var label by remember { mutableStateOf(old?.label ?: "Nhà") }
    var address by remember { mutableStateOf(old?.address ?: "") }
    var note by remember { mutableStateOf(old?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text(if (old == null) "Thêm địa chỉ" else "Sửa địa chỉ", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    labels.forEach { l -> Chip(l, label == l, onClick = { label = l }) }
                }
                LabeledField("Địa chỉ *", address, { address = it }, "Số nhà, đường, phường, quận", singleLine = false, minLines = 2)
                LabeledField("Ghi chú cho thợ", note, { note = it }, "VD: Hẻm nhỏ, gọi trước khi tới")
            }
        },
        confirmButton = {
            TextButton(enabled = address.isNotBlank(), onClick = { onSave(label, address, note) }) {
                Text("Lưu", color = Brand, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy", color = Ink2) } }
    )
}

// ============================================================
// 3. ĐIỀU KHOẢN & CHÍNH SÁCH
// ============================================================

@Composable
fun TermsScreen() {
    val nav = LocalNav.current
    var tab by remember { mutableIntStateOf(0) }

    val terms = listOf(
        "1. Phạm vi dịch vụ" to "MotoCare là nền tảng kết nối khách hàng với thợ sửa xe máy và cửa hàng sửa chữa. MotoCare hỗ trợ cứu hộ, sửa chữa, bảo dưỡng tận nơi nhưng không trực tiếp thực hiện việc sửa xe.",
        "2. Tài khoản" to "Bạn cần cung cấp thông tin chính xác (họ tên, số điện thoại, email). Bạn chịu trách nhiệm bảo mật mật khẩu và mọi hoạt động trên tài khoản của mình.",
        "3. Đặt dịch vụ & báo giá" to "Phí di chuyển được tính theo khoảng cách (10.000đ/km), có thể cộng phụ phí khi trời mưa (10.000đ) hoặc ban đêm 22h–6h (15.000đ). Thợ phải gửi báo giá và chỉ được sửa sau khi bạn đồng ý.",
        "4. Hủy đơn" to "Bạn có thể hủy miễn phí khi chưa có thợ nhận đơn. Nếu thợ đã đến nơi và bạn từ chối báo giá, bạn chỉ trả phí di chuyển.",
        "5. Thanh toán" to "Thanh toán bằng tiền mặt hoặc chuyển khoản cho thợ sau khi hoàn tất. Không trả thêm bất kỳ khoản nào ngoài báo giá đã xác nhận.",
        "6. Khiếu nại" to "Nếu chi phí không đúng báo giá hoặc chất lượng không đảm bảo, bạn gửi khiếu nại trong mục Hỗ trợ trong vòng 7 ngày. MotoCare phản hồi trong 24 giờ.",
        "7. Hành vi bị cấm" to "Không đặt đơn giả, không quấy rối thợ, không cung cấp thông tin sai sự thật. MotoCare có quyền khóa tài khoản vi phạm."
    )
    val privacy = listOf(
        "1. Thông tin thu thập" to "Họ tên, số điện thoại, email, địa chỉ đã lưu, vị trí khi đặt dịch vụ, lịch sử đơn hàng và đánh giá.",
        "2. Mục đích sử dụng" to "Tìm thợ gần bạn, tính phí di chuyển, liên hệ giữa bạn và thợ, hỗ trợ khiếu nại và cải thiện chất lượng dịch vụ.",
        "3. Chia sẻ thông tin" to "Thợ nhận đơn chỉ thấy tên, số điện thoại và địa chỉ của đơn đó. MotoCare không bán thông tin cá nhân cho bên thứ ba.",
        "4. Vị trí" to "Ứng dụng chỉ dùng vị trí khi bạn đang mở app để đặt dịch vụ. Bạn có thể tắt quyền vị trí trong cài đặt điện thoại.",
        "5. Lưu trữ & bảo mật" to "Dữ liệu được lưu trên Firebase (Google Cloud) và chỉ chính chủ tài khoản đọc được thông tin, đơn hàng của mình.",
        "6. Quyền của bạn" to "Bạn có thể xem, sửa thông tin tài khoản, xóa địa chỉ đã lưu hoặc gửi yêu cầu xóa tài khoản trong mục Tài khoản."
    )

    Page {
        TopBar("Điều khoản & chính sách", onBack = { nav.back() })
        Row(
            Modifier.fillMaxWidth().background(White).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Chip("Điều khoản sử dụng", tab == 0, onClick = { tab = 0 }, dark = true)
            Chip("Chính sách bảo mật", tab == 1, onClick = { tab = 1 }, dark = true)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Cập nhật lần cuối: 25/11/2026", fontSize = 12.sp, color = Ink3)
            (if (tab == 0) terms else privacy).forEach { (title, body) ->
                MotoCard(spacing = 6.dp) {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(body, fontSize = 14.sp, color = Ink2, lineHeight = 21.sp)
                }
            }
            Text(
                "Mọi thắc mắc vui lòng liên hệ tổng đài 1900 6868 hoặc mục Hỗ trợ trong ứng dụng.",
                fontSize = 13.sp, color = Ink3, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}