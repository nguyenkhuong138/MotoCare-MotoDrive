package com.example.motordrive.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motordrive.data.AuthRepo
import com.example.motordrive.ui.theme.*

@Composable
fun AuthScreen(onLoginSuccess: () -> Unit) {
    var isRegister by remember { mutableStateOf(false) }
    var showForgot by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("Quận 7, TP.HCM") }
    var vehicle by remember { mutableStateOf("Honda Wave") }

    val availableServices = listOf("Cứu hộ", "Vá lốp", "Bugi", "Ắc quy", "Thay nhớt", "Sửa điện")
    val selectedServices = remember { mutableStateListOf("Cứu hộ", "Vá lốp") }
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(76.dp).clip(CircleShape).background(Orange),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.TwoWheeler, null, tint = Color.White, modifier = Modifier.size(42.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("MotoDrive", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Text(
            if (isRegister) "Đăng ký hồ sơ thợ sửa xe & cứu hộ" else "Ứng dụng dành cho thợ sửa xe & cứu hộ",
            color = TextGray,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(24.dp))

        if (isRegister) {
            OutlinedTextField(
                name, { name = it }, label = { Text("Họ và tên thợ *") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                phone, { phone = it }, label = { Text("Số điện thoại *") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
        }

        OutlinedTextField(
            email, { email = it }, label = { Text("Email *") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            password, { password = it }, label = { Text("Mật khẩu (tối thiểu 6 ký tự) *") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        if (isRegister) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                area, { area = it }, label = { Text("Khu vực hoạt động") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                vehicle, { vehicle = it }, label = { Text("Phương tiện cứu hộ / sửa lưu động") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text("Dịch vụ đảm nhận", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.align(Alignment.Start))
            Spacer(Modifier.height(6.dp))
            availableServices.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { svc ->
                        val chosen = svc in selectedServices
                        FilterChip(
                            selected = chosen,
                            onClick = { if (chosen) selectedServices.remove(svc) else selectedServices.add(svc) },
                            label = { Text(svc, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (!isRegister) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
                Text(
                    "Quên mật khẩu?",
                    color = Blue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showForgot = true }
                )
            }
        }

        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = Red, fontSize = 13.sp)
        }
        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                val e = email.trim()
                if (e.isBlank() || password.length < 6) {
                    error = "Vui lòng nhập email hợp lệ và mật khẩu tối thiểu 6 ký tự"
                    return@Button
                }
                if (isRegister && (name.isBlank() || phone.isBlank())) {
                    error = "Vui lòng nhập đầy đủ họ tên và số điện thoại"
                    return@Button
                }
                loading = true
                error = null
                if (isRegister) {
                    AuthRepo.register(
                        email = e,
                        password = password,
                        name = name,
                        phone = phone,
                        area = area,
                        services = selectedServices.toList(),
                        vehicle = vehicle,
                        onSuccess = {
                            loading = false
                            Toast.makeText(context, "Đăng ký thành công! Hồ sơ đang chờ duyệt.", Toast.LENGTH_LONG).show()
                            onLoginSuccess()
                        },
                        onError = { msg ->
                            loading = false
                            error = msg
                        }
                    )
                } else {
                    AuthRepo.signIn(
                        email = e,
                        password = password,
                        onSuccess = {
                            loading = false
                            onLoginSuccess()
                        },
                        onError = { msg ->
                            loading = false
                            error = msg
                        }
                    )
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Orange)
        ) {
            Text(
                when {
                    loading && isRegister -> "Đang tạo hồ sơ..."
                    loading -> "Đang đăng nhập..."
                    isRegister -> "Đăng ký tài khoản thợ"
                    else -> "Đăng nhập"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(Modifier.height(14.dp))
        TextButton(onClick = { isRegister = !isRegister; error = null }) {
            Text(
                if (isRegister) "Đã có tài khoản thợ? Đăng nhập ngay" else "Chưa có tài khoản? Đăng ký làm thợ MotoDrive",
                color = Blue,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    if (showForgot) {
        var resetEmail by remember { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = { showForgot = false },
            title = { Text("Quên mật khẩu", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Email đã đăng ký") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    AuthRepo.resetPassword(resetEmail) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        showForgot = false
                    }
                }) { Text("Gửi link đặt lại", color = Blue, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showForgot = false }) { Text("Đóng") }
            }
        )
    }
}
