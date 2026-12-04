package com.example.motordrive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motordrive.data.AuthRepo
import com.example.motordrive.data.NotificationHelper
import com.example.motordrive.ui.components.IconBox
import com.example.motordrive.ui.theme.*

/**
 * Màn hình Tài khoản MotoDrive — giữ menu đơn giản theo đúng yêu cầu:
 * KHÔNG có Hub, Điểm đến của tôi, Điểm vi phạm, Cấp độ.
 */
@Composable
fun AccountScreen(onLogout: () -> Unit) {
    val profile = AuthRepo.profile
    var showEditProfile by remember { mutableStateOf(false) }
    var showServicesDialog by remember { mutableStateOf(false) }
    var showVerifyDialog by remember { mutableStateOf(false) }

    val (badgeBg, badgeFg) = when (profile.verificationStatus) {
        "APPROVED" -> GreenLight to Green
        "REJECTED" -> RedLight to Red
        else -> OrangeLight to Orange
    }

    Column(Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth().background(Color.White).padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(72.dp).clip(CircleShape).background(OrangeLight), contentAlignment = Alignment.Center) {
                Text(AuthRepo.initials(profile.name), color = Orange, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text(profile.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                listOf(profile.phone, profile.email).filter { it.isNotBlank() }.joinToString(" • "),
                color = TextGray,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(badgeBg)
                    .clickable { showVerifyDialog = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.VerifiedUser, null, tint = badgeFg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(AuthRepo.verificationLabel(profile.verificationStatus), color = badgeFg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(16.dp))

        AccountSection("Thông tin thợ") {
            AccountMenuRow(Icons.Outlined.Person, "Hồ sơ cá nhân", "${profile.area} · ${profile.vehicle}") {
                showEditProfile = true
            }
            HorizontalDivider(color = Divider)
            AccountMenuRow(Icons.Filled.TwoWheeler, "Dịch vụ của tôi", profile.services.joinToString(" • ")) {
                showServicesDialog = true
            }
            HorizontalDivider(color = Divider)
            AccountMenuRow(
                Icons.Outlined.VerifiedUser,
                "Giấy tờ xác minh",
                AuthRepo.verificationLabel(profile.verificationStatus)
            ) {
                showVerifyDialog = true
            }
        }

        Spacer(Modifier.height(16.dp))

        AccountSection("Cài đặt") {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBox(Icons.Outlined.Notifications, Blue, BlueLight)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Thông báo đơn mới", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Âm thanh và rung khi có đơn mới", color = TextGray, fontSize = 12.sp)
                }
                Switch(
                    checked = NotificationHelper.enabled,
                    onCheckedChange = { NotificationHelper.enabled = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = Blue)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onLogout,
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RedLight, contentColor = Red)
        ) { Text("Đăng xuất", fontWeight = FontWeight.Bold, fontSize = 16.sp) }

        Text(
            "MotoDrive phiên bản 1.0.0 · Mã thợ #${profile.techId}",
            color = TextGray,
            fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            textAlign = TextAlign.Center
        )
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(profile.name) }
        var phone by remember { mutableStateOf(profile.phone) }
        var area by remember { mutableStateOf(profile.area) }
        var vehicle by remember { mutableStateOf(profile.vehicle) }
        var exp by remember { mutableStateOf(profile.experience) }

        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Chỉnh sửa hồ sơ thợ", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Họ tên") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Số điện thoại") }, singleLine = true)
                    OutlinedTextField(area, { area = it }, label = { Text("Khu vực hoạt động") }, singleLine = true)
                    OutlinedTextField(vehicle, { vehicle = it }, label = { Text("Phương tiện") }, singleLine = true)
                    OutlinedTextField(exp, { exp = it }, label = { Text("Kinh nghiệm") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    AuthRepo.updateProfile(name, phone, area, vehicle, exp, profile.services)
                    showEditProfile = false
                }) { Text("Lưu", color = Blue, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Đóng") }
            }
        )
    }

    if (showServicesDialog) {
        val allServices = listOf("Cứu hộ", "Vá lốp", "Bugi", "Ắc quy", "Thay nhớt", "Sửa điện", "Kéo xe")
        val chosen = remember { mutableStateListOf<String>().apply { addAll(profile.services) } }
        AlertDialog(
            onDismissRequest = { showServicesDialog = false },
            title = { Text("Dịch vụ của tôi", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    allServices.forEach { svc ->
                        val checked = svc in chosen
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                if (checked) chosen.remove(svc) else chosen.add(svc)
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = {
                                if (it && svc !in chosen) chosen.add(svc) else chosen.remove(svc)
                            })
                            Text(svc, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    AuthRepo.updateProfile(
                        profile.name, profile.phone, profile.area, profile.vehicle, profile.experience,
                        chosen.toList()
                    )
                    showServicesDialog = false
                }) { Text("Lưu dịch vụ", color = Blue, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showServicesDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showVerifyDialog) {
        AlertDialog(
            onDismissRequest = { showVerifyDialog = false },
            title = { Text("Giấy tờ xác minh hồ sơ", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Trạng thái hiện tại: ${AuthRepo.verificationLabel(profile.verificationStatus)}", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Quy định: Chỉ thợ có hồ sơ Đã xác minh (APPROVED) và bật quyền GPS mới được bật nhận đơn.",
                        fontSize = 12.sp,
                        color = TextGray
                    )
                    HorizontalDivider(color = Divider)
                    Text("Chuyển trạng thái nhanh (kiểm thử demo):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Blue)
                    listOf(
                        "APPROVED" to "Đã duyệt (APPROVED)",
                        "PENDING" to "Chờ duyệt (PENDING – chặn nhận đơn)",
                        "REJECTED" to "Bị từ chối (REJECTED – chặn nhận đơn)"
                    ).forEach { (code, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                AuthRepo.setVerificationStatus(code)
                                showVerifyDialog = false
                            }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = profile.verificationStatus == code, onClick = {
                                AuthRepo.setVerificationStatus(code)
                                showVerifyDialog = false
                            })
                            Text(label, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVerifyDialog = false }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun AccountSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun AccountMenuRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(icon, Blue, BlueLight)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, color = TextGray, fontSize = 12.sp)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = TextDark)
    }
}
