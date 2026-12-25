# CareNest · Danh sách màn hình và giao diện backend

[Mục lục](README.md) · [Use case](01-use-case.md) · [Quy tắc và giới hạn](04-quy-tac.md)

**48 màn hình logic** gồm 47 màn hình người dùng và 1 trang từ chối truy cập. Có 35 tệp JSP, trong đó 34 tệp được tham chiếu để hiển thị. Không có URL điều hướng được tìm thấy cho [customer/booking-detail.jsp](../../src/main/webapp/WEB-INF/views/customer/booking-detail.jsp).

**Quy ước đếm**  Tách các bước xác thực có mục tiêu khác nhau, các tab có tập dữ liệu hoặc nhiệm vụ khác nhau và giao diện mua hàng khác vai trò. Gộp bộ lọc trên cùng dữ liệu, hộp thoại, biểu mẫu tạo và sửa trên cùng trang, trạng thái rỗng và biến thể cùng mục tiêu. Năm dashboard dùng chung một mẫu điều hướng. Không tính thanh điều hướng, toast, JSPF, tag, JSON, xuất tệp và trang VNPay bên ngoài thành màn hình riêng.

| Mẫu dùng chung | Số màn hình | Mã |
|---|---:|---|
| auth/auth.jsp | 7 | SC02–SC08 |
| device/device-orders.jsp | 4 | SC25–SC27, SC37 |
| staff/dispatch.jsp | 2 | SC32–SC33 |
| manager/accounts.jsp | 2 | SC38–SC39 |
| manager/catalog.jsp | 2 | SC40–SC41 |
| admin/loyalty-management.jsp | 3 | SC46–SC48 |
| 28 JSP còn lại có tham chiếu | 28 | Mỗi mẫu một màn hình |
| **Tổng** | **48** | **34 mẫu được dùng** |

**Ký hiệu**  G là khách chưa đăng nhập, E là người cao tuổi, F là người thân, C là điều dưỡng, S là nhân viên CSKH, M là quản lý, A là quản trị viên. K gồm E và F. U gồm cả sáu vai trò đã đăng nhập. HT là tác vụ nội bộ. “F phụ thuộc” chỉ F quản lý người phụ thuộc không có tài khoản E.

## 1. Screen list

URL tính từ gốc triển khai ứng dụng, ví dụ `/CareNest`. Ký hiệu `{id}` là mã bản ghi. Đường dẫn JSP tính từ `src/main/webapp/WEB-INF/views/`. UC nền có thể được liệt kê ở màn hình nhận kết quả. Các chức năng thanh điều hướng dùng chung được ghi tại một số màn hình đại diện.

### Truy cập và tiện ích chung

| Mã | Màn hình | Vai trò | Đường dẫn và mẫu JSP | Nội dung và thao tác | Use case |
|---|---|---|---|---|---|
| SC01 | Trang chủ AnTâmCare | G, U | `/` hoặc `/home` · thêm `?landing=1` để giữ trang khi có phiên · [home/index.jsp](../../src/main/webapp/WEB-INF/views/home/index.jsp) | Giới thiệu dịch vụ, lời mời đăng nhập và đăng ký, liên kết gọi hỗ trợ. | UC001 |
| SC02 | Đăng ký khách hàng | G | `/register` · [auth/auth.jsp](../../src/main/webapp/WEB-INF/views/auth/auth.jsp) | Vai trò, họ tên, điện thoại, email, mật khẩu và xác nhận. | UC002 |
| SC03 | Đăng nhập bằng mật khẩu | G | `/login` · [auth/auth.jsp](../../src/main/webapp/WEB-INF/views/auth/auth.jsp) | Điện thoại hoặc email, mật khẩu, ghi nhớ, liên kết OTP và quên mật khẩu. | UC003 |
| SC04 | Yêu cầu OTP đăng nhập | G (K) | `/login-otp` · [auth/auth.jsp](../../src/main/webapp/WEB-INF/views/auth/auth.jsp) | Định danh nhận mã, trạng thái gửi qua email hoặc SMS. | UC004 |
| SC05 | Xác minh OTP đăng nhập | G (K) | `/login-otp?step=verify` · [auth/auth.jsp](../../src/main/webapp/WEB-INF/views/auth/auth.jsp) | Đích nhận mã, mã 6 số, gửi lại và xác nhận. Cần phiên đã yêu cầu mã. | UC004 |
| SC06 | Quên mật khẩu | G | `/forgot-password` · [auth/auth.jsp](../../src/main/webapp/WEB-INF/views/auth/auth.jsp) | Định danh của tài khoản cần khôi phục. | UC005 |
| SC07 | Xác minh OTP khôi phục | G | `/verify-otp` · [auth/auth.jsp](../../src/main/webapp/WEB-INF/views/auth/auth.jsp) | Nhập mã, gửi lại, thay đổi định danh. | UC005 |
| SC08 | Đặt lại mật khẩu | G | `/reset-password` · [auth/auth.jsp](../../src/main/webapp/WEB-INF/views/auth/auth.jsp) | Mật khẩu mới và xác nhận sau khi xác minh. | UC005 |
| SC09 | Bảng điều khiển theo vai trò | E, F, C, S, M | `/{elderly,family,caregiver,staff,manager}/dashboard` · [common/dashboard.jsp](../../src/main/webapp/WEB-INF/views/common/dashboard.jsp) | Lời chào, thẻ chức năng theo vai trò và điều hướng. A vào thẳng SC44. | UC006, UC007, UC010, UC012 |
| SC10 | Hồ sơ cá nhân | U | `/profile` · [common/profile.jsp](../../src/main/webapp/WEB-INF/views/common/profile.jsp) | Thông tin liên hệ, mật khẩu, chữ lớn. K xem điểm, E còn có phần hành chính và hồ sơ sức khỏe. | UC006, UC008–UC011, UC021, UC116, UC118, UC119 |
| SC11 | Trung tâm thông báo | U | `/notifications` · [common/notifications.jsp](../../src/main/webapp/WEB-INF/views/common/notifications.jsp) | Tin cá nhân, số chưa đọc, mở liên kết, đánh dấu và xóa. Liên kết chuông trên thanh điều hướng dành cho K. | UC012, UC013 |
| SC12 | Từ chối truy cập | U | `forward nội bộ HTTP 403` · [common/403.jsp](../../src/main/webapp/WEB-INF/views/common/403.jsp) | Giải thích thiếu quyền và đường quay lại. Một số servlet trả mã HTTP trực tiếp. | Ngoại lệ quyền truy cập |

### Sức khỏe và gia đình

| Mã | Màn hình | Vai trò | Đường dẫn và mẫu JSP | Nội dung và thao tác | Use case |
|---|---|---|---|---|---|
| SC13 | Hồ sơ sức khỏe | K | `/customer/health` · [customer/health.jsp](../../src/main/webapp/WEB-INF/views/customer/health.jsp) | Danh sách và chi tiết, tạo hoặc sửa, tiền sử, kết quả khám, quét và mở PDF. Các chế độ action=new, edit, downloadPdf. | UC011, UC021–UC024, UC027 |
| SC14 | Lịch thuốc | K | `/customer/medications` · [customer/medications.jsp](../../src/main/webapp/WEB-INF/views/customer/medications.jsp) | Chọn hồ sơ, giờ uống, liều và thời hạn, biểu mẫu sửa, kết quả hôm nay, tắt lịch, bật thông báo. | UC025–UC028 |
| SC15 | Người phụ thuộc | F | `/family/recipients` · [family/recipients.jsp](../../src/main/webapp/WEB-INF/views/family/recipients.jsp) | Danh sách, tạo, cập nhật và xóa người không có tài khoản. Có địa chỉ, tọa độ và thông tin liên hệ. | UC018–UC020 |
| SC16 | Lời mời đã gửi | F | `/family/links` · [family/links.jsp](../../src/main/webapp/WEB-INF/views/family/links.jsp) | Mời bằng số điện thoại, tra trạng thái, hủy lời mời chờ. | UC014, UC015 |
| SC17 | Quyền chia sẻ hồ sơ | E | `/elderly/links` · [elderly/links.jsp](../../src/main/webapp/WEB-INF/views/elderly/links.jsp) | Thông tin người đang được chia sẻ, thu hồi, lời mời chờ và phản hồi. | UC016, UC017 |
| SC18 | Đồng hồ và an toàn cá nhân | E | `/elderly/smartwatch` · [elderly/smartwatch.jsp](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp) | Ghép hoặc ngắt mã, cấu hình theo dõi và ngưỡng, chỉ số gần nhất, biểu đồ, lịch sử, SOS và xác nhận an toàn. | UC029–UC037 |
| SC19 | Giám sát và SOS gia đình | F | `/family/sos` · [family/sos.jsp](../../src/main/webapp/WEB-INF/views/family/sos.jsp) | Danh sách hồ sơ, mã máy, ngưỡng, số đo, phát cảnh báo, liên hệ, xác nhận an toàn và lịch sử. | UC012, UC029–UC034, UC037, UC038 |

### Dịch vụ và thiết bị của khách

| Mã | Màn hình | Vai trò | Đường dẫn và mẫu JSP | Nội dung và thao tác | Use case |
|---|---|---|---|---|---|
| SC20 | Đặt dịch vụ chăm sóc | K | `/customer/booking` · [customer/booking.jsp](../../src/main/webapp/WEB-INF/views/customer/booking.jsp) | Đặt ngay hoặc đặt trước, người nhận, nhóm và gói, giờ, địa chỉ, bản đồ, GPS, tiền, điểm và cách trả. | UC041–UC043, UC060, UC061, UC116, UC117 |
| SC21 | Trạng thái đơn chăm sóc | K | `/customer/booking?bookingId={id}` · [customer/booking-confirm.jsp](../../src/main/webapp/WEB-INF/views/customer/booking-confirm.jsp) | Mã đơn, tiến độ tìm, phân công, thông tin điều dưỡng, thanh toán, hủy và mở lịch hẹn. | UC042–UC045, UC047, UC048, UC062 |
| SC22 | Thanh toán đơn chăm sóc | K | `/payment?type=BOOKING&id={id}` · [customer/booking-payment.jsp](../../src/main/webapp/WEB-INF/views/customer/booking-payment.jsp) | Thông tin đơn, điểm, VNPay, lựa chọn trả sau khi còn hợp lệ, cảnh báo lần thanh toán đang chờ. | UC060, UC061, UC063, UC116, UC117 |
| SC23 | Lịch hẹn và lịch sử | K | `/customer/appointments` · [customer/appointments.jsp](../../src/main/webapp/WEB-INF/views/customer/appointments.jsp) | Lọc trạng thái, thông tin ca, mã EVV, duyệt hoặc từ chối đến nơi, hủy, thanh toán, xem báo cáo và đánh giá. | UC044, UC046–UC048, UC056, UC057, UC060, UC062, UC063, UC066 |
| SC24 | Báo cáo sau ca và đánh giá | K | `/customer/review?bookingId={id}` · [customer/review.jsp](../../src/main/webapp/WEB-INF/views/customer/review.jsp) | Chỉ số, sự cố, nhận xét, tiêu chí, số sao, sửa đánh giá và xem phản hồi. | UC066, UC067 |
| SC25 | Mua thiết bị | K | `/customer/devices` · [device/device-orders.jsp](../../src/main/webapp/WEB-INF/views/device/device-orders.jsp) | Sản phẩm theo lô, giá, tồn, số lượng, người nhận, điện thoại, nơi giao, ghi chú, điểm và phương thức trả. | UC082, UC083, UC085, UC116, UC117 |
| SC26 | Thanh toán thiết bị | K | `/customer/devices?pay={id}` · [device/device-orders.jsp](../../src/main/webapp/WEB-INF/views/device/device-orders.jsp) | Mã đơn, số tiền, VNPay, sao chép thông tin và báo chuyển khoản thủ công khi có cấu hình. | UC085, UC086 |
| SC27 | Đơn thiết bị của tôi | K | `/customer/devices?tab=orders` · [device/device-orders.jsp](../../src/main/webapp/WEB-INF/views/device/device-orders.jsp) | Lịch sử, trạng thái giao và thanh toán, trả tiếp hoặc hủy khi đủ điều kiện. | UC083–UC088 |

### Điều dưỡng

| Mã | Màn hình | Vai trò | Đường dẫn và mẫu JSP | Nội dung và thao tác | Use case |
|---|---|---|---|---|---|
| SC28 | Trạm điều dưỡng và ca làm | C | `/caregiver/shifts` · [caregiver/shifts.jsp](../../src/main/webapp/WEB-INF/views/caregiver/shifts.jsp) | Trực tuyến, vị trí, bản đồ đơn, lịch cá nhân, chợ đơn đặt trước, nhận và nhả ca, báo cáo, liên kết EVV và thu tiền. | UC044, UC049–UC054, UC058, UC059, UC061, UC062 |
| SC29 | Xác minh bắt đầu ca | C | `/caregiver/checkin?bookingId={id}` · [caregiver/checkin.jsp](../../src/main/webapp/WEB-INF/views/caregiver/checkin.jsp) | Điểm hẹn, GPS, khoảng cách, OTP, yêu cầu từ xa, tình trạng duyệt và cảnh báo ca trùng. | UC054–UC056 |
| SC30 | Bệnh án theo ca | C | `/caregiver/health-profile?bookingId={id}` · [caregiver/health-profile.jsp](../../src/main/webapp/WEB-INF/views/caregiver/health-profile.jsp) | Thông tin người bệnh, tiền sử, khám và kết luận. Chỉ đọc, ràng buộc theo hợp đồng và trạng thái ca. | UC054 |
| SC31 | Xác minh kết thúc ca | C | `/caregiver/checkout?bookingId={id}` · [caregiver/checkout.jsp](../../src/main/webapp/WEB-INF/views/caregiver/checkout.jsp) | Thời lượng, điều kiện báo cáo và thanh toán, GPS hoặc OTP, kết quả hoàn tất. | UC059 |

### Nhân viên chăm sóc khách hàng

| Mã | Màn hình | Vai trò | Đường dẫn và mẫu JSP | Nội dung và thao tác | Use case |
|---|---|---|---|---|---|
| SC32 | Điều phối thủ công | S | `/staff/dispatch` · [staff/dispatch.jsp](../../src/main/webapp/WEB-INF/views/staff/dispatch.jsp) | KPI, đơn chưa gán, đã gán và sự cố nhân sự. Lọc theo ngày, tiến độ, kiểu đơn và từ khóa. Hộp thoại ứng viên, đổi, thu hồi, hủy và đóng ca. | UC071–UC078, UC119 |
| SC33 | Nhật ký loại trừ điều dưỡng | S | `/staff/dispatch?tab=EXCLUSIONS` · [staff/dispatch.jsp](../../src/main/webapp/WEB-INF/views/staff/dispatch.jsp) | Đơn, nhân sự bị loại, lý do, thời gian, lọc, phân trang và bỏ loại trừ. | UC079 |
| SC34 | Sự cố thanh toán dịch vụ | S | `/staff/incidents` · [staff/incidents.jsp](../../src/main/webapp/WEB-INF/views/staff/incidents.jsp) | Đơn hủy đã thu, lý do, thông tin liên hệ, tiền cần đối soát và đánh dấu đã hoàn ngoài. | UC048, UC062, UC064, UC065 |
| SC35 | Trung tâm SOS | S | `/staff/sos` · [staff/sos.jsp](../../src/main/webapp/WEB-INF/views/staff/sos.jsp) | Ưu tiên cảnh báo chuyển cấp, thông tin liên hệ, vị trí, chỉ số, ghi kết quả và xem lịch sử. | UC033, UC037, UC039, UC040 |
| SC36 | Kiểm duyệt đánh giá | S | `/staff/reviews` · [staff/reviews.jsp](../../src/main/webapp/WEB-INF/views/staff/reviews.jsp) | Thống kê, lọc theo sao, trạng thái phản hồi và từ khóa, trả lời, ẩn hoặc hiện. | UC068–UC070 |
| SC37 | Xử lý đơn thiết bị | S | `/staff/devices` · [device/device-orders.jsp](../../src/main/webapp/WEB-INF/views/device/device-orders.jsp) | Tồn khả dụng, các đơn và mã máy, nhận hoặc từ chối, xác minh thanh toán, giao đủ, hủy và ghi nhận hoàn. | UC088–UC095 |

### Quản lý

| Mã | Màn hình | Vai trò | Đường dẫn và mẫu JSP | Nội dung và thao tác | Use case |
|---|---|---|---|---|---|
| SC38 | Nhân sự điều dưỡng | M | `/manager/accounts?tab=caregiver` · [manager/accounts.jsp](../../src/main/webapp/WEB-INF/views/manager/accounts.jsp) | Tìm, lọc theo hợp đồng, dịch vụ, trạng thái. Xem chi tiết, thêm, sửa, khóa hoặc mở khóa tài khoản, quản lý chứng chỉ và phân dịch vụ. | UC096–UC100 |
| SC39 | Nhân viên CSKH | M | `/manager/accounts?tab=staff` · [manager/accounts.jsp](../../src/main/webapp/WEB-INF/views/manager/accounts.jsp) | Tìm, lọc, thống kê, phân trang, tạo và sửa tài khoản, đổi trạng thái. | UC102–UC104 |
| SC40 | Danh mục dịch vụ | M | `/manager/catalog` · [manager/catalog.jsp](../../src/main/webapp/WEB-INF/views/manager/catalog.jsp) | Danh mục, số dịch vụ, tạo, đổi tên và xóa nhóm trống. | UC105 |
| SC41 | Gói dịch vụ | M | `/manager/catalog?tab=services` · [manager/catalog.jsp](../../src/main/webapp/WEB-INF/views/manager/catalog.jsp) | Lọc tên, nhóm, trạng thái. Biểu mẫu tên, nhóm, mô tả, giá, thời lượng và trạng thái, xóa dịch vụ. | UC106–UC108 |
| SC42 | Giám sát ca làm | M | `/manager/shifts` · [manager/shifts.jsp](../../src/main/webapp/WEB-INF/views/manager/shifts.jsp) | Thống kê, ca đang chạy, sắp tới, chờ xử lý và hoàn tất. Lọc ngày, dịch vụ, khả dụng, từ khóa và sắp xếp. | UC109 |
| SC43 | Báo cáo vận hành | M | `/manager/reports` · [manager/reports.jsp](../../src/main/webapp/WEB-INF/views/manager/reports.jsp) | Khoảng ngày, quận, nhóm dịch vụ, tình trạng, nhân sự, xu hướng, cơ cấu, bảng chi tiết, xuất CSV và in. | UC110, UC111 |
| SC44 | Kho thiết bị | M | `/manager/devices` · [device/devices.jsp](../../src/main/webapp/WEB-INF/views/device/devices.jsp) | Tra cứu, thống kê tồn, phân trang, xem máy theo viewId và nhập lô bằng mode=create. | UC080, UC081 |

### Quản trị viên

| Mã | Màn hình | Vai trò | Đường dẫn và mẫu JSP | Nội dung và thao tác | Use case |
|---|---|---|---|---|---|
| SC45 | Quản lý tài khoản hệ thống | A | `/admin/accounts` · [admin/accounts.jsp](../../src/main/webapp/WEB-INF/views/admin/accounts.jsp) | Thống kê, lọc theo vai trò và trạng thái, từ khóa, phân trang, tạo quản lý, sửa liên hệ và đổi trạng thái. | UC006, UC010, UC112–UC115 |
| SC46 | Điểm theo khách hàng | A | `/admin/loyalty` · [admin/loyalty-management.jsp](../../src/main/webapp/WEB-INF/views/admin/loyalty-management.jsp) | Số dư, tổng tích và đổi, tra theo vai trò hoặc khách, mở lịch sử. | UC118, UC120 |
| SC47 | Lịch sử điểm | A | `/admin/loyalty?tab=history` · [admin/loyalty-management.jsp](../../src/main/webapp/WEB-INF/views/admin/loyalty-management.jsp) | Giao dịch theo khách, nguồn đơn, loại biến động, thay đổi và số dư sau giao dịch. | UC118, UC119, UC121 |
| SC48 | Cấu hình điểm | A | `/admin/loyalty?tab=settings` · [admin/loyalty-management.jsp](../../src/main/webapp/WEB-INF/views/admin/loyalty-management.jsp) | Bật hoặc tắt chương trình, đơn vị tích, bước đổi, giá trị quy đổi và trần giảm. | UC122 |

## 2. Màn hình theo vai trò

SC01 có thể được mở cả khi đã có phiên. SC02–SC08 phục vụ trạng thái trước đăng nhập. SC12 là trang ngoại lệ chung. Một số trang dùng chung có khác biệt về dữ liệu, xem điều kiện từng UC trước khi viết quyền sửa.

| Vai trò | Màn hình có thể dùng theo vai trò |
|---|---|
| Khách chưa đăng nhập | SC01–SC08 |
| Người cao tuổi | SC01, SC09–SC11, SC13, SC14, SC17, SC18, SC20–SC27 |
| Người thân | SC01, SC09–SC11, SC13–SC16, SC19–SC27 |
| Điều dưỡng | SC01, SC09–SC11, SC28–SC31 |
| Nhân viên CSKH | SC01, SC09–SC11, SC32–SC37 |
| Quản lý | SC01, SC09–SC11, SC38–SC44 |
| Quản trị viên | SC01, SC10, SC11, SC45–SC48 |

## 3. Đối chiếu servlet và thao tác

Có **45 servlet**, **61 ánh xạ URL** kể cả chuỗi rỗng tại gốc. Bảng ghi phương thức khai báo trên lớp. Quyền và chức năng cụ thể còn phụ thuộc đường dẫn con, phiên, tham số, chủ bản ghi và trạng thái. Các servlet điều hướng hoặc trả dữ liệu không làm tăng số màn hình.

| Servlet | HTTP | Ánh xạ | Phạm vi | Chức năng hoặc tham số |
|---|---|---|---|---|
| [EasyModeController](../../src/main/java/com/carenest/auth/controller/EasyModeController.java#L17) | POST | `/toggle-easy-mode` | U | Chữ lớn, cập nhật phiên và tài khoản. |
| [ForgotPasswordController](../../src/main/java/com/carenest/auth/controller/ForgotPasswordController.java#L23) | GET, POST | `/forgot-password` | G | Yêu cầu mã đặt lại, có thời gian chờ gửi lại. |
| [LoginController](../../src/main/java/com/carenest/auth/controller/LoginController.java#L19) | GET, POST | `/login` | G | Xác thực bằng điện thoại hoặc email và mật khẩu. |
| [LoginOtpController](../../src/main/java/com/carenest/auth/controller/LoginOtpController.java#L25) | GET, POST | `/login-otp` | G (K) | Gửi và xác minh OTP đăng nhập, action send hoặc verify. |
| [LogoutController](../../src/main/java/com/carenest/auth/controller/LogoutController.java#L16) | GET, POST | `/logout` | U | GET điều hướng, POST đăng xuất. |
| [ProfileController](../../src/main/java/com/carenest/auth/controller/ProfileController.java#L26) | GET, POST | `/profile` | U | updateProfile, changePassword và updateHealthIdentity riêng cho E. |
| [RegisterController](../../src/main/java/com/carenest/auth/controller/RegisterController.java#L19) | GET, POST | `/register` | G | Chỉ đăng ký E hoặc F. |
| [ResetPasswordController](../../src/main/java/com/carenest/auth/controller/ResetPasswordController.java#L19) | GET, POST | `/reset-password` | G | Phiên đã xác minh khôi phục. |
| [VerifyOtpController](../../src/main/java/com/carenest/auth/controller/VerifyOtpController.java#L19) | GET, POST | `/verify-otp` | G | Xác minh OTP đặt lại. |
| [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java#L33) | GET, POST | `/customer/booking` | K | GET biểu mẫu, xác nhận hoặc action=status trả JSON. POST create, cancel, choose_payment, confirm_caregiver, change_caregiver, rescan. Xem BE01 và BE02. |
| [CustomerCheckinApproveController](../../src/main/java/com/carenest/booking/controller/CustomerCheckinApproveController.java#L18) | POST | `/customer/checkin-approve` | K | Phản hồi xác minh từ xa, approve hoặc reject. |
| [CustomerViewController](../../src/main/java/com/carenest/booking/controller/CustomerViewController.java#L15) | GET | `/customer/appointments` | K | Danh sách đơn liên quan, bảo đảm có mã EVV khi cần. |
| [DashboardController](../../src/main/java/com/carenest/common/DashboardController.java#L15) | GET | `/elderly/dashboard`, `/family/dashboard`, `/caregiver/dashboard`, `/staff/dashboard`, `/manager/dashboard` | E, F, C, S, M | Mỗi vai trò dùng đúng tiền tố của mình. |
| [HomeController](../../src/main/java/com/carenest/common/HomeController.java#L16) | GET | `""`, `/home` | G, U | Gốc ứng dụng hoặc trang giới thiệu, landing=1 giữ trang giới thiệu. |
| [NotificationController](../../src/main/java/com/carenest/common/controller/NotificationController.java#L20) | GET, POST | `/notifications` | U | mark_read, mark_all_read, delete, clear_read. |
| [NotificationServlet](../../src/main/java/com/carenest/common/controller/NotificationServlet.java#L24) | GET, POST | `/api/notifications`, `/api/notifications/mark-read` | U | GET thông báo theo vai trò, POST đánh dấu đã đọc. Dùng chung một lớp cho hai URL. |
| [DeviceInventoryController](../../src/main/java/com/carenest/device/controller/DeviceInventoryController.java#L19) | GET, POST | `/manager/devices` | M | GET kho và chi tiết, POST import. |
| [DeviceOrderController](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L17) | GET, POST | `/customer/devices`, `/staff/devices` | K hoặc S | K dùng create, cancel, report_transfer. S dùng confirm, reject, cancel, unmatched_transfer, verify_transfer, receive_cod, complete, refund. expire phục vụ hết hạn. |
| [ElderlyViewController](../../src/main/java/com/carenest/health/controller/ElderlyViewController.java#L24) | GET, POST | `/elderly/smartwatch` | E | format=json, bind, settings, update_thresholds, unbind, sos, iam_okay, escalate_family. |
| [FamilyLinkInvitationController](../../src/main/java/com/carenest/health/controller/FamilyLinkInvitationController.java#L21) | GET, POST | `/elderly/links`, `/family/links` | E hoặc F | E nhận lời mời, accept, decline, revoke. F gửi theo phone và hủy bằng cancel. |
| [FamilySosController](../../src/main/java/com/carenest/health/controller/FamilySosController.java#L24) | GET, POST | `/family/sos` | F | format=json, bind_dependent, update_thresholds, trigger_sos, resolve. |
| [HealthPdfScanController](../../src/main/java/com/carenest/health/controller/HealthPdfScanController.java#L23) | POST | `/customer/health/scan-pdf` | K | Tệp PDF multipart, trả JSON văn bản và trường trích xuất. |
| [HealthProfileController](../../src/main/java/com/carenest/health/controller/HealthProfileController.java#L25) | GET, POST | `/customer/health`, `/caregiver/health-profile`, `/family/recipients` | K, C hoặc F | Đúng tiền tố vai trò. K xem, lưu, tải PDF. C chỉ đọc theo bookingId. F quản lý người phụ thuộc. |
| [IotTelemetryServlet](../../src/main/java/com/carenest/health/controller/IotTelemetryServlet.java#L23) | GET, POST | `/api/iot-telemetry` | ESP32 | Công khai. GET trạng thái sẵn sàng, POST JSON đo hoặc SOS. |
| [MedicationReminderController](../../src/main/java/com/carenest/health/controller/MedicationReminderController.java#L25) | GET, POST | `/customer/medications` | K | GET danh sách và mẫu sửa. POST save, update, deactivate, intake. |
| [AdminLoyaltyController](../../src/main/java/com/carenest/loyalty/controller/AdminLoyaltyController.java#L14) | GET, POST | `/admin/loyalty` | A | GET mặc định, history, settings. POST cấu hình điểm. |
| [AdminAccountController](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L25) | GET, POST | `/admin/accounts` | A | create, edit, status. Chỉ tạo M. |
| [ManagerCaregiverController](../../src/main/java/com/carenest/management/controller/ManagerCaregiverController.java#L28) | GET, POST | `/manager/caregivers` | M | Tạo, update, toggle_status, delete, update_services, hỗ trợ tệp chứng chỉ. |
| [ManagerReportController](../../src/main/java/com/carenest/management/controller/ManagerReportController.java#L17) | GET | `/manager/reports` | M | HTML hoặc export=csv theo bộ lọc hiện hành. |
| [ManagerServiceController](../../src/main/java/com/carenest/management/controller/ManagerServiceController.java#L21) | GET, POST | `/manager/services` | M | create_category, rename_category, delete_category, tạo gói, update, delete. |
| [ManagerShiftController](../../src/main/java/com/carenest/management/controller/ManagerShiftController.java#L18) | GET, POST | `/manager/shifts` | M | Lọc và sắp xếp ca, POST toggle_available chỉ thấy ở backend. |
| [ManagerStaffController](../../src/main/java/com/carenest/management/controller/ManagerStaffController.java#L26) | GET, POST | `/manager/staff` | M | create, update, status trên tài khoản S. |
| [ManagerViewController](../../src/main/java/com/carenest/management/controller/ManagerViewController.java#L15) | GET | `/manager/catalog`, `/manager/accounts` | M | Trang nhóm và dịch vụ, nhân sự theo tab, chuyển tab staff đến servlet tương ứng. |
| [StaffDispatchController](../../src/main/java/com/carenest/management/controller/StaffDispatchController.java#L18) | GET, POST | `/staff/dispatch` | S | ajax=candidates và bookingId trả JSON. POST assign, unassign, cancel_instant, force_close, cancel_overdue, remove_exclusion. |
| [StaffReviewTicketController](../../src/main/java/com/carenest/management/controller/StaffReviewTicketController.java#L17) | GET, POST | `/staff/reviews` | S | Tra cứu, reply_review, toggle_hide_review. Không thấy xử lý phiếu hỗ trợ. |
| [StaffViewController](../../src/main/java/com/carenest/management/controller/StaffViewController.java#L20) | GET, POST | `/staff/sos`, `/staff/incidents` | S | GET cảnh báo hoặc đơn hủy, format=json cho SOS. POST resolve theo đường dẫn. |
| [PaymentViewController](../../src/main/java/com/carenest/payment/controller/PaymentViewController.java#L17) | GET | `/payment` | K | type=BOOKING mở SC22. type=DEVICE điều hướng trang thanh toán hoặc danh sách đơn thiết bị. |
| [PostPaymentController](../../src/main/java/com/carenest/payment/controller/PostPaymentController.java#L20) | POST | `/customer/booking/post-payment` | K | BE03 nhận channel=CASH hoặc chuyển tiếp VNPay khi chờ thanh toán cuối. |
| [VnpayCreateController](../../src/main/java/com/carenest/payment/controller/VnpayCreateController.java#L23) | GET | `/payment/vnpay/create`, `/payment/vnpay/device/create` | K, C | Khởi tạo chuyển hướng VNPay. C chỉ hỗ trợ booking được gán. Thiết bị chỉ K. |
| [VnpayReturnController](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L24) | GET | `/payment/vnpay/return`, `/payment/vnpay/ipn`, `/payment/vnpay/device/return`, `/payment/vnpay/device/ipn` | VNPay | Return trình duyệt hoặc IPN máy chủ, phân loại tham chiếu, kiểm tra chữ ký và số tiền. |
| [CaregiverCheckinController](../../src/main/java/com/carenest/shift/controller/CaregiverCheckinController.java#L21) | GET, POST | `/caregiver/checkin` | C | mode=gps, otp hoặc remote_request. |
| [CaregiverCheckoutController](../../src/main/java/com/carenest/shift/controller/CaregiverCheckoutController.java#L21) | GET, POST | `/caregiver/checkout` | C | mode=gps hoặc otp. |
| [CaregiverShiftController](../../src/main/java/com/carenest/shift/controller/CaregiverShiftController.java#L20) | POST | `/caregiver/shift` | C | toggle_online, update_location, accept hoặc claim, cancel, submit_report. start, checkout hoặc complete dẫn đến EVV. |
| [CaregiverViewController](../../src/main/java/com/carenest/shift/controller/CaregiverViewController.java#L15) | GET | `/caregiver/shifts` | C | Lấy ca cá nhân, vị trí và danh sách đơn mở. |
| [ReviewController](../../src/main/java/com/carenest/shift/controller/ReviewController.java#L17) | GET, POST | `/customer/review` | K | GET báo cáo và đánh giá, POST tạo hoặc sửa theo bookingId. |

## 4. Thành phần giao diện dùng chung

- [Thanh điều hướng](../../src/main/webapp/WEB-INF/jspf/navbar.jspf) phân nhánh theo vai trò, gồm menu, chuông khách, số việc chờ của nhân viên, chữ lớn và đăng xuất. [Nút gọi hỗ trợ](../../src/main/webapp/WEB-INF/jspf/sos-call-button.jspf) là liên kết điện thoại.
- [Mẫu nhân sự](../../src/main/webapp/WEB-INF/views/manager/accounts.jsp) ghép hai phần điều dưỡng và CSKH. [Thông báo nổi của quản lý](../../src/main/webapp/WEB-INF/views/manager/fragments/manager-toast.jspf) hiển thị kết quả thao tác. Thẻ nhập liệu, danh sách, hộp thoại và phân trang ở [thư mục tag](../../src/main/webapp/WEB-INF/tags/manager/).
- [Mẫu đổi điểm](../../src/main/webapp/WEB-INF/views/common/loyalty-checkout.jspf) và [JavaScript tính điểm](../../src/main/webapp/assets/js/loyalty.js) phục vụ hai loại đơn. Backend tính lại mức hợp lệ khi xác nhận.
- [Bản đồ](../../src/main/webapp/assets/js/carenest-map.js) lấy vị trí, hiển thị ô bản đồ, tra địa chỉ và mở liên kết tọa độ. [Mẫu ngưỡng](../../src/main/webapp/WEB-INF/jspf/vital-threshold-fields.jspf) dùng trong giám sát.
- [JavaScript chung](../../src/main/webapp/assets/js/app.js) xử lý hiển thị mật khẩu và thông báo. [JavaScript đơn thiết bị](../../src/main/webapp/assets/js/device-orders.js) xử lý biểu mẫu và tiền. [JavaScript nhân sự](../../src/main/webapp/assets/js/employee-management.js) điều khiển hộp thoại. [CSS](../../src/main/webapp/assets/css/) gồm kiểu chung, thiết bị và quản lý nhân viên.
