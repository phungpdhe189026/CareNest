# CareNest (AnTâmCare) — Nền tảng Kết nối Chăm sóc Người cao tuổi

> Nền tảng dịch vụ chăm sóc người cao tuổi theo mô hình **On-Demand & Scheduled Marketplace** (tương tự Be/Grab): hỗ trợ **Đặt ngay** (quét tìm điều dưỡng đang Online gần nhất) và **Đặt trước** (đăng chợ đơn để điều dưỡng chủ động nhận lịch), quản lý vòng đời ca chặt chẽ (**Check-in GPS → Báo cáo sau ca → Thanh toán → Check-out**), hồ sơ sức khỏe gia đình, giám sát **Smartwatch IoT (ESP32 + GY-MAX30102)** và xử lý hoàn tiền ngoài hệ thống.

---

## 1. Kiến trúc & Công nghệ

| Thành phần | Công nghệ / Chi tiết |
| :--- | :--- |
| **Ngôn ngữ & Runtime** | Java 17, Jakarta EE 10 (`jakarta.servlet`, `jakarta.servlet.jsp.jstl` 3.0) |
| **Web Server / Build** | Apache Tomcat 10.1, Maven (`war` packaging — `CareNest.war`) |
| **Cơ sở dữ liệu** | MySQL 8.0 / 8.4 (`carenest`, InnoDB, `utf8mb4_unicode_ci`, **28 bảng khi khởi tạo mới**) |
| **Giao diện (View)** | JSP + JSTL + Tailwind CSS CDN + FontAwesome + Custom Easy Mode (`app.css`) |
| **Tích hợp & Tiện ích** | VNPAY Sandbox (`VnpayConfig`), Gmail SMTP OTP (`jakarta.mail`), Gson `2.10.1`, IoT ESP32 HTTP JSON (`/api/iot-telemetry`) |
| **Tác vụ nền** | `PlatformSchedulerListener` (`@WebListener`) quét điều phối đơn & xử lý leo thang định kỳ 30 giây/lần |
| **Bảo mật & Phân quyền** | `AuthFilter` (RBAC cho `ELDERLY`, `FAMILY`, `CAREGIVER`, `STAFF`, `MANAGER`, `ADMIN`), PBKDF2WithHmacSHA256 (`PasswordUtil`), Remember Me cookie ký HMAC |

---

## 2. Luồng nghiệp vụ cốt lõi trong hệ thống

### 2.1. Luồng Đặt lịch kiểu Be (Không ví nội bộ)
1. **Đặt ngay (`booking_mode = 'INSTANT'`):**
   - Khách chọn dịch vụ -> hệ thống gán `start_time = NOW()`, `search_expires_at = NOW() + 10 phút` (`INSTANT_SEARCH_TIMEOUT_MIN`).
   - Khi chọn `PAY_LATER` (hoặc sau khi `PAY_NOW` qua VNPAY thành công), đơn vào `SEARCHING_CAREGIVER` và quét **tức thì** điều dưỡng thỏa đồng thời:
     - `Caregivers.is_online = 1`, `is_available = 1`, `Users.status = 'ACTIVE'`, hỗ trợ đúng `service_id`.
     - **Không có ca đang chạy chưa Check-out** (`IN_PROGRESS`, `WAIT_REPORT`, `PENDING_FINAL_PAYMENT`, `READY_TO_CHECKOUT`).
     - Không trùng lịch `CONFIRMED` trong khoảng đệm `BUFFER_BETWEEN_SHIFTS_MIN` (30 phút).
     - Không nằm trong `BookingExcludedCaregivers` của đơn đó.
     - Khoảng cách Haversine (`COALESCE(current_lat, base_lat)`) `<= CAREGIVER_SEARCH_RADIUS_KM` (15 km), ưu tiên gần nhất.
   - Nếu chưa có ai rảnh, đơn giữ ở `SEARCHING_CAREGIVER` để scheduler 30s hoặc Caregiver Online nhận; quá hạn 10 phút tự hủy (`CANCELLED`).
2. **Đặt trước (`booking_mode = 'SCHEDULED'`):**
   - Đơn vào `WAIT_CAREGIVER_ACCEPT` trên **Chợ đơn Đặt trước** để Caregiver chủ động nhận (kể cả khi đang Offline hoặc đang làm ca hiện tại, miễn không trùng khung giờ +/- 30 phút).
   - Nếu tới `start_time` chưa có Caregiver nhận (hoặc Caregiver hủy/nhả ca), `PlatformSchedulerListener` tự chuyển đơn sang `SEARCHING_CAREGIVER` để quét như Đặt ngay.

### 2.2. Vòng đời Ca làm việc & Check-in GPS EVV
```text
CONFIRMED
  └─► Check-in GPS (/caregiver/checkin <= 200m / OTP) ─► IN_PROGRESS (Khóa quét đơn mới)
        └─► Nộp Báo cáo sau ca (PostShiftReports)
              ├── Đã PAID (Pay Now) ─────────► READY_TO_CHECKOUT
              └── Chưa trả (Pay Later) ──────► PENDING_FINAL_PAYMENT
                                                    └─► Khách trả CASH / VNPAY ─► READY_TO_CHECKOUT
                                                                                      │
        ┌─────────────────────────────────────────────────────────────────────────────┘
        ▼
  Check-out (checkout) ─► COMPLETED (checkout_time = NOW(), tính caregiver_payout) ─► Quay lại danh sách rảnh
```

### 2.3. Chính sách Hủy đơn & Hoàn tiền ngoài hệ thống
- Hệ thống **không dùng ví nội bộ** (`credit_balance`, `credit_used`, `refund_amount` đã loại bỏ).
- Khi khách hàng hủy đơn hoặc đơn quét hết thời gian tìm điều dưỡng:
  - Nếu đơn `UNPAID` -> `booking_status = 'CANCELLED'`.
  - Nếu đơn đã `PAID` -> `booking_status = 'CANCELLED'`, `payment_status = 'REFUND_REQUIRED'`.
  - Nhân viên CSKH (`STAFF`) vào màn hình **`/staff/incidents`** để kiểm tra, hoàn tiền trực tiếp ngoài hệ thống và xác nhận chuyển sang `REFUNDED_EXTERNAL`.

### 2.4. Luồng Phần cứng Smartwatch ESP32 & Cảnh báo SOS đa tầng
- Phần cứng thực tế sử dụng **ESP32 + Cảm biến nhịp tim/SpO2 `GY-MAX30102` + Màn hình OLED I2C + Còi Buzzer + Nút nhấn SOS đỏ**.
- Mạch gửi HTTP `POST` JSON tới `/api/iot-telemetry` (đã mở public trong `AuthFilter`): ghi dữ liệu vào `DeviceTelemetry`, đối chiếu ngưỡng `MIN_HEART_RATE` / `MAX_HEART_RATE` trong `SystemRules`.
- Nếu vượt ngưỡng hoặc bấm nút SOS đỏ -> tạo `SOSAlerts` và leo thang 3 tầng: `WAITING_ELDERLY` (Elderly bấm *"Tôi ổn"*) $\rightarrow$ `ESCALATED_FAMILY` (Family xác nhận) $\rightarrow$ `ESCALATED_STAFF` (Staff xử lý tại `/staff/sos`).

---

## 3. Hiện trạng dự án & Thành phần dư cần lưu ý

- **Đã chạy thật với DB:** Auth & Profile, Đặt ngay / Đặt trước (`BookingController`), Thanh toán VNPAY & Pay Later (`PostPaymentController` — còn thiếu check quyền sở hữu/trạng thái ở `VnpayCreateController`, IPv4 loopback, `FAMILY_PAY` và màn lịch sử `Payments`), Chợ đơn & Vòng đời Ca làm (`ShiftDAO`), Hồ sơ sức khỏe (`HealthProfileController`), Lịch nhắc thuốc (`MedicationReminderController`), Kết nối gia đình (`FamilyLinkInvitationController`), Quản lý Caregiver / Staff / Dịch vụ (`ManagerCaregiverController`, `ManagerStaffController`, `ManagerServiceController`), Giám sát ca live (`/manager/shifts`), Quy tắc sức khỏe (`/manager/rules`), Xử lý sự cố Staff (`/staff/incidents`).
- **Màn hình đang là giao diện tĩnh (Stub):** `elderly/smartwatch.jsp`, `staff/sos.jsp`, `staff/reviews.jsp`, `manager/reports.jsp`.
- **Thành phần bị thừa / cần dọn hoặc nâng cấp:**
  - `customer/booking-detail.jsp` (không còn controller forward tới) và `customer/booking-payment.jsp` (dư từ luồng chọn PTTT 2 bước cũ).
  - Nút gọi SOS nổi (`sos-call-button.jspf`) trên `dashboard.jsp` hiện hiện với cả Manager/Staff/Caregiver -> chỉ nên hiển thị cho `ELDERLY` / `FAMILY`.
  - 3 thẻ tĩnh trên `dashboard.jsp` (*Smartwatch*, *Hồ sơ gia đình*, *Xử lý SOS*) chưa gắn thẻ `<a>` điều hướng.

---

## 4. Phân chia màn hình cho 5 thành viên (Chuẩn SWP — > 5 màn hình CRUD/người)

> Nguyên tắc: Mỗi thành viên phụ trách **6–7 màn hình** có thao tác DB/CRUD (**C**: Create, **R**: Read, **U**: Update, **D**: Delete / Soft Delete), phân chia dựa trên phần code thực tế từng bạn đã đóng góp để **không giẫm chân nhau** và **tất cả đều đạt yêu cầu môn SWP**.

### Bảng tổng hợp phân công 5 thành viên

| Thành viên | Cụm nghiệp vụ chính | Tổng số màn hình | Đã có | Cần làm mới / Mở rộng |
| :--- | :--- | :---: | :---: | :--- |
| **Phan Đình Phùng** | Auth, Profile, Check-in GPS (EVV) & Smartwatch IoT / SOS | **7** | 4 | 3 (`checkin`, `smartwatch + ESP32`, `family/sos` hoặc `notifications`) |
| **Quyết Tiến** | Quản lý Caregiver/Dịch vụ, Booking Platform, Thanh toán & Sự cố | **7** | 6 | 1 (`customer/payments` + hoàn thiện bảo mật VNPAY / `FAMILY_PAY`) |
| **Đan Trường** | Hồ sơ Sức khỏe, Lịch nhắc thuốc, Mạng lưới Gia đình & Người phụ thuộc | **6** | 5 | 1 (`family/recipients` + mở rộng U/D hồ sơ người phụ thuộc) |
| **Khoa Đặng** | Quản lý Staff, CCHN Caregiver, Cấu hình Rules, Quy trình SOP & Hồ sơ Caregiver | **6** | 3 | 3 (`ServiceSOPSteps`, `caregiver/checklist`, `caregiver/earnings-profile`) |
| **Vũ Văn Huy** | Giám sát Ca Live, Báo cáo Thống kê, SOS/Review Staff & Khiếu nại | **6** | 2 | 4 (làm thật `reports`, `staff/sos`, `staff/reviews`, `customer/tickets`) |

---

### Chi tiết màn hình từng thành viên

#### 1. Phan Đình Phùng (`phungpdhe189026`) — Auth, Profile, Check-in GPS & Smartwatch IoT (7 màn hình)
*(Kèm các trang điều hướng nền tảng: `/home`, `/*-dashboard`, `/403`)*

| # | Tên màn hình | Route / Controller | JSP | Bảng DB | CRUD | Trạng thái |
| :-: | :--- | :--- | :--- | :--- | :---: | :--- |
| 1 | Đăng ký tài khoản Khách hàng | `/register` (`RegisterController`) | `auth/auth.jsp` | `Users` | **C** | **Đã có** |
| 2 | Đăng nhập (Mật khẩu & Email OTP) | `/login`, `/login-otp` (`LoginController`, `LoginOtpController`) | `auth/auth.jsp` | `Users` | **R, U** | **Đã có** |
| 3 | Quên mật khẩu & Đặt lại mật khẩu OTP | `/forgot-password`, `/verify-otp`, `/reset-password` | `auth/auth.jsp` | `Users` | **R, U** | **Đã có** |
| 4 | Hồ sơ cá nhân, Đổi MK & Chế độ chữ lớn (Easy Mode) | `/profile`, `/toggle-easy-mode` (`ProfileController`) | `common/profile.jsp` | `Users` | **R, U** | **Đã có** |
| 5 | **Check-in GPS & Xác minh EVV (tách từ nút Check-in)** | `/caregiver/checkin` *(mới)* | `caregiver/checkin.jsp` *(mới)* | `Bookings`, `SystemRules` (`EVV_RADIUS_METERS`) | **R, U** | **Cần code** *(đo GPS $\le 200\text{m}$ hoặc OTP `evv_otp`, lưu `checkin_lat/lng`, `IN_PROGRESS`)* |
| 6 | **Smartwatch ESP32 (MAX30102/OLED/SOS) & Sinh hiệu** | `/elderly/smartwatch` + `/api/iot-telemetry` | `elderly/smartwatch.jsp` | `CareRecipients.smartwatch_device_code`, `DeviceTelemetry`, `SOSAlerts` | **C, R, U** | **Cần làm thật** *(nối mạch ESP32, theo dõi nhịp tim/SpO2, bấm *"Tôi ổn"* hoặc gửi SOS)* |
| 7 | **Cảnh báo SOS tầng Gia đình & Trung tâm Thông báo** | `/family/sos` hoặc `/notifications` *(mới)* | `family/sos.jsp` / `common/notifications.jsp` | `SOSAlerts` (`ESCALATED_FAMILY`), `Notifications` | **C, R, U, D** | **Chưa có** *(Family kiểm tra cảnh báo leo thang tầng 2; đọc/đánh dấu đã đọc/xóa thông báo)* |

---

#### 2. Quyết Tiến (`qittien`) — Core Booking Platform, Caregiver Shifts, Thanh toán & Sự cố (7 màn hình)

| # | Tên màn hình | Route / Controller | JSP | Bảng DB | CRUD | Trạng thái |
| :-: | :--- | :--- | :--- | :--- | :---: | :--- |
| 1 | Tạo, xem, sửa, khóa và mở khóa Caregiver | `/manager/caregivers`, `/manager/accounts` | `manager-caregiver.jspf` | `Users`, `Caregivers`, `CaregiverServices` | **C, R, U** | **Đã có** |
| 2 | Quản lý Danh mục & Gói Dịch vụ | `/manager/catalog`, `/manager/services` | `manager/catalog.jsp` | `Services` | **C, R, U, D** | **Đã có** |
| 3 | Đặt dịch vụ (`INSTANT` / `SCHEDULED`) & Xác nhận | `/customer/booking` (`BookingController`) | `booking.jsp`, `booking-confirm.jsp` | `Bookings`, `BookingExcludedCaregivers` | **C, R, U, D** | **Đã có** *(dọn `booking-detail.jsp` & `booking-payment.jsp` thừa)* |
| 4 | Lịch sử Booking & Lịch hẹn Khách hàng | `/customer/appointments` (`CustomerViewController`) | `customer/appointments.jsp` | `Bookings`, `Caregivers`, `Services` | **R, U, D** | **Đã có** |
| 5 | Trạm Online, Chợ đơn & Báo cáo sau ca / Check-out | `/caregiver/shifts`, `/caregiver/shift` | `caregiver/shifts.jsp` | `Caregivers`, `Bookings`, `PostShiftReports` | **C, R, U, D** | **Đã có** *(nút Check-in trỏ sang `/caregiver/checkin` của Phùng)* |
| 6 | **Thanh toán VNPAY / Pay Later & Lịch sử Giao dịch** | `/payment/vnpay/*`, `/customer/booking/post-payment`, `/customer/payments` *(mới)* | `customer/payments.jsp` *(mới)* | `Payments`, `Bookings` | **C, R, U** | **Đã có VNPAY/Cash** — *cần thêm màn Lịch sử `Payments`, fix quyền + IPv4 ở `VnpayCreateController`, thêm `FAMILY_PAY`* |
| 7 | Staff Xử lý sự cố & Hoàn tiền ngoài hệ thống | `/staff/incidents` (`StaffViewController`) | `staff/incidents.jsp` | `Bookings`, `Services`, `Users` | **R, U** | **Đã có** *(`REFUND_REQUIRED` -> `REFUNDED_EXTERNAL`)* |

---

#### 3. Đan Trường (`TruongND`) — Hồ sơ Sức khỏe, Lịch nhắc thuốc & Mạng lưới Gia đình (6 màn hình)

| # | Tên màn hình | Route / Controller | JSP | Bảng DB | CRUD | Trạng thái |
| :-: | :--- | :--- | :--- | :--- | :---: | :--- |
| 1 | Hồ sơ Sức khỏe & Biểu mẫu Khám chi tiết | `/customer/health` (`HealthProfileController`) | `customer/health.jsp` | `CareRecipients` (`medical_examination_json`) | **C, R, U, D** | **Đã có** |
| 2 | Điều dưỡng Xem Hồ sơ Bệnh án & Ghi chú ca | `/caregiver/health-profile` (`HealthProfileController`) | `caregiver/health-profile.jsp` | `CareRecipients`, `Bookings` | **R** *(+ **U**)* | **Đã có Read** *(bổ sung cập nhật ghi chú ngắn trong ca)* |
| 3 | Lịch nhắc uống thuốc | `/customer/medications` (`MedicationReminderController`) | `customer/medications.jsp` | `MedicationReminders`, `MedicationIntakeLogs` | **C, R, U, D** | **Đã có** |
| 4 | Mời & Quản lý Kết nối Người thân (`FAMILY`) | `/family/links` (`FamilyLinkInvitationController`) | `family/links.jsp` | `FamilyLinkInvitations`, `CareRecipients` | **C, R, U, D** | **Đã có** |
| 5 | **Phản hồi Lời mời (`ELDERLY`) & Quản lý Người phụ thuộc (`FAMILY`)** | `/elderly/links` + `/family/recipients` *(mới)* | `elderly/links.jsp`, `family/recipients.jsp` *(mới)* | `FamilyLinkInvitations`, `CareRecipients` | **C, R, U, D** | **Đã có `/elderly/links`** — *bổ sung `/family/recipients` quản lý nhiều hồ sơ phụ thuộc & tọa độ `lat/lng`* |

---

#### 4. Khoa Đặng (`dangdoankhoa`) — Nhân sự Staff, Cấu hình, Quy trình SOP & Hồ sơ Caregiver (6 màn hình)

| # | Tên màn hình | Route / Controller | JSP | Bảng DB | CRUD | Trạng thái |
| :-: | :--- | :--- | :--- | :--- | :---: | :--- |
| 1 | Quản lý Tài khoản Nhân viên CSKH (`STAFF`) | `/manager/accounts?tab=staff`, `/manager/staff` | `manager-staff.jspf` | `Users` | **C, R, U, D** | **Đã có** |
| 2 | Quản lý & Kiểm duyệt Chứng chỉ CCHN Caregiver | `/manager/caregivers` (`license_file_url`) + bộ lọc hạn CCHN | `manager-caregiver.jspf` | `Caregivers` | **C, R, U** | **Đã có upload/xem** *(bổ sung cảnh báo CCHN sắp hết hạn / duyệt)* |
| 3 | Cấu hình Quy tắc Hệ thống (Health + Be Rules) | `/manager/rules` (`ManagerViewController`) | `manager/rules.jsp` | `SystemRules` | **R, U** | **Đã có 5 rule Health** — *mở rộng R/U rule Be (`INSTANT_SEARCH_TIMEOUT_MIN`, `CAREGIVER_SEARCH_RADIUS_KM`, `EVV_RADIUS_METERS`, `CAREGIVER_COMMISSION_PCT`)* |
| 4 | **Quản lý Quy trình các bước SOP theo Dịch vụ** | `/manager/sop` hoặc tab trên `/manager/catalog` *(mới)* | `manager/sop.jsp` hoặc `catalog.jsp` | `ServiceSOPSteps`, `Services` | **C, R, U, D** | **Chưa có** *(bảng DB đã có sẵn)* |
| 5 | **Checklist Quy trình SOP trong ca của Caregiver** | `/caregiver/checklist` *(mới)* | `caregiver/checklist.jsp` *(mới)* | `BookingChecklistResults`, `ServiceSOPSteps` | **C, R, U, D** | **Chưa có** *(Caregiver tick hoàn thành từng bước SOP trong ca `IN_PROGRESS`)* |
| 6 | **Hồ sơ Chuyên môn, Tọa độ & Thu nhập Caregiver** | `/caregiver/earnings-profile` *(mới)* | `caregiver/earnings-profile.jsp` *(mới)* | `Caregivers`, `Bookings`, `Reviews` | **R, U** | **Chưa có** *(sửa `bio`, địa chỉ/tọa độ, xem bảng `caregiver_payout` & đánh giá)* |

---

#### 5. Vũ Văn Huy (`HuyVV`) — Giám sát Ca Live, Báo cáo & Vận hành CSKH (6 màn hình)

| # | Tên màn hình | Route / Controller | JSP | Bảng DB | CRUD | Trạng thái |
| :-: | :--- | :--- | :--- | :--- | :---: | :--- |
| 1 | Giám sát Ca làm Trực tuyến (Live Shifts) | `/manager/shifts` (`ManagerShiftController`) | `manager/shifts.jsp` | `Bookings`, `Caregivers`, `Services` | **R, U** | **Đã có** *(cập nhật nhãn lọc thêm `PENDING_FINAL_PAYMENT` / `READY_TO_CHECKOUT`)* |
| 2 | **Báo cáo & Thống kê Vận hành (Manager Reports)** | `/manager/reports` (`ManagerViewController`) | `manager/reports.jsp` | `Bookings`, `Payments`, `Caregivers`, `Reviews` | **R** *(lọc/thống kê DB)* | **Đang Stub tĩnh** *(cần query doanh thu, hoa hồng, tổng ca, hoàn tiền ngoài theo thời gian)* |
| 3 | **Trung tâm Cảnh báo SOS (Staff - Tầng 3)** | `/staff/sos` (`StaffViewController`) | `staff/sos.jsp` | `SOSAlerts`, `CareRecipients`, `DeviceTelemetry` | **R, U** | **Đang Stub tĩnh** *(xem cảnh báo `ESCALATED_STAFF`, gọi xác minh, ghi `resolution_note` -> `RESOLVED`)* |
| 4 | **Quản lý Khiếu nại & Đánh giá (Staff)** | `/staff/reviews` (`StaffViewController`) | `staff/reviews.jsp` | `SupportTickets`, `Reviews` | **R, U** | **Đang Stub tĩnh** *(tiếp nhận ticket `OPEN` -> `IN_PROGRESS` -> `RESOLVED`, xử lý review thấp)* |
| 5 | **Khách hàng Gửi & Theo dõi Khiếu nại** | `/customer/tickets` *(mới)* | `customer/tickets.jsp` *(mới)* | `SupportTickets`, `Bookings` | **C, R, U, D** | **Chưa có** *(tạo phiếu theo đơn booking, sửa mô tả khi `OPEN`, hủy ticket)* |
| 6 | Xem Báo cáo sau ca & Đánh giá Điều dưỡng | `/customer/review` (`ReviewController`) | `customer/review.jsp` | `PostShiftReports`, `Reviews`, `Caregivers` | **C, R** *(+ **U**)* | **Đã có C/R** *(bổ sung kiểm tra quyền chủ đơn & cho phép U sửa nhận xét)* |

---

## 5. Hướng dẫn Cài đặt & Chạy Dự án

### 5.1. Yêu cầu môi trường
- **JDK 17**
- **Apache Tomcat 10.1** (Jakarta EE 10)
- **Maven 3.8+** (hoặc Maven tích hợp trong NetBeans 17)
- **MySQL Server 8.0 / 8.4**

### 5.2. Khởi tạo Cơ sở dữ liệu
**Nếu đã có dữ liệu**, kiểm tra ràng buộc `chk_users_role` của bảng `Users`. Nếu thiếu `ADMIN`, cập nhật riêng ràng buộc này theo định nghĩa trong [database/schema.sql](database/schema.sql). Chạy lại toàn bộ `schema.sql` sẽ xóa dữ liệu cũ.

**Nâng cấp Loyalty trên DB hiện có.** Trong [database/schema.sql](database/schema.sql), chọn đúng phần từ `-- BEGIN LOYALTY UPGRADE` tới `-- END LOYALTY UPGRADE` và chạy một lần trên database `carenest`. Phần này thêm cột vào Users, Bookings và DeviceOrders, tạo LoyaltyTransactions và nạp 5 cấu hình vào SystemRules. Tài khoản cũ bắt đầu với 0 điểm, đơn cũ không tích hồi tố.

**Nâng cấp thời hạn giao dịch.** Sau khi đã nâng cấp Loyalty, nếu bảng `Payments` chưa có `expires_at`, chạy một lần phần từ `-- BEGIN PAYMENT WINDOW UPGRADE` đến `-- END PAYMENT WINDOW UPGRADE` trong [database/schema.sql](database/schema.sql). Giao dịch cũ đang chờ có thời hạn tối đa 15 phút tính từ lúc nâng cấp, giới hạn bởi hạn thanh toán của đơn. Không chạy lại các phần tạo bảng trên DB có dữ liệu.

**Nếu khởi tạo mới**, chạy lần lượt hai file sau.
1. [database/schema.sql](database/schema.sql) — tạo 28 bảng, ràng buộc `CHECK`, index và `SystemRules` mặc định.
2. [database/seed1.sql](database/seed1.sql) — chỉ dùng cho môi trường phát triển và kiểm thử. File nạp dữ liệu mẫu, bao gồm tài khoản Admin dùng mật khẩu chung nếu chưa có Admin.

### 5.3. Cấu hình kết nối DB & Email OTP
Tạo/chỉnh sửa file cấu hình trong `src/main/resources/`:
- `db.properties` (dựa trên `src/main/resources/db.properties.example`):
  ```properties
  db.driver=com.mysql.cj.jdbc.Driver
  db.url=jdbc:mysql://localhost:3306/carenest?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh&useUnicode=true&characterEncoding=UTF-8
  db.user=root
  db.password=your_mysql_password
  ```
- `mail.properties` (dùng cho gửi OTP qua Gmail SMTP).

### 5.4. Build & Deploy
```powershell
mvn clean package
```
Hoặc mở dự án bằng Apache NetBeans 17, chọn **Run** với Tomcat 10.1 tại `http://localhost:9999/CareNest/`.

#### Quản lý tài khoản hệ thống

Nếu đã nạp `seed1.sql` trên DB mới, dùng tài khoản ở mục 5.5. Nếu DB đã có Admin, `seed1.sql` giữ nguyên thông tin đăng nhập của Admin đó.

Sau khi đăng nhập, Admin vào `/admin/accounts` để tạo Manager, tìm kiếm, sửa họ tên, số điện thoại, email và đổi trạng thái của Manager, Staff, Caregiver, Elderly hoặc Family. Danh sách và thống kê chỉ gồm năm nhóm này. Mỗi trang hiển thị tối đa 20 tài khoản.

Admin quản lý điểm tại `/admin/loyalty`. Mặc định 10.000đ được 1 điểm, đổi 10 điểm giảm 2.000đ, tối đa 20% mỗi đơn. Tổng đã đổi tính cả các lần đổi được hoàn sau đó. Số dư hiện hành lấy từ Users.

Đơn mới lưu tiền cần thu trong `total_amount`. Giá gốc bằng `total_amount + points_discount` và là cơ sở tính tiền công. Tỷ lệ tích được chốt khi tạo đơn, tỷ lệ đổi được chốt khi xác nhận dùng điểm. Đơn trả trước chờ thanh toán hết hạn sau 15 phút. Đơn thiết bị đã báo chuyển khoản chờ nhân viên đối soát. Đơn được khôi phục sẽ trừ lại số điểm đã hoàn nếu số dư đủ. Booking được khôi phục khi chưa thu tiền sẽ chuyển sang trả sau và bỏ hạn thanh toán cũ.

Mỗi lần mở form đặt lịch có một mã riêng. Gửi lại cùng form sẽ không tạo thêm đơn. Khi có giao dịch đang chờ, hệ thống tạm khóa đổi điểm, đổi phương thức và tạo giao dịch khác cho cùng booking. Hết hạn giao dịch trả sau, khách có thể thử lại nếu đơn vẫn chưa thanh toán.

Khi VNPay báo thành công muộn, hệ thống kiểm tra lại giá và trạng thái dưới khóa của đơn. Đơn đã hủy hoặc quá hạn trả trước chuyển sang chờ hoàn tiền. Nếu giá đã đổi hoặc đơn đã được thanh toán bằng giao dịch khác, hệ thống gắn `REFUND_REQUIRED` cho khoản thu phát sinh trong `Payments` và gửi thông báo cho Staff. Nhân viên cần đối soát và hoàn tiền ngoài hệ thống.

### 5.5. Tài khoản mẫu (`seed1.sql` — Mật khẩu chung: `AnTam2026`)

| Vai trò | SĐT | Email | Ghi chú nhanh |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `0901000000` | `admin@antamcare.vn` | Quản lý tài khoản hệ thống tại `/admin/accounts` |
| **MANAGER** | `0901000001` | `manager@antamcare.vn` | Quản trị dịch vụ, nhân sự, cấu hình rule, live shifts |
| **STAFF** | `0901000002` | `staff@antamcare.vn` | Xử lý hoàn tiền ngoài (`/staff/incidents`), SOS, ticket |
| **CAREGIVER** | `0901000003` | `caregiver1@antamcare.vn` | Vào `/caregiver/shifts` bấm **Bật Online ngay** để nhận quét Đặt ngay |
| **FAMILY** | `0901000004` | `family@antamcare.vn` | Đặt hộ cho *Bà Trần Thị Bình* (Ba Đình, Hà Nội) |
| **ELDERLY** | `0901000005` | `elderly@antamcare.vn` | Tự đặt cho *Ông Nguyễn Văn An* (Hoàn Kiếm, Hà Nội), bật sẵn Easy Mode |

---

## 6. Quy tắc làm việc Git cho nhóm 5 người
1. Luôn tạo nhánh riêng theo thành viên hoặc tính năng (`git checkout -b feature/<ten-chuc-nang>` từ `main` mới nhất).
2. Trước khi code hoặc mở Pull Request, luôn chạy `git pull origin main` (hoặc `git merge origin/main`) để giải quyết conflict tại local trước khi push.
3. Khi có thay đổi trong `database/schema.sql` được merge lên `main`, đồng bộ DB theo mục 5.2 trước khi Run.
