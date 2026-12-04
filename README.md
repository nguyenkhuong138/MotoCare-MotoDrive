# MotoCare – MotoDrive

Hệ thống ứng dụng Android sửa chữa và cứu hộ xe máy đồng bộ hai chiều theo thời gian thực trên nền tảng **Firebase** — Đồ án môn học **Lập trình Thiết bị Di động**, **Trường Đại học Giao thông Vận tải TP. Hồ Chí Minh (UTH)** (Viện Công nghệ Thông tin và Điện, điện tử).

## Nhóm sinh viên thực hiện
| STT | Họ và tên | MSSV |
|---|---|---|
| 1 | Nguyễn Trọng Danh | `089206020454` |
| 2 | Nguyễn Hoàng Nhật Khương | `075205023708` |
| 3 | Dương Đức Mạnh | `080206008045` |

---

## Cấu trúc Repository

```text
MotoCare-MotoDrive/
├── MotoCare/              # Ứng dụng Android cho Khách hàng (com.example.motocare)
├── MotoDrive/             # Ứng dụng Android cho Thợ sửa xe / Cứu hộ (com.example.motordrive)
│   ├── SPEC.md            # Đặc tả kỹ thuật V1
│   ├── tasks/             # Kế hoạch & danh sách tác vụ triển khai
│   └── docs/report/
│       ├── BAO_CAO_DO_AN_MOTOCARE_MOTODRIVE_UTH.docx   # Báo cáo Word chuẩn định dạng UTH
│       └── BAO_CAO_MOTODRIVE_MOTOCARE.md               # Báo cáo Markdown + Kịch bản demo & Slide
├── firestore.rules        # Quy tắc bảo mật Cloud Firestore cho project motodrive-784f4
└── README.md
```

---

## Công nghệ sử dụng
- **Ngôn ngữ & UI:** Kotlin `2.2.10`, Jetpack Compose (BOM `2026.02.01`), Material Design 3, Android Gradle Plugin `9.4.1`, `minSdk = 26`, `compileSdk = 37`.
- **Firebase Suite (Project `motodrive-784f4` — gói Spark miễn phí):**
  - **Firebase Authentication:** Đăng ký, Đăng nhập Email/Mật khẩu, Quên mật khẩu, quản lý phiên.
  - **Cloud Firestore:** Đồng bộ đơn hàng hai chiều realtime (`addSnapshotListener`), chống 2 thợ nhận trùng đơn bằng **Atomic Transaction (`runTransaction`)**, Chat realtime 2 chiều (chữ + ảnh nén Base64), Báo giá đa phiên bản, Báo cáo sự cố/khiếu nại (`reports`).
  - **Firebase Remote Config:** Cấu hình động từ xa 7 tham số (`price_per_km`, `rain_fee`, `night_fee`, `is_raining_mode`, `order_accept_timeout_sec`, `platform_fee_percent`, `announcement_banner`) cập nhật realtime không cần cài lại APK.
  - **Firebase Cloud Messaging (FCM) & Thông báo Android:** Nhận thông báo đẩy từ Firebase Console (*Messaging → New campaign*), lưu `fcmToken` vào `device_tokens/{uid}`, và phát thông báo hệ thống tức thì khi có đơn mới / báo giá / thanh toán.
- **Định vị & Bản đồ:** `play-services-location`, Android `LocationManager` + `Geocoder` tiếng Việt, mở chỉ đường trực tiếp qua Google Maps Intent.
- **Kiểm thử tự động:** JUnit 4 (`18/18` unit tests pass: 13 tests `MotoDrive` + 5 tests `MotoCare`).

---

## Luồng nghiệp vụ đồng bộ 2 chiều
1. Khách hàng mở **MotoCare** → định vị GPS → đặt cứu hộ/sửa xe → đơn đẩy realtime lên Firestore (`SEARCHING`).
2. Thợ mở **MotoDrive** (đã xác minh `APPROVED` + bật quyền GPS + bật *Sẵn sàng nhận đơn*) → thấy đơn kèm bộ đếm ngược → bấm **Nhận đơn** (Transaction nguyên tử) → `MotoCare` tự chuyển sang *Thợ đang đến* (`ON_THE_WAY`).
3. Hai bên có thể **Chat realtime (chữ + ảnh)**, **Gọi điện**, và thợ bấm **Chỉ đường** mở Google Maps theo tọa độ GPS khách.
4. Thợ bấm **Đã tới & Lập báo giá** (thêm/xóa hạng mục tiền công & phụ tùng) → `MotoCare` nhận báo giá realtime; khách có thể **Đồng ý sửa** (`REPAIRING`), **Sửa giá** (`quoteStatus = REJECTED` để thợ chỉnh và gửi lại phiên bản mới), hoặc **Từ chối & Hủy đơn**.
5. Thợ bấm **Đã sửa xong** (`WAIT_PAY`) → khách chọn Tiền mặt/Chuyển khoản và báo thanh toán (`PENDING_VERIFY`) → thợ xác nhận đã thu tiền (`PAID` → `DONE`) → khách đánh giá 5 sao, tab **Thu nhập** của thợ tự cộng doanh thu, trừ % phí nền tảng và cập nhật biểu đồ Tuần/Tháng.

---

## Hướng dẫn cài đặt & chạy kiểm thử

### 1. Cấu hình Firebase Console (`motodrive-784f4`)
- **Authentication → Sign-in method:** Bật **Email/Password**.
- **Authentication → Settings → User actions:** Tích bật **`Enable create (sign-up)`** → **Save**.
- **Firestore Database → Rules:** Dán nội dung file `firestore.rules` ở thư mục gốc → **Publish**.
- **Remote Config:** Tạo 7 tham số (`price_per_km`, `rain_fee`, `night_fee`, `is_raining_mode`, `order_accept_timeout_sec`, `platform_fee_percent`, `announcement_banner`) → **Publish changes**.

### 2. Chạy Unit Test & Build Debug APK (Windows PowerShell)
```powershell
# Kiểm thử và build MotoDrive
Set-Location .\MotoDrive
.\gradlew.bat testDebugUnitTest assembleDebug

# Kiểm thử và build MotoCare
Set-Location ..\MotoCare
.\gradlew.bat testDebugUnitTest assembleDebug
```
Mở riêng từng thư mục `MotoCare` và `MotoDrive` trong Android Studio để chạy trên 2 thiết bị thật (hoặc 2 Emulator).
