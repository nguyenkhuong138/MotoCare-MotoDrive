# Implementation Plan: MotoDrive ↔ MotoCare Two-Way Firebase Sync & Report (V1)

Source spec: `SPEC.md`

## Overview
Hoàn thiện đồng bộ hai chiều realtime qua Firebase (`motodrive-784f4`) giữa ứng dụng thợ **MotoDrive** (`D:\LTTBDD\MotoDrive`) và ứng dụng khách **MotoCare** (`D:\LTTBDD\MotoCare`), dọn sạch cấu trúc mã nguồn `MotoDrive`, bổ sung các bước còn thiếu trong luồng demo bắt buộc (Báo giá thật, Hủy/Báo cáo, Chat 2 chiều, Đăng ký & Xác minh thợ, Thanh toán & Thu nhập Tuần/Tháng), và biên soạn trọn bộ tài liệu báo cáo đồ án khớp kiến trúc Firebase trước hạn **thứ 7 tuần này**.

## Architecture Decisions
1. **Giữ tương thích ngược Firestore Schema (Additive Only):** Không đổi tên các trường cũ đang chạy trên `orders` và `technicians`; chỉ bổ sung các trường mới (`vehicle`, `plate`, `description`, `customerName`, `contactPhone`, `customerLat/Lng`, `quoteItems`, `quoteStatus`, `quoteVersion`, `paymentMethod`, `paymentStatus`, `cancelReason`, `techUid`) để tránh gãy dữ liệu cũ.
2. **Thống nhất 1 document thợ (`technicians/tech_{techId}`):** Gộp trạng thái `active`, tọa độ GPS (`lat`, `lng`), trạng thái xác minh (`verificationStatus`), và thông tin hồ sơ về cùng `technicians/tech_{techId}` (kèm `users/{uid}` để ánh xạ `uid -> techId`), chấm dứt tình trạng ghi tách 2 document như hiện tại.
3. **Gỡ hoàn toàn giả lập trên `MotoCare`:** Thay `delay(4000)` và các nút `"Mô phỏng..."` bằng `addSnapshotListener` realtime cho `activeOrder` để 2 thiết bị tương tác thật 100% qua Firestore.
4. **Dọn cấu trúc `MotoDrive` trước khi thêm tính năng:** Tách `MainActivity.kt` (1.337 dòng) thành các package chuẩn (`domain/`, `data/`, `ui/theme/`, `ui/components/`, `ui/screens/`), xóa thư mục lồng lặp `app/src/main/java/com/example/motordrive/app/...` và dead code thừa để việc mở rộng & bảo trì không bị nhầm file.
5. **Tách Pure Domain Logic cho Unit Testing (TDD):** Đặt toàn bộ hàm tính báo giá, kiểm tra hợp lệ, chuyển trạng thái, kiểm tra quyền bật nhận đơn và thống kê thu nhập vào `OrderLogic.kt` (không phụ thuộc Android SDK) để chạy nhanh với JUnit 4.

## Dependency Graph
```text
[Task 1: Dọn cấu trúc MotoDrive & Gradle/Manifest]
        │
        ▼
[Task 2: Domain OrderLogic + Unit Tests + Models mới]
        │
        ├──► [Task 3: MotoCare gửi đủ trường & realtime Searching (bỏ giả lập)]
        │           │
        │           ▼
        │    [Task 4: MotoCare realtime Tracking/Quote/Repairing/Payment + Yêu cầu sửa giá]
        │           │
        │           ▼
        └──► [Task 5: MotoDrive OrderDetail + Form Báo giá + Hủy/Báo cáo + Thanh toán]
                    │
        ┌───────────┴──────────────┐
        ▼                          ▼
[Task 6: MotoCare Chat      [Task 7: MotoDrive Đăng ký,
 realtime & Reports]         Hồ sơ & Chặn chưa duyệt]
                                   │
                                   ▼
                            [Task 8: MotoDrive GPS thật,
                             Home/Orders & Thu nhập Tuần/Tháng]
                                   │
                    ┌──────────────┘
                    ▼
[Task 9: Kiểm tra full build/test & xuất firestore.rules]
        │
        ▼
[Task 10: Viết Tài liệu Báo cáo + Dàn ý Slide + Kịch bản Demo 2 máy]
```

## Task List

### Phase 1: Foundation & Cleanup
- [ ] Task 1: Dọn cấu trúc thư mục lồng lặp, dead code và cấu hình Gradle/Manifest trên `MotoDrive`
- [ ] Task 2: Xây dựng `OrderLogic` thuần, bộ Unit Test (TDD) và mở rộng `Models` trên `MotoDrive`

### Checkpoint 1: Foundation
- [ ] `MotoDrive`: `.\gradlew.bat testDebugUnitTest` và `.\gradlew.bat assembleDebug` pass sạch

### Phase 2: Core Two-Way Order & Quote Sync
- [ ] Task 3: Cập nhật `MotoCare` gửi đầy đủ thông tin đơn hàng & lắng nghe realtime (gỡ `delay(4000)` và mô phỏng ở `SearchingScreen`)
- [ ] Task 4: Cập nhật `MotoCare` tự động chuyển màn hình theo Firestore, hiển thị Báo giá thật & cho phép Yêu cầu sửa báo giá (gỡ toàn bộ nút Mô phỏng)
- [ ] Task 5: Cập nhật `MotoDrive` tách `OrderDetailScreen`, thêm Form Báo giá, Hủy đơn, Báo cáo sự cố, Xác nhận thanh toán và `MessageToast`

### Checkpoint 2: Core Two-Way Sync
- [ ] Cả `MotoCare` và `MotoDrive` pass `testDebugUnitTest` và `assembleDebug`
- [ ] Khớp 100% schema `orders` (trạng thái, báo giá, thanh toán, hủy đơn) giữa 2 app

### Phase 3: Chat, Technician Profile/Verification, GPS & Income
- [ ] Task 6: Nối Chat realtime 2 chiều (`orders/{id}/messages`) và Khiếu nại (`reports`) lên Firestore cho `MotoCare`
- [ ] Task 7: Thêm Đăng ký, Quên mật khẩu, Hồ sơ thợ Firestore và quy tắc chặn nhận đơn khi chưa `APPROVED` trên `MotoDrive`
- [ ] Task 8: Đồng bộ GPS/địa chỉ thật vào `technicians/tech_{techId}`, hoàn thiện `HomeScreen`/`OrdersScreen` và sửa lọc Thu nhập Tuần/Tháng trên `MotoDrive`

### Checkpoint 3: Feature Complete
- [ ] Cả 2 repo pass toàn bộ Unit Tests và `assembleDebug`
- [ ] Không còn nút bấm rỗng, hardcode hồ sơ hay lệch document Firestore

### Phase 4: Verification & Academic Report
- [ ] Task 9: Rà soát tiêu chí nghiệm thu `SPEC.md`, kiểm thử hồi quy build/test 2 app và tạo `firestore.rules`
- [ ] Task 10: Biên soạn báo cáo đồ án môn học hoàn chỉnh (`docs/report/BAO_CAO_MOTODRIVE_MOTOCARE.md`) kèm dàn ý slide & kịch bản demo 2 máy

### Checkpoint 4: Ready for Saturday Defense
- [ ] Đạt toàn bộ 7 tiêu chí thành công trong `SPEC.md`
- [ ] Sẵn sàng bàn giao để bạn chạy kiểm thử trên 2 máy và nộp báo cáo

## Risks and Mitigations
| Risk | Impact | Mitigation |
|------|--------|------------|
| Firestore Security Rules hiện tại chặn đọc/ghi collection mới (`reports`, `messages`, `users`) | High | Xuất sẵn file `firestore.rules` chuẩn kèm hướng dẫn dán lên Firebase Console trong 1 phút |
| Đổi cấu trúc thư mục `MotoDrive` gây lỗi import/compile | Med | Thực hiện gọn ở Task 1 và chạy ngay `assembleDebug` làm Checkpoint 1 trước khi thêm tính năng |
| Hai máy demo dùng tài khoản thợ khác nhau khiến `techId` xung đột | High | Ánh xạ `uid -> techId` trong `users/{uid}` (mặc định tài khoản demo chính gắn `techId = 1`, tài khoản mới tự cấp `techId` riêng) và dùng `techUid` + Firestore Transaction |
| Thay đổi trên `MotoCare` làm hỏng các màn hình UI sẵn có của bạn cùng nhóm | Med | Chỉ sửa lớp `data/` và phần kết nối dữ liệu trong `BookingScreens`, `OrderScreens`, `OtherScreens`; giữ nguyên toàn bộ theme, icon, layout của `MotoCare` |

## Open Questions
- Không còn câu hỏi mở (đã chốt toàn bộ trong `SPEC.md`).
