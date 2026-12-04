<div align="center">

# MotoCare – MotoDrive

**Hệ thống ứng dụng Android sửa chữa và cứu hộ xe máy đồng bộ hai chiều thời gian thực trên nền tảng Firebase**

![Status](https://img.shields.io/badge/status-active-brightgreen)
![Platform](https://img.shields.io/badge/platform-Android%20(minSdk%2026)-3DDC84)
![Tech](https://img.shields.io/badge/tech-Kotlin%20%7C%20Jetpack%20Compose%20%7C%20Firebase-blue)
![Tests](https://img.shields.io/badge/unit%20tests-22%2F22%20passing-success)
![License](https://img.shields.io/badge/license-MIT-lightgrey)

*Đồ án môn học **Lập trình Thiết bị Di động** — Trường Đại học Giao thông Vận tải TP. Hồ Chí Minh (**UTH**)*  
*Viện Công nghệ Thông tin và Điện, điện tử — Giảng viên hướng dẫn: **ThS. Trương Quang Tuấn***

</div>

---

## Mô tả tổng quan (Description)

**MotoCare – MotoDrive** là hệ sinh thái gồm **2 ứng dụng Android native** hoạt động song song trên hai thiết bị thật và đồng bộ dữ liệu hai chiều theo thời gian thực qua cùng một dự án **Firebase (`motodrive-784f4`)**:

- **MotoCare (`com.example.motocare`):** Ứng dụng dành cho **Khách hàng** — định vị GPS tiếng Việt, đặt cứu hộ/sửa xe, xem thợ đang hoạt động, theo dõi tiến trình realtime, duyệt hoặc yêu cầu sửa báo giá nhiều phiên bản, chat ảnh, thanh toán đối soát hai bước, đánh giá 5 sao và nhận thông báo đẩy FCM.
- **MotoDrive (`com.example.motordrive`):** Ứng dụng dành cho **Thợ cứu hộ / sửa xe lưu động** — xác minh hồ sơ (`APPROVED`) + GPS thật mới được bật nhận đơn, nhận đơn nguyên tử chống trùng bằng **Firestore Transaction**, lập/chỉnh sửa báo giá nhiều hạng mục, chat ảnh nén Base64, mở Google Maps chỉ đường, đối soát thu tiền, thống kê thu nhập (khấu trừ % phí nền tảng) và nhận thông báo đẩy FCM.

---

## Thông tin nhóm thực hiện — Nhóm 18

| STT | Họ và tên | MSSV | GitHub | Nhiệm vụ chính |
| :---: | :--- | :---: | :--- | :--- |
| 1 | **Nguyễn Trọng Danh** | `089206020454` | [@danhnt0454-tech](https://github.com/danhnt0454-tech) | Thiết kế UI/UX Jetpack Compose (Material 3), chuẩn hóa màn hình & điều hướng NavHost/BottomBar, phối hợp đồng bộ Firestore |
| 2 | **Nguyễn Hoàng Nhật Khương** | `075205023708` | [@nguyenkhuong138](https://github.com/nguyenkhuong138) | Phân tích yêu cầu, kiến trúc Firebase & Security Rules, cài đặt đồng bộ 2 chiều (Auth, GPS, Báo giá, Thu nhập, Remote Config, FCM), Unit Test & biên tập báo cáo |
| 3 | **Dương Đức Mạnh** | `080206008045` | [@duongducmanh2012006-crypto](https://github.com/duongducmanh2012006-crypto) | Kiểm thử tích hợp End-to-End trên 2 thiết bị thật, kịch bản demo & luồng lỗi, thiết kế 10 slide thuyết trình bảo vệ |

---

## Kiến trúc tổng quát (System Overview)

| Thành phần | Công nghệ chính | Mục đích trong hệ thống |
| :--- | :--- | :--- |
| **MotoCare** | Kotlin 2.2, Jetpack Compose, Material 3, GPS/Geocoder | Ứng dụng Khách hàng: đặt cứu hộ, xem thợ online, duyệt/sửa báo giá, chat ảnh, thanh toán & đánh giá |
| **MotoDrive** | Kotlin 2.2, Jetpack Compose, Domain `OrderLogic`, GPS | Ứng dụng Thợ: nhận đơn Transaction, lập báo giá v1/v2, chat ảnh, đối soát thu tiền & thống kê thu nhập |
| **Cloud Firestore** | NoSQL Realtime, Security Rules, `runTransaction` | Lưu 6 collections (`users`, `technicians`, `orders`, `messages`, `reports`, `device_tokens`) & đồng bộ tức thì |
| **Auth, Remote Config & FCM** | Firebase Authentication, Remote Config, Cloud Messaging | Xác thực Email/MK; cập nhật realtime giá/phụ phí/banner (7 tham số); lưu FCM token & đẩy thông báo Android |

---

## Cấu trúc Repository

```text
MotoCare-MotoDrive/
├── MotoCare/                        # Mã nguồn ứng dụng Android Khách hàng (com.example.motocare)
├── MotoDrive/                       # Mã nguồn ứng dụng Android Thợ cứu hộ (com.example.motordrive)
├── firestore.rules                  # Quy tắc bảo mật Cloud Firestore cho project motodrive-784f4
├── .gitignore                       # Cấu hình loại trừ tệp build, .gradle, local.properties
├── LICENSE                          # Giấy phép MIT
└── README.md
```

---

## Tính năng nổi bật (Key Features)

- **Định vị GPS, Địa chỉ & Khoảng cách Haversine:** Tự động lấy tọa độ từ `FusedLocationProviderClient` (hoặc định vị địa chỉ nhập tay qua `Geocoder`), tính khoảng cách đường bộ thực bằng công thức **Haversine** (`× 1.25`) ưu tiên tới thợ `MotoDrive` thật đang online và tính phí theo bảng giá động từ Remote Config.
- **Phân phối đơn nguyên tử chống trùng:** Bắt buộc hồ sơ thợ ở trạng thái `APPROVED` và có quyền GPS mới cho phép bật nhận đơn; dùng `db.runTransaction()` bảo đảm mỗi đơn chỉ giao cho duy nhất 1 thợ.
- **Báo giá đa phiên bản & Chat ảnh realtime:** Tách rõ hạng mục Tiền công / Phụ tùng; khách có thể bấm **Sửa giá** kèm lý do (`REJECTED`) để thợ chỉnh và gửi lại `v2`; chat hai chiều hỗ trợ ảnh nén JPEG Base64 chạy miễn phí trên gói Spark.
- **Đối soát thanh toán hai bước & Thống kê thu nhập:** Tách bạch trạng thái kỹ thuật `WAIT_PAY` (*Đã sửa xong*) và `DONE` (*Đã thu tiền*); thống kê thu nhập Hôm nay / 7 ngày / 4 tuần khấu trừ `% phí nền tảng`.
- **Cấu hình động từ xa & Thông báo đẩy FCM (`v1.2.0`):** Thay đổi đơn giá/km, phụ phí mưa/đêm, timeout nhận đơn, % phí nền tảng và banner khuyến mãi tức thì qua **Firebase Remote Config**; lưu `fcmToken` vào `device_tokens/{uid}`, nhận **FCM Push Notification** từ Firebase Console và tự đổ chuông/rung Android mỗi khi đơn đổi trạng thái.

---

## Công nghệ sử dụng (Technologies Used)

- **Ngôn ngữ & Giao diện:** Kotlin `2.2.10`, Jetpack Compose BOM `2026.02.01`, Material Design 3, Navigation Compose `2.8.4`.
- **Android SDK & Build:** Android Gradle Plugin `9.4.1`, `minSdk = 26`, `compileSdk = 37`, JVM Target 11.
- **Backend & Cloud (Firebase Spark – Miễn phí):** Firebase BOM (`33.7.0` / `34.0.0`) gồm Authentication, Cloud Firestore, Remote Config và Cloud Messaging (FCM).
- **Định vị & Kiểm thử:** Google Play Services Location `21.3.0`, Android Geocoder, JUnit 4 (`4.13.2`).

---

## Hướng dẫn cài đặt & chạy (Getting Started)

### 1. Clone mã nguồn
```bash
git clone https://github.com/nguyenkhuong138/MotoCare-MotoDrive.git
cd MotoCare-MotoDrive
```

### 2. Cấu hình Firebase (`motodrive-784f4`)
- File `google-services.json` đã được tích hợp sẵn tại `MotoCare/app/` và `MotoDrive/app/`.
- Trên **Firebase Console**:
  1. **Authentication:** Bật **Email/Password** và bật **Settings → User actions → Enable create (sign-up)**.
  2. **Cloud Firestore → Rules:** Dán nội dung tệp [`firestore.rules`](firestore.rules) và bấm **Publish**.
  3. **Remote Config:** Thiết lập 7 tham số (`price_per_km`, `rain_fee`, `night_fee`, `is_raining_mode`, `order_accept_timeout_sec`, `platform_fee_percent`, `announcement_banner`) và bấm **Publish changes**.

### 3. Chạy Unit Test & đóng gói APK
```powershell
# Ứng dụng Thợ cứu hộ (MotoDrive) — 13/13 Unit Test PASS
cd MotoDrive
.\gradlew.bat testDebugUnitTest assembleDebug

# Ứng dụng Khách hàng (MotoCare) — 9/9 Unit Test PASS
cd ..\MotoCare
.\gradlew.bat testDebugUnitTest assembleDebug
```

Cài đặt 2 tệp APK (`app/build/outputs/apk/debug/app-debug.apk`) lên **2 thiết bị Android thật** (hoặc 2 máy ảo), cấp quyền **Vị trí (GPS)** và **Thông báo (Allow)** để vận hành đồng bộ hai chiều.

---

## Kết quả kiểm thử (Verification)

| Ứng dụng | Bộ kiểm thử | Kết quả |
| :--- | :--- | :---: |
| **MotoDrive** | `OrderLogicTest.kt` (Báo giá, validation, duyệt hồ sơ + GPS, state machine, thu nhập, phí nền tảng, timeout, thông báo) | **13 / 13 PASS (100%)** |
| **MotoCare** | `OrderSyncLogicTest.kt` (Tổng báo giá thật, fallback phí tạm tính, parse trạng thái, `sanitizeFee`, thông báo khách hàng, khoảng cách Haversine theo GPS/địa chỉ & ưu tiên thợ thật online) | **9 / 9 PASS (100%)** |
| **Tích hợp 2 thiết bị** | 7 kịch bản End-to-End (Đặt đơn → Nhận đơn Transaction → Báo giá v1/v2 → Chat ảnh → Thanh toán đối soát → Remote Config → FCM) | **7 / 7 ĐẠT (100%)** |

---

## Hướng phát triển tương lai (Future Enhancements – V2)

- **Bản đồ trực tiếp (Google Maps SDK / OpenStreetMap):** Theo dõi vị trí di chuyển của thợ theo từng giây ngay trong ứng dụng.
- **Tự động hóa FCM bằng Cloud Functions (Blaze) & SMS OTP:** Kích hoạt push nền tự động từ máy chủ khi app tắt hoàn toàn và xác thực SĐT qua OTP.
- **Thanh toán tự động VietQR:** Tích hợp webhook ngân hàng tự động đối soát chuyển khoản và quản lý rút tiền cho thợ.
- **Cổng quản trị Web Admin:** Duyệt hồ sơ/CCCD thợ, xử lý khiếu nại từ `reports` và theo dõi thống kê doanh thu.
