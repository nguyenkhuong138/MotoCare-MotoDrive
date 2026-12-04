package com.example.motocare.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motocare.R
import com.example.motocare.data.AppState
import com.example.motocare.data.FirebaseRepo
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.example.motocare.navigation.LocalNav
import com.example.motocare.navigation.Screen
import com.example.motocare.ui.components.*
import com.example.motocare.ui.theme.*
import kotlinx.coroutines.delay

// ============ 01. Splash ============
@Composable
fun SplashScreen() {
    val nav = LocalNav.current
    LaunchedEffect(Unit) {
        delay(2000)
        if (FirebaseRepo.isLoggedIn()) {
            // Đã đăng nhập từ lần trước -> vào thẳng trang chủ
            FirebaseRepo.onLoggedIn()
            nav.home(0)
        } else {
            nav.replace(Screen.Permission)
        }
    }
    Box(Modifier.fillMaxSize().background(Brand)) {
        // Hình tròn trang trí
        Box(Modifier.offset((-120).dp, (-80).dp).size(320.dp).clip(CircleShape).background(White.copy(alpha = .10f)))
        Box(Modifier.align(Alignment.BottomEnd).offset(140.dp, 80.dp).size(360.dp).clip(CircleShape).background(White.copy(alpha = .08f)))

        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(104.dp).clip(RoundedCornerShape(30.dp)).background(White),
                contentAlignment = Alignment.Center
            ) { Ic(R.drawable.ic_moto, Brand, 56.dp) }
            Spacer(Modifier.height(20.dp))
            Text("MotoCare", color = White, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text("Cứu hộ xe máy – có mặt trong tích tắc", color = White.copy(alpha = .9f), fontSize = 15.sp)
        }
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(12.dp))
            Text("Phiên bản 1.0.0", color = White.copy(alpha = .7f), fontSize = 12.sp)
        }
    }
}

// ============ 02. Cấp quyền ============
@Composable
fun PermissionScreen() {
    val nav = LocalNav.current
    // Xin quyền vị trí thật của Android, xong thì sang màn đăng nhập
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { nav.replace(Screen.Login) }
    var location by remember { mutableStateOf(true) }
    var notify by remember { mutableStateOf(true) }

    Page(White) {
        Column(
            Modifier.weight(1f).statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Box(Modifier.size(200.dp).clip(CircleShape).background(BrandSoft), contentAlignment = Alignment.Center) {
                Box(Modifier.size(132.dp).clip(CircleShape).background(Brand.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                    IconCircle(R.drawable.ic_pin, Brand, White, size = 80.dp, iconSize = 40.dp)
                }
            }
            Text("Cho phép MotoCare truy cập vị trí", fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(
                "Để tìm thợ gần bạn nhất, tính phí di chuyển và theo dõi hành trình thợ đến nơi xe bị hỏng.",
                fontSize = 15.sp, color = Ink2, textAlign = TextAlign.Center, lineHeight = 22.sp
            )
            PermissionRow(R.drawable.ic_pin, "Vị trí", "Dùng khi đang mở ứng dụng", location) { location = it }
            PermissionRow(R.drawable.ic_bell, "Thông báo", "Thợ nhận đơn, báo giá mới", notify) { notify = it }
        }
        BottomBar(showLine = false) {
            PrimaryButton("Cho phép", onClick = {
                if (location) permissionLauncher.launch(LocationHelper.PERMISSIONS) else nav.replace(Screen.Login)
            })
            SecondaryButton("Để sau", onClick = { nav.replace(Screen.Login) })
        }
    }
}

@Composable
private fun PermissionRow(icon: Int, title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Bg).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IconCircle(icon, White, Brand, size = 44.dp, iconSize = 22.dp)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, fontSize = 13.sp, color = Ink3)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Brand, checkedThumbColor = White)
        )
    }
}

// ============ 03. Đăng nhập (email + mật khẩu, Firebase) ============
@Composable
fun LoginScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    var isRegister by remember { mutableStateOf(false) }   // false = Đăng nhập, true = Đăng ký
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    val emailOk = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val valid = emailOk && password.length >= 6 && (!isRegister || name.isNotBlank()) && !loading

    Page(White) {
        Column(
            Modifier.weight(1f).statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconBox(R.drawable.ic_moto, Brand, White, size = 40.dp, iconSize = 24.dp)
                Text("MotoCare", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isRegister) "Tạo tài khoản" else "Đăng nhập", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (isRegister) "Điền thông tin để tạo tài khoản MotoCare mới."
                    else "Đăng nhập bằng email và mật khẩu của bạn.",
                    fontSize = 15.sp, color = Ink2, lineHeight = 22.sp
                )
            }

            // Tab chuyển Đăng nhập / Đăng ký
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Bg).padding(4.dp)
            ) {
                listOf(false to "Đăng nhập", true to "Đăng ký").forEach { (reg, label) ->
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (isRegister == reg) White else Bg)
                            .clickable { isRegister = reg }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label, fontSize = 14.sp,
                            fontWeight = if (isRegister == reg) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isRegister == reg) Ink else Ink3
                        )
                    }
                }
            }

            if (isRegister) {
                LabeledField("Họ và tên", name, { name = it }, "VD: Nguyễn Minh Anh")
            }
            LabeledField("Email", email, { email = it.trim() }, "ban@gmail.com", keyboardType = KeyboardType.Email)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Mật khẩu", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink2)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = { Text("Ít nhất 6 ký tự", color = Ink3) },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        Text(
                            if (showPass) "Ẩn" else "Hiện", color = Brand, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 12.dp).clickable { showPass = !showPass }
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!isRegister) {
                Text(
                    "Quên mật khẩu?", color = Brand, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.End).clickable {
                        if (!emailOk) toast(ctx, "Nhập email trước để đặt lại mật khẩu")
                        else FirebaseRepo.resetPassword(email) { msg -> toast(ctx, msg) }
                    }
                )
            }
            NoteBox("Tài khoản được quản lý bằng Firebase Authentication.")
        }
        BottomBar(showLine = false) {
            PrimaryButton(
                text = when {
                    loading -> "Đang xử lý…"
                    isRegister -> "Tạo tài khoản"
                    else -> "Đăng nhập"
                },
                enabled = valid,
                onClick = {
                    loading = true
                    val onError: (String) -> Unit = { msg ->
                        loading = false
                        toast(ctx, msg)
                    }
                    if (isRegister) {
                        AppState.userName = name.trim()
                        FirebaseRepo.registerEmail(email, password, onSuccess = { nav.home(0) }, onError = onError)
                    } else {
                        FirebaseRepo.signInEmail(email, password, onSuccess = { nav.home(0) }, onError = onError)
                    }
                }
            )
        }
    }
}

// ============ 04. OTP ============
@Composable
fun OtpScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    var otp by remember { mutableStateOf("") }
    var seconds by remember { mutableIntStateOf(60) }
    var checking by remember { mutableStateOf(false) }

    // Đếm ngược để gửi lại mã
    LaunchedEffect(seconds) {
        if (seconds > 0) {
            delay(1000)
            seconds--
        }
    }

    Page(White) {
        TopBar("Xác thực OTP", onBack = { nav.back() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Nhập mã xác thực", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                val info = buildAnnotatedString {
                    append("Mã gồm 6 số đã được gửi tới ")
                    withStyle(SpanStyle(color = Ink, fontWeight = FontWeight.SemiBold)) { append("+84 ${AppState.phone}") }
                }
                Text(info, fontSize = 15.sp, color = Ink2, lineHeight = 22.sp)
                Text(
                    "Đổi số điện thoại", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Brand,
                    modifier = Modifier.clickable { nav.back() }
                )
            }

            // 6 ô OTP: dùng một BasicTextField ẩn, vẽ 6 ô bên trong
            BasicTextField(
                value = otp,
                onValueChange = { s -> if (s.length <= 6 && s.all { it.isDigit() }) otp = s },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(6) { i ->
                            val ch = otp.getOrNull(i)
                            val active = i == otp.length
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (ch != null) BrandSoft else Bg)
                                    .border(
                                        if (active) 2.dp else 1.dp,
                                        if (active) Brand else if (ch != null) BrandSoft else Line,
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(ch?.toString() ?: "", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text("Không nhận được mã? ", fontSize = 14.sp, color = Ink3)
                if (seconds > 0) {
                    Text("Gửi lại sau 00:%02d".format(seconds), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    Text(
                        "Gửi lại mã", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Brand,
                        modifier = Modifier.clickable {
                            val activity = ctx.findActivity() ?: return@clickable
                            seconds = 60
                            FirebaseRepo.sendOtp(
                                activity = activity,
                                phone = AppState.phone,
                                resend = true,
                                onCodeSent = { toast(ctx, "Đã gửi lại mã OTP") },
                                onAutoVerified = { nav.home(0) },
                                onError = { msg -> toast(ctx, msg) }
                            )
                        }
                    )
                }
            }
            NoteBox("Đang dùng số test của Firebase: nhập đúng mã test bạn đã khai báo trong Firebase Console.", R.drawable.ic_info)
        }
        BottomBar(showLine = false) {
            PrimaryButton(
                if (checking) "Đang kiểm tra…" else "Xác nhận",
                enabled = otp.length == 6 && !checking,
                onClick = {
                    checking = true
                    FirebaseRepo.verifyOtp(
                        code = otp,
                        onSuccess = { nav.home(0) },
                        onError = { msg ->
                            checking = false
                            toast(ctx, msg)
                        }
                    )
                }
            )
        }
    }
}

/** Lấy Activity từ Context của Compose (Firebase cần Activity để gửi OTP) */
private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}