# Task Checklist: MotoDrive ↔ MotoCare V1

Source plan: `tasks/plan.md` | Source spec: `SPEC.md`

---

- [x] **Task 1:** Dọn cấu trúc thư mục lồng lặp, dead code và cấu hình Gradle/Manifest trên `MotoDrive`
- [x] **Task 2:** Xây dựng `OrderLogic` thuần, bộ Unit Test (TDD — 10 test cases) và mở rộng `Models` trên `MotoDrive`
- [x] **Checkpoint 1:** `MotoDrive` pass `testDebugUnitTest` và `assembleDebug`
- [x] **Task 3:** Cập nhật `MotoCare` gửi đầy đủ thông tin đơn hàng + tọa độ GPS & lắng nghe realtime (gỡ `delay(4000)` và mô phỏng ở `SearchingScreen`)
- [x] **Task 4:** Cập nhật `MotoCare` tự động chuyển trạng thái theo Firestore, hiển thị Báo giá thật & Yêu cầu sửa báo giá (gỡ toàn bộ nút Mô phỏng) + `OrderSyncLogicTest` (3 test cases)
- [x] **Task 5:** Tách `OrderDetailScreen` và hoàn thiện Báo giá, Hủy đơn, Báo cáo sự cố, Xác nhận thanh toán, `MessageToast` trên `MotoDrive`
- [x] **Checkpoint 2:** Cả `MotoCare` và `MotoDrive` pass `testDebugUnitTest` và `assembleDebug`, khớp 100% schema `orders`
- [x] **Task 6:** Nối Chat realtime 2 chiều (`orders/{id}/messages` chữ + ảnh Base64) & Khiếu nại (`reports`) lên Firestore cho `MotoCare`
- [x] **Task 7:** Thêm Đăng ký, Quên mật khẩu, Hồ sơ thợ Firestore và quy tắc chặn nhận đơn khi chưa `APPROVED` trên `MotoDrive`
- [x] **Task 8:** Đồng bộ GPS/Địa chỉ thật vào `technicians/tech_{techId}`, tách sạch `HomeScreen`/`OrdersScreen`/`IncomeScreen` và sửa lọc Thu nhập Tuần/Tháng trên `MotoDrive`
- [x] **Checkpoint 3:** Cả `MotoDrive` và `MotoCare` pass toàn bộ Unit Tests và `assembleDebug` không cảnh báo/lỗi
- [x] **Task 9:** Rà soát chất lượng theo `SPEC.md`, xác nhận 2 file Debug APK đã build và tạo `firestore.rules`
- [x] **Task 10:** Biên soạn báo cáo đồ án hoàn chỉnh + Dàn ý 12 Slide + Kịch bản Demo 2 máy tại `docs/report/BAO_CAO_MOTODRIVE_MOTOCARE.md`
- [x] **Checkpoint 4:** Hoàn tất 10/10 tasks, đạt 7/7 Success Criteria trong `SPEC.md`
