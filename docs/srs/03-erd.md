# CareNest · ERD vật lý và từ điển dữ liệu

[Quay lại mục lục](README.md) · [Quy tắc nghiệp vụ](04-quy-tac.md) · [Nguồn SQL](../../database/schema.sql)

**28 bảng, 315 cột, 55 khóa ngoại.** Mô hình MySQL khi khởi tạo mới, sau các lệnh ALTER về điểm thưởng và hạn giao dịch. Đã loại các khối hướng dẫn nâng cấp nằm trong chú thích. Không suy ra bảng mới từ tên lớp Java hoặc tab giao diện.

## 1. Thực thể và khóa chính

Dấu † cho biết có cấu trúc dữ liệu nhưng chưa thấy Java truy vấn bảng để phục vụ chức năng người dùng. Chỉ số dòng dẫn tới câu lệnh tạo bảng, các cột bổ sung đã được gộp ở phần 4.

| Mã | Bảng | Khóa chính | Ý nghĩa |
|---|---|---|---|
| E01 | [Users](../../database/schema.sql#L51) | user_id | Tài khoản, định danh, quyền, trạng thái, OTP, chữ lớn và số dư điểm. |
| E02 | [SystemRules](../../database/schema.sql#L75) | rule_id | Cặp khóa và giá trị dùng cho điều phối, EVV, giám sát, điểm thưởng. Bảng độc lập, không có FK. |
| E03 | [CareRecipients](../../database/schema.sql#L82) | recipient_id | Người nhận chăm sóc, thông tin y tế, địa chỉ, người giám hộ, mã đồng hồ và cấu hình theo dõi. |
| E04 | [FamilyLinkInvitations](../../database/schema.sql#L131) | invitation_id | Yêu cầu chia sẻ giữa hai tài khoản. Trạng thái lời mời tách biệt với quyền đang có trên hồ sơ. |
| E05 | [HealthDailyLogs](../../database/schema.sql#L149) † | log_id | Nhật ký sức khỏe theo ngày của người được chăm sóc. |
| E06 | [HealthDailyNotes](../../database/schema.sql#L172) † | note_id | Ghi chú theo ngày của người thân và quyền hiển thị cho người cao tuổi. |
| E07 | [MedicationReminders](../../database/schema.sql#L195) | reminder_id | Lịch thuốc, liều, giờ nhắc, thời gian áp dụng và người tạo. |
| E08 | [MedicationIntakeLogs](../../database/schema.sql#L220) | intake_log_id | Kết quả dùng thuốc theo lịch và ngày, người ghi nhận gần nhất. |
| E09 | [Caregivers](../../database/schema.sql#L243) | caregiver_id | Thông tin nghề nghiệp, hợp đồng, vị trí, trạng thái làm việc và thống kê đánh giá của điều dưỡng. |
| E10 | [Services](../../database/schema.sql#L281) | service_id | Gói dịch vụ, nhóm, đơn giá, thời lượng và trạng thái kinh doanh. |
| E11 | [ServiceSOPSteps](../../database/schema.sql#L302) † | sop_step_id | Bước quy trình chăm sóc theo dịch vụ, thứ tự và tính bắt buộc. |
| E12 | [CaregiverServices](../../database/schema.sql#L317) | caregiver_id, service_id | Dịch vụ mà một điều dưỡng có thể thực hiện. |
| E13 | [CaregiverCertificates](../../database/schema.sql#L330) | certificate_id | Tệp chứng chỉ theo điều dưỡng, ngày hết hạn và thời điểm tạo. |
| E14 | [Bookings](../../database/schema.sql#L346) | booking_id | Đơn chăm sóc kiêm ca làm, gồm người tạo, người trả, người nhận, điều dưỡng, EVV, thanh toán và điểm. |
| E15 | [BookingExcludedCaregivers](../../database/schema.sql#L422) | booking_id, caregiver_id | Điều dưỡng bị loại khỏi từng đơn cùng lý do và thời điểm. |
| E16 | [Payments](../../database/schema.sql#L437) | payment_id | Lần thanh toán cho đơn chăm sóc, tham chiếu cổng, trạng thái và hạn. Một đơn có thể có nhiều lần thử. |
| E17 | [BookingChecklistResults](../../database/schema.sql#L463) † | result_id | Kết quả đánh dấu một bước SOP trong đơn. |
| E18 | [PostShiftReports](../../database/schema.sql#L480) | report_id | Báo cáo sau ca gồm chỉ số, sự cố, tóm tắt và cờ bất thường. |
| E19 | [CaregiverShiftNotes](../../database/schema.sql#L502) † | booking_id | Ghi chú riêng của điều dưỡng theo ca. |
| E20 | [Reviews](../../database/schema.sql#L516) | review_id | Đánh giá của khách, cờ ẩn, lý do và phản hồi gần nhất của nhân viên. |
| E21 | [DeviceTelemetry](../../database/schema.sql#L546) | telemetry_id | Mẫu nhịp tim và SpO2 đã lưu theo hồ sơ, mã thiết bị và thời điểm. |
| E22 | [SOSAlerts](../../database/schema.sql#L559) | alert_id | Cảnh báo, vị trí, hạn chuyển cấp, người xử lý và kết quả. |
| E23 | [SupportTickets](../../database/schema.sql#L592) † | ticket_id | Phiếu hỗ trợ, người tạo, người nhận xử lý và phản hồi. |
| E24 | [Notifications](../../database/schema.sql#L619) | notification_id | Hộp thông báo theo người nhận, liên kết đích và dấu đã đọc. |
| E25 | [Devices](../../database/schema.sql#L642) | device_id | Từng thiết bị vật lý với mã riêng, mẫu, giá, trạng thái kho và người nhập. |
| E26 | [DeviceOrders](../../database/schema.sql#L669) | device_order_id | Đơn mua thiết bị, bản ghi thông tin hàng lúc mua, giao nhận, thanh toán và điểm. |
| E27 | [DeviceOrderItems](../../database/schema.sql#L745) | device_order_id, device_id | Các máy cụ thể giữ cho một đơn. Mỗi dòng đại diện một máy. |
| E28 | [LoyaltyTransactions](../../database/schema.sql#L816) | transaction_id | Sổ biến động điểm theo khách, nguồn đơn, chu kỳ và số dư sau giao dịch. |

## 2. Sơ đồ quan hệ bằng văn bản

Cách đọc mỗi dòng là `Bảng cha (số cha của một con) —— (số con của một cha) Bảng con`. Ví dụ, một đơn có tối đa một điều dưỡng được phân công, còn một điều dưỡng có thể có nhiều đơn. Hai dòng khác nhau giữa cùng hai bảng thể hiện hai vai trò khác nhau.

- `1` là đúng một. `0..1` là tùy chọn và tối đa một. `0..N` cho phép nhiều hoặc không có dòng nào.
- Cột sau tên bảng con là khóa ngoại. Nhãn cuối dòng ghi hành vi khi xóa cha và cập nhật khóa cha, theo thứ tự đó. RESTRICT gồm cả mặc định của InnoDB.
- Bội số được suy từ NULL, PK và UNIQUE của từng FK. Điều kiện có nhiều cột và quy tắc của ứng dụng được nêu riêng.

```text
R01  Users.user_id                       0..1 —— 0..N  CareRecipients.elderly_user_id                   RESTRICT / CASCADE
R02  Users.user_id                       0..1 —— 0..N  CareRecipients.guardian_user_id                  RESTRICT / CASCADE
R03  Users.user_id                          1 —— 0..N  FamilyLinkInvitations.family_user_id             CASCADE / CASCADE
R04  Users.user_id                          1 —— 0..N  FamilyLinkInvitations.elderly_user_id            CASCADE / CASCADE
R05  CareRecipients.recipient_id            1 —— 0..N  HealthDailyLogs.recipient_id                     CASCADE / CASCADE
R06  Users.user_id                          1 —— 0..N  HealthDailyLogs.logged_by_user_id                CASCADE / CASCADE
R07  CareRecipients.recipient_id            1 —— 0..N  HealthDailyNotes.recipient_id                    CASCADE / CASCADE
R08  Users.user_id                          1 —— 0..N  HealthDailyNotes.family_user_id                  CASCADE / CASCADE
R09  CareRecipients.recipient_id            1 —— 0..N  MedicationReminders.recipient_id                 CASCADE / CASCADE
R10  Users.user_id                          1 —— 0..N  MedicationReminders.created_by_user_id           RESTRICT / CASCADE
R11  MedicationReminders.reminder_id        1 —— 0..N  MedicationIntakeLogs.reminder_id                 CASCADE / CASCADE
R12  Users.user_id                          1 —— 0..N  MedicationIntakeLogs.recorded_by_user_id         RESTRICT / CASCADE
R13  Users.user_id                          1 —— 0..1  Caregivers.caregiver_id                          RESTRICT / CASCADE
R14  Services.service_id                    1 —— 0..N  ServiceSOPSteps.service_id                       CASCADE / CASCADE
R15  Caregivers.caregiver_id                1 —— 0..N  CaregiverServices.caregiver_id                   CASCADE / CASCADE
R16  Services.service_id                    1 —— 0..N  CaregiverServices.service_id                     RESTRICT / CASCADE
R17  Caregivers.caregiver_id                1 —— 0..N  CaregiverCertificates.caregiver_id               CASCADE / CASCADE
R18  Users.user_id                          1 —— 0..N  Bookings.creator_user_id                         RESTRICT / CASCADE
R19  Users.user_id                          1 —— 0..N  Bookings.payer_user_id                           RESTRICT / CASCADE
R20  CareRecipients.recipient_id            1 —— 0..N  Bookings.recipient_id                            RESTRICT / CASCADE
R21  Services.service_id                    1 —— 0..N  Bookings.service_id                              RESTRICT / CASCADE
R22  Caregivers.caregiver_id             0..1 —— 0..N  Bookings.caregiver_id                            RESTRICT / CASCADE
R23  Bookings.booking_id                    1 —— 0..N  BookingExcludedCaregivers.booking_id             CASCADE / CASCADE
R24  Caregivers.caregiver_id                1 —— 0..N  BookingExcludedCaregivers.caregiver_id           RESTRICT / CASCADE
R25  Bookings.booking_id                    1 —— 0..N  Payments.booking_id                              RESTRICT / CASCADE
R26  Users.user_id                          1 —— 0..N  Payments.payer_user_id                           RESTRICT / CASCADE
R27  Bookings.booking_id                    1 —— 0..N  BookingChecklistResults.booking_id               CASCADE / CASCADE
R28  ServiceSOPSteps.sop_step_id            1 —— 0..N  BookingChecklistResults.sop_step_id              RESTRICT / CASCADE
R29  Bookings.booking_id                    1 —— 0..1  PostShiftReports.booking_id                      RESTRICT / CASCADE
R30  Caregivers.caregiver_id                1 —— 0..N  PostShiftReports.caregiver_id                    RESTRICT / CASCADE
R31  Bookings.booking_id                    1 —— 0..1  CaregiverShiftNotes.booking_id                   CASCADE / CASCADE
R32  Caregivers.caregiver_id                1 —— 0..N  CaregiverShiftNotes.caregiver_id                 CASCADE / CASCADE
R33  Bookings.booking_id                    1 —— 0..1  Reviews.booking_id                               RESTRICT / CASCADE
R34  Users.user_id                          1 —— 0..N  Reviews.customer_user_id                         RESTRICT / CASCADE
R35  Caregivers.caregiver_id                1 —— 0..N  Reviews.caregiver_id                             RESTRICT / CASCADE
R36  Users.user_id                       0..1 —— 0..N  Reviews.replied_by_staff_id                      RESTRICT / CASCADE
R37  CareRecipients.recipient_id            1 —— 0..N  DeviceTelemetry.recipient_id                     CASCADE / CASCADE
R38  CareRecipients.recipient_id            1 —— 0..N  SOSAlerts.recipient_id                           RESTRICT / CASCADE
R39  Bookings.booking_id                 0..1 —— 0..N  SOSAlerts.booking_id                             SET NULL / CASCADE
R40  Users.user_id                       0..1 —— 0..N  SOSAlerts.triggered_by_user_id                   SET NULL / CASCADE
R41  Users.user_id                       0..1 —— 0..N  SOSAlerts.handled_by_staff_id                    SET NULL / CASCADE
R42  Bookings.booking_id                 0..1 —— 0..N  SupportTickets.booking_id                        SET NULL / CASCADE
R43  Users.user_id                          1 —— 0..N  SupportTickets.customer_user_id                  RESTRICT / CASCADE
R44  Users.user_id                       0..1 —— 0..N  SupportTickets.assigned_staff_id                 SET NULL / CASCADE
R45  Users.user_id                          1 —— 0..N  Notifications.user_id                            CASCADE / CASCADE
R46  Bookings.booking_id                 0..1 —— 0..N  Notifications.booking_id                         SET NULL / CASCADE
R47  Users.user_id                          1 —— 0..N  Devices.created_by                               RESTRICT / CASCADE
R48  Users.user_id                          1 —— 0..N  DeviceOrders.customer_id                         RESTRICT / CASCADE
R49  Devices.device_id                   0..1 —— 0..N  DeviceOrders.device_id                           RESTRICT / RESTRICT
R50  Users.user_id                       0..1 —— 0..N  DeviceOrders.staff_id                            RESTRICT / RESTRICT
R51  DeviceOrders.device_order_id           1 —— 0..N  DeviceOrderItems.device_order_id                 CASCADE / RESTRICT
R52  Devices.device_id                      1 —— 0..N  DeviceOrderItems.device_id                       RESTRICT / RESTRICT
R53  Users.user_id                          1 —— 0..N  LoyaltyTransactions.user_id                      RESTRICT / RESTRICT
R54  Bookings.booking_id                 0..1 —— 0..N  LoyaltyTransactions.booking_id                   RESTRICT / RESTRICT
R55  DeviceOrders.device_order_id        0..1 —— 0..N  LoyaltyTransactions.device_order_id              RESTRICT / RESTRICT
```

## 3. Quan hệ cần giữ khi chuyển sang ERD khái niệm

- **Tài khoản và hồ sơ**. Điều dưỡng dùng chung khóa với Users. ELDERLY, FAMILY, STAFF, MANAGER và ADMIN là các giá trị vai trò. Người phụ thuộc có thể không có tài khoản. Mỗi hồ sơ có tối đa một người giám hộ hiện tại. Ứng dụng hạn chế một hồ sơ tự quản cho mỗi ELDERLY nhưng cột elderly_user_id không có UNIQUE.
- **Chia sẻ**. FamilyLinkInvitations có hai FK tới Users, không có FK tới CareRecipients. Quyền hiện tại nằm ở guardian_user_id. Thu hồi quyền không đồng nghĩa xóa lịch sử lời mời.
- **Nhiều với nhiều**. Caregivers và Services qua CaregiverServices. Bookings và Caregivers có cả quan hệ người được gán và quan hệ loại trừ qua BookingExcludedCaregivers. Bookings và ServiceSOPSteps qua BookingChecklistResults.
- **Đơn và ca**. Bookings lưu cả đơn và dữ liệu ca. Mỗi đơn có tối đa một PostShiftReports, một Reviews và một CaregiverShiftNotes. Dịch vụ nằm trực tiếp trên đơn, không có bảng dòng dịch vụ. Nhóm dịch vụ là Services.service_type.
- **Đơn thiết bị**. Devices và DeviceOrders liên kết nhiều với nhiều theo lịch sử qua DeviceOrderItems. Khi xác nhận, DeviceOrders.device_id trỏ máy đại diện đầu tiên. locked_device_id là cột sinh có UNIQUE cho máy đại diện ở các trạng thái khóa. Không suy ra số máy của đơn từ một FK này.
- **Đồng hồ và kho**. CareRecipients.smartwatch_device_code có UNIQUE và có thể rỗng. DeviceTelemetry.device_code và Devices.device_code không liên kết với cột này bằng FK. Việc ghép mã chưa chứng minh người dùng đã mua máy trong hệ thống.
- **Giao dịch**. Payments chỉ tham chiếu booking. Thanh toán thiết bị lưu trên DeviceOrders. LoyaltyTransactions bắt buộc có đúng một trong booking_id hoặc device_order_id. Mỗi nguồn kết hợp loại giao dịch và chu kỳ là duy nhất. Số dư hiện tại ở Users.loyalty_points.
- **Dữ liệu ngoài cột thông thường**. Nội dung khám chi tiết nằm trong medical_examination_json kiểu LONGTEXT. Tệp PDF lưu ở health_pdf. Đường dẫn chứng chỉ tham chiếu tệp máy chủ. Bộ nhớ đệm đo gần nhất, phiên đăng nhập và danh mục rỗng trong ServletContext không phải thực thể MySQL.

## 4. Từ điển dữ liệu sau nâng cấp

Giữ tên vật lý, kiểu dữ liệu, khả năng nhận NULL, mặc định, khóa, CHECK và các chỉ mục khai báo tường minh. PK luôn bắt buộc. UNIQUE ghép áp dụng cho cả bộ cột. Các ràng buộc FK và quy tắc xóa nằm ở phần 2.

### E01 · Users

Tài khoản, định danh, quyền, trạng thái, OTP, chữ lớn và số dư điểm.

```text
user_id                         INT AUTO_INCREMENT PRIMARY KEY
phone                           VARCHAR(20) NOT NULL UNIQUE
email                           VARCHAR(100) NOT NULL UNIQUE
password_hash                   VARCHAR(255) NOT NULL
full_name                       VARCHAR(100) NOT NULL
role                            VARCHAR(20) NOT NULL
status                          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
easy_mode                       TINYINT(1) NOT NULL DEFAULT 0
late_cancel_count               INT NOT NULL DEFAULT 0
pay_later_locked                TINYINT(1) NOT NULL DEFAULT 0
is_blocked                      TINYINT(1) NOT NULL DEFAULT 0
otp_code                        VARCHAR(10) NULL
otp_expires_at                  DATETIME NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
loyalty_points                  INT NOT NULL DEFAULT 0
CHECK (role IN ('ELDERLY', 'FAMILY', 'CAREGIVER', 'STAFF', 'MANAGER', 'ADMIN'))
CHECK (status IN ('ACTIVE', 'INACTIVE', 'BLOCKED'))
CHECK (late_cancel_count >= 0)
CHECK (loyalty_points >= 0)
```

[AccountValidation](../../src/main/java/com/carenest/management/service/AccountValidation.java#L12) giới hạn trạng thái Staff và Caregiver ở `ACTIVE` và `BLOCKED` trong ứng dụng. [Ràng buộc SQL của Users](../../database/schema.sql#L70) vẫn cho phép `INACTIVE` với mọi vai trò.

### E02 · SystemRules

Cặp khóa và giá trị dùng cho điều phối, EVV, giám sát, điểm thưởng. Bảng độc lập, không có FK.

```text
rule_id                         INT AUTO_INCREMENT PRIMARY KEY
rule_key                        VARCHAR(60) NOT NULL UNIQUE
rule_value                      VARCHAR(100) NOT NULL
description                     VARCHAR(255) NULL
```

### E03 · CareRecipients

Người nhận chăm sóc, thông tin y tế, địa chỉ, người giám hộ, mã đồng hồ và cấu hình theo dõi.

```text
recipient_id                    INT AUTO_INCREMENT PRIMARY KEY
elderly_user_id                 INT NULL  → Users.user_id
guardian_user_id                INT NULL  → Users.user_id
is_dependent                    TINYINT(1) NOT NULL DEFAULT 0
link_status                     VARCHAR(20) NOT NULL DEFAULT 'NONE'
full_name                       VARCHAR(100) NOT NULL
dob                             DATE NULL
gender                          VARCHAR(10) NULL
chronic_conditions              VARCHAR(255) NULL
allergies                       VARCHAR(255) NULL
health_notes                    TEXT NULL
medical_examination_json        LONGTEXT NULL
profile_photo                   LONGBLOB NULL
profile_photo_content_type      VARCHAR(50) NULL
health_pdf                      LONGBLOB NULL
health_pdf_file_name            VARCHAR(255) NULL
address                         VARCHAR(255) NOT NULL
lat                             DECIMAL(10,7) NOT NULL
lng                             DECIMAL(10,7) NOT NULL
home_phone                      VARCHAR(20) NULL
nearest_hospital_name           VARCHAR(150) NULL
nearest_hospital_phone          VARCHAR(20) NULL
smartwatch_device_code          VARCHAR(50) NULL UNIQUE
safety_monitoring_enabled       TINYINT(1) NOT NULL DEFAULT 0
active_mode                     TINYINT(1) NOT NULL DEFAULT 0
vital_profile                   VARCHAR(30) NOT NULL DEFAULT 'DEFAULT'
custom_min_hr                   INT NULL
custom_max_hr                   INT NULL
custom_min_spo2                 INT NULL
quiet_hours_start               TIME NULL
quiet_hours_end                 TIME NULL
last_safety_confirmed_at        DATETIME NULL
is_blocked                      TINYINT(1) NOT NULL DEFAULT 0
CHECK (link_status IN ('NONE', 'PENDING', 'APPROVED', 'REJECTED'))
CHECK (gender IN ('MALE', 'FEMALE', 'OTHER') OR gender IS NULL)
CHECK (vital_profile IN ('DEFAULT', 'BRADYCARDIA', 'COPD', 'CUSTOM'))
```

### E04 · FamilyLinkInvitations

Yêu cầu chia sẻ giữa hai tài khoản. Trạng thái lời mời tách biệt với quyền đang có trên hồ sơ.

```text
invitation_id                   INT AUTO_INCREMENT PRIMARY KEY
family_user_id                  INT NOT NULL  → Users.user_id
elderly_user_id                 INT NOT NULL  → Users.user_id
status                          VARCHAR(20) NOT NULL DEFAULT 'PENDING'
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
responded_at                    DATETIME NULL
CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED'))
INDEX idx_family_invitation_elderly_status (elderly_user_id, status, created_at)
INDEX idx_family_invitation_family (family_user_id, created_at)
```

### E05 · HealthDailyLogs

Nhật ký sức khỏe theo ngày của người được chăm sóc. †

```text
log_id                          INT AUTO_INCREMENT PRIMARY KEY
recipient_id                    INT NOT NULL  → CareRecipients.recipient_id
logged_by_user_id               INT NOT NULL  → Users.user_id
log_date                        DATE NOT NULL
sleep_quality                   VARCHAR(10) NOT NULL
appetite                        VARCHAR(10) NOT NULL
activity_level                  VARCHAR(10) NOT NULL
mood                            VARCHAR(10) NOT NULL
symptoms                        TEXT NULL
note                            TEXT NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
UNIQUE (recipient_id, log_date)
```

### E06 · HealthDailyNotes

Ghi chú theo ngày của người thân và quyền hiển thị cho người cao tuổi. †

```text
note_id                         INT AUTO_INCREMENT PRIMARY KEY
recipient_id                    INT NOT NULL  → CareRecipients.recipient_id
family_user_id                  INT NOT NULL  → Users.user_id
note_date                       DATE NOT NULL
note_text                       VARCHAR(2000) NOT NULL
visible_to_elderly              TINYINT(1) NOT NULL DEFAULT 0
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
UNIQUE (recipient_id, family_user_id, note_date)
```

### E07 · MedicationReminders

Lịch thuốc, liều, giờ nhắc, thời gian áp dụng và người tạo.

```text
reminder_id                     INT AUTO_INCREMENT PRIMARY KEY
recipient_id                    INT NOT NULL  → CareRecipients.recipient_id
created_by_user_id              INT NOT NULL  → Users.user_id
medication_name                 VARCHAR(150) NOT NULL
dosage_instruction              VARCHAR(255) NOT NULL
reminder_time                   TIME NOT NULL
start_date                      DATE NOT NULL
end_date                        DATE NULL
note                            VARCHAR(500) NULL
is_active                       TINYINT(1) NOT NULL DEFAULT 1
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
CHECK (end_date IS NULL OR end_date >= start_date)
INDEX idx_medication_reminder_recipient_active (recipient_id, is_active, reminder_time)
```

### E08 · MedicationIntakeLogs

Kết quả dùng thuốc theo lịch và ngày, người ghi nhận gần nhất.

```text
intake_log_id                   INT AUTO_INCREMENT PRIMARY KEY
reminder_id                     INT NOT NULL  → MedicationReminders.reminder_id
scheduled_date                  DATE NOT NULL
status                          VARCHAR(10) NOT NULL
recorded_by_user_id             INT NOT NULL  → Users.user_id
recorded_at                     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
UNIQUE (reminder_id, scheduled_date)
CHECK (status IN ('TAKEN', 'SKIPPED'))
```

### E09 · Caregivers

Thông tin nghề nghiệp, hợp đồng, vị trí, trạng thái làm việc và thống kê đánh giá của điều dưỡng.

```text
caregiver_id                    INT PRIMARY KEY  → Users.user_id
gender                          VARCHAR(10) NULL
age                             INT NULL
bio                             VARCHAR(500) NULL
experience_years                INT NOT NULL DEFAULT 0
license_number                  VARCHAR(50) NULL
license_file_url                VARCHAR(255) NULL
license_expiry_date             DATE NOT NULL
contract_type                   VARCHAR(30) NOT NULL DEFAULT 'LABOR_CONTRACT'
base_address                    VARCHAR(255) NOT NULL
base_lat                        DECIMAL(10,7) NOT NULL
base_lng                        DECIMAL(10,7) NOT NULL
is_available                    TINYINT(1) NOT NULL DEFAULT 1
is_online                       TINYINT(1) NOT NULL DEFAULT 0
current_lat                     DECIMAL(10,7) NULL
current_lng                     DECIMAL(10,7) NULL
location_updated_at             DATETIME NULL
rating_avg                      DECIMAL(3,2) NOT NULL DEFAULT 5.00
total_reviews                   INT NOT NULL DEFAULT 0
CHECK (gender IN ('MALE', 'FEMALE', 'OTHER') OR gender IS NULL)
CHECK (age >= 18 OR age IS NULL)
CHECK (experience_years >= 0)
CHECK (rating_avg >= 0.00 AND rating_avg <= 5.00)
CHECK (total_reviews >= 0)
CHECK (contract_type IN ('LABOR_CONTRACT', 'COLLABORATOR_CONTRACT'))
INDEX idx_caregivers_online (is_online, is_available)
```

### E10 · Services

Gói dịch vụ, nhóm, đơn giá, thời lượng và trạng thái kinh doanh.

```text
service_id                      INT AUTO_INCREMENT PRIMARY KEY
service_name                    VARCHAR(150) NOT NULL
service_type                    VARCHAR(30) NOT NULL
description                     VARCHAR(500) NULL
base_price                      DECIMAL(12,2) NOT NULL
duration_hours                  DECIMAL(5,2) NOT NULL
target_conditions               VARCHAR(255) NULL
late_cancel_fee_pct             INT NOT NULL DEFAULT 20
is_active                       TINYINT(1) NOT NULL DEFAULT 1
CHECK (CHAR_LENGTH(TRIM(service_type)) > 0)
CHECK (base_price >= 0)
CHECK (duration_hours > 0)
CHECK (late_cancel_fee_pct BETWEEN 0 AND 100)
```

### E11 · ServiceSOPSteps

Bước quy trình chăm sóc theo dịch vụ, thứ tự và tính bắt buộc. †

```text
sop_step_id                     INT AUTO_INCREMENT PRIMARY KEY
service_id                      INT NOT NULL  → Services.service_id
step_order                      INT NOT NULL
step_title                      VARCHAR(150) NOT NULL
step_description                VARCHAR(500) NULL
is_required                     TINYINT(1) NOT NULL DEFAULT 1
CHECK (step_order >= 1)
```

### E12 · CaregiverServices

Dịch vụ mà một điều dưỡng có thể thực hiện.

```text
caregiver_id                    INT NOT NULL  → Caregivers.caregiver_id
service_id                      INT NOT NULL  → Services.service_id
PRIMARY KEY (caregiver_id, service_id)
```

### E13 · CaregiverCertificates

Tệp chứng chỉ theo điều dưỡng, ngày hết hạn và thời điểm tạo.

```text
certificate_id                  INT AUTO_INCREMENT PRIMARY KEY
caregiver_id                    INT NOT NULL  → Caregivers.caregiver_id
file_url                        VARCHAR(255) NOT NULL
expiry_date                     DATE NOT NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
```

### E14 · Bookings

Đơn chăm sóc kiêm ca làm, gồm người tạo, người trả, người nhận, điều dưỡng, EVV, thanh toán và điểm.

```text
booking_id                      INT AUTO_INCREMENT PRIMARY KEY
booking_code                    VARCHAR(30) NOT NULL UNIQUE
booking_mode                    VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED'
creator_user_id                 INT NOT NULL  → Users.user_id
payer_user_id                   INT NOT NULL  → Users.user_id
recipient_id                    INT NOT NULL  → CareRecipients.recipient_id
service_id                      INT NOT NULL  → Services.service_id
caregiver_id                    INT NULL  → Caregivers.caregiver_id
start_time                      DATETIME NOT NULL
end_time                        DATETIME NOT NULL
search_expires_at               DATETIME NULL
accepted_at                     DATETIME NULL
pickup_address                  VARCHAR(255) NOT NULL
pickup_lat                      DECIMAL(10,7) NOT NULL
pickup_lng                      DECIMAL(10,7) NOT NULL
dropoff_address                 VARCHAR(255) NULL
dropoff_lat                     DECIMAL(10,7) NULL
dropoff_lng                     DECIMAL(10,7) NULL
total_amount                    DECIMAL(12,2) NOT NULL
gateway_paid                    DECIMAL(12,2) NOT NULL DEFAULT 0.00
caregiver_payout                DECIMAL(12,2) NOT NULL DEFAULT 0.00
payment_method                  VARCHAR(20) NOT NULL
payment_status                  VARCHAR(25) NOT NULL DEFAULT 'UNPAID'
payment_deadline_at             DATETIME NULL
booking_status                  VARCHAR(30) NOT NULL DEFAULT 'PENDING_PAYMENT'
evv_otp                         VARCHAR(6) NULL
checkin_method                  VARCHAR(30) NULL
checkin_time                    DATETIME NULL
checkin_lat                     DECIMAL(10,7) NULL
checkin_lng                     DECIMAL(10,7) NULL
checkout_time                   DATETIME NULL
checkout_lat                    DECIMAL(10,7) NULL
checkout_lng                    DECIMAL(10,7) NULL
is_late_cancel                  TINYINT(1) NOT NULL DEFAULT 0
cancel_reason                   VARCHAR(255) NULL
cancelled_at                    DATETIME NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
loyalty_unit                    INT NULL
points_used                     INT NOT NULL DEFAULT 0
points_discount                 DECIMAL(12,2) NOT NULL DEFAULT 0
expected_points                 INT NOT NULL DEFAULT 0
loyalty_cycle                   INT NOT NULL DEFAULT 1
CHECK (booking_mode IN ('INSTANT', 'SCHEDULED'))
CHECK (end_time > start_time)
CHECK (total_amount >= 0 AND gateway_paid >= 0 AND caregiver_payout >= 0)
CHECK (payment_method IN ('PAY_NOW', 'FAMILY_PAY', 'PAY_LATER'))
CHECK (payment_status IN ('UNPAID', 'PAID', 'REFUND_REQUIRED', 'REFUNDED_EXTERNAL'))
CHECK (booking_status IN ( 'PENDING_PAYMENT', 'SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT', 'CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT', 'COMPLETED', 'CANCELLED' ))
CHECK (checkin_method IN ('OTP_GPS', 'REMOTE_APPROVE', 'GPS_AUTO_OVERRIDE') OR checkin_method IS NULL)
CHECK (points_used >= 0 AND points_discount >= 0 AND expected_points >= 0)
CHECK ((points_used = 0) = (points_discount = 0))
INDEX idx_booking_payment_due (booking_status, payment_status, payment_deadline_at)
INDEX idx_bookings_schedule (caregiver_id, booking_status, start_time, end_time)
INDEX idx_bookings_creator (creator_user_id, booking_status)
INDEX idx_bookings_market (booking_mode, booking_status, start_time)
```

### E15 · BookingExcludedCaregivers

Điều dưỡng bị loại khỏi từng đơn cùng lý do và thời điểm.

```text
booking_id                      INT NOT NULL  → Bookings.booking_id
caregiver_id                    INT NOT NULL  → Caregivers.caregiver_id
cancel_reason                   VARCHAR(255) NULL
cancelled_at                    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
PRIMARY KEY (booking_id, caregiver_id)
```

### E16 · Payments

Lần thanh toán cho đơn chăm sóc, tham chiếu cổng, trạng thái và hạn. Một đơn có thể có nhiều lần thử.

```text
payment_id                      INT AUTO_INCREMENT PRIMARY KEY
booking_id                      INT NOT NULL  → Bookings.booking_id
payer_user_id                   INT NOT NULL  → Users.user_id
gateway_txn_ref                 VARCHAR(100) NULL
amount                          DECIMAL(12,2) NOT NULL
channel                         VARCHAR(30) NOT NULL
status                          VARCHAR(20) NOT NULL DEFAULT 'PENDING'
paid_at                         DATETIME NULL
expires_at                      DATETIME NULL
CHECK (amount > 0)
CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'EXPIRED', 'REFUND_REQUIRED'))
INDEX idx_payment_expiry (status, expires_at)
```

### E17 · BookingChecklistResults

Kết quả đánh dấu một bước SOP trong đơn. †

```text
result_id                       INT AUTO_INCREMENT PRIMARY KEY
booking_id                      INT NOT NULL  → Bookings.booking_id
sop_step_id                     INT NOT NULL  → ServiceSOPSteps.sop_step_id
is_completed                    TINYINT(1) NOT NULL DEFAULT 0
completed_at                    DATETIME NULL
note                            VARCHAR(500) NULL
UNIQUE (booking_id, sop_step_id)
```

### E18 · PostShiftReports

Báo cáo sau ca gồm chỉ số, sự cố, tóm tắt và cờ bất thường.

```text
report_id                       INT AUTO_INCREMENT PRIMARY KEY
booking_id                      INT NOT NULL UNIQUE  → Bookings.booking_id
caregiver_id                    INT NOT NULL  → Caregivers.caregiver_id
systolic_bp                     INT NULL
diastolic_bp                    INT NULL
heart_rate                      INT NULL
temperature                     DECIMAL(4,1) NULL
minor_incidents                 VARCHAR(500) NULL
health_summary                  VARCHAR(1000) NULL
prescription_img_url            VARCHAR(255) NULL
has_abnormal_trend              TINYINT(1) NOT NULL DEFAULT 0
submitted_at                    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
```

### E19 · CaregiverShiftNotes

Ghi chú riêng của điều dưỡng theo ca. †

```text
booking_id                      INT PRIMARY KEY  → Bookings.booking_id
caregiver_id                    INT NOT NULL  → Caregivers.caregiver_id
note_text                       VARCHAR(2000) NOT NULL
updated_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
```

### E20 · Reviews

Đánh giá của khách, cờ ẩn, lý do và phản hồi gần nhất của nhân viên.

```text
review_id                       INT AUTO_INCREMENT PRIMARY KEY
booking_id                      INT NOT NULL UNIQUE  → Bookings.booking_id
customer_user_id                INT NOT NULL  → Users.user_id
caregiver_id                    INT NOT NULL  → Caregivers.caregiver_id
rating                          INT NOT NULL
comment                         VARCHAR(500) NULL
is_auto_hidden                  TINYINT(1) NOT NULL DEFAULT 0
hidden_reason                   VARCHAR(255) NULL
staff_reply                     VARCHAR(500) NULL
replied_by_staff_id             INT NULL  → Users.user_id
replied_at                      DATETIME NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
CHECK (rating BETWEEN 1 AND 5)
```

### E21 · DeviceTelemetry

Mẫu nhịp tim và SpO2 đã lưu theo hồ sơ, mã thiết bị và thời điểm.

```text
telemetry_id                    INT AUTO_INCREMENT PRIMARY KEY
recipient_id                    INT NOT NULL  → CareRecipients.recipient_id
device_code                     VARCHAR(50) NOT NULL
heart_rate                      INT NOT NULL
spo2                            INT NULL
recorded_at                     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
INDEX idx_telemetry_recipient (recipient_id, recorded_at)
```

### E22 · SOSAlerts

Cảnh báo, vị trí, hạn chuyển cấp, người xử lý và kết quả.

```text
alert_id                        INT AUTO_INCREMENT PRIMARY KEY
recipient_id                    INT NOT NULL  → CareRecipients.recipient_id
booking_id                      INT NULL  → Bookings.booking_id
triggered_by_user_id            INT NULL  → Users.user_id
alert_source                    VARCHAR(30) NOT NULL
status                          VARCHAR(30) NOT NULL DEFAULT 'WAITING_ELDERLY'
alert_lat                       DECIMAL(10,7) NULL
alert_lng                       DECIMAL(10,7) NULL
next_escalate_at                DATETIME NULL
handled_by_staff_id             INT NULL  → Users.user_id
resolution_note                 VARCHAR(500) NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
resolved_at                     DATETIME NULL
CHECK (alert_source IN ('SMARTWATCH_HR', 'SAFETY_TIMER_5M', 'MANUAL_ELDERLY', 'CAREGIVER_SOP'))
CHECK (status IN ('WAITING_ELDERLY', 'ESCALATED_FAMILY', 'ESCALATED_STAFF', 'RESOLVED'))
INDEX idx_sos_escalation (status, next_escalate_at)
```

### E23 · SupportTickets

Phiếu hỗ trợ, người tạo, người nhận xử lý và phản hồi. †

```text
ticket_id                       INT AUTO_INCREMENT PRIMARY KEY
booking_id                      INT NULL  → Bookings.booking_id
customer_user_id                INT NOT NULL  → Users.user_id
ticket_type                     VARCHAR(30) NOT NULL
description                     VARCHAR(1000) NOT NULL
status                          VARCHAR(20) NOT NULL DEFAULT 'OPEN'
assigned_staff_id               INT NULL  → Users.user_id
staff_reply                     VARCHAR(1000) NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
resolved_at                     DATETIME NULL
CHECK (ticket_type IN ('LOW_RATING', 'EVV_MISMATCH', 'SHIFT_INCIDENT', 'PAYMENT_OVERDUE', 'CUSTOMER_COMPLAINT'))
CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED'))
```

### E24 · Notifications

Hộp thông báo theo người nhận, liên kết đích và dấu đã đọc.

```text
notification_id                 INT AUTO_INCREMENT PRIMARY KEY
user_id                         INT NOT NULL  → Users.user_id
booking_id                      INT NULL  → Bookings.booking_id
noti_type                       VARCHAR(40) NOT NULL
title                           VARCHAR(150) NOT NULL
message                         VARCHAR(500) NOT NULL
action_url                      VARCHAR(255) NULL
is_read                         TINYINT(1) NOT NULL DEFAULT 0
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
INDEX idx_noti_user_unread (user_id, is_read, created_at)
```

### E25 · Devices

Từng thiết bị vật lý với mã riêng, mẫu, giá, trạng thái kho và người nhập.

```text
device_id                       INT AUTO_INCREMENT PRIMARY KEY
device_code                     VARCHAR(50) NOT NULL UNIQUE
device_name                     VARCHAR(100) NOT NULL
model                           VARCHAR(100) NOT NULL
sale_price                      DECIMAL(12,2) NOT NULL
status                          VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
import_date                     DATE NOT NULL DEFAULT (CURRENT_DATE)
created_by                      INT NOT NULL  → Users.user_id
notes                           TEXT NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
CHECK (CHAR_LENGTH(TRIM(device_code)) > 0 AND CHAR_LENGTH(TRIM(device_name)) > 0 AND CHAR_LENGTH(TRIM(model)) > 0)
CHECK (sale_price > 0)
CHECK (status IN ('AVAILABLE', 'RESERVED', 'SOLD', 'MAINTENANCE', 'DAMAGED', 'RETIRED'))
INDEX idx_devices_stock (status, model, sale_price)
```

### E26 · DeviceOrders

Đơn mua thiết bị, bản ghi thông tin hàng lúc mua, giao nhận, thanh toán và điểm.

```text
device_order_id                 INT AUTO_INCREMENT PRIMARY KEY
order_code                      VARCHAR(30) NOT NULL UNIQUE
customer_id                     INT NOT NULL  → Users.user_id
device_id                       INT NULL  → Devices.device_id
staff_id                        INT NULL  → Users.user_id
device_name                     VARCHAR(100) NOT NULL
model                           VARCHAR(100) NOT NULL
quantity                        INT NOT NULL DEFAULT 1
total_amount                    DECIMAL(12,2) NOT NULL
receiver_name                   VARCHAR(100) NOT NULL
receiver_phone                  VARCHAR(20) NOT NULL
delivery_address                VARCHAR(255) NOT NULL
order_status                    VARCHAR(20) NOT NULL DEFAULT 'PENDING'
payment_method                  VARCHAR(20) NOT NULL DEFAULT 'COD'
payment_status                  VARCHAR(25) NOT NULL DEFAULT 'UNPAID'
paid_at                         DATETIME NULL
transfer_reported_at            DATETIME NULL
note                            TEXT NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
delivered_at                    DATETIME NULL
locked_device_id                INT GENERATED ALWAYS AS ( CASE WHEN order_status IN ('CONFIRMED', 'SHIPPING', 'DELIVERED') THEN device_id ELSE NULL END ) VIRTUAL
UNIQUE (locked_device_id)
loyalty_unit                    INT NULL
points_used                     INT NOT NULL DEFAULT 0
points_discount                 DECIMAL(12,2) NOT NULL DEFAULT 0
expected_points                 INT NOT NULL DEFAULT 0
payment_deadline_at             DATETIME NULL
CHECK (CHAR_LENGTH(TRIM(order_code)) > 0 AND CHAR_LENGTH(TRIM(device_name)) > 0 AND CHAR_LENGTH(TRIM(model)) > 0 AND CHAR_LENGTH(TRIM(receiver_name)) > 0 AND CHAR_LENGTH(TRIM(receiver_phone)) > 0 AND CHAR_LENGTH(TRIM(delivery_address)) > 0)
CHECK (quantity > 0)
CHECK (transfer_reported_at IS NULL OR payment_method = 'BANK_TRANSFER')
CHECK (order_status IN ('PENDING', 'CONFIRMED', 'SHIPPING', 'DELIVERED', 'CANCELLED', 'REJECTED'))
CHECK ((order_status IN ('PENDING', 'REJECTED') AND device_id IS NULL) OR (order_status IN ('CONFIRMED', 'SHIPPING', 'DELIVERED') AND device_id IS NOT NULL AND staff_id IS NOT NULL) OR order_status = 'CANCELLED')
CHECK (payment_method IN ('COD', 'BANK_TRANSFER'))
CHECK ((payment_status = 'UNPAID' AND paid_at IS NULL) OR (payment_status = 'PAID' AND paid_at IS NOT NULL AND order_status NOT IN ('CANCELLED', 'REJECTED')) OR (payment_status IN ('REFUND_REQUIRED', 'REFUNDED_EXTERNAL') AND paid_at IS NOT NULL AND order_status IN ('CANCELLED', 'REJECTED')))
CHECK ((order_status = 'DELIVERED' AND delivered_at IS NOT NULL AND delivered_at >= created_at AND payment_status = 'PAID') OR (order_status <> 'DELIVERED' AND delivered_at IS NULL))
CHECK (points_used >= 0 AND points_discount >= 0 AND expected_points >= 0)
CHECK ((points_used = 0) = (points_discount = 0))
CHECK (total_amount >= 0 AND total_amount + points_discount > 0)
INDEX idx_device_orders_customer (customer_id, created_at)
INDEX idx_device_orders_queue (order_status, created_at)
INDEX idx_device_orders_device (device_id, order_status)
INDEX idx_device_orders_staff (staff_id, order_status)
INDEX idx_device_payment_due (payment_status, payment_deadline_at)
```

### E27 · DeviceOrderItems

Các máy cụ thể giữ cho một đơn. Mỗi dòng đại diện một máy.

```text
device_order_id                 INT NOT NULL  → DeviceOrders.device_order_id
device_id                       INT NOT NULL  → Devices.device_id
PRIMARY KEY (device_order_id, device_id)
INDEX idx_device_item_device (device_id)
```

### E28 · LoyaltyTransactions

Sổ biến động điểm theo khách, nguồn đơn, chu kỳ và số dư sau giao dịch.

```text
transaction_id                  BIGINT AUTO_INCREMENT PRIMARY KEY
user_id                         INT NOT NULL  → Users.user_id
booking_id                      INT NULL  → Bookings.booking_id
device_order_id                 INT NULL  → DeviceOrders.device_order_id
transaction_type                VARCHAR(10) NOT NULL
cycle_no                        INT NOT NULL DEFAULT 1
points_change                   INT NOT NULL
balance_after                   INT NOT NULL
amount_value                    DECIMAL(12,2) NOT NULL DEFAULT 0
description                     VARCHAR(180) NOT NULL
created_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
UNIQUE (booking_id, transaction_type, cycle_no)
UNIQUE (device_order_id, transaction_type, cycle_no)
CHECK ((booking_id IS NULL) <> (device_order_id IS NULL))
CHECK (balance_after >= 0 AND cycle_no > 0 AND amount_value >= 0)
CHECK ((transaction_type IN ('EARN','REFUND') AND points_change > 0) OR (transaction_type = 'REDEEM' AND points_change < 0))
INDEX idx_loyalty_user (user_id, transaction_id)
INDEX idx_loyalty_time (created_at)
```
