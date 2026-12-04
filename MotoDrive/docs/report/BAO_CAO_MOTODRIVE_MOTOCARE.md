# BÁO CÁO ĐỒ ÁN MÔN HỌC: LẬP TRÌNH THIẾT BỊ DI ĐỘNG

## Đề tài: Xây dựng hệ thống ứng dụng Android sửa chữa và cứu hộ xe máy hai chiều MotoCare – MotoDrive trên nền tảng Firebase

- **Môn học:** Lập trình Thiết bị Di động (Android – Kotlin & Jetpack Compose)
- **Hệ thống gồm 2 ứng dụng Android đồng bộ realtime:**
  - **MotoCare (`com.example.motocare`):** Ứng dụng dành cho khách hàng đặt dịch vụ sửa xe & cứu hộ khẩn cấp.
  - **MotoDrive (`com.example.motordrive`):** Ứng dụng dành cho thợ sửa chữa lưu động, tài xế cứu hộ và cửa hàng sửa xe.
- **Nền tảng Backend:** Firebase (`motodrive-784f4`) — Firebase Authentication, Cloud Firestore (Realtime Snapshot Listeners + Atomic Transactions), Firebase Remote Config & Firebase Cloud Messaging (FCM).
- **Nhóm thực hiện:**
  1. Nguyễn Trọng Danh — `089206020454`
  2. Nguyễn Hoàng Nhật Khương — `075205023708`
  3. Dương Đức Mạnh — `080206008045`
- **Giảng viên hướng dẫn:** *(Điền tên giảng viên tại đây)*
- **Ngày hoàn thành:** 12/2026

---

## MỤC LỤC
1. [Chương 1: Tổng quan đề tài và mục tiêu](#chương-1-tổng-quan-đề-tài-và-mục-tiêu)
2. [Chương 2: Phân tích yêu cầu hệ thống](#chương-2-phân-tích-yêu-cầu-hệ-thống)
3. [Chương 3: Thiết kế kiến trúc và cơ sở dữ liệu Firebase](#chương-3-thiết-kế-kiến-trúc-và-cơ-sở-dữ-liệu-firebase)
4. [Chương 4: Cài đặt ứng dụng và các cơ chế kỹ thuật trọng tâm](#chương-4-cài-đặt-ứng-dụng-và-các-cơ-chế-kỹ-thuật-trọng-tâm)
5. [Chương 5: Kiểm thử và đánh giá kết quả](#chương-5-kiểm-thử-và-đánh-giá-kết-quả)
6. [Chương 6: Kết luận và hướng phát triển](#chương-6-kết-luận-và-hướng-phát-triển)
7. [Phụ lục A: Hướng dẫn cấu hình Firebase Console trước buổi báo cáo](#phụ-lục-a-hướng-dẫn-cấu-hình-firebase-console-trước-buổi-báo-cáo)
8. [Phụ lục B: Kịch bản Demo trực tiếp trên 2 thiết bị Android](#phụ-lục-b-kịch-bản-demo-trực-tiếp-trên-2-thiết-bị-android)
9. [Phụ lục C: Dàn ý 12 Slide thuyết trình bảo vệ đồ án](#phụ-lục-c-dàn-ý-12-slide-thuyết-trình-bảo-vệ-đồ-án)

---

## Chương 1: Tổng quan đề tài và mục tiêu

### 1.1. Bối cảnh và lý do chọn đề tài
Tại Việt Nam, xe máy là phương tiện di chuyển phổ biến nhất. Khi xe gặp sự cố giữa đường (chết máy, thủng lốp, hết bình ắc quy, đứt dây curoa, hỏng bugi...) hoặc cần sửa chữa/bảo dưỡng tận nơi, người dùng thường gặp ba khó khăn lớn:
1. Khó tìm được thợ sửa xe uy tín gần vị trí sự cố, đặc biệt vào buổi tối hoặc trời mưa.
2. Thiếu minh bạch về chi phí trước khi sửa chữa, dễ xảy ra tranh chấp giá.
3. Khó theo dõi tiến độ thợ di chuyển và lưu lại lịch sử sửa chữa, đánh giá.

Đề tài xây dựng hệ sinh thái gồm hai ứng dụng Android native (**MotoCare** cho khách hàng và **MotoDrive** cho thợ sửa chữa/cứu hộ) đồng bộ trực tiếp theo thời gian thực qua **Firebase Cloud Firestore**, giúp số hóa trọn vẹn quy trình: *Đặt yêu cầu → Tiếp nhận không trùng lặp → Di chuyển & liên hệ → Kiểm tra & Báo giá minh bạch → Khách xác nhận → Sửa chữa → Thanh toán đối soát → Ghi nhận thu nhập & Đánh giá*.

### 1.2. Mục tiêu và phạm vi thực hiện (Phiên bản V1)
- **Hai ứng dụng chạy thật trên 2 thiết bị Android khác nhau** thông qua chung 1 Firebase Project (`motodrive-784f4`), không sử dụng màn hình mô phỏng giả lập.
- **Giao diện tiếng Việt rõ ràng, thân thiện với thao tác một tay:** Nút bấm lớn, phân biệt màu trạng thái trực quan (Cam/Xanh dương/Xanh lá/Đỏ), nền sáng.
- **Tuân thủ chặt yêu cầu tối giản menu tài khoản MotoDrive:** Chỉ giữ *Hồ sơ cá nhân, Dịch vụ của tôi, Giấy tờ xác minh, Cài đặt, Đăng xuất*; không đưa các mục thừa (*Hub, Điểm đến của tôi, Điểm vi phạm, Cấp độ*).
- **Đảm bảo các nguyên tắc nghiệp vụ quan trọng:**
  - Hồ sơ thợ chưa được duyệt (`PENDING`/`REJECTED`) hoặc thiếu quyền GPS không được bật nhận đơn.
  - Một đơn hàng không thể bị hai thợ cùng nhận thành công nhờ cơ chế giao dịch nguyên tử (Firestore Transaction).
  - Không được bắt đầu sửa chữa khi khách chưa chấp thuận báo giá; hỗ trợ khách yêu cầu chỉnh sửa và thợ gửi lại phiên bản báo giá mới.
  - Tách biệt rõ hai trạng thái **"Đã sửa xong"** (`WAIT_PAY`) và **"Đã thanh toán"** (`DONE` với `paymentStatus = PAID`).

---

## Chương 2: Phân tích yêu cầu hệ thống

### 2.1. Các tác nhân (Actors) và chức năng chính

| Tác nhân | Ứng dụng | Nhóm chức năng đã cài đặt |
|---|---|---|
| **Khách hàng** | **MotoCare** (`com.example.motocare`) | Đăng ký/Đăng nhập Email, quản lý hồ sơ & địa chỉ đã lưu; định vị GPS + tự điền địa chỉ; đặt cứu hộ khẩn cấp / đặt sửa xe theo danh mục; xem danh sách thợ đang hoạt động realtime; theo dõi đơn realtime; xem báo giá từng hạng mục, đồng ý / yêu cầu sửa báo giá / từ chối & hủy đơn; chat realtime (chữ + ảnh) & gọi điện cho thợ; chọn thanh toán Tiền mặt/Chuyển khoản; đánh giá sao & nhận xét; gửi khiếu nại lên hệ thống. |
| **Thợ sửa xe / Cứu hộ** | **MotoDrive** (`com.example.motordrive`) | Đăng nhập, Đăng ký hồ sơ thợ, Quên mật khẩu; kiểm soát trạng thái xác minh hồ sơ (`PENDING` / `APPROVED` / `REJECTED`); định vị GPS + đổi địa chỉ tiếng Việt; bật/tắt *Sẵn sàng nhận đơn* (bắt buộc đã duyệt + có GPS); nhận đơn nguyên tử chống trùng & từ chối đơn; mở Google Maps chỉ đường theo tọa độ khách; gọi điện & chat realtime (chữ + chụp/chọn ảnh); lập & chỉnh sửa báo giá nhiều hạng mục tiền công/phụ tùng; hủy đơn có lý do; báo cáo sự cố; xác nhận hoàn thành sửa chữa & đối soát thanh toán; thống kê thu nhập hôm nay / 7 ngày / 4 tuần & lịch sử giao dịch. |

### 2.2. Yêu cầu phi chức năng
- **Đồng bộ thời gian thực:** Thay đổi trạng thái trên một ứng dụng phải phản ánh tức thì trên ứng dụng còn lại thông qua `addSnapshotListener` của Cloud Firestore.
- **Toàn vẹn dữ liệu:** Dùng `runTransaction` khi thợ nhận đơn và dùng cập nhật từng trường (`update` / `SetOptions.merge()`) để tránh ghi đè dữ liệu giữa khách và thợ.
- **Khả năng kiểm thử:** Tách toàn bộ logic nghiệp vụ thuần (tính báo giá, kiểm tra hợp lệ, máy trạng thái, điều kiện bật nhận đơn, thống kê thu nhập) ra tầng `domain` để kiểm thử tự động bằng JUnit 4.
- **Bảo mật & cấu hình sạch:** Không hardcode mật khẩu hay API key trong mã nguồn; phân quyền đọc/ghi Firestore dựa trên `request.auth != null` (Firebase Authentication).

---

## Chương 3: Thiết kế kiến trúc và cơ sở dữ liệu Firebase

### 3.1. Kiến trúc tổng thể hệ thống
Thay vì phải triển khai và duy trì một máy chủ trung gian cùng cơ sở dữ liệu quan hệ PostgreSQL như bản phác thảo ban đầu, nhóm lựa chọn kiến trúc **Serverless Mobile-First với Firebase** (dùng chung 1 project `motodrive-784f4`) nhằm tối ưu tốc độ phát triển, đảm bảo đồng bộ realtime ổn định trên nhiều thiết bị qua mạng 4G/Wi-Fi, và hỗ trợ giao dịch nguyên tử ngay từ SDK Android.

```mermaid
flowchart LR
    subgraph DeviceA["Thiết bị A — MotoCare (Khách hàng)"]
        MC_UI["Jetpack Compose UI\n(Booking, Tracking, Quote, Chat, Payment)"]
        MC_REPO["FirebaseRepo & AppState\n(Realtime Listeners)"]
        MC_UI <--> MC_REPO
    end

    subgraph Firebase["Firebase Cloud (Project: motodrive-784f4)"]
        AUTH["Firebase Authentication\n(Email / Password)"]
        FS[("Cloud Firestore\n• users\n• technicians\n• orders + messages\n• reports")]
        RC["Firebase Remote Config\n(Bảng giá, phụ phí, timeout,\n% phí nền tảng, banner)"]
    end

    subgraph DeviceB["Thiết bị B — MotoDrive (Thợ sửa xe)"]
        MD_REPO["OrderRepo, AuthRepo,\nLocationService & OrderLogic"]
        MD_UI["Jetpack Compose UI\n(Home, Orders, OrderDetail, Income, Account)"]
        MD_REPO <--> MD_UI
    end

    MC_REPO <-->|"Auth + Snapshot Listener\n(Realtime)"| AUTH
    MC_REPO <-->|"CRUD / Merge Updates"| FS
    MD_REPO <-->|"Auth + Profile Sync"| AUTH
    MD_REPO <-->|"Realtime Listener +\nAtomic Transaction"| FS
```

### 3.2. Sơ đồ máy trạng thái đơn hàng hai chiều (State Machine)

```mermaid
stateDiagram-v2
    [*] --> SEARCHING: Khách tạo đơn (MotoCare)
    SEARCHING --> ON_THE_WAY: Thợ bấm Nhận đơn\n(Firestore Transaction)
    SEARCHING --> CANCELLED: Khách hủy đơn

    ON_THE_WAY --> QUOTE: Thợ tới nơi & gửi báo giá\n(quoteStatus = PENDING)
    ON_THE_WAY --> CANCELLED: Khách hoặc Thợ hủy có lý do

    QUOTE --> QUOTE: Khách yêu cầu sửa giá (REJECTED)\n→ Thợ sửa & gửi lại (version++)
    QUOTE --> REPAIRING: Khách đồng ý sửa\n(quoteStatus = APPROVED)
    QUOTE --> CANCELLED: Khách từ chối báo giá / Hủy đơn

    REPAIRING --> WAIT_PAY: Thợ báo đã sửa xong\n(paymentStatus = UNPAID)

    WAIT_PAY --> WAIT_PAY: Khách gửi xác nhận trả tiền\n(paymentStatus = PENDING_VERIFY)
    WAIT_PAY --> DONE: Thợ xác nhận đã thu tiền\n(paymentStatus = PAID)

    DONE --> [*]: Khách đánh giá & cộng thu nhập thợ
    CANCELLED --> [*]
```

### 3.3. Thiết kế cơ sở dữ liệu Cloud Firestore (5 Collections)

#### 1. Collection `users/{uid}`
Lưu hồ sơ và phân quyền tài khoản (`customer` cho MotoCare, `technician` cho MotoDrive).
| Trường | Kiểu | Mô tả |
|---|---|---|
| `role` | String | `"customer"` hoặc `"technician"` |
| `name`, `phone`, `email` | String | Thông tin định danh cơ bản |
| `addresses`, `defaultAddressId` | List / String | Danh sách địa chỉ đã lưu (dành cho khách hàng) |
| `techId` | Int | Mã số thợ liên kết sang `technicians/tech_{techId}` |
| `area`, `services`, `vehicle`, `experience` | String / List | Thông tin nghề nghiệp thợ |
| `verificationStatus` | String | `"PENDING"` / `"APPROVED"` / `"REJECTED"` |
| `lat`, `lng`, `currentAddress` | Double / String | Vị trí GPS gần nhất và địa chỉ tiếng Việt |

#### 2. Collection `technicians/tech_{techId}`
Document hợp nhất duy nhất cho mỗi thợ: hiển thị trên danh sách thợ của `MotoCare` và nhận cập nhật trạng thái hoạt động (`active`), tọa độ GPS (`lat`, `lng`), trạng thái xác minh (`verificationStatus`) từ `MotoDrive`.
| Trường | Kiểu | Mô tả |
|---|---|---|
| `id`, `uid`, `initials`, `name`, `type` | Int / String | Định danh và thông tin hiển thị của thợ |
| `phone`, `area`, `services`, `vehicle`, `about` | String / List | Thông tin liên hệ, khu vực, dịch vụ và phương tiện |
| `active` | Boolean | `true` = Sẵn sàng nhận đơn, `false` = Tạm nghỉ |
| `verificationStatus` | String | Trạng thái xác minh hồ sơ (`APPROVED` mới được bật `active`) |
| `lat`, `lng`, `currentAddress` | Double / String | Tọa độ GPS đồng bộ từ `LocationService` |
| `rating`, `reviews`, `completed`, `distanceKm`, `etaMin`, `prices` | Number / List | Thông tin đánh giá và bảng giá tham khảo |

#### 3. Collection `orders/{orderIdWithoutHash}` (VD: `MC24677`)
Collection trung tâm đồng bộ hai chiều toàn bộ vòng đời đơn hàng giữa `MotoCare` và `MotoDrive`.
| Nhóm | Các trường chính |
|---|---|
| **Thông tin đơn & khách** | `id`, `userId`, `customerName`, `contactPhone`, `service`, `isRescue`, `time`, `createdAt`, `updatedAt` |
| **Xe & vị trí** | `vehicle`, `plate`, `description`, `note`, `address`, `distanceKm`, `customerLat`, `customerLng` |
| **Phân công & trạng thái** | `techId`, `techUid`, `techName`, `status` (`SEARCHING`..`DONE`/`CANCELLED`) |
| **Phí & Báo giá** | `travelFee`, `surcharge`, `quoteDiagnosis`, `quoteItems` (`[{group, name, qty, unitPrice, price}]`), `quoteStatus` (`PENDING`/`APPROVED`/`REJECTED`), `quoteVersion`, `quoteRejectReason`, `total` |
| **Thanh toán, hủy & đánh giá** | `paymentMethod` (`CASH`/`TRANSFER`), `paymentStatus` (`UNPAID`/`PENDING_VERIFY`/`PAID`), `cancelReason`, `cancelledBy`, `rating`, `ratingComment` |

#### 4. Subcollection `orders/{orderIdWithoutHash}/messages/{msgId}`
Lưu hội thoại chat realtime gắn theo từng mã đơn (hỗ trợ cả văn bản và ảnh nén JPEG Base64).
| Trường | Kiểu | Mô tả |
|---|---|---|
| `senderId` | String | Firebase Auth `uid` của người gửi |
| `senderRole` | String | `"customer"` hoặc `"technician"` |
| `text` | String | Nội dung tin nhắn văn bản |
| `imageBase64` | String | Chuỗi ảnh nén JPEG (tối đa 800px, quality 60) |
| `createdAt` | Timestamp | `FieldValue.serverTimestamp()` dùng sắp xếp thứ tự |

#### 5. Collection `reports/{reportId}`
Lưu báo cáo sự cố (từ thợ `MotoDrive`) và khiếu nại hỗ trợ (từ khách `MotoCare`).
| Trường | Kiểu | Mô tả |
|---|---|---|
| `id`, `orderId` | String | Mã yêu cầu hỗ trợ (`#RPxxxx` / `#HTxxxx`) và mã đơn liên quan |
| `reporterUid`, `reporterRole` | String | Tài khoản và vai trò người gửi |
| `category`, `description` | String | Loại sự cố/khiếu nại và mô tả chi tiết |
| `status`, `createdAt` | String / Long | `RECEIVED` / `PROCESSING` / `RESOLVED` và thời gian gửi |

### 3.4. Quy tắc bảo mật Firestore (Security Rules)
Toàn bộ quy tắc được lưu sẵn tại file `firestore.rules` ở thư mục gốc `MotoDrive`:
- Chỉ cho phép truy cập khi người dùng đã đăng nhập Firebase Authentication (`request.auth != null`).
- Dữ liệu hồ sơ cá nhân tại `users/{userId}` chỉ cho phép chính chủ tài khoản (`request.auth.uid == userId`) chỉnh sửa.
- Các collection dùng chung `orders`, `orders/{id}/messages`, `technicians`, `reports` cho phép đọc/ghi giữa khách và thợ đã xác thực.

### 3.5. Cấu hình động bằng Firebase Remote Config (7 tham số dùng chung)
Hệ thống tích hợp `firebase-config` kèm `addOnConfigUpdateListener` (cập nhật realtime không cần build lại APK) trên cả hai ứng dụng:

| Key trên Firebase Console | Kiểu | Giá trị mặc định | Ứng dụng sử dụng | Chức năng |
|---|---|---|---|---|
| `price_per_km` | Number | `10000` | `MotoCare` | Đơn giá phí di chuyển mỗi km (VNĐ) |
| `rain_fee` | Number | `10000` | `MotoCare` | Phụ phí trời mưa (VNĐ) |
| `night_fee` | Number | `15000` | `MotoCare` | Phụ phí ban đêm 22h–6h (VNĐ) |
| `is_raining_mode` | Boolean | `true` | `MotoCare` | Bật/tắt chế độ đang mưa toàn hệ thống |
| `order_accept_timeout_sec` | Number | `60` | `MotoDrive` | Thời hạn đếm ngược phản hồi đơn mới (giây) |
| `platform_fee_percent` | Number | `10` | `MotoDrive` | % phí nền tảng dùng tính Thực nhận của thợ |
| `announcement_banner` | String | `""` | Cả 2 app | Banner khuyến mãi/thông báo động trên Trang chủ |

---

## Chương 4: Cài đặt ứng dụng và các cơ chế kỹ thuật trọng tâm

### 4.1. Công nghệ và môi trường phát triển
- **Ngôn ngữ:** Kotlin `2.2.10` (JVM target 11)
- **UI Framework:** Jetpack Compose (BOM `2026.02.01`) + Material Design 3 + Navigation Compose `2.8.4`
- **Android SDK:** `minSdk = 26` (Android 8.0), `compileSdk = 37`, `targetSdk = 37`, Android Gradle Plugin `9.4.1`
- **Firebase:** Firebase BOM (`33.7.0` / `34.0.0`), `firebase-auth`, `firebase-firestore`
- **Định vị:** `play-services-location:21.3.0` (MotoDrive), Android `LocationManager` + `Geocoder` (cả 2 app)
- **Kiểm thử:** JUnit 4 (`4.13.2`)

### 4.2. Cấu trúc mã nguồn sau khi chuẩn hóa

#### Ứng dụng `MotoDrive` (`D:\LTTBDD\MotoDrive`)
```text
app/src/main/java/com/example/motordrive/
├── MainActivity.kt               # Activity chính, xin quyền GPS, NavHost & BottomBar
├── domain/
│   └── OrderLogic.kt             # Logic thuần: tính báo giá, validate, máy trạng thái, thu nhập
├── data/
│   ├── Models.kt                 # Order, QuoteItem, TechnicianProfile, IncidentReport, Transaction
│   ├── AuthRepo.kt               # Đăng nhập/Đăng ký/Quên MK & đồng bộ hồ sơ thợ Firestore
│   ├── OrderRepo.kt              # Lắng nghe đơn realtime, Transaction nhận đơn, báo giá, hủy, thanh toán
│   └── LocationService.kt        # FusedLocationProvider + Geocoder tiếng Việt -> technicians/tech_{id}
└── ui/
    ├── theme/Theme.kt            # Bảng màu & Material 3 theme
    ├── components/Common.kt      # OrderCard, MapCanvas, MessageToast, OrderActionButtons, gọi/chỉ đường
    └── screens/
        ├── AuthScreens.kt        # Đăng nhập, Đăng ký hồ sơ thợ, Quên mật khẩu
        ├── HomeScreen.kt         # Bản đồ, vị trí GPS thật, bật/tắt Sẵn sàng nhận đơn, đơn gần nhất
        ├── OrdersScreen.kt       # 3 tab: Đơn mới / Đang làm / Lịch sử
        ├── OrderDetailScreen.kt  # Chi tiết đơn + Dialog Báo giá, Hủy đơn, Báo cáo sự cố, Chat, Thanh toán
        ├── IncomeScreen.kt       # Thu nhập hôm nay, biểu đồ Tuần này (7 ngày) / Tháng này (4 tuần)
        └── AccountScreen.kt      # Hồ sơ cá nhân, Dịch vụ, Giấy tờ xác minh (không có mục thừa)
```

#### Ứng dụng `MotoCare` (`D:\LTTBDD\MotoCare`)
```text
app/src/main/java/
├── com/example/motocare/
│   ├── MainActivity.kt & MotoCareApp.kt
├── data/
│   ├── Models.kt                 # Order mở rộng, QuoteItem, OrderSyncLogic, SupportReport
│   ├── AppState.kt               # Quản lý trạng thái màn hình, tạo đơn đầy đủ, duyệt/sửa báo giá, thanh toán
│   ├── FirebaseRepo.kt           # Snapshot listeners realtime cho orders, technicians, chat messages, reports
│   └── MockData.kt               # Danh mục sự cố, dịch vụ và dữ liệu thợ khởi tạo lần đầu
└── ui/screens/
    ├── BookingScreens.kt         # Chọn sự cố/dịch vụ, Form đặt có GPS thật, SearchingScreen realtime
    ├── OrderScreens.kt           # TrackingScreen, QuoteScreen, RepairingScreen, PaymentScreen, RatingScreen
    ├── OtherScreens.kt           # TechList, TechProfile, ChatScreen realtime, Notifications, SupportScreen
    └── MainScreens.kt            # 4 tab: Trang chủ, Đơn hàng, Tin nhắn, Tài khoản
```

### 4.3. Bốn cơ chế kỹ thuật trọng tâm

1. **Chống hai thợ nhận trùng một đơn bằng Firestore Transaction (`OrderRepo.accept`):**
   - Trong khối `db.runTransaction { tx -> ... }`, ứng dụng đọc nguyên tử tài liệu `orders/{docId}`, kiểm tra `status == "SEARCHING"` và `techId == null`.
   - Nếu điều kiện không còn thỏa mãn (do thợ khác vừa nhận trước vài mili-giây hoặc khách vừa hủy), transaction ném ngoại lệ `ABORTED` và hiển thị Toast `"Đơn đã có thợ khác nhận hoặc đã bị hủy"`.
   - Nếu hợp lệ, transaction cập nhật đồng thời `status = "ON_THE_WAY"`, `techId`, `techUid`, `techName` trong một thao tác nguyên tử.

2. **Báo giá nhiều hạng mục, đa phiên bản và luồng từ chối/chỉnh sửa (`OrderLogic` + `QuoteFormDialog` + `QuoteScreen`):**
   - Thợ nhập chẩn đoán và thêm/xóa các dòng `TIỀN CÔNG` / `PHỤ TÙNG`. Hàm `OrderLogic.validateQuoteItems` kiểm tra bắt buộc tên không rỗng, số lượng `> 0`, đơn giá `>= 0`.
   - Tổng gửi khách được tính minh bạch: `Tổng = ∑(qty × unitPrice) + travelFee + surcharge`, tự động tăng `quoteVersion`.
   - Phía `MotoCare` nhận báo giá realtime; khách có thể bấm **Đồng ý sửa** (`REPAIRING`), **Sửa giá** (`quoteStatus = REJECTED` kèm lý do để thợ mở lại form chỉnh sửa gửi `quoteVersion + 1`), hoặc **Từ chối & Hủy đơn** (`CANCELLED`).

3. **Tách biệt "Đã sửa xong" và "Đã thanh toán" & Chống cộng trùng thu nhập:**
   - Khi thợ bấm **Đã sửa xong**, đơn chỉ chuyển sang `WAIT_PAY` với `paymentStatus = "UNPAID"`.
   - Khách chọn *Tiền mặt* hoặc *Chuyển khoản / QR* và gửi xác nhận (`paymentStatus = "PENDING_VERIFY"`).
   - Thợ kiểm tra đối soát và bấm **Xác nhận đã thu tiền**, lúc này đơn mới chuyển `paymentStatus = "PAID"` và `status = "DONE"`, kích hoạt cộng thu nhập realtime trong `IncomeScreen` (có lọc `distinctBy { it.id }` để không bao giờ cộng trùng).

4. **Chat realtime hai chiều kèm ảnh không cần Firebase Storage trả phí:**
   - Cả hai ứng dụng cùng đọc/ghi vào `orders/{orderId}/messages` theo trường thống nhất `senderId`, `senderRole`, `text`, `imageBase64`, `createdAt`.
   - Hình ảnh chọn từ thư viện hoặc chụp trực tiếp bằng camera được thu nhỏ tối đa `800px` và nén JPEG 60% sang chuỗi Base64, giúp truyền ảnh nhanh trong gói Firebase miễn phí Spark.

---

## Chương 5: Kiểm thử và đánh giá kết quả

### 5.1. Kết quả kiểm thử đơn vị tự động (Unit Tests – JUnit 4)

| Bộ kiểm thử | Số test case | Nội dung kiểm chứng | Kết quả |
|---|---|---|---|
| `MotoDrive` — `OrderLogicTest.kt` | 13 / 13 | Tính tổng báo giá (`tiền công + phụ tùng + di chuyển + phụ phí`); chặn danh sách rỗng / `qty <= 0` / giá âm / tên trống; chặn bật nhận đơn khi `PENDING`/`REJECTED` hoặc thiếu GPS; kiểm soát máy trạng thái không nhảy cóc; chỉ cho hủy trước `REPAIRING`; tính thu nhập chỉ từ đơn `DONE` không cộng trùng; nhóm biểu đồ 4 tuần; tính phí nền tảng & thu nhập thực nhận; đếm ngược thời hạn nhận đơn; sinh nội dung thông báo đơn mới/duyệt báo giá; định dạng tiền VNĐ. | **PASS 100%** (`.\gradlew.bat testDebugUnitTest`) |
| `MotoCare` — `OrderSyncLogicTest.kt` | 5 / 5 | Ưu tiên tính tổng từ `quoteItems` thật của thợ; fallback phí tạm tính khi chưa có báo giá; ánh xạ chuỗi trạng thái Firestore an toàn; lọc an toàn giá trị phí Remote Config (`sanitizeFee`); sinh thông báo tiến độ đơn hàng cho khách. | **PASS 100%** (`.\gradlew.bat testDebugUnitTest`) |

### 5.2. Kết quả đóng gói ứng dụng (Debug APK)
- **`MotoDrive`:** `.\gradlew.bat assembleDebug` — **BUILD SUCCESSFUL** → `D:\LTTBDD\MotoDrive\app\build\outputs\apk\debug\app-debug.apk`
- **`MotoCare`:** `.\gradlew.bat assembleDebug` — **BUILD SUCCESSFUL** → `D:\LTTBDD\MotoCare\app\build\outputs\apk\debug\app-debug.apk`

### 5.3. Bảng kiểm thử tích hợp hai thiết bị (Luồng chuẩn & Luồng lỗi)

| Mã TC | Kịch bản kiểm thử | Kết quả mong đợi | Trạng thái thiết kế |
|---|---|---|---|
| **TC-01** | **Luồng chuẩn End-to-End (2 máy):** Khách đặt cứu hộ trên `MotoCare` → Thợ nhận trên `MotoDrive` → Chat + ảnh → Gửi báo giá → Khách đồng ý → Thợ sửa xong → Khách báo thanh toán → Thợ xác nhận đã thu → Khách đánh giá. | Hai máy tự chuyển màn hình realtime không cần tải lại; tổng tiền khớp nhau 100%; thu nhập hôm nay/tuần/tháng trên `MotoDrive` tự tăng đúng giá trị đơn. | Đã cài đặt & sẵn sàng demo |
| **TC-02** | **Luồng lỗi 1 — Hồ sơ chưa duyệt:** Đăng ký tài khoản thợ mới (hoặc chuyển trạng thái sang `PENDING` ở mục *Giấy tờ xác minh*), thử gạt bật *Sẵn sàng nhận đơn*. | Công tắc bị chặn, hiện banner đỏ + Toast giải thích lý do, không hiển thị đơn mới. | Đã cài đặt + Unit Test |
| **TC-03** | **Luồng lỗi 2 — Hai thợ nhận trùng 1 đơn:** Hai thiết bị đăng nhập 2 tài khoản `MotoDrive` cùng mở 1 đơn `SEARCHING` và bấm *Nhận đơn* đồng thời. | Firestore Transaction chỉ chấp nhận duy nhất 1 thợ; máy còn lại báo Toast `"Đơn đã có thợ khác nhận hoặc đã bị hủy"`. | Đã cài đặt (`runTransaction`) |
| **TC-04** | **Luồng lỗi 3 — Khách từ chối / yêu cầu sửa báo giá:** Thợ gửi báo giá v1 → Khách bấm *Sửa giá* nhập lý do → Thợ thấy cảnh báo đỏ, sửa hạng mục gửi v2 → Khách bấm *Đồng ý sửa*. | Báo giá tăng lên v2, không tự động chuyển sang `REPAIRING` khi v1 bị từ chối; chỉ sửa khi v2 được duyệt. | Đã cài đặt + Unit Test |
| **TC-05** | **Luồng lỗi 4 — Hủy đơn & Báo cáo sự cố:** Thợ bấm *Báo cáo* gửi sự cố (ghi vào `reports`) hoặc bấm *Hủy đơn* chọn lý do `"Khách không có mặt"`. | `MotoCare` nhận thông báo đơn đã bị hủy và chuyển về lịch sử Đã hủy; thu nhập không bị cộng. | Đã cài đặt + Unit Test |

---

## Chương 6: Kết luận và hướng phát triển

### 6.1. Kết quả đạt được
- Xây dựng hoàn chỉnh và đồng bộ 100% hai chiều qua Firebase giữa **MotoCare** và **MotoDrive** (gỡ bỏ toàn bộ màn hình mô phỏng, thay bằng lắng nghe realtime thực tế).
- Hoàn thiện trọn vẹn luồng nghiệp vụ trọng tâm: Đăng nhập/Đăng ký/Xác minh hồ sơ, Định vị GPS & Chỉ đường Google Maps, Giao dịch nguyên tử chống nhận trùng đơn, Chat realtime kèm hình ảnh, Lập/Chỉnh sửa báo giá nhiều hạng mục, Tách bạch sửa xong & thanh toán đối soát, Hủy đơn có lý do, Báo cáo sự cố và Thống kê thu nhập theo Ngày/Tuần/Tháng.
- Mã nguồn được tổ chức sạch theo phân tầng (`domain`, `data`, `ui`), biên dịch sạch cả 2 APK và đạt 100% pass trên bộ Unit Test.

### 6.2. Hạn chế và hướng phát triển (Phiên bản V2)
- **Bản đồ trực quan nhúng trong app:** Tích hợp Google Maps SDK / OpenStreetMap vẽ tuyến đường di chuyển trực tiếp của thợ trên màn hình theo dõi (hiện V1 dùng nút Chỉ đường mở Google Maps ngoài).
- **Thông báo đẩy nền (FCM):** Bổ sung Cloud Functions + Firebase Cloud Messaging để đổ chuông báo đơn mới ngay cả khi thợ tắt màn hình.
- **Xác thực OTP SMS & Đối soát VietQR tự động:** Tích hợp cổng SMS OTP và webhook ngân hàng tự động xác nhận chuyển khoản thay vì thợ tự xác nhận đối soát.
- **Trang quản trị Web Admin:** Xây dựng portal duyệt giấy tờ thợ, xử lý khiếu nại từ collection `reports` và theo dõi thống kê toàn hệ thống.

---

## Phụ lục A: Hướng dẫn cấu hình Firebase Console trước buổi báo cáo

Trước khi chạy thử 2 máy, hãy kiểm tra 2 mục sau trên [Firebase Console](https://console.firebase.google.com/) (chọn project **`motodrive-784f4`**):

1. **Authentication → Sign-in method & Settings:** Bật **Email/Password** và vào *Settings → User actions* tích bật **`Enable create (sign-up)`** → **Save**.
2. **Firestore Database → Rules:** Mở file [firestore.rules](file:///D:/LTTBDD/MotoDrive/firestore.rules), copy toàn bộ nội dung dán vào tab **Rules** trên Firebase Console và bấm **Publish**.
3. **Remote Config (Tạo 7 tham số động):** Vào **Run → Remote Config → Create configuration**, thêm các key `price_per_km` (`10000`), `rain_fee` (`10000`), `night_fee` (`15000`), `is_raining_mode` (`true`), `order_accept_timeout_sec` (`60`), `platform_fee_percent` (`10`), `announcement_banner` (`""`) rồi bấm **Publish changes**.
4. **Chuẩn bị sẵn 2 tài khoản Email/Password** (hoặc đăng ký trực tiếp ngay trên 2 app):
   - Tài khoản Khách hàng (đăng nhập trên **MotoCare**): VD `khach@demo.com` / `123456`
   - Tài khoản Thợ chính (đăng nhập trên **MotoDrive**): VD `tho@demo.com` / `123456` (mặc định gắn `tech_1`, trạng thái `APPROVED`)

---

## Phụ lục B: Kịch bản Demo trực tiếp trên 2 thiết bị Android

Đặt **Máy A (MotoCare – Khách)** và **Máy B (MotoDrive – Thợ)** cạnh nhau để giảng viên quan sát đồng bộ realtime:

1. **Bước 1 — Chuẩn bị & Đăng nhập (1 phút):**
   - Máy B mở `MotoDrive`, đăng nhập tài khoản thợ, cấp quyền GPS → địa chỉ thật hiện lên thanh vị trí trên cùng, công tắc **Sẵn sàng nhận đơn** đang bật.
   - *(Demo luồng lỗi nhanh)* Vào tab **Tài khoản → Giấy tờ xác minh**, chọn **Chờ duyệt (PENDING)** → quay ra Trang chủ thử gạt bật nhận đơn → app chặn và báo đỏ `"Hồ sơ đang chờ duyệt"`. Sau đó đổi lại **Đã duyệt (APPROVED)** và bật lại nhận đơn.
2. **Bước 2 — Khách đặt cứu hộ (1 phút):**
   - Máy A mở `MotoCare` → bấm **Cứu hộ xe máy** → chọn **Xe chết máy** → nhập dòng xe `Honda Vision`, biển số `59X1-123.45`, mô tả `"Đề không nổ"`, bấm **Vị trí của tôi** lấy GPS thật → bấm **Gửi yêu cầu cứu hộ**.
   - Máy A chuyển sang màn **Đang tìm thợ…** (chờ thật, không tự nhảy).
3. **Bước 3 — Thợ nhận đơn realtime & Liên hệ (1 phút):**
   - Ngay lập tức Máy B hiện thẻ **Đơn mới** với đầy đủ tên khách, xe, biển số, mô tả, địa chỉ → bấm **Xem đơn → Nhận đơn**.
   - Máy A lập tức tự chuyển sang màn **Thợ đang đến**!
   - Thử bấm **Chat** trên Máy B gửi tin `"Anh đang tới khoảng 5 phút"` (kèm 1 ảnh) → hiện tức thì trên `ChatScreen` của Máy A; bấm **Chỉ đường** mở Google Maps.
4. **Bước 4 — Lập báo giá & Demo từ chối/sửa lại (1,5 phút):**
   - Máy B bấm **Đã tới & Lập báo giá** → nhập chẩn đoán `"Hỏng bugi"`, 2 dòng: Tiền công `50.000đ` + Bugi NGK `85.000đ` → bấm **Gửi báo giá**.
   - Máy A tự chuyển sang màn **Báo giá sửa chữa** hiển thị đúng 2 dòng + phí di chuyển + tổng tiền.
   - *(Demo luồng lỗi báo giá)* Máy A bấm **Sửa giá**, nhập `"Giảm tiền công còn 40k"` → Máy B lập tức hiện khung cảnh báo đỏ với lý do của khách và nút **Chỉnh sửa & Gửi lại báo giá**.
   - Máy B sửa Tiền công thành `40.000đ` và gửi lại (v2) → Máy A cập nhật giá mới → bấm **Đồng ý sửa** → cả 2 máy chuyển sang **Đang sửa chữa**.
5. **Bước 5 — Hoàn thành, Thanh toán đối soát & Thu nhập (1 phút):**
   - Máy B bấm **Đã sửa xong · Yêu cầu thanh toán** → Máy A tự nhảy sang màn **Thanh toán** (trạng thái *"Đã sửa xong · Chưa thanh toán"*).
   - Máy A chọn **Chuyển khoản / QR** → bấm **Xác nhận đã trả** → trạng thái đổi thành *"Chờ thợ xác nhận thanh toán"*.
   - Máy B thấy thông báo khách đã báo chuyển khoản → bấm **Xác nhận đã thu tiền** → Máy A tự chuyển sang màn **Đánh giá dịch vụ** (chọn 5 sao & gửi), đồng thời tab **Thu nhập** trên Máy B tự động cộng tiền, hiển thị rõ **Phí nền tảng (10%)** và **Thực nhận**, cập nhật biểu đồ Tuần/Tháng + danh sách giao dịch!
6. **Bước 6 — Demo Firebase Remote Config trực tiếp (30 giây):**
   - Mở màn **Xác nhận yêu cầu** trên Máy A (`MotoCare`) thấy *Phụ phí thời tiết* đang là `10.000đ`.
   - Trên Firebase Console → **Remote Config**, sửa `rain_fee` thành `25000` (hoặc sửa `platform_fee_percent` thành `5`, thêm chữ vào `announcement_banner`) → bấm **Publish changes**.
   - Bấm **Làm mới giá** trên Máy A (hoặc mở lại tab **Thu nhập** / **Trang chủ**) → giá mới và banner lập tức cập nhật không cần build lại app!

---

## Phụ lục C: Dàn ý 12 Slide thuyết trình bảo vệ đồ án

1. **Slide 1 — Trang bìa:** Tên đề tài, tên môn học, danh sách thành viên nhóm, giảng viên hướng dẫn.
2. **Slide 2 — Bài toán thực tế & Mục tiêu:** 3 nỗi đau khi hỏng xe máy giữa đường → giải pháp 2 ứng dụng đồng bộ realtime MotoCare & MotoDrive.
3. **Slide 3 — Kiến trúc tổng thể hệ thống:** Sơ đồ 2 app Android Kotlin/Compose kết nối chung Firebase Project `motodrive-784f4` (Auth + Cloud Firestore).
4. **Slide 4 — Thiết kế cơ sở dữ liệu NoSQL (Firestore):** Cấu trúc 5 collection (`users`, `technicians`, `orders`, `messages`, `reports`) và Security Rules.
5. **Slide 5 — Máy trạng thái đơn hàng hai chiều:** Sơ đồ `SEARCHING → ON_THE_WAY → QUOTE (v1/v2) → REPAIRING → WAIT_PAY → DONE / CANCELLED`.
6. **Slide 6 — Chức năng & Giao diện MotoCare (Khách hàng):** Chụp màn hình Trang chủ, Đặt cứu hộ GPS, Theo dõi thợ, Báo giá, Thanh toán.
7. **Slide 7 — Chức năng & Giao diện MotoDrive (Thợ sửa xe):** Chụp màn hình Trang chủ nhận đơn, Chi tiết đơn & Form báo giá, Chat ảnh, Thu nhập Tuần/Tháng, Tài khoản tinh gọn.
8. **Slide 8 — Cơ chế kỹ thuật nổi bật 1:** Chống nhận trùng đơn bằng **Firestore Atomic Transaction** & kiểm soát hồ sơ `APPROVED + GPS`.
9. **Slide 9 — Cơ chế kỹ thuật nổi bật 2:** Báo giá đa phiên bản, tách bạch `WAIT_PAY` với `DONE`, và Chat realtime ảnh nén Base64.
10. **Slide 10 — Kiểm thử phần mềm:** Kết quả 13 Unit Test JUnit 4 (100% pass) + 5 kịch bản kiểm thử tích hợp (1 luồng chuẩn + 4 luồng lỗi).
11. **Slide 11 — Demo trực tiếp trên 2 thiết bị:** Thực hiện trực tiếp kịch bản ở Phụ lục B.
12. **Slide 12 — Kết luận & Hướng phát triển V2:** Tổng kết kết quả đạt được, lộ trình nâng cấp (Google Maps SDK, FCM, VietQR tự động, Web Admin) và Q&A.
