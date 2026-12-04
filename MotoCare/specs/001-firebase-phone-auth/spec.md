# Feature Specification: Firebase Phone Auth (`+84`)

**Feature Branch**: `001-firebase-phone-auth`

**Created**: 2026-11-30

**Status**: Draft

**Input**: Tích hợp Firebase Authentication bằng số điện thoại (`+84` + OTP 6 số) cho ứng dụng Android MotoCare, giữ nguyên UI hiện có của `LoginScreen` và `OtpScreen`, dựa trên Intent đã chốt tại `docs/intent/firebase-phone-auth.md`.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Đăng nhập / Đăng ký bằng số điện thoại và OTP 6 số (Priority: P1)

Người dùng mở màn hình Đăng nhập (`LoginScreen`), nhập số điện thoại Việt Nam (9–10 chữ số sau mã vùng `+84`), tick đồng ý điều khoản và nhấn **Nhận mã OTP**. Hệ thống gọi Firebase Phone Auth để gửi OTP; khi có `verificationId` (callback `onCodeSent`), app chuyển sang `OtpScreen` để người dùng nhập 6 số OTP và xác nhận đăng nhập thành công vào `Screen.Main`. Trường hợp Firebase tự xác thực tức thì (`onVerificationCompleted` — ví dụ auto-retrieval hoặc số test), app đăng nhập thẳng vào `Screen.Main` mà không bắt nhập tay.

**Why this priority**: Đây là luồng cốt lõi để người dùng xác thực danh tính với Firebase; không có luồng này thì không thể dùng bất kỳ tính năng xác thực nào.

**Independent Test**: Chạy app với một số điện thoại test cấu hình trên Firebase Console (ví dụ `+84 912345678`, mã OTP `123456`), thực hiện từ `LoginScreen` → `OtpScreen` → `Screen.Main`, đồng thời kiểm tra unit test chuẩn hóa SĐT E.164 và mapping lỗi.

**Acceptance Scenarios**:

1. **Given** người dùng ở `LoginScreen`, nhập số điện thoại hợp lệ (`912345678` hoặc `0912345678`) và đã đồng ý điều khoản, **When** nhấn **Nhận mã OTP**, **Then** nút hiển thị trạng thái đang gửi (loading, không cho bấm lặp), Firebase gửi OTP tới số chuẩn E.164 `+84912345678`, và khi `onCodeSent` trả về thì app chuyển sang `OtpScreen`.
2. **Given** người dùng ở `OtpScreen` với `verificationId` hợp lệ, **When** nhập đủ 6 chữ số OTP đúng và nhấn **Xác nhận**, **Then** Firebase xác thực `PhoneAuthCredential`, đăng nhập thành công (`currentUser != null`), cập nhật số điện thoại vào `AppState.phone` và điều hướng về `Screen.Main` (tab 0).
3. **Given** Firebase kích hoạt `onVerificationCompleted` ngay khi yêu cầu OTP, **When** app đăng nhập bằng credential trả về, **Then** người dùng được đưa thẳng vào `Screen.Main` (xóa back stack auth).
4. **Given** người dùng ở `OtpScreen` và đồng hồ đếm ngược 45 giây đã về 0, **When** nhấn **Gửi lại mã**, **Then** hệ thống gọi lại Firebase với `ForceResendingToken`, đặt lại đếm ngược 45 giây và thông báo đã gửi lại mã.

---

### User Story 2 - Duy trì phiên đăng nhập khi mở lại app (Priority: P2)

Khi người dùng mở lại ứng dụng sau khi đã đăng nhập trước đó, `SplashScreen` kiểm tra `FirebaseAuth.getInstance().currentUser`. Nếu đã có phiên hợp lệ, app bỏ qua `LoginScreen`/`OtpScreen` và vào thẳng `Screen.Main` (cập nhật `AppState.phone` từ `currentUser.phoneNumber`). Nếu chưa đăng nhập, app đi qua luồng `Permission` → `Login` như hiện tại.

**Why this priority**: Người dùng di động kỳ vọng không phải nhập lại OTP mỗi lần mở app.

**Independent Test**: Đăng nhập thành công trên emulator/thiết bị, tắt app hoàn toàn và mở lại; quan sát app đi thẳng từ `SplashScreen` sang `Screen.Main` và hiển thị đúng số điện thoại ở tab Tài khoản.

**Acceptance Scenarios**:

1. **Given** thiết bị đã có `FirebaseAuth.currentUser != null` với `phoneNumber = "+84912345678"`, **When** `SplashScreen` kết thúc thời gian chờ, **Then** `AppState.phone` được đồng bộ từ `currentUser.phoneNumber` và app điều hướng thẳng tới `Screen.Main`.
2. **Given** `FirebaseAuth.currentUser == null`, **When** `SplashScreen` kết thúc thời gian chờ, **Then** app điều hướng tới `Screen.Permission` như luồng mặc định.

---

### User Story 3 - Đăng xuất tài khoản sạch sẽ (Priority: P2)

Người dùng vào tab Tài khoản (`AccountTab`), nhấn **Đăng xuất** và xác nhận trong hộp thoại. Hệ thống gọi `FirebaseAuth.getInstance().signOut()`, xóa trạng thái người dùng cục bộ trong `AppState` và reset điều hướng về `Screen.Login`.

**Why this priority**: Cần thiết để kiểm thử nhiều tài khoản/số điện thoại và đảm bảo người dùng thoát phiên an toàn.

**Independent Test**: Từ `AccountTab` bấm **Đăng xuất** → xác nhận → kiểm tra `FirebaseAuth.currentUser == null`, app chuyển về `Screen.Login`, và khi mở lại app thì không còn tự vào `Screen.Main`.

**Acceptance Scenarios**:

1. **Given** người dùng đang đăng nhập ở `AccountTab`, **When** mở dialog **Đăng xuất?** và chọn **Đăng xuất**, **Then** `FirebaseAuth.signOut()` được gọi, `AppState.logout()` chạy, và điều hướng reset về `Screen.Login`.

---

### Edge Cases

- **Số điện thoại bắt đầu bằng `0` hoặc không có `0`**: `0912345678` và `912345678` đều phải chuẩn hóa thành `+84912345678` khi gửi cho Firebase (và hiển thị nhất quán trên UI).
- **Mã OTP sai hoặc đã hết hạn**: Hiển thị thông báo lỗi tiếng Việt rõ ràng ngay trên `OtpScreen`, giữ nguyên người dùng ở `OtpScreen` để nhập lại hoặc gửi lại mã (không crash, không đóng trạng thái loading kẹt).
- **Lỗi mạng / quá giới hạn yêu cầu (`too-many-requests`) / cấu hình Firebase chưa bật Phone**: Hiển thị thông báo lỗi tiếng Việt dễ hiểu, mở khóa lại nút bấm để người dùng thử lại.
- **Đổi số điện thoại từ `OtpScreen`**: Khi bấm **Đổi số điện thoại** hoặc nút Back, xóa trạng thái lỗi/verification cũ để lần gửi mới hoạt động sạch sẽ.
- **Mất `Activity` context**: `PhoneAuthOptions.Builder.setActivity(...)` bắt buộc nhận `Activity` (tìm từ `Context` bằng helper an toàn); nếu không tìm thấy `Activity` thì báo lỗi rõ ràng thay vì crash `ClassCastException`.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001 (Gradle & Dependencies)**: Root `build.gradle.kts` phải khai báo plugin `alias(libs.plugins.google.services) apply false`; `app/build.gradle.kts` phải áp dụng `implementation(platform(libs.firebase.bom))` và `implementation(libs.firebase.auth)` (chỉ dùng alias từ `gradle/libs.versions.toml`).
- **FR-002 (Manifest / Permissions)**: Đảm bảo `AndroidManifest.xml` có quyền `android.permission.INTERNET` (hoặc được merge đầy đủ) để Firebase Auth thực hiện request mạng ổn định.
- **FR-003 (Phone Normalization)**: Chuẩn hóa số điện thoại Việt Nam (9–10 chữ số) thành chuẩn E.164 `+84<digits_without_leading_zero>` qua hàm thuần có thể unit-test.
- **FR-004 (Send & Resend OTP)**: Hỗ trợ gửi mã OTP (`verifyPhoneNumber`) và gửi lại mã bằng `ForceResendingToken` sau khi hết đếm ngược 45 giây.
- **FR-005 (Verify OTP & Auto-Verification)**: Hỗ trợ xác thực OTP 6 số (`PhoneAuthProvider.getCredential(verificationId, code)` + `signInWithCredential`) và xử lý `onVerificationCompleted`.
- **FR-006 (UI State & Error Mapping)**: Quản lý trạng thái loading, thông báo lỗi tiếng Việt (chuyển đổi các ngoại lệ `FirebaseAuthInvalidCredentialsException`, `FirebaseTooManyRequestsException`, `FirebaseNetworkException`, `FirebaseAuthException` sang thông điệp thân thiện), giữ nguyên layout hiện tại của `LoginScreen` và `OtpScreen`.
- **FR-007 (Session & Sign Out)**: `SplashScreen` kiểm tra `currentUser` để khôi phục phiên (`AppState.phone`), và `AppState.logout()` / `AccountTab` gọi `FirebaseAuth.signOut()`.

### Tech Stack & Boundaries

- **Tech Stack**: Kotlin 2.2.10, Jetpack Compose (Material 3), Gradle Kotlin DSL (`AGP 9.4.1`), Firebase Android BoM `34.0.0`, `firebase-auth`, Google Services plugin `4.4.3`.
- **Commands**:
  - Unit test: `.\gradlew.bat testDebugUnitTest`
  - Build debug APK: `.\gradlew.bat assembleDebug`
- **Always**: Chạy `testDebugUnitTest` và `assembleDebug` trước khi báo hoàn thành; giữ nguyên UI/theme hiện có; viết unit test cho logic thuần (chuẩn hóa SĐT, validate OTP, map lỗi).
- **Ask first**: Bật thêm dịch vụ Firebase khác ngoài Auth (Firestore, Storage, Analytics) hoặc thay đổi `app/google-services.json` / `applicationId`.
- **Never**: Commit bí mật tự tạo vào code; sửa `MockData` hoặc đụng vào dữ liệu đơn hàng/lịch sử trong phạm vi Auth; xóa test đang fail.

### Key Entities

- **AuthSessionState**: Trạng thái phiên đăng nhập hiện tại (`isLoading`, `verificationId`, `resendToken`, `phoneE164`, `errorMessage`, `isAuthenticated`).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: `.\gradlew.bat testDebugUnitTest` và `.\gradlew.bat assembleDebug` chạy thành công với exit code 0 sau khi tích hợp Gradle và Firebase Auth.
- **SC-002**: Tất cả các test unit cho chuẩn hóa số điện thoại (`+84`), kiểm tra hợp lệ OTP/SĐT, và chuyển đổi thông báo lỗi pass 100%.
- **SC-003**: Toàn bộ 4 luồng chính (gửi OTP → xác thực OTP vào `Main`; auto-verification; tự khôi phục phiên ở `SplashScreen`; đăng xuất về `LoginScreen`) được kiểm chứng rõ ràng qua code + hướng dẫn cấu hình số test trên Firebase Console.

## Out of Scope (Deferred)

- Tích hợp Cloud Firestore cho hồ sơ người dùng, đơn cứu hộ (`activeOrder`), lịch sử (`history`) và danh sách thợ — hoãn sang milestone tiếp theo sau Auth.
- Màn hình chỉnh sửa hồ sơ người dùng, quản lý địa chỉ, chat realtime, thông báo đẩy (FCM).
- Đăng nhập bằng Email/Password hoặc Google Sign-In.

## Assumptions

- File `app/google-services.json` hiện có (`project_id: motodrive-784f4`, `package_name: com.example.motocare`) là file cấu hình đúng của project.
- Khi test thực tế trên máy/emulator, người dùng sẽ bật **Phone** trong Firebase Console → Authentication → Sign-in method (và thêm số test trong *Phone numbers for testing* nếu dùng gói Spark miễn phí).
