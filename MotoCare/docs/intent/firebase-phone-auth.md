# Intent: Tích hợp Firebase Phone Auth (`+84`) cho MotoCare

- **Outcome:** Hoàn thiện cấu hình Gradle (`google-services`, `firebase-bom`, `firebase-auth`) và nối luồng **Phone OTP (`+84`)** thật vào `AuthScreens.kt` (gửi mã OTP, gửi lại mã, xác thực OTP, kiểm tra phiên đăng nhập ở `SplashScreen` và đăng xuất `FirebaseAuth.signOut()` ở `AccountTab`).
- **User:** Người dùng cuối mở app MotoCare để đăng nhập/đăng ký bằng số điện thoại.
- **Why now:** Project đã có sẵn `app/google-services.json` và khai báo thư viện trong `gradle/libs.versions.toml`, cần hoàn tất phần Auth trước rồi mới làm các dịch vụ Firebase khác.
- **Success:** Build Gradle thành công, xác thực được OTP 6 số qua Firebase Phone Auth (chạy được với số test trên Firebase Console hoặc SMS thật), xử lý loading/lỗi rõ ràng, tự giữ phiên đăng nhập và đăng xuất sạch.
- **Constraint:** Giữ nguyên giao diện hiện có của `LoginScreen` và `OtpScreen`; dùng file `app/google-services.json` hiện tại.
- **Out of scope:** Chưa tích hợp Cloud Firestore (lưu hồ sơ, đơn hàng, lịch sử), chưa làm chỉnh sửa hồ sơ/chat/thông báo, và chưa thêm đăng nhập Email hay Google.
