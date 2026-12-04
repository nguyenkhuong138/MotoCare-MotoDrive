# Spec: MotoDrive ↔ MotoCare Two-Way Firebase Sync & Report — V1

## Assumptions
1. Hai ứng dụng Android (`MotoDrive` tại `D:\LTTBDD\MotoDrive` và `MotoCare` tại `D:\LTTBDD\MotoCare`) cùng kết nối chung 1 project Firebase `motodrive-784f4` (Authentication Email/Password + Cloud Firestore).
2. Tài khoản thợ mặc định khi demo vẫn tương thích với `tech_1` (`id = 1`) bên MotoCare để giữ nguyên danh sách thợ mẫu, đồng thời hỗ trợ đăng ký tài khoản thợ mới có hồ sơ & trạng thái xác minh trên Firestore (có chế độ demo bật/tắt trạng thái duyệt hồ sơ để kiểm thử quy tắc "chưa duyệt không được nhận đơn").
3. Giao diện giữ nguyên bộ màu/design tokens hiện có của từng app (`MotoDrive`: Compose Material 3; `MotoCare`: `Brand`, `White`, `Bg`, `Ink`, `Navigator`/`LocalNav`) và giữ nút "Chỉ đường" mở app Google Maps ngoài (không nhúng Google Maps SDK).
4. Báo giá trên Firestore dùng cấu trúc danh sách hạng mục linh hoạt (`quoteItems`) để thợ nhập tiền công/phụ tùng thật và khách xem đúng từng dòng trên MotoCare, hỗ trợ cả đồng ý và từ chối/yêu cầu chỉnh sửa báo giá.
5. Tài liệu báo cáo môn học sẽ được xuất dưới dạng Markdown chuẩn học thuật (dễ copy sang Word/Google Docs) kèm dàn ý slide & kịch bản demo 2 máy, cập nhật toàn bộ kiến trúc từ PostgreSQL sang Firebase/Firestore cho khớp với sản phẩm thực tế.

---

## Objective
Hoàn thiện đồng bộ hai chiều theo thời gian thực qua Firebase giữa **MotoDrive** (ứng dụng dành cho thợ sửa xe/cứu hộ) và **MotoCare** (ứng dụng khách hàng), vá toàn bộ các nút bấm rỗng/lỗi đồng bộ hiện có, dọn sạch cấu trúc mã nguồn `MotoDrive`, và biên soạn bộ tài liệu báo cáo môn Lập trình thiết bị di động kịp hạn **thứ 7 tuần này**.

### Người dùng & Bối cảnh
- **Người dùng:** Nhóm sinh viên demo trực tiếp trên 2 thiết bị Android (hoặc 2 Emulator) và nộp báo cáo + mã nguồn cho giảng viên.
- **Vấn đề hiện tại:** Hai app đã nối chung project Firebase `motodrive-784f4`, nhưng còn 5 điểm lệch pha (MotoCare tự giả lập sau 4 giây, không có listener realtime cho đơn đang chạy, thiếu thông tin xe/SĐT khi gửi đơn, chat bên MotoCare là local, chưa có form báo giá thật, nút Hủy/Báo cáo bên MotoDrive đang rỗng, lệch document `technicians/tech_1` vs `technicians/{uid}`, và code `MotoDrive` bị nhân đôi/lồng thư mục).

### Phạm vi chức năng V1

#### 1. Shared Firestore Schema Contract (`motodrive-784f4`)
- **`orders/{orderIdWithoutHash}`** *(giữ nguyên toàn bộ trường cũ + bổ sung trường đồng bộ)*:
  - Định danh & khách: `id` (`"#MC24677"`), `userId`, `customerName`, `contactPhone`, `service`, `isRescue`, `time`, `createdAt`, `updatedAt`.
  - Xe & vị trí: `vehicle`, `plate`, `description`, `note`, `address`, `distanceKm`, `customerLat`, `customerLng`.
  - Phân công & trạng thái: `techId` (`Int?`), `techUid` (`String?`), `techName` (`String?`), `status` (`SEARCHING` | `ON_THE_WAY` | `QUOTE` | `REPAIRING` | `WAIT_PAY` | `DONE` | `CANCELLED`).
  - Phí & báo giá: `travelFee`, `surcharge`, `quoteDiagnosis`, `quoteItems` (`List<{group, name, qty, unitPrice, price}>`), `quoteStatus` (`""` | `PENDING` | `APPROVED` | `REJECTED`), `quoteVersion` (`Int`), `quoteRejectReason` (`String`), `total` (`Int`).
  - Thanh toán, hủy & đánh giá: `paymentMethod` (`CASH` | `TRANSFER`), `paymentStatus` (`UNPAID` | `PENDING_VERIFY` | `PAID`), `cancelReason`, `cancelledBy` (`customer` | `technician`), `rating`, `ratingComment`.
- **`orders/{orderIdWithoutHash}/messages/{msgId}`** *(Chat 2 chiều realtime)*:
  - `senderId` (Firebase Auth `uid`), `senderRole` (`customer` | `technician`), `text`, `imageBase64`, `createdAt` (`serverTimestamp`).
- **`technicians/tech_{techId}`** *(thống nhất 1 document duy nhất cho trạng thái online, GPS và thông tin thợ)*:
  - Giữ các trường hiện có của MotoCare (`id`, `initials`, `name`, `type`, `rating`, `reviews`, `distanceKm`, `etaMin`, `services`, `about`, `area`, `hours`, `completed`, `vehicle`, `phone`, `active`, `prices`, `colorIndex`) + bổ sung `uid`, `lat`, `lng`, `verificationStatus` (`PENDING` | `APPROVED` | `REJECTED`), `updatedAt`.
- **`users/{uid}`**:
  - Khách (`role = "customer"`): giữ nguyên schema hiện tại của MotoCare.
  - Thợ (`role = "technician"`): `name`, `phone`, `email`, `area`, `services`, `vehicle`, `experience`, `techId`, `verificationStatus`, `updatedAt`.
- **`reports/{reportId}`** *(Báo cáo sự cố / Khiếu nại từ cả 2 app)*:
  - `orderId`, `reporterUid`, `reporterRole`, `category`, `description`, `status` (`RECEIVED` | `PROCESSING` | `RESOLVED`), `createdAt`.

#### 2. Luồng trạng thái hai chiều (Two-Way State Machine)
```
[MotoCare] Tạo đơn ──► SEARCHING (techId = null)
                           │
[MotoDrive] Nhận đơn ──────▼ (Firestore Transaction nguyên tử, chống 2 thợ nhận trùng)
                       ON_THE_WAY (techId, techUid)
                           │
[MotoDrive] Nhập & gửi ────▼ (quoteItems, quoteDiagnosis, quoteStatus = PENDING, quoteVersion++)
                         QUOTE ◄─────────────────────────────┐
                         │   │                               │
    Khách yêu cầu sửa ───┘   └─── Khách đồng ý               │ (Thợ sửa & gửi lại)
  (quoteStatus = REJECTED)             │                     │
         └─────────────────────────────┼─────────────────────┘
                                       ▼
                                  REPAIRING (quoteStatus = APPROVED)
                                       │
[MotoDrive] Sửa xong ──────────────────▼ (paymentStatus = UNPAID)
                                   WAIT_PAY
                                       │
  Tiền mặt: Thợ xác nhận đã thu        │  Chuyển khoản: Khách gửi xác nhận (PENDING_VERIFY)
  hoặc Khách xác nhận thanh toán ──────▼  → Thợ xác nhận đối soát (PAID)
                                     DONE (paymentStatus = PAID, cộng thu nhập realtime)

* Hủy đơn hợp lệ từ SEARCHING / ON_THE_WAY / QUOTE ──► CANCELLED (ghi cancelReason, cancelledBy).
```

#### 3. Các hạng mục trên `MotoDrive`
1. **Dọn cấu trúc dự án:** Gỡ thư mục lồng lặp `app/src/main/java/com/example/motordrive/app/src/main/java/...`, tổ chức lại gọn theo package chuẩn (`data/`, `domain/`, `ui/theme/`, `ui/components/`, `ui/screens/`), xóa dead code trùng lặp, dọn `app/build.gradle.kts` & `AndroidManifest.xml`.
2. **Đăng nhập, Đăng ký, Hồ sơ & Xác minh thợ:**
   - Thêm màn **Đăng ký tài khoản thợ** (Email, Mật khẩu, Họ tên, SĐT, Khu vực, Dịch vụ, Phương tiện) + **Quên mật khẩu**.
   - Lưu/đọc hồ sơ thợ thật từ Firestore (`users/{uid}` & `technicians/tech_{techId}`).
   - Hiển thị trạng thái duyệt hồ sơ (`Chờ duyệt` / `Đã duyệt` / `Bị từ chối`); **chặn bật "Đang nhận đơn" và chặn nhận đơn nếu chưa `APPROVED`** (có nút chuyển nhanh trạng thái trong màn Giấy tờ xác minh để tiện test/demo trên lớp).
   - Kích hoạt 3 mục menu trong `AccountScreen` (Hồ sơ cá nhân có chỉnh sửa, Dịch vụ của tôi, Giấy tờ xác minh) — giữ menu gọn, không có Hub/Điểm vi phạm/Cấp độ.
3. **Trang chủ, GPS & Đơn hàng:**
   - Đồng bộ GPS + trạng thái `active` vào cùng 1 document `technicians/tech_{techId}`; hiện địa chỉ chữ thật (Geocoder) + gắn sự kiện cho nút định vị `MyLocation`; yêu cầu GPS khi bật nhận đơn.
   - Bỏ dòng text debug màu cam khỏi UI chính; gắn `MessageToast()` ở root để hiện mọi thông báo lỗi (nhận trùng đơn, mất mạng, thiếu quyền).
   - Ẩn tab `Đơn mới` trong `OrdersScreen` khi đang ở trạng thái Tạm nghỉ; thêm bộ đếm thời gian chờ trên thẻ đơn mới.
4. **Chi tiết đơn, Báo giá, Hủy đơn, Báo cáo & Thanh toán:**
   - Chỉ hiện hàng 4 nút (`Chat | Gọi khách | Báo cáo | Hủy đơn`) ở chế độ phù hợp (ẩn khi `NEW`, chỉ hiện Báo cáo khi `DONE`).
   - **Form Báo giá:** Nhập chẩn đoán, thêm/xóa các dòng tiền công & phụ tùng (tên, số lượng > 0, đơn giá >= 0), tự cộng phí di chuyển + phụ phí, hiển thị tổng tiền VNĐ; hỗ trợ chỉnh sửa & gửi lại khi khách từ chối báo giá (`quoteStatus == REJECTED`).
   - **Hủy đơn & Báo cáo sự cố:** Chọn lý do hủy/loại sự cố + ghi chú → ghi lên Firestore (`orders` / `reports`) và đồng bộ ngay sang MotoCare.
   - **Thanh toán & Đối soát:** Phân biệt rõ `WAIT_PAY` ("Đã sửa xong – Chưa thanh toán") và `DONE` ("Đã thanh toán"); cho thợ xác nhận đã nhận tiền mặt hoặc xác nhận đã nhận chuyển khoản.
   - **Thu nhập:** Sửa tab `Tuần này` / `Tháng này` tính và vẽ biểu đồ thật từ đơn `DONE` (không cộng trùng).

#### 4. Các hạng mục trên `MotoCare`
1. **Gửi đầy đủ thông tin đơn lên Firestore:** Bổ sung `vehicle`, `plate`, `description`, `note`, `customerName`, `contactPhone`, `distanceKm`, `customerLat`, `customerLng` (lấy từ `LocationHelper`) vào `orderToMap()`.
2. **Lắng nghe đơn đang chạy realtime (`addSnapshotListener`):**
   - Trong `SearchingScreen`: bỏ `delay(4000)` tự gán thợ; tự động chuyển sang `TrackingScreen` khi thợ trên MotoDrive bấm Nhận đơn (`status -> ON_THE_WAY`).
   - Trong `SearchingScreen`, `TrackingScreen`, `QuoteScreen`, `RepairingScreen`, `PaymentScreen`: tự động đồng bộ chuyển màn hình theo `status` từ Firestore và **gỡ hẳn** các nút `"Mô phỏng..."` (`delay(4000)`, `"Mô phỏng: không tìm thấy thợ"`, `"Mô phỏng: thợ đã tới & gửi báo giá"`, `"Mô phỏng: thợ đã sửa xong"`) để đồng bộ 100% thật qua Firebase.
   - Đồng bộ realtime danh sách lịch sử khi đơn chuyển sang `DONE` hoặc `CANCELLED`.
3. **Hiển thị Báo giá thật từ Firestore:** `QuoteScreen`, `RepairingScreen`, `PaymentScreen` đọc `quoteItems`, `quoteDiagnosis`, `total` từ Firestore (fallback sang dữ liệu mẫu chỉ khi đơn cũ chưa có `quoteItems`); bổ sung nút **"Yêu cầu sửa báo giá"** (ghi `quoteStatus = REJECTED` kèm lý do) bên cạnh **"Đồng ý sửa"** và **"Từ chối & Hủy đơn"**.
4. **Nối Chat realtime 2 chiều & Khiếu nại Firestore:**
   - `ChatScreen` đọc/ghi subcollection `orders/{orderId}/messages` khớp hoàn toàn schema với `MotoDrive` (hỗ trợ cả tin nhắn chữ và ảnh Base64).
   - `SupportScreen` lưu khiếu nại vào collection `reports` trên Firestore.

#### 5. Tài liệu báo cáo môn học
- Tạo báo cáo hoàn chỉnh tại `D:\LTTBDD\MotoDrive\docs\report\BAO_CAO_MOTODRIVE_MOTOCARE.md` gồm: tổng quan hệ thống, kiến trúc Firebase/Firestore (thay thế PostgreSQL trong bản nháp cũ), thiết kế CSDL NoSQL + Firestore Security Rules, sơ đồ luồng nghiệp vụ hai chiều, danh sách màn hình & chức năng thực tế của 2 app, kết quả kiểm thử (unit test + kịch bản demo 2 máy + 3 luồng lỗi), và dàn ý slide thuyết trình.

---

## Tech Stack
- **Ngôn ngữ & UI:** Kotlin `2.2.10`, Jetpack Compose BOM `2026.02.01`, Material 3, Android Gradle Plugin `9.4.1`, JVM target `11`, `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`.
- **Backend duy nhất:** Firebase Project `motodrive-784f4` — Firebase Auth (`Email/Password`), Cloud Firestore (Realtime Snapshot Listeners + Transactions).
  - `MotoCare`: Firebase BOM `34.0.0` (Version Catalog `gradle/libs.versions.toml`).
  - `MotoDrive`: Firebase BOM `33.7.0` (chuyển sang khai báo chuẩn trong `gradle/libs.versions.toml` cho gọn), `navigation-compose:2.8.4`, `play-services-location:21.3.0`, `material-icons-extended`.
- **Kiểm thử:** JUnit 4 (`junit:4.13.2`).

---

## Commands
- **Kiểm thử Unit Test (`MotoDrive`):**
  ```powershell
  Set-Location "D:\LTTBDD\MotoDrive"; .\gradlew.bat testDebugUnitTest
  ```
- **Build Debug APK (`MotoDrive`):**
  ```powershell
  Set-Location "D:\LTTBDD\MotoDrive"; .\gradlew.bat assembleDebug
  ```
- **Kiểm thử Unit Test (`MotoCare`):**
  ```powershell
  Set-Location "D:\LTTBDD\MotoCare"; .\gradlew.bat testDebugUnitTest
  ```
- **Build Debug APK (`MotoCare`):**
  ```powershell
  Set-Location "D:\LTTBDD\MotoCare"; .\gradlew.bat assembleDebug
  ```

---

## Project Structure

### `D:\LTTBDD\MotoDrive` (sau khi dọn đường dẫn lồng lặp)
```text
app/src/main/java/com/example/motordrive/
  MainActivity.kt              → Entry Activity, xin quyền vị trí, root Compose
  domain/
    OrderLogic.kt              → Logic thuần: chuyển trạng thái, tính báo giá, validate, định dạng tiền
  data/
    Models.kt                  → Order, QuoteItem, TechnicianProfile, IncidentReport, Transaction
    OrderRepo.kt               → Firestore realtime orders, transaction nhận đơn, báo giá, hủy/báo cáo, thu nhập
    AuthRepo.kt                → Firebase Auth (đăng nhập, đăng ký, quên mật khẩu) & hồ sơ thợ Firestore
    LocationService.kt         → Lấy GPS + Geocoder đổi địa chỉ tiếng Việt
  ui/
    theme/Theme.kt             → Bảng màu & Material 3 theme
    components/Common.kt       → IconBox, OrderCard, Panel, MessageToast, OrderActionButtons
    screens/
      AuthScreens.kt           → LoginScreen, RegisterScreen
      HomeScreen.kt            → Bản đồ, trạng thái nhận đơn, đơn mới gần nhất
      OrdersScreen.kt          → 3 tab Đơn mới / Đang làm / Lịch sử
      OrderDetailScreen.kt     → Chi tiết đơn, chuyển trạng thái, dialog Báo giá / Hủy / Báo cáo / Chat
      IncomeScreen.kt          → Thống kê hôm nay / tuần / tháng & lịch sử giao dịch
      AccountScreen.kt         → Hồ sơ cá nhân, Dịch vụ, Giấy tờ xác minh, Cài đặt, Đăng xuất
app/src/test/java/com/example/motordrive/
  OrderLogicTest.kt            → JUnit test cho logic nghiệp vụ thuần
docs/report/
  BAO_CAO_MOTODRIVE_MOTOCARE.md → Tài liệu báo cáo nộp môn học & kịch bản demo
```

### `D:\LTTBDD\MotoCare` (chỉ sửa các file cần thiết để khớp 2 chiều)
```text
app/src/main/java/
  data/Models.kt               → Bổ sung các trường đồng bộ trên Order & QuoteItem
  data/AppState.kt             → Giữ lat/lng, quoteItems thật, xử lý trạng thái từ Firestore
  data/FirebaseRepo.kt         → Ghi đủ trường đơn hàng, thêm snapshot listener cho đơn đang chạy & chat realtime & reports
  ui/screens/BookingScreens.kt → Lưu lat/lng từ LocationHelper; SearchingScreen lắng nghe realtime thay cho delay(4000)
  ui/screens/OrderScreens.kt   → Đồng bộ tự chuyển màn hình theo Firestore; hiển thị báo giá thật + yêu cầu sửa báo giá
  ui/screens/OtherScreens.kt   → ChatScreen nối Firestore realtime; SupportScreen ghi collection reports
app/src/test/java/com/example/motocare/
  OrderSyncLogicTest.kt        → JUnit test cho tính tổng báo giá & mapping trạng thái
```

---

## Code Style
- Dùng Kotlin idioms (`data class`, `when`, immutable collections, null-safety); tách toàn bộ logic tính toán/kiểm tra điều kiện ra hàm thuần trong `domain/` để test không phụ thuộc Android framework.
- Thông báo lỗi/nhãn giao diện hoàn toàn bằng **tiếng Việt rõ ràng, không lộ stack trace**.
- Ví dụ chuẩn cho logic thuần có thể viết unit test:

```kotlin
object OrderLogic {
    fun calculateQuoteTotal(items: List<QuoteItem>, travelFee: Int, surcharge: Int): Int {
        require(items.all { it.qty > 0 && it.unitPrice >= 0 }) { "Số lượng phải > 0 và đơn giá không âm" }
        return items.sumOf { it.qty * it.unitPrice } + travelFee.coerceAtLeast(0) + surcharge.coerceAtLeast(0)
    }

    fun canGoOnline(verificationStatus: String, hasLocationPermission: Boolean): Boolean =
        verificationStatus == "APPROVED" && hasLocationPermission
}
```

---

## Testing Strategy
- **Unit Tests (JUnit 4 — chạy nhanh trên JVM):**
  - Tính tổng báo giá (`tiền công + phụ tùng + phí di chuyển + phụ phí`), kiểm tra validate số lượng > 0, đơn giá >= 0.
  - Quy tắc chuyển trạng thái hợp lệ (không nhảy cóc sang `REPAIRING` khi báo giá chưa duyệt; không tự động `DONE` khi chưa thanh toán).
  - Quy tắc chặn bật nhận đơn khi hồ sơ chưa `APPROVED` hoặc chưa cấp quyền GPS.
  - Tính thu nhập ngày / tuần / tháng chỉ từ đơn `DONE`, không tính `CANCELLED` và không cộng trùng.
- **Build Gate:** Cả 2 lệnh `.\gradlew.bat testDebugUnitTest` và `.\gradlew.bat assembleDebug` phải pass trên cả `MotoDrive` và `MotoCare`.
- **Kiểm thử thủ công 2 thiết bị (Demo Acceptance):** Chạy trọn 1 luồng chuẩn + ít nhất 3 luồng lỗi (hồ sơ chưa duyệt không bật được nhận đơn; 2 thợ nhận cùng 1 đơn; khách từ chối báo giá rồi thợ sửa và gửi lại).

---

## Boundaries
- **Always:**
  - Chạy `testDebugUnitTest` và `assembleDebug` trên cả 2 repo sau mỗi lát cắt thay đổi.
  - Giữ tương thích ngược schema Firestore giữa `MotoCare` và `MotoDrive`.
  - Validate mọi đầu vào (email, mật khẩu, số lượng > 0, đơn giá >= 0, lý do hủy không rỗng).
- **Ask first:**
  - Thay đổi `applicationId`, package name, hoặc file `google-services.json`.
  - Thêm thư viện bên thứ 3 mới có yêu cầu API Key hoặc trả phí.
- **Never:**
  - Hardcode API key, mật khẩu thật, hoặc bí mật vào mã nguồn.
  - Thêm các mục bị cấm (`Hub`, `Điểm đến của tôi`, `Điểm vi phạm`, `Cấp độ`) vào menu Tài khoản của `MotoDrive`.
  - Xóa/bỏ qua unit test đang fail để ép build xanh.

---

## Success Criteria
1. **Build & Test:** `.\gradlew.bat testDebugUnitTest` và `.\gradlew.bat assembleDebug` đều pass (exit code 0) ở cả `D:\LTTBDD\MotoDrive` và `D:\LTTBDD\MotoCare`.
2. **Đồng bộ đơn hai chiều:** Khách tạo đơn trên `MotoCare` → đơn xuất hiện realtime trên `MotoDrive` với đầy đủ tên khách, SĐT, dòng xe, biển số, mô tả, địa chỉ, tọa độ; thợ bấm **Nhận đơn** (Transaction nguyên tử) → `MotoCare` tự động chuyển sang màn hình **Thợ đang đến** mà không cần bấm nút mô phỏng.
3. **Báo giá & Từ chối/Sửa lại:** Thợ nhập tiền công + phụ tùng trên `MotoDrive` → `MotoCare` hiển thị đúng từng dòng & tổng tiền; khách bấm **Yêu cầu sửa báo giá** → `MotoDrive` cho chỉnh & gửi lại phiên bản mới → khách bấm **Đồng ý** → hai bên chuyển sang `REPAIRING`.
4. **Chat, Gọi, Chỉ đường, Hủy & Báo cáo:** 2 máy nhắn tin (và gửi ảnh) thấy nhau realtime; nút Gọi mở quay số/gọi đúng SĐT khách; nút Chỉ đường mở Google Maps đúng vị trí; Hủy đơn & Báo cáo sự cố ghi Firestore và đồng bộ trạng thái 2 bên.
5. **Thanh toán & Thu nhập:** Phân biệt rõ `WAIT_PAY` (Đã sửa xong – chưa thanh toán) và `DONE` (Đã thanh toán); sau khi hoàn tất, thu nhập hôm nay/tuần/tháng & lịch sử giao dịch trên `MotoDrive` tự cập nhật chính xác.
6. **Kiểm soát hồ sơ thợ & Dọn mã nguồn:** Hồ sơ chưa `APPROVED` không bật được nhận đơn; hết thư mục lồng lặp và dead code trong `MotoDrive`.
7. **Tài liệu báo cáo:** Có file báo cáo hoàn chỉnh tại `D:\LTTBDD\MotoDrive\docs\report\BAO_CAO_MOTODRIVE_MOTOCARE.md` khớp 100% kiến trúc Firebase, có kèm Firestore Security Rules và kịch bản demo 2 máy.

---

## Out of Scope (Deferred — V2 Backlog)
- **Server riêng + PostgreSQL (`motocare_db`):** Hoãn sang V2 vì nhóm đã chốt dùng Firebase làm backend duy nhất kịp hạn thứ 7.
- **Nhúng Google Maps SDK trực tiếp trong app:** Hoãn sang V2 vì cần cấu hình billing/API key Google Cloud; V1 dùng nền bản đồ gọn + mở Google Maps app ngoài bằng Intent.
- **SMS OTP số điện thoại thật:** Hoãn sang V2 vì Firebase Phone Auth gửi SMS thật cần gói Blaze & cấu hình SHA-1/reCAPTCHA; V1 dùng Email + Mật khẩu.
- **Cổng thanh toán ngân hàng / VietQR tự động đối soát & Ví nội bộ rút tiền:** Hoãn sang V2; V1 dùng xác nhận thanh toán hai bước giữa khách và thợ trên Firestore.
- **Firebase Cloud Messaging (FCM) khi tắt hẳn app:** Hoãn sang V2 vì cần backend/Cloud Functions gửi push; V1 dùng Firestore realtime listener.
- **Trang Web Admin duyệt hồ sơ & xử lý khiếu nại:** Hoãn sang V2; V1 cho phép quản lý trực tiếp trên Firebase Console hoặc nút chuyển trạng thái demo trong app.

---

## Open Questions
*(Đã chốt toàn bộ)*
- ~~Nút mô phỏng trên MotoCare~~ → **Đã chốt:** Gỡ hẳn toàn bộ nút mô phỏng và `delay(4000)`, đồng bộ 100% realtime qua Firebase giữa MotoCare và MotoDrive.
- ~~Khung tài liệu báo cáo~~ → **Đã chốt:** Viết theo khung báo cáo đồ án môn học đầy đủ (Tổng quan → Phân tích yêu cầu → Thiết kế Firebase/Firestore → Cài đặt & Giao diện → Kiểm thử & Kịch bản demo 2 máy → Kết luận + Dàn ý slide).
