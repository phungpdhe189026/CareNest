# CareNest · Quy tắc nghiệp vụ và tiêu chí kiểm tra

[Mục lục](README.md) · [Use case](01-use-case.md) · [Screen list](02-man-hinh.md) · [ERD](03-erd.md)

Các quy tắc BR dưới đây mô tả mã nguồn ở thời điểm đối chiếu. Giá trị mặc định lấy từ bộ SQL trong dự án. Các điều kiện còn thiếu và đề xuất kiểm tra được tách ở cuối. Các thông số sức khỏe chỉ mô tả cách phần mềm xử lý dữ liệu, chưa được thẩm định lâm sàng.

## 1. Tài khoản và phân quyền

| Mã | Quy tắc quan sát được | Nguồn |
|---|---|---|
| BR01 | Mỗi tài khoản có một vai trò. Tự đăng ký dành cho ELDERLY hoặc FAMILY, họ tên ít nhất 2 ký tự, bắt buộc điện thoại và email hợp lệ, không trùng. Điện thoại sau chuẩn hóa bắt đầu bằng 0 dài 10–11 chữ số. E được bật chữ lớn ban đầu. | [RegisterController](../../src/main/java/com/carenest/auth/controller/RegisterController.java#L54), [AuthDAO](../../src/main/java/com/carenest/auth/dao/AuthDAO.java#L210) |
| BR02 | Chỉ tài khoản ACTIVE và không bị chặn được dùng phiên bảo vệ. Bộ lọc kiểm tra lại dữ liệu người dùng, chuyển về đăng nhập khi phiên không hợp lệ và từ chối sai vai trò. Đường dẫn /customer/ dùng chung cho E và F. Các đường /payment có kiểm tra riêng. | [AuthFilter](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L30), [PaymentViewController](../../src/main/java/com/carenest/payment/controller/PaymentViewController.java#L24) |
| BR03 | Quy tắc mật khẩu ở PasswordUtil yêu cầu khách tối thiểu 6 ký tự, loại mật khẩu yếu đã liệt kê và số điện thoại trùng. Nhân sự tối thiểu 8 ký tự có chữ và số. Kiểm tra thực sự phụ thuộc điểm gọi, xem mục 9. | [PasswordUtil](../../src/main/java/com/carenest/common/util/PasswordUtil.java#L80), [StaffManagementService](../../src/main/java/com/carenest/management/service/StaffManagementService.java#L16) |
| BR04 | Đăng nhập mật khẩu dùng điện thoại hoặc email. Sau 5 lần sai áp dụng khóa 5 phút theo phiên. OTP đăng nhập dành cho E và F, khôi phục mật khẩu kiểm tra tài khoản hoạt động. OTP 6 số, hiệu lực 5 phút, chờ 60 giây để gửi lại, tối đa 5 lần thử trong phiên xác minh. | [AuthSessionHelper](../../src/main/java/com/carenest/auth/controller/AuthSessionHelper.java#L19), [LoginOtpController](../../src/main/java/com/carenest/auth/controller/LoginOtpController.java#L104), [VerifyOtpController](../../src/main/java/com/carenest/auth/controller/VerifyOtpController.java#L52) |
| BR05 | Địa chỉ có @ chọn email, số điện thoại chọn SMS. Hai kênh yêu cầu cấu hình riêng. Đăng nhập thành công thay phiên cũ. Tùy chọn ghi nhớ dùng cookie 7 ngày gắn với phiên bản mật khẩu. Cookie nhớ sở thích 30 ngày có chức năng riêng. | [OtpDeliveryService](../../src/main/java/com/carenest/auth/service/OtpDeliveryService.java#L45), [RememberMeUtil](../../src/main/java/com/carenest/common/util/RememberMeUtil.java#L19) |
| BR06 | A tạo M, sửa liên hệ và đổi trạng thái M, S, C, E, F. M quản lý S và C. S và C chỉ có ACTIVE và BLOCKED. A và M không thể khóa C khi còn ca IN_PROGRESS hoặc WAIT_REPORT. Khi khóa C, hệ thống tắt nhận ca, chuyển sang ngoại tuyến và điều phối lại các ca sắp tới đủ điều kiện. Khi đổi trạng thái, hệ thống đồng bộ cờ khóa và xóa OTP. | [AdminAccountService](../../src/main/java/com/carenest/management/service/AdminAccountService.java#L36), [CaregiverManagementService](../../src/main/java/com/carenest/management/service/CaregiverManagementService.java#L17), [CaregiverManagementDAO](../../src/main/java/com/carenest/management/dao/CaregiverManagementDAO.java#L375) |
| BR07 | SC11 lấy tối đa 50 thông báo, ưu tiên chưa đọc. Chuông khách kết hợp tối đa 10 tin từ Notifications và tối đa 10 sự kiện đơn. Dấu đọc của sự kiện tổng hợp phụ thuộc phiên. S có hai bộ đếm riêng cho đơn hủy chờ hoàn và SOS tầng nhân viên. | [NotificationServlet](../../src/main/java/com/carenest/common/controller/NotificationServlet.java#L38), [TelemetrySosService](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L205) |

## 2. Gia đình, hồ sơ và dùng thuốc

| Mã | Quy tắc quan sát được | Nguồn |
|---|---|---|
| BR08 | F mời theo số điện thoại E đang ACTIVE. Chặn lời mời PENDING trùng cặp và trường hợp E đã có người giám hộ. Chấp nhận tạo hoặc gắn hồ sơ, đặt link_status APPROVED. Từ chối lưu DECLINED ở lời mời. Hủy lời mời chờ xóa dòng. Thu hồi liên kết trả guardian_user_id về NULL và link_status về NONE. | [FamilyLinkInvitationDAO](../../src/main/java/com/carenest/health/dao/FamilyLinkInvitationDAO.java#L138) |
| BR09 | E tạo tối đa một hồ sơ tự quản theo kiểm tra ứng dụng. F có thể tạo nhiều hồ sơ phụ thuộc. Quản lý phụ thuộc riêng yêu cầu đúng guardian_user_id, is_dependent=1, elderly_user_id trống. Không cho xóa nếu có bất kỳ booking hoặc SOS liên quan. Sửa từ SC15 giữ lại phần khám chi tiết. | [HealthProfileService](../../src/main/java/com/carenest/health/service/HealthProfileService.java#L65), [HealthProfileDAO](../../src/main/java/com/carenest/health/dao/HealthProfileDAO.java#L115) |
| BR10 | Tên 1–100 ký tự, địa chỉ 1–255, ngày sinh không ở tương lai. Bệnh nền và dị ứng tối đa 255 mỗi mục, ghi chú sức khỏe 4.000. Vĩ độ từ −90 đến 90, kinh độ từ −180 đến 180. Hồ sơ thông thường có tọa độ dự phòng khi thiếu. | [HealthProfileService](../../src/main/java/com/carenest/health/service/HealthProfileService.java#L160), [HealthProfileController](../../src/main/java/com/carenest/health/controller/HealthProfileController.java#L357) |
| BR11 | Quét nhận trường file, tối đa 15 MiB và 10 trang. PDFBox đọc lớp văn bản, giao diện hỗ trợ PDF.js và OCR khi cần. Bước quét chỉ điền gợi ý. Lưu hồ sơ nhận healthPdf tối đa 15 MiB có dấu hiệu tệp PDF và ghi BLOB. Tải lại cần quyền trên hồ sơ. | [HealthPdfScanController](../../src/main/java/com/carenest/health/controller/HealthPdfScanController.java#L22), [health.jsp](../../src/main/webapp/WEB-INF/views/customer/health.jsp#L585), [HealthProfileController](../../src/main/java/com/carenest/health/controller/HealthProfileController.java#L111) |
| BR12 | C chỉ đọc phần bệnh án nếu đúng phân công, hợp đồng LABOR_CONTRACT và trạng thái thuộc CONFIRMED, PENDING_PAYMENT, CHECKIN_PENDING_OVERRIDE, IN_PROGRESS. PENDING_PAYMENT thường chưa gán C. COLLABORATOR_CONTRACT không được mở phần này. | [HealthProfileDAO](../../src/main/java/com/carenest/health/dao/HealthProfileDAO.java#L22), [HealthProfileDAO](../../src/main/java/com/carenest/health/dao/HealthProfileDAO.java#L67) |
| BR13 | F có thể xem lịch thuốc của E liên kết, chỉ ghi cho người phụ thuộc không có tài khoản E. E quản lý lịch của mình. Tên thuốc tối đa 150 ký tự, liều 255, ghi chú 500. Lịch không có ngày cuối hoặc ngày cuối từ ngày bắt đầu trở đi. Tắt lịch giữ lịch sử. | [MedicationReminderDAO](../../src/main/java/com/carenest/health/dao/MedicationReminderDAO.java#L23), [MedicationReminderService](../../src/main/java/com/carenest/health/service/MedicationReminderService.java#L53) |
| BR14 | Đồng bộ từ hồ sơ cần thuốc, liều và giờ ghi rõ như 7h hoặc 18:30. Mỗi giờ phân biệt tạo hoặc cập nhật một lịch. Thiếu giờ không tự suy diễn. Hồ sơ vẫn được lưu nếu đồng bộ thuốc thất bại. | [MedicationReminderService](../../src/main/java/com/carenest/health/service/MedicationReminderService.java#L76), [HealthProfileController](../../src/main/java/com/carenest/health/controller/HealthProfileController.java#L143) |
| BR15 | Mỗi lịch có tối đa một bản ghi cho mỗi ngày. Chỉ ghi TAKEN hoặc SKIPPED cho ngày hiện tại khi lịch đang hiệu lực. Ghi lại thay giá trị trước. Nhắc qua Web Notification cần cấp quyền và trang đang hoạt động, kiểm tra mỗi 30 giây. | [MedicationReminderDAO](../../src/main/java/com/carenest/health/dao/MedicationReminderDAO.java#L202), [medications.jsp](../../src/main/webapp/WEB-INF/views/customer/medications.jsp#L159) |

**Các thuộc tính trong medical_examination_json** theo [HealthExaminationDTO](../../src/main/java/com/carenest/health/dto/HealthExaminationDTO.java#L14). Đây là phần dữ liệu lồng trong E03.

| Nhóm | Tên trường |
|---|---|
| Hành chính và liên hệ | identityNumber, identityIssueDate, identityIssuePlace, occupation, emergencyContactName, emergencyContactPhone |
| Tiền sử | familyHistory, personalHistory |
| Tiêm chủng | vaccineBcg, vaccineDpt, vaccineMeasles, vaccineJapaneseEncephalitis, vaccineHepatitisB, vaccineOther |
| Bệnh và thuốc | currentIllness, currentMedications, medicationDosage, medicationTiming |
| Thể lực | heightCm, weightKg, pulse, bloodPressure, physicalClassification |
| Khám lâm sàng | cardiovascularExam, respiratoryExam, digestiveExam, renalUrinaryExam, neurologicalExam, mentalExam, otherClinicalExam |
| Chuyên khoa | visionExam, eyeConditions, entExam, entConditions, dentalExam, dentalConditions |
| Kết luận | laboratoryResults, overallConclusion, healthAdvice, examinationDate, requesterName, examinerName |

## 3. Đặt lịch, điều phối và EVV

| Mã | Quy tắc quan sát được | Nguồn |
|---|---|---|
| BR16 | Mỗi mẫu đặt có mã dùng một lần, phiên giữ tối đa 32 mã. Giá lấy theo gói. Giờ kết thúc bằng giờ bắt đầu cộng số phút làm tròn từ duration_hours × 60. Người tạo cũng là người trả. E có thể được tạo hồ sơ mặc định nếu còn thiếu. | [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java#L92), [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java#L154) |
| BR17 | INSTANT dùng giờ hiện tại. SCHEDULED cần giờ bắt đầu từ 5 phút sau thời điểm xử lý trở đi. Nếu đã tới giờ khi kích hoạt, đơn đủ điều kiện được tìm người ngay. Thiếu GPS hợp lệ dùng tọa độ trong hồ sơ. | [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java#L172), [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L195) |
| BR18 | Tìm tự động đòi đúng dịch vụ, is_online và is_available cùng bật, tài khoản ACTIVE không chặn, không vướng ca mở hoặc trùng lịch và không bị loại khỏi đơn. Khoảng cách dùng vị trí hiện tại hoặc cơ sở, giới hạn mặc định 15 km. Xếp gần trước, sau đó theo điểm và số năm kinh nghiệm giảm dần. | [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L592) |
| BR19 | Lịch tương lai mở cho C khả dụng, đúng dịch vụ, không trùng hoặc bị loại, không đòi đang online. Nhận đơn dùng khóa và kiểm tra lại. Đơn tìm ngay đòi online, còn hạn và không bận. Cần phân biệt việc lọc vị trí danh sách với kiểm tra khi nhận. | [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L192), [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L246), [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L300) |
| BR20 | Tác vụ nền đưa lịch tới giờ chưa có người vào diện tìm, gỡ phân công tới giờ nếu C vướng ca khác đang mở, thử ghép lại, xử lý hết hạn tìm hoặc trả trước. Giới hạn tìm theo schema là 10 phút. Thu hồi lịch đã tới giờ bằng chức năng S đặt riêng 15 phút. | [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L379), [StaffDispatchDAO](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L571) |
| BR21 | Khoảng đệm lịch trong ghép tự động và tự nhận là 0 phút. Điều phối thủ công so xung đột với 30 phút. Xác minh sớm đọc BUFFER_BETWEEN_SHIFTS_MIN, mặc định 30 phút. Danh sách ứng viên thủ công ưu tiên online, gần, điểm cao. | [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L602), [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L361), [StaffDispatchDAO](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L225), [CheckinDAO](../../src/main/java/com/carenest/shift/dao/CheckinDAO.java#L402) |
| BR22 | Người tạo hoặc người trả có thể hủy khi PENDING_PAYMENT, SEARCHING_CAREGIVER, WAIT_CAREGIVER_ACCEPT, CONFIRMED hoặc WAIT_REPLACEMENT_CONFIRM. Hủy ghi lý do và giờ. Đã thu số tiền dương thì cần hoàn ngoài, trường hợp còn lại ghi UNPAID. Xử lý điểm theo BR38. | [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L42), [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L340) |
| BR23 | S gán hoặc thay người nếu còn thời gian, chưa có báo cáo, không ở giai đoạn bị chặn và C đủ điều kiện. Thay người ghi loại trừ người cũ. Khôi phục đơn hủy chưa hoàn ngoài đòi đủ điểm để trừ lại. Với khoản dương chưa thu, đặt PAY_LATER và bỏ hạn trả trước cũ. | [StaffDispatchDAO](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L321), [StaffDispatchDAO](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L385) |
| BR24 | Thu hồi về chợ chỉ cho SCHEDULED. Hủy nhanh của S chỉ cho INSTANT. Hủy vắng mặt đòi quá giờ kết thúc và chưa check-in. Đóng ca quá hạn chỉ cho IN_PROGRESS đã quá giờ, có thể ghi đã thu ngoài hoặc tiếp tục đòi tiền. | [StaffDispatchDAO](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L500), [StaffDispatchDAO](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L705), [StaffDispatchDAO](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L805) |
| BR25 | Check-in GPS so với điểm hẹn trong bán kính mặc định 50 m và không sớm hơn 30 phút trước lịch. OTP 6 chữ số hoặc yêu cầu khách duyệt cho phép sớm nếu không xung đột. Ca sớm sang ngày khác được đặt lại từ hiện tại, giữ thời lượng. Chặn C còn ca khác đang mở. | [CheckinService](../../src/main/java/com/carenest/shift/service/CheckinService.java#L42), [CheckinDAO](../../src/main/java/com/carenest/shift/dao/CheckinDAO.java#L402) |
| BR26 | Người tạo, người trả hoặc E nhận chăm sóc có thể duyệt hoặc từ chối yêu cầu từ xa đang chờ. Từ chối trả về CONFIRMED và xóa tọa độ yêu cầu. Ba mã phương thức check-in là GPS_AUTO_OVERRIDE, OTP_GPS và REMOTE_APPROVE. | [CheckinDAO](../../src/main/java/com/carenest/shift/dao/CheckinDAO.java#L271), [CheckinService](../../src/main/java/com/carenest/shift/service/CheckinService.java#L98) |
| BR27 | C phải được gán đúng ca để nộp báo cáo. Mỗi booking có tối đa một báo cáo gồm huyết áp, nhịp tim, nhiệt độ, sự cố, tóm tắt và cờ bất thường. Nộp khi IN_PROGRESS hoặc WAIT_REPORT, đã thu thì sẵn sàng check-out, còn thiếu tiền thì chờ thanh toán cuối. | [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L443) |
| BR28 | Check-out thường cần báo cáo, PAID và READY_TO_CHECKOUT hoặc WAIT_REPORT. GPS tính tới điểm hẹn, yêu cầu đủ 15 phút theo mặc định. Mã EVV đúng có thể xác minh sớm. Hoàn tất ghi thời gian, tọa độ nếu có, xóa mã EVV, tính công, báo tin và xét điểm. Đóng quá hạn theo BR24 là ngoại lệ. | [CheckoutService](../../src/main/java/com/carenest/shift/service/CheckoutService.java#L33), [CheckoutDAO](../../src/main/java/com/carenest/shift/dao/CheckoutDAO.java#L84) |

### Trạng thái booking được lưu

| Trạng thái | Ý nghĩa |
|---|---|
| PENDING_PAYMENT | Bản ghi mới đang chờ kích hoạt hoặc còn chờ thanh toán trước |
| SEARCHING_CAREGIVER | Tìm điều dưỡng trực tuyến trong thời hạn |
| WAIT_CAREGIVER_ACCEPT | Lịch đang mở để điều dưỡng nhận |
| CONFIRMED | Đã phân công người chăm sóc |
| WAIT_REPLACEMENT_CONFIRM | Có trong CHECK và điều kiện đọc, chưa thấy nhánh chính ghi trạng thái này |
| CHECKIN_PENDING_OVERRIDE | Chờ xác nhận đến nơi từ xa |
| IN_PROGRESS | Ca đang thực hiện |
| WAIT_REPORT | Được hỗ trợ trong các truy vấn và điều kiện cũ, chưa thấy bắt buộc phải qua trạng thái này |
| PENDING_FINAL_PAYMENT | Còn chờ thanh toán cuối, có thể đã đóng ca theo ngoại lệ |
| READY_TO_CHECKOUT | Sẵn sàng xác minh hoàn tất nếu thỏa các điều kiện còn lại |
| COMPLETED | Ca hoàn tất |
| CANCELLED | Đơn bị hủy, có thể kèm nghĩa vụ hoàn tiền |

## 4. Thanh toán, đánh giá và điểm

| Mã | Quy tắc quan sát được | Nguồn |
|---|---|---|
| BR29 | Mẫu đặt cho PAY_NOW hoặc PAY_LATER, mặc định trả sau. Đơn trả trước có số tiền dương có hạn 15 phút. Số phải thu bằng 0 được xử lý không qua cổng. FAMILY_PAY có trong CHECK, chưa có lựa chọn tương ứng. | [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java#L238), [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L160), [LoyaltyService](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L109) |
| BR30 | Người tạo hoặc trả tiền được mở thanh toán hợp lệ. C có thể khởi tạo VNPay cho ca mình ở giai đoạn trả sau. Lần thanh toán booking có hạn tối đa 15 phút và không vượt hạn đơn. Chặn đổi điểm, thay cách trả hoặc tạo lần khác nếu có khoản chờ hợp lệ. | [VnpayCreateController](../../src/main/java/com/carenest/payment/controller/VnpayCreateController.java#L90), [PaymentDAO](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L37) |
| BR31 | VNPay dùng VND nhân 100 khi gửi số tiền, chữ ký HMAC-SHA512. Kiểm tra mã đơn vị, chữ ký, số tiền và tham chiếu. Kết quả thành công cần hai mã 00, số giao dịch hợp lệ. Return và IPN dùng chung xử lý. | [VnpayConfig](../../src/main/java/com/carenest/payment/service/VnpayConfig.java#L75), [VnpayReturnController](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L50) |
| BR32 | Khoản dịch vụ thành công muộn cho đơn đã hủy hoặc quá hạn có thể đặt REFUND_REQUIRED trên booking. Nếu đơn đã trả, giá đã đổi hoặc đã hoàn tất, khoản thu thừa được đánh dấu riêng trên Payments và thông báo S. Trường hợp đã ghi nhận được kiểm tra tránh ghi lại. | [PaymentDAO](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L127) |
| BR33 | SC34 lấy booking CANCELLED có PAID, REFUND_REQUIRED hoặc REFUNDED_EXTERNAL. S xác nhận hoàn ngoài đổi hai trạng thái đầu thành REFUNDED_EXTERNAL. Việc chuyển tiền thật không do ứng dụng thực hiện. | [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L777) |
| BR34 | Tiền công khi hoàn tất theo EVV bằng (total_amount + points_discount) × (100 − tỷ lệ chiết khấu) / 100, làm tròn 2 chữ số. Mặc định tỷ lệ 20%. Khi S đã đóng ca chờ thu và có checkout_time, thanh toán sau đó có thể tự hoàn tất ca. | [CheckoutDAO](../../src/main/java/com/carenest/shift/dao/CheckoutDAO.java#L86), [LoyaltyService](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L136) |
| BR35 | Người tạo, người trả, E của hồ sơ hoặc người giám hộ liên quan được kiểm tra quyền xem báo cáo và đánh giá. Ghi đánh giá đòi COMPLETED và đã có C. Một đánh giá mỗi đơn, giới hạn sao 1–5, tiêu chí ghép trong comment tối đa 500 ký tự theo DB. Điểm trung bình và số lượt được tính lại. | [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L590), [ReviewService](../../src/main/java/com/carenest/shift/service/ReviewService.java#L78), [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L641) |
| BR36 | S lọc đánh giá thấp từ 3 sao trở xuống, cao từ 4 trở lên, ẩn hoặc theo phản hồi. Lưu câu trả lời gần nhất, nhân viên và thời gian. Cờ ẩn không loại đánh giá khỏi phép tính trung bình của ShiftDAO. | [StaffReviewTicketDAO](../../src/main/java/com/carenest/management/dao/StaffReviewTicketDAO.java#L45), [StaffReviewTicketService](../../src/main/java/com/carenest/management/service/StaffReviewTicketService.java#L33) |
| BR37 | Chỉ đổi 0 điểm hoặc đúng mức tối đa hợp lệ. Số bước = min(phần nguyên số dư / bước đổi, phần nguyên của (giá gốc × trần % / 100) / giá trị mỗi bước). Điểm trừ = số bước × bước đổi. Tiền giảm = số bước × giá trị mỗi bước. Backend tính lại và đối chiếu. | [LoyaltyService](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L15), [LoyaltyService](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L81) |
| BR38 | Điểm dự kiến = phần nguyên của số tiền sau giảm chia đơn vị tích đã chốt. Ghi EARN cho booking COMPLETED hoặc đơn thiết bị DELIVERED đã PAID. Hủy hoặc từ chối hoàn điểm đã dùng bằng REFUND. Khôi phục booking trừ lại qua REDEEM ở chu kỳ mới. Ràng buộc nguồn, loại, chu kỳ ngăn ghi trùng. | [LoyaltyService](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L146) |
| BR39 | Số dư lấy ở Users. Tổng đã đổi trong báo cáo là tổng trước hoàn. Khi tạo đơn, loyalty_unit bằng 0 nếu đang tắt, NULL dùng cho dữ liệu cũ. Quy tắc cấu hình đòi số nguyên dương, trần 1–100% và giá trị đổi không lớn hơn đơn vị tích nhân bước đổi. | [LoyaltyReportDAO](../../src/main/java/com/carenest/loyalty/dao/LoyaltyReportDAO.java#L11), [LoyaltyService](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L15) |

**Ví dụ kiểm tra công thức**  Với giá dịch vụ 320.000 đồng, số dư 250 điểm, cấu hình mặc định 10 điểm giảm 2.000 đồng và trần 20%, giới hạn tiền giảm là 64.000 đồng. Số dư chỉ đủ 25 bước, nên giảm 50.000 đồng. Phải thu 270.000 đồng, dự kiến tích 27 điểm. Tiền công theo tỷ lệ 80% giá gốc là 256.000 đồng.

**Phân biệt trạng thái tiền**

- Trên Bookings và DeviceOrders, UNPAID nghĩa là chưa thu, PAID là đã thu hoặc giá trị phải trả bằng 0 đã được xử lý, REFUND_REQUIRED là cần hoàn ngoài, REFUNDED_EXTERNAL là đã xác nhận hoàn.
- Trên Payments, PENDING là chờ kết quả, SUCCESS là giao dịch thành công, FAILED là thất bại, EXPIRED là hết hạn, REFUND_REQUIRED là khoản thu cần đối soát. Không có trạng thái REFUNDED_EXTERNAL ở bảng này.
- Kênh VNPay có mặt ở cả hai loại đơn. Chỉ đơn dịch vụ có các lần thử trong Payments. Điều dưỡng có thể là người khởi tạo lần trả nhưng người hưởng điểm dịch vụ lấy từ Bookings.payer_user_id.

## 5. Kho và đơn thiết bị

| Mã | Quy tắc quan sát được | Nguồn |
|---|---|---|
| BR40 | M nhập 1–1.000 máy mỗi lô, ngày nhập không sau hôm nay. Lần đầu cần tên, model và giá dương tối đa 2 chữ số lẻ. Lần sau dùng cả ba giá trị của máy có ID nhỏ nhất trong toàn kho. Mã DEV tăng dần với tối thiểu 5 chữ số, quá trình cấp mã có khóa. | [DeviceOrderService](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L188), [DeviceOrderDAO](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L112) |
| BR41 | Trang mua lấy lô khả dụng sớm nhất theo ngày nhập và ID. Số lượng tối đa theo cùng tên, mẫu và giá. Khi tạo đơn kiểm tra lại tồn, khóa máy, ghi DeviceOrderItems và giữ RESERVED. Mã đơn giúp chống gửi lặp. | [DeviceOrderDAO](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L36), [DeviceOrderDAO](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L151) |
| BR42 | Bắt buộc số lượng nguyên dương, tên nhận, điện thoại Việt Nam, địa chỉ và COD hoặc BANK_TRANSFER. Ghi chú tối đa 2.000 ký tự. BANK_TRANSFER bao gồm VNPay và báo chuyển thủ công nếu có đủ cấu hình ngân hàng. | [DeviceOrderService](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L73), [device-transfer.jspf](../../src/main/webapp/WEB-INF/views/device/device-transfer.jspf#L7) |
| BR43 | Trả trước có hạn 15 phút khi còn tiền phải thu. Đơn đã báo chuyển chưa đối chiếu được loại khỏi quét hết hạn. Khách chỉ hủy khi đang PENDING chưa trả và chưa báo chuyển. Nhân viên từ chối đơn chờ chưa trả hoặc hủy đơn chờ, đã xác nhận nếu hợp lệ. Hủy và từ chối trả máy về AVAILABLE. | [DeviceOrderDAO](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L252), [DeviceOrderDAO](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L327) |
| BR44 | Xác nhận đơn đòi đủ máy đã giữ, có nhánh tương thích đơn cũ một máy. S xác minh chuyển khoản hoặc thu COD trên đơn CONFIRMED chưa thu. Không thấy chuyển khoản thì có thể xóa dấu báo. Hoàn tất giao phải có PAID và xác nhận đã giao đủ. Lúc đó ghi DELIVERED và SOLD. | [DeviceOrderDAO](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L297), [DeviceOrderService](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L162) |
| BR45 | VNPay thiết bị kiểm tra mã tham chiếu và giá trị với đơn. Đã trả thì không ghi thu lần nữa. Nếu đơn đã hủy hoặc từ chối mà nhận tiền thì đánh dấu cần hoàn. S xác nhận hoàn ngoài trên SC37. | [VnpayReturnController](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L95), [DeviceOrderDAO](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L220) |

Các trạng thái đơn được schema cho phép gồm PENDING, CONFIRMED, SHIPPING, DELIVERED, CANCELLED và REJECTED. Không thấy thao tác riêng chuyển sang SHIPPING trong DAO hiện tại. Kho có AVAILABLE, RESERVED, SOLD, MAINTENANCE, DAMAGED và RETIRED. Ba trạng thái cuối có trong schema, chưa thấy thao tác chuyển trạng thái tương ứng từ màn hình kho.

## 6. Đồng hồ và cảnh báo

| Mã | Quy tắc quan sát được | Nguồn |
|---|---|---|
| BR46 | Mã máy được bỏ khoảng trắng ngoài, viết hoa, dài 4–50 ký tự, chỉ gồm A–Z, chữ số, gạch dưới và gạch ngang. Không cho trùng giữa hai hồ sơ. Với F, DAO kiểm tra người giám hộ và hồ sơ không bị chặn. E ngắt máy sẽ bỏ mã và tắt theo dõi. | [TelemetrySosService](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L43), [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L93) |
| BR47 | POST JSON nhận deviceCode, heartRate, spo2, sos, lat, lng. Nhịp tim 0–250, SpO2 nếu có 0–100. Nhịp bằng 0 chỉ được nhận nếu SOS. Mã chưa ghép trả 404, dữ liệu sai 400, lỗi DB 500. Firmware gửi bốn trường đầu, nhịp gửi định kỳ 3 giây khi có đủ mẫu và gửi riêng khi nhấn SOS. | [IotTelemetryServlet](../../src/main/java/com/carenest/health/controller/IotTelemetryServlet.java#L39), [TelemetrySosService](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L121), [AnTamCare_Watch.ino](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L277) |
| BR48 | Dùng tối đa 20 mẫu gần nhất, cửa sổ trực tuyến 60 giây. Lưu định kỳ khoảng 30 giây cho mẫu thông thường. Có thể ghi ngay với mẫu bất thường, tạo hoặc giải quyết cảnh báo khi có nhịp đo. Dọn mẫu cũ hơn 7 ngày, mỗi lượt tối đa 5.000 dòng, cách ít nhất một giờ giữa các lần thử dọn. | [TelemetryLiveCache](../../src/main/java/com/carenest/health/dao/TelemetryLiveCache.java#L26), [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L259), [TelemetrySosService](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L196) |
| BR49 | DEFAULT dùng giá trị hệ thống, khởi tạo 50–110 bpm và ngưỡng dưới SpO2 90%. BRADYCARDIA dùng 45–105 và 90%. COPD dùng 50–115 và 88%. CUSTOM cho cận dưới 40–80, cận trên 85–140, chênh tối thiểu 15, ngưỡng SpO2 86–94. Chế độ vận động nâng cận trên 20, tối đa 140. | [VitalThresholdPolicy](../../src/main/java/com/carenest/health/service/VitalThresholdPolicy.java#L43), [VitalThresholdPolicy](../../src/main/java/com/carenest/health/service/VitalThresholdPolicy.java#L119) |
| BR50 | Phần mềm nhận diện bất thường khi nhịp dương dưới hoặc trên biên hiệu lực, hoặc SpO2 dương thấp hơn ngưỡng. Khi bật theo dõi, thường cần 3 mẫu bất thường liên tiếp. Nếu mẫu hiện tại có nhịp dương dưới 40, trên 140 hoặc SpO2 dương dưới 85 thì so với mốc 2 mẫu bất thường. Khoảng hở trên 30 giây làm đứt chuỗi. SOS thủ công không đòi chuỗi mẫu. | [TelemetryLiveCache](../../src/main/java/com/carenest/health/dao/TelemetryLiveCache.java#L54), [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L262) |
| BR51 | Khi có cảnh báo mở, xử lý không tạo trùng. Nếu hồ sơ có E, cảnh báo từ E hoặc đồng hồ bắt đầu ở WAITING_ELDERLY. Người phụ thuộc không có E hoặc SOS do F chủ động tạo bắt đầu tại ESCALATED_FAMILY. Mã nguồn thủ công dùng MANUAL_ELDERLY kể cả trường hợp F tạo. | [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L476), [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L1024) |
| BR52 | Thời gian chờ E mặc định 300 giây và F 180 giây. E có thể báo sớm. Thiếu F khi cần chuyển cấp từ E thì chuyển thẳng ESCALATED_STAFF. Cảnh báo được giải quyết mang RESOLVED. S xem được các tầng và có thể đóng cảnh báo còn mở. F phải là người giám hộ, E phải là chủ hồ sơ. | [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L572), [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L635), [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L756) |
| BR53 | Chỉ tự giải quyết loại SMARTWATCH_HR đang chờ E hoặc đã chuyển F khi có 6 mẫu phục hồi liên tiếp. Biên nhịp phục hồi thu hẹp mỗi đầu tối đa 5 bpm theo 1/4 độ rộng nguyên. SpO2 nếu có giá trị dương phải đạt ngưỡng dưới cộng 4, giới hạn 95. | [TelemetryLiveCache](../../src/main/java/com/carenest/health/dao/TelemetryLiveCache.java#L83), [VitalThresholdPolicy](../../src/main/java/com/carenest/health/service/VitalThresholdPolicy.java#L87), [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L341) |

Trên SC18, một hồ sơ có tối đa 10 cảnh báo gần đây. SC19 lấy 20 cảnh báo gia đình, SC35 lấy 50 cảnh báo ưu tiên theo tầng. Giá trị SAFETY_TIMER_5M và CAREGIVER_SOP có trong CHECK nguồn cảnh báo, chưa xác định nhánh tạo trong các controller hiện có.

## 7. Nhân sự, danh mục và báo cáo

| Mã | Quy tắc quan sát được | Nguồn |
|---|---|---|
| BR54 | Công việc của C gắn với tập dịch vụ qua CaregiverServices. Biểu mẫu quy định tuổi 18–75, kinh nghiệm không âm. Mỗi chứng chỉ có tệp và ngày hết hạn. Giao diện gợi ý PDF, JPG, JPEG, PNG, giới hạn servlet 10 MiB mỗi tệp. Hồ sơ tổng hợp dùng hạn sớm nhất khi có danh sách. | [caregiver-fields.tag](../../src/main/webapp/WEB-INF/tags/manager/caregiver-fields.tag#L16), [ManagerCaregiverController](../../src/main/java/com/carenest/management/controller/ManagerCaregiverController.java#L109) |
| BR55 | Danh mục là tập service_type cộng danh mục tùy chỉnh trong ServletContext. Khoảng trắng trong tên mới đổi thành gạch dưới. Không xóa danh mục còn dịch vụ. Giá gói không âm, thời lượng dương, phí hủy khai báo từ 0 đến 100%. | [ManagerServiceController](../../src/main/java/com/carenest/management/controller/ManagerServiceController.java#L47), [ServiceDAO](../../src/main/java/com/carenest/management/dao/ServiceDAO.java#L69) |
| BR56 | Giám sát ca mặc định lọc IN_PROGRESS. UPCOMING gồm CONFIRMED và CHECKIN_PENDING_OVERRIDE. Nhóm WAIT_REPORT còn chứa PENDING_FINAL_PAYMENT và READY_TO_CHECKOUT. Chỉ số ca đang chạy khác số điều dưỡng bật online hoặc được đánh dấu khả dụng. | [ManagerLiveShiftDAO](../../src/main/java/com/carenest/management/dao/ManagerLiveShiftDAO.java#L30), [ManagerLiveShiftDAO](../../src/main/java/com/carenest/management/dao/ManagerLiveShiftDAO.java#L105) |
| BR57 | Báo cáo theo ngày bắt đầu ca, có lọc địa bàn theo chuỗi địa chỉ, nhóm dịch vụ, điều dưỡng và so sánh kỳ trước. Tự đảo hai đầu ngày nếu ngược, tối đa 365 ngày chênh lệch. Trang chi tiết có 10, 25 hoặc 50 dòng. Tổng hợp KPI không áp dụng mọi điều kiện từ khóa và bộ lọc trạng thái như bảng chi tiết. | [ManagerReportService](../../src/main/java/com/carenest/management/service/ManagerReportService.java#L165), [ManagerReportDAO](../../src/main/java/com/carenest/management/dao/ManagerReportDAO.java#L369) |
| BR58 | Doanh thu là tổng total_amount booking đã PAID và chưa hủy. Tiền công cộng các ca COMPLETED. Chỉ số hoa hồng tổng bằng giá trị lớn hơn giữa 0 và doanh thu trừ tiền công. Báo cáo này không cộng đơn thiết bị. | [ManagerReportDAO](../../src/main/java/com/carenest/management/dao/ManagerReportDAO.java#L101) |
| BR59 | Tỷ lệ hoàn thành chia số ca hoàn thành cho tổng ca. Tỷ lệ đúng giờ lấy các ca check-in không muộn hơn 10 phút chia số đã check-in, mặc định 100% khi chưa có check-in. Tỷ lệ sao thấp chia số đánh giá tối đa 3 sao cho số ca hoàn thành. | [ManagerReportService](../../src/main/java/com/carenest/management/service/ManagerReportService.java#L218) |
| BR60 | Cờ báo cáo bất thường dựa trên has_abnormal_trend hoặc huyết áp tâm thu từ 140, nhịp dưới 50 hoặc trên 110, nhiệt độ từ 37,8. Truy vấn đếm người có ít nhất hai báo cáo bất thường trong kỳ, không đòi hai lần liên tiếp. Đây là biểu thức của báo cáo, khác quy tắc đồng hồ. | [ManagerReportDAO](../../src/main/java/com/carenest/management/dao/ManagerReportDAO.java#L26), [ManagerReportDAO](../../src/main/java/com/carenest/management/dao/ManagerReportDAO.java#L118) |

### Bảng cấu hình tham chiếu

[schema.sql](../../database/schema.sql#L767) khai báo 21 khóa gồm 5 khóa điểm. [seed1.sql](../../database/seed1.sql#L6) dùng INSERT IGNORE, bổ sung 4 tên khóa khác khi chạy sau schema và nhắc lại bán kính tìm. Giá trị trên cơ sở dữ liệu đang chạy có thể khác.

| Tên rule_key | Giá trị mẫu | Nguồn | Cách dùng hoặc giới hạn |
|---|---:|---|---|
| MIN_BOOKING_LEAD_MIN | 60 | schema | Phút đặt trước trong SQL. Controller kiểm tra 5 phút. |
| BUFFER_BETWEEN_SHIFTS_MIN | 30 | schema | Phút đệm khi kiểm tra ca sớm. Ghép tự động và thủ công khác nhau theo BR21. |
| EVV_RADIUS_METERS | 50 | schema | Mét cho check-in và check-out GPS. |
| INSTANT_SEARCH_TIMEOUT_MIN | 10 | schema | Phút tìm tự động. Dự phòng Java 15 nếu không đọc được. |
| CAREGIVER_SEARCH_RADIUS_KM | 15 | schema | Kilômét khi lọc ứng viên tự động. |
| CAREGIVER_COMMISSION_PCT | 20 | schema | Phần trăm chiết khấu tính công. |
| FREE_CANCEL_BEFORE_HOURS | 12 | schema | Giờ trước ca để hủy miễn phí trong DDL. Chưa thấy áp dụng. |
| LATE_CANCEL_BEFORE_HOURS | 2 | schema | Giờ xác định hủy muộn trong DDL. Chưa thấy áp dụng. |
| MAX_PAY_LATER_LATE_CANCEL | 2 | schema | Giới hạn hủy muộn khi trả sau. Chưa thấy áp dụng. |
| PAY_LATER_OVERDUE_HOURS | 24 | schema | Hạn trả sau theo giờ. Chưa thấy tác vụ khóa tương ứng. |
| MIN_HEART_RATE | 50 | schema | Nhịp tối thiểu dùng cho cấu hình DEFAULT. |
| MAX_HEART_RATE | 110 | schema | Nhịp tối đa dùng cho cấu hình DEFAULT. |
| MAX_SYSTOLIC_BP | 140 | schema | Huyết áp tâm thu. Báo cáo đang dùng số cố định 140. |
| SOS_ELDERLY_TIMEOUT_SEC | 300 | schema | Giây chờ người cao tuổi. |
| SOS_FAMILY_TIMEOUT_SEC | 180 | schema | Giây chờ gia đình. |
| TREND_CONSECUTIVE_REPORTS | 3 | schema | Được đọc trong bộ cấu hình. Chưa thấy dùng để đếm chuỗi báo cáo. Khác chuỗi mẫu đồng hồ. |
| LOYALTY_ENABLED | 1 | schema | Cờ bật chương trình điểm. |
| LOYALTY_EARN_UNIT | 10000 | schema | Số đồng chi tiêu cho một điểm. |
| LOYALTY_REDEEM_STEP | 10 | schema | Số điểm trong mỗi bước đổi. |
| LOYALTY_REDEEM_VALUE | 2000 | schema | Giá trị đồng giảm cho một bước. |
| LOYALTY_MAX_DISCOUNT_PCT | 20 | schema | Phần trăm giảm tối đa trên đơn. |
| LATE_CANCEL_HOURS | 12 | seed1 | Giờ hủy muộn trong dữ liệu mẫu. Chưa thấy Java đọc. |
| DEFAULT_LATE_CANCEL_FEE_PCT | 20 | seed1 | Phí hủy muộn mặc định của dữ liệu mẫu. Không suy ra khoản thu thực tế. |
| MAX_LATE_CANCEL_LOCK | 3 | seed1 | Giới hạn số lần hủy trong dữ liệu mẫu. Chưa thấy Java đọc. |
| PAY_LATER_DEADLINE_HOURS | 2 | seed1 | Hạn trả sau của dữ liệu mẫu. Chưa thấy Java đọc. |

MIN_SHIFT_CHECKOUT_MIN được CheckoutDAO đọc với dự phòng 15 phút, không nằm trong tập khóa khởi tạo trên. Dữ liệu seed còn có 11 gói thuộc 5 nhóm mẫu khi bảng Services trống, cùng tình huống đặt lịch, đánh giá và cấp số dư điểm ban đầu cho khách đủ điều kiện. Đây không phải danh mục hay ưu đãi cố định cho người đăng ký thật.

## 8. Ràng buộc kỹ thuật và yêu cầu phi chức năng

Bảng phân biệt điều đã quan sát được với mức chất lượng cần thống nhất để nghiệm thu. Các chu kỳ chạy không bảo đảm thời gian xử lý đầu cuối.

| Mã | Thuộc tính | Cơ sở kiểm chứng |
|---|---|---|
| NFR01 | Nền tảng | [pom.xml](../../pom.xml#L1) cấu hình Java 17, Jakarta EE 10, Servlet/JSP, JSTL, WAR, Gson, PDFBox, Jakarta Mail, MySQL Connector/J, HikariCP. README hướng dẫn Tomcat 10.1 và MySQL 8. CSDL carenest dùng InnoDB và utf8mb4. |
| NFR02 | Phiên và quyền | [web.xml](../../src/main/webapp/WEB-INF/web.xml#L1) khai báo 60 phút không hoạt động, cookie phiên HttpOnly, locale vi_VN. [AuthFilter](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L93) kiểm tra phiên trên URL bảo vệ và tắt cache phản hồi được bảo vệ. Tài nguyên công khai, callback và ingest IoT có quy tắc riêng. |
| NFR03 | Thông tin xác thực | [PasswordUtil](../../src/main/java/com/carenest/common/util/PasswordUtil.java#L17) dùng PBKDF2WithHmacSHA256, 65.536 vòng, salt 16 byte, kết quả 256 bit khi tạo mật khẩu. Cookie ghi nhớ được ký HMAC. Mã kiểm tra CSRF có mặt ở quản trị tài khoản, cấu hình điểm, luồng đổi điểm, nhân viên CSKH và thiết bị. Chưa xác minh độ phủ toàn bộ POST. |
| NFR04 | Toàn vẹn | Dùng giao dịch JDBC, SELECT FOR UPDATE, khóa duy nhất và kiểm tra trạng thái ở các nghiệp vụ như nhận ca, ghi thanh toán, giữ thiết bị và đổi điểm. Cần kiểm thử đồng thời trước khi chốt khả năng chống ghi trùng. |
| NFR05 | Tác vụ nền | [PlatformSchedulerListener](../../src/main/java/com/carenest/common/listener/PlatformSchedulerListener.java#L29) dùng một luồng, chờ ban đầu 5 giây và trễ cố định 5 giây sau mỗi lượt. Có hết hạn giao dịch, điều phối, hết hạn đơn thiết bị, chuyển cấp SOS, dọn telemetry. Một số trang gọi lại xử lý khi tải. |
| NFR06 | Làm mới | Giao diện đang tìm điều dưỡng hỏi trạng thái khoảng 5 giây/lần. Trang đồng hồ 3 giây, giám sát gia đình và nhân viên 4 giây. Quy tắc sức khỏe được lưu đệm 5 giây và có giá trị dự phòng. |
| NFR07 | Kết nối và phân trang | [DbContext](../../src/main/java/com/carenest/common/DbContext.java#L44) cấu hình tối đa 20 kết nối, tối thiểu 2 nhàn rỗi, chờ lấy kết nối 5 giây. Nhiều danh sách dùng 20 dòng/trang. Đây là thiết lập kỹ thuật, chưa có số liệu chịu tải người dùng. |
| NFR08 | Khả năng sử dụng | Giao diện tiếng Việt, CSS có điểm ngắt theo kích thước màn hình. [app.css](../../src/main/webapp/assets/css/app.css#L188) đặt cỡ chữ gốc Easy Mode 125% và tăng vùng nhập. Định vị, thông báo, in và OCR phụ thuộc khả năng trình duyệt, quyền và tài nguyên được tải. |
| NFR09 | Lưu trữ | PDF sức khỏe lưu trong MySQL. Chứng chỉ nằm tại thư mục uploads/certificates trong môi trường web với đường dẫn trong DB. Dữ liệu đo gần nhất còn ở bộ nhớ tiến trình. Không suy ra lịch sao lưu hoặc thời gian lưu các loại hồ sơ khác từ chính sách 7 ngày của telemetry. |
| NFR10 | Báo cáo và trao đổi dữ liệu | Xuất CSV UTF-8 có BOM, gồm dữ liệu liên hệ, trạng thái ca, cờ sức khỏe và tiền. Lệnh in dùng trình duyệt. Không thấy bộ sinh tệp Excel XLSX hoặc PDF báo cáo ở server. |

**Các tiêu chí cần chủ dự án phê duyệt** gồm thời gian phản hồi ở tải xác định, tỷ lệ sẵn sàng, thời gian tiếp nhận và hành động với SOS, mức trễ tối đa cho phép, xử lý mất mạng và mất điện, chính sách lưu và xóa hồ sơ, kiểm soát xuất dữ liệu, truy vết truy cập, sao lưu, thời gian phục hồi và lượng dữ liệu có thể mất. Chưa có cơ sở để ghi con số cam kết cho các mục này.

## 9. Những điểm phải phân biệt khi chốt SRS

| Phạm vi | Bằng chứng hiện tại | Nội dung cần chốt |
|---|---|---|
| Số liệu README | [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java#L193) kiểm tra 5 phút, SQL ghi 60. EVV mặc định 50 m, README có chỗ ghi 200 m. Scheduler dùng 5 giây trễ cố định thay vì con số 30 giây từng nêu trong README. | Chọn quy tắc mục tiêu, tách khỏi mô tả hiện trạng và thống nhất các nguồn. |
| Chức năng từng được ghi là tĩnh | SC18, SC35, SC36 và SC43 đều có controller và truy vấn dữ liệu. SC22 vẫn được [PaymentViewController](../../src/main/java/com/carenest/payment/controller/PaymentViewController.java#L66) hiển thị. | Đưa các trang này vào danh sách. Không kết luận đã kiểm thử vận hành từ sự tồn tại của mã. |
| Chỉ thấy bảng | HealthDailyLogs, HealthDailyNotes, ServiceSOPSteps, BookingChecklistResults, CaregiverShiftNotes, SupportTickets. Dữ liệu mẫu có phiếu hỗ trợ. StaffReviewTicketController chỉ xử lý đánh giá. | Chưa tính nhật ký sức khỏe hằng ngày, ghi chú ca riêng, checklist SOP, tạo và xử lý ticket vào tổng UC. |
| URL chưa thấy trong servlet | /manager/rules, /manager/sop, /caregiver/checklist, /caregiver/earnings-profile, /customer/payments, /customer/tickets. [SystemRuleService](../../src/main/java/com/carenest/management/service/SystemRuleService.java#L40) có hàm lưu một số cấu hình nhưng thiếu màn hình và ánh xạ tương ứng. | Nếu yêu cầu triển khai các trang này, đưa vào phạm vi mới. Cấu hình điểm ở SC48 đã có. |
| Quyền đặt hộ và gói đang bán | Mẫu lọc theo người giám hộ và gói đang hoạt động. [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java#L164) dùng getServiceById và [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java#L202) dùng getRecipientById. Chưa thấy kiểm tra lại cùng điều kiện khi tạo đơn. | Yêu cầu kiểm tra quyền trên từng hồ sơ và trạng thái bán ngay tại lúc ghi. Đây là tiêu chí cần bổ sung và kiểm thử. |
| Quyền dữ liệu sức khỏe | F có thể cập nhật hồ sơ sức khỏe được giám hộ. Lịch thuốc có điều kiện ghi hẹp hơn. Hàm bind_dependent kiểm tra guardian_user_id và is_blocked, không kiểm tra riêng is_dependent. | Xác định phạm vi đồng ý chia sẻ, quyền chỉnh sửa, ghép máy và thay ngưỡng của E có tài khoản. |
| Quyền sửa đánh giá | [ReviewService](../../src/main/java/com/carenest/shift/service/ReviewService.java#L84) cho phép nhóm liên quan tới đơn. Cập nhật dùng ID người viết từ đánh giá đã tải, không đối chiếu thêm người đang sửa với tác giả ban đầu. | Chọn một đánh giá chung cho đơn hay chỉ tác giả được sửa. Chốt tác động của ẩn đánh giá tới báo cáo và xếp hạng. |
| Định vị và lịch | Tọa độ tạo mặc định khác nhau giữa đặt lịch, liên kết và ghép đồng hồ. Trường hợp liên kết có thể lưu 0,0. Các nhánh tính đệm khác nhau theo BR21. | Chốt yêu cầu xác nhận địa chỉ thật, độ mới của GPS và một quy tắc đệm ca thống nhất nếu cần. |
| Nhả ca chờ xác nhận | [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L398) nhận cả CHECKIN_PENDING_OVERRIDE nhưng [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L287) chỉ mở lại từ CONFIRMED hoặc WAIT_REPLACEMENT_CONFIRM. | Có khả năng trả kết quả thành công khi ca chưa được mở lại. Cần chốt có cho nhả ở trạng thái này và kiểm tra kết quả ghi. |
| Hoàn tiền và hủy trễ | Hoàn ngoài ở SC34 lọc theo booking hủy, còn khoản thu dư trên Payments có thông báo riêng. Chưa thấy màn hình chốt từng khoản dư. Chưa thấy thực thi tự tính phí hủy muộn hoặc tự khóa trả sau từ các khóa SQL. | Tách đối soát từng giao dịch, hoàn tiền thật, hoàn điểm, phí phạt và quyền mở khóa. |
| Quản lý nhân sự | [AccountValidation](../../src/main/java/com/carenest/management/service/AccountValidation.java#L21) yêu cầu mật khẩu điều dưỡng dài ít nhất 6 ký tự. Staff dùng quy tắc mật khẩu nhân sự. Chứng chỉ có ngày hết hạn nhưng chưa thấy bước phê duyệt hay lọc hết hạn trong tìm người tự động. | Thống nhất tiêu chí mật khẩu, kiểm duyệt chứng chỉ và điều kiện nhận ca. |
| Dữ liệu danh mục | Nhóm trống do M tạo nằm trong ServletContext. [ServiceDAO](../../src/main/java/com/carenest/management/dao/ServiceDAO.java#L58) có nhánh xử lý lỗi có thể gỡ CHECK tên loại dịch vụ. | Chốt nhu cầu giữ danh mục trống sau khởi động lại và bảo toàn ràng buộc dữ liệu. |
| Tích hợp và riêng tư | API đồng hồ công khai và dùng mã máy. Chưa thấy kiểm chứng máy mua từ kho hay xác thực riêng thiết bị. Có thông tin cấu hình dự phòng trong nguồn và dữ liệu nhạy cảm trong hồ sơ, tệp, tọa độ và báo cáo. | Đề xuất nhận diện thiết bị, quản lý bí mật ngoài mã, kiểm tra quyền tệp, quyền xuất dữ liệu và lưu vết trước triển khai thật. |
| Chênh lệch giao diện và backend | [booking-payment.jsp](../../src/main/webapp/WEB-INF/views/customer/booking-payment.jsp#L51) nhắc tới tiền mặt dịch vụ nhưng chỉ thấy nhánh CASH tại PostPaymentController. BE01–BE04 được liệt kê riêng trong [danh mục UC](01-use-case.md). | Không mô tả thành nút đã có trên trang. |

## 10. Tiêu chí nghiệm thu gợi ý

Đây là các tình huống nên kiểm thử, chưa phải kết quả chạy thử. Các dòng ghi “cần chốt” kiểm tra khoảng cách giữa hành vi kỳ vọng và mã hiện tại.

| Mã | UC | Tình huống | Kết quả cần đối chiếu |
|---|---|---|---|
| AT01 | UC002–UC005 | Đăng ký trùng email, đăng nhập sai liên tiếp, xác minh OTP đã hết hạn | Không tạo trùng, giới hạn theo phiên, từ chối mã sai hạn |
| AT02 | UC014–UC017 | Hai F cùng mời một E, E chấp nhận một người và thu hồi sau đó | Chỉ một người giám hộ hiện hành, mất quyền qua liên kết sau thu hồi |
| AT03 | UC020–UC024 | Xóa phụ thuộc có SOS, mở PDF ngoài quyền, quét tệp 11 trang | Giữ hồ sơ có lịch sử, chặn truy cập sai và từ chối quét vượt giới hạn |
| AT04 | UC025–UC028 | F xem lịch E liên kết và thử sửa, đổi hai lần kết quả cùng ngày của phụ thuộc | Quyền ghi đúng loại hồ sơ, chỉ một dòng kết quả mới nhất |
| AT05 | UC031–UC038 | Máy chưa ghép, SOS thủ công không có nhịp đo, mẫu vượt ngưỡng, mẫu phục hồi | Mã lỗi phù hợp, không tạo cảnh báo mở trùng, chỉ tự đóng đúng loại và cấp |
| AT06 | UC035–UC040 | Hết hạn chờ E không có giám hộ, nhân viên và E cùng xác nhận | Chuyển thẳng S, chỉ một kết quả đóng thành công |
| AT07 | UC041–UC043 | Gửi lại mẫu đã dùng, đặt sát mốc thời gian, sử dụng hồ sơ không thuộc quyền hoặc gói ngừng bán | Không tạo đơn lặp. Cần chốt quyền và kiểm tra trạng thái khi ghi |
| AT08 | UC044, UC052, UC073 | Hai người cùng nhận một lịch hoặc một C gặp hai đơn chồng giờ | Một người được gán mỗi đơn, kiểm tra xung đột theo từng kênh |
| AT09 | UC054–UC059 | Cộng tác viên đọc hồ sơ, GPS ngoài bán kính, check-in sớm, check-out chưa đủ thời gian | Từ chối phần không đủ quyền hoặc điều kiện, đối chiếu ngoại lệ OTP và duyệt từ xa |
| AT10 | UC060–UC065 | Callback sai chữ ký, lặp Return và IPN, báo thành công sau hủy, thu thêm sau đổi giá | Không ghi sai hoặc ghi kép, phân biệt hoàn trên booking và trên giao dịch |
| AT11 | UC067–UC070 | Hai tài khoản cùng liên quan tới đơn sửa đánh giá, S ẩn đánh giá | Một đánh giá mỗi đơn. Cần chốt quyền tác giả và cách tính điểm khi ẩn |
| AT12 | UC074–UC078 | Khôi phục đơn thiếu điểm, đóng ca quá hạn chưa trả, trả sau khi đã có giờ đóng | Chặn khôi phục thiếu điểm, không tính công hai lần, trạng thái và điểm nhất quán |
| AT13 | UC081–UC095 | Hai người đặt lô cuối, báo chuyển thủ công sát hạn, giao thiếu máy, hủy đơn đã trả | Không bán trùng máy, giữ đơn chờ đối soát, không giao thiếu, phân loại hoàn đúng |
| AT14 | UC096–UC100, UC102–UC115 | Thử khóa điều dưỡng từ cả M và A khi có ca đang làm, chờ báo cáo hoặc ca sắp tới. Thử mở khóa, lọc và xuất báo cáo. | Chặn khóa khi đang làm hoặc chờ báo cáo. Khi khóa thành công, cờ khóa khớp trạng thái, OTP bị xóa, phiên bị chặn và ca sắp tới đủ điều kiện được điều phối lại đúng một lần. Mở khóa giữ thời hạn đình chỉ. CSV đúng phạm vi dữ liệu. |
| AT15 | UC116–UC122 | Đổi tối đa, đổi cấu hình khi đơn đang mở, hủy và khôi phục nhiều lần | Giá và tỷ lệ đúng kỳ, không âm số dư, mỗi loại ghi một lần theo chu kỳ |
