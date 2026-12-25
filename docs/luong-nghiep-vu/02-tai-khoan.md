# 02 · Quyền của Manager và Admin trên tài khoản

[Mục lục](README.md) · [Đăng nhập](#dang-nhap) · [Manager quản lý Staff](#staff) · [Admin quản lý tài khoản](#admin) · [Hiệu lực khi khóa](#khoa)

**Ví dụ xuyên suốt.** Admin tạo một Manager. Manager tạo Staff số 42 để xử lý đơn thiết bị. Khi Staff đổi email, cả Manager lẫn Admin đều có thể cập nhật. Nếu cần đặt mật khẩu mới cho Staff qua màn hình quản trị, thao tác đó nằm trong form sửa của Manager. Khi 42 nghỉ việc, cả hai đều có thể đổi trạng thái truy cập.

| Thao tác | Manager ở tab Staff | Admin ở mục Tài khoản |
|---|---|---|
| Danh sách | Chỉ `STAFF` | `MANAGER`, `STAFF`, `CAREGIVER`, `ELDERLY`, `FAMILY` |
| Tạo tài khoản | `create` tạo Staff | `create` tạo Manager |
| Sửa liên hệ | `update` với `staffId` | `edit` với `userId` |
| Mật khẩu khi sửa | Để trống giữ nguyên, nhập mới để thay | Không nhận trường `password` |
| Đổi trạng thái | `status` cho Staff | `status` cho năm nhóm trên |
| Đổi vai trò hoặc xóa tài khoản | Không có thao tác trong tab Staff | Không có thao tác trong màn này |

**Trong code** · Phạm vi ở [StaffManagementDAO · L12](../../src/main/java/com/carenest/management/dao/StaffManagementDAO.java#L12) và [AdminAccountDAO · L9](../../src/main/java/com/carenest/management/dao/AdminAccountDAO.java#L9) được truyền vào [ManagedAccountDAO · L29](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L29). Điều kiện này được ghép vào cả truy vấn tìm theo ID và cập nhật trạng thái, nên đổi ID trên form không mở rộng phạm vi.

<a id="dang-nhap"></a>

## 1. Người dùng được vào màn hình nào?

### 1.1. Đăng nhập và xác định vai trò

Quản trị viên dùng tài khoản đang hoạt động. Sau đăng nhập, hệ thống ưu tiên địa chỉ được lưu trước đó, nếu không có thì Admin tới `/admin/accounts`, Manager tới `/manager/dashboard` và Staff tới `/staff/dashboard`. Đăng ký công khai chỉ nhận `FAMILY` hoặc `ELDERLY`. Script dữ liệu mẫu có bước tạo Admin khi chưa có tài khoản Admin nào.

**Trong code**

1. [Form đăng nhập · L122](../../src/main/webapp/WEB-INF/views/auth/auth.jsp#L122) → `POST /login` → [LoginController.doPost() · L50](../../src/main/java/com/carenest/auth/controller/LoginController.java#L50) lấy `identifier` và `password` → [AuthService.authenticateByPassword() · L62](../../src/main/java/com/carenest/auth/service/AuthService.java#L62) gọi [AuthDAO.findByPhoneOrEmail() · L24](../../src/main/java/com/carenest/auth/dao/AuthDAO.java#L24), xác minh mật khẩu và kiểm tra `is_blocked`, `status`.
2. [AuthSessionHelper.completeLogin() · L50](../../src/main/java/com/carenest/auth/controller/AuthSessionHelper.java#L50) lấy đích đã lưu, hủy session cũ, tạo session mới chứa `currentUser` kiểu `UserSessionDTO` và chuyển trang theo [getDashboardPath() · L47](../../src/main/java/com/carenest/auth/dto/UserSessionDTO.java#L47) nếu không có đích lưu trước.
3. [registerCustomer() · L86](../../src/main/java/com/carenest/auth/service/AuthService.java#L86) giới hạn vai trò tự đăng ký. [Điều kiện tạo Admin mẫu · L59](../../database/seed1.sql#L59) nằm trong SQL khởi tạo. Việc tạo Manager và Staff diễn ra trong hai màn hình dưới đây.

### 1.2. Chặn sai quyền và yêu cầu giả mạo

Một tài khoản Staff đang hoạt động có thể xử lý đơn thiết bị, nhưng truy cập URL quản lý kho vẫn bị từ chối. Việc ẩn menu chỉ giúp giao diện gọn hơn. Máy chủ kiểm tra quyền ở mỗi yêu cầu được bảo vệ và đối chiếu mã của form khi ghi dữ liệu.

**Trong code** · [AuthFilter · L27](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L27) áp dụng cho `/*`. [doFilter() · L93](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L93) cho qua URL công khai, chuyển người chưa đăng nhập về `/login`, nạp lại người dùng, rồi [đối chiếu tiền tố URL · L128](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L128) với vai trò. Sai vai trò trả 403. Với POST, [ManagerStaffController · L73](../../src/main/java/com/carenest/management/controller/ManagerStaffController.java#L73) kiểm tra `staffCsrfToken`, [AdminAccountController · L78](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L78) kiểm tra `adminCsrfToken`. Token sai trả 403, hành động ngoài danh sách của hai màn này trả 400.

<a id="staff"></a>

## 2. Manager quản lý nhân viên CSKH

### 2.1. Mở tab, tìm người và đọc thống kê · UC102

Manager cần tìm nhân viên theo mã tài khoản, họ tên, email, điện thoại và lọc theo trạng thái. Có thể tìm “Nguyễn An” cho tên “Nguyễn Văn An”. Thống kê gồm tổng nhân viên, số đang hoạt động và số đã khóa của toàn bộ Staff. Số dòng kết quả thay đổi theo bộ lọc.

**Trong code**

1. [Tab Staff · L48](../../src/main/webapp/WEB-INF/views/manager/accounts.jsp#L48) gửi `GET /manager/accounts?tab=staff`. [ManagerViewController.doGet() · L31](../../src/main/java/com/carenest/management/controller/ManagerViewController.java#L31) chuyển nội bộ bằng `request.getRequestDispatcher("/manager/staff").forward(request, response)`. Vì vậy URL trên trình duyệt vẫn là `/manager/accounts`.
2. [ManagerStaffController.doGet() · L32](../../src/main/java/com/carenest/management/controller/ManagerStaffController.java#L32) đặt `activeTab=staff`, tạo token nếu thiếu, nhận `q`, `status`, `page`. Trạng thái lọc không hợp lệ được bỏ qua. Controller gọi trực tiếp [getCounts() · L52](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L52) rồi [findAccounts() · L69](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L69). Danh sách theo ID giảm dần, [Pagination · L10](../../src/main/java/com/carenest/common/util/Pagination.java#L10) giới hạn trang trong miền hợp lệ và lấy 20 dòng/trang.
3. [nameParameter() · L18](../../src/main/java/com/carenest/management/dao/StaffManagementDAO.java#L18) chuẩn hóa Unicode, cho phép bỏ tên đệm giữa các từ và xử lý ký tự `%`, `_`, `!` người dùng nhập theo nghĩa đen. [Bộ lọc SQL · L16](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L16) so đúng ID, tìm chuỗi con ở email, số điện thoại và ưu tiên hiển thị `BLOCKED` khi `is_blocked=1`.
4. [Trang nhân sự](../../src/main/webapp/WEB-INF/views/manager/accounts.jsp) dùng chung bộ lọc và thống kê cho hai tab. [Bảng Staff](../../src/main/webapp/WEB-INF/views/manager/fragments/manager-staff.jspf) và [bảng Caregiver](../../src/main/webapp/WEB-INF/views/manager/fragments/manager-caregiver.jspf) cùng dùng [khung danh sách](../../src/main/webapp/WEB-INF/tags/manager/employee-list.tag) và [nhãn trạng thái](../../src/main/webapp/WEB-INF/tags/manager/employee-badge.tag). [countAccounts()](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L58) tính tổng theo trạng thái của từng nhóm. Chỉ số `matched` dùng các điều kiện tìm kiếm để tính số trang. Truy vấn Caregiver đếm trước khi ghép dịch vụ nên mỗi tài khoản chỉ được tính một lần.

### 2.2. Tạo nhân viên mới · UC103

Manager nhập họ tên, điện thoại, email, mật khẩu ban đầu và trạng thái. Tài khoản được gán cố định `STAFF`. Họ tên dài 2–100 ký tự, email hợp lệ tối đa 100 ký tự. Điện thoại và email phải chưa thuộc tài khoản khác trong toàn hệ thống. Mật khẩu nhân sự tối thiểu 8 ký tự, có cả chữ và số, không có khoảng trắng ở đầu hoặc cuối.

**Trong code**

1. Nút **Thêm nhân sự** mở `mode=create`. [Form Staff](../../src/main/webapp/WEB-INF/views/manager/fragments/manager-staff.jspf#L40) dùng [các trường tài khoản chung](../../src/main/webapp/WEB-INF/tags/manager/employee-fields.tag) và [danh sách trạng thái](../../src/main/webapp/WEB-INF/tags/manager/employee-status.tag).
2. [ManagerStaffController](../../src/main/java/com/carenest/management/controller/ManagerStaffController.java) chuyển thông tin cho [StaffManagementService](../../src/main/java/com/carenest/management/service/StaffManagementService.java). Cả hai tab gọi [AccountValidation.prepareEmployee()](../../src/main/java/com/carenest/management/service/AccountValidation.java) để kiểm tra họ tên, điện thoại, email, phát hiện trùng thông tin với tài khoản khác và băm mật khẩu mới.
3. Staff áp dụng [quy tắc mật khẩu nhân sự](../../src/main/java/com/carenest/common/util/PasswordUtil.java#L102). Caregiver giữ mức tối thiểu 6 ký tự. [createStaff()](../../src/main/java/com/carenest/management/dao/StaffManagementDAO.java#L26) ghi tài khoản vào `Users` với vai trò `STAFF`, trạng thái đã chọn và cờ `is_blocked` tương ứng.
4. [EmployeeFeedback](../../src/main/java/com/carenest/management/controller/EmployeeFeedback.java) giữ thông báo cho một lần hiển thị ở đúng tab. Nếu biểu mẫu có lỗi, dữ liệu nhập được điền lại trong [hộp thoại](../../src/main/webapp/WEB-INF/tags/manager/employee-modal.tag). Hệ thống không lưu mật khẩu đã nhập hay tệp tải lên để điền lại.

**Điểm cần thống nhất khi kiểm thử.** [Form dùng chung · L22](../../src/main/webapp/WEB-INF/tags/manager/employee-fields.tag#L22) yêu cầu đúng 10 chữ số bắt đầu bằng 0. [Mẫu kiểm tra Java · L27](../../src/main/java/com/carenest/auth/service/OtpDeliveryService.java#L27) chấp nhận 10–11 chữ số sau chuẩn hóa, chữ số thứ hai từ 1 đến 9. Vì vậy một số giá trị hợp lệ ở server có thể bị chặn ở trình duyệt và ngược lại. Đây cũng là form Admin dùng.

### 2.3. Sửa liên hệ và tùy chọn đặt lại mật khẩu · UC103

Ví dụ Staff 42 chỉ đổi email. Manager mở form, giữ nguyên số điện thoại và để trống mật khẩu. Hệ thống bỏ qua chính người số 42 khi kiểm tra trùng, lưu liên hệ mới và giữ mật khẩu cũ. Đổi trạng thái có form riêng.

**Trong code**

1. [Nút Sửa](../../src/main/webapp/WEB-INF/views/manager/fragments/manager-staff.jspf#L31) → `GET /manager/accounts?tab=staff&mode=edit&staffId=42` → [doGet() · L56](../../src/main/java/com/carenest/management/controller/ManagerStaffController.java#L56) → [requireStaff() · L43](../../src/main/java/com/carenest/management/service/StaffManagementService.java#L43) → [findById() · L84](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L84). Nếu tìm thấy đúng Staff thì gán `selectedStaff`, `staffEditing` và hiển thị hộp sửa. Bước GET chưa ghi dữ liệu.
2. [Nút Lưu gửi action=update](../../src/main/webapp/WEB-INF/views/manager/fragments/manager-staff.jspf#L46) → [doPost() · L97](../../src/main/java/com/carenest/management/controller/ManagerStaffController.java#L97) → [save(..., false) · L16](../../src/main/java/com/carenest/management/service/StaffManagementService.java#L16) kiểm tra lại ID, liên hệ, mật khẩu nếu có. [updateStaff() · L40](../../src/main/java/com/carenest/management/dao/StaffManagementDAO.java#L40) chỉ cập nhật dòng `WHERE user_id=? AND role='STAFF'`.
3. Nếu điền mật khẩu mới, SQL ghi `password_hash` và xóa `otp_code`, `otp_expires_at`. Nếu để trống, SQL chỉ ghi tên, điện thoại và email. Khi số dòng thay đổi bằng 0, service đọc lại để phân biệt trường hợp dữ liệu giữ nguyên với tài khoản đã biến mất.

### 2.4. Khóa hoặc mở khóa Staff · UC104

Manager chọn **Đổi trạng thái**, chọn **Khóa** (`BLOCKED`) hoặc **Hoạt động / Mở khóa** (`ACTIVE`), rồi xác nhận lưu. Lịch sử xử lý đơn vẫn gắn với ID Staff.

**Trong code** · [Nút Đổi trạng thái](../../src/main/webapp/WEB-INF/tags/manager/employee-status-button.tag) gọi [JavaScript dùng chung](../../src/main/webapp/assets/js/employee-management.js#L58) để lấy mã, tên và trạng thái từ dòng vừa chọn. [Hộp thoại](../../src/main/webapp/WEB-INF/views/manager/accounts.jsp#L124) mở ngay trên trang. Khi xác nhận, Staff gửi `POST /manager/staff` với `action=status`, còn Caregiver gửi `POST /manager/caregivers` với `action=toggle_status`. Cả hai luồng giữ lại bộ lọc và trang hiện tại. [Hiệu lực với phiên đã đăng nhập](#khoa) dùng chung cho cả Manager và Admin.

<a id="admin"></a>

## 3. Admin quản trị tài khoản

### 3.1. Tìm tài khoản theo vai trò, liên hệ và trạng thái · UC112

Admin tra cứu năm nhóm trong bảng đầu trang, kể cả người đang bị khóa. Tài khoản `ADMIN` nằm ngoài phạm vi này. Bộ lọc vai trò chỉ thu hẹp dữ liệu hiển thị. Thống kê đầu trang tính trên cả năm nhóm, còn số kết quả và trang dựa trên bộ lọc.

**Trong code** · `GET /admin/accounts?role=STAFF&q=42&status=ACTIVE` → [AdminAccountController.doGet() · L34](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L34) xác nhận `ADMIN`, chuẩn bị token → [render() · L46](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L46) chuẩn hóa bộ lọc, gọi [getCounts() · L52](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L52) và [findAccounts() · L69](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L69) theo [MANAGED_ROLES · L10](../../src/main/java/com/carenest/management/dao/AdminAccountDAO.java#L10). DAO chung dùng `LOCATE` cho tên ở màn Admin và không lấy mật khẩu hay OTP trong [danh sách cột · L33](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L33). [admin/accounts.jsp · L49](../../src/main/webapp/WEB-INF/views/admin/accounts.jsp#L49) dựng các tab và bộ lọc. Mở `mode=edit` hay `mode=status` còn chạy [requireAccount() · L15](../../src/main/java/com/carenest/management/service/AdminAccountService.java#L15) để xác minh ID.

### 3.2. Tạo tài khoản Manager · UC113

Admin cấp tài khoản cho người quản lý vận hành. Trường vai trò đang lọc trên danh sách không quyết định vai trò của tài khoản mới. Ví dụ đang lọc Staff rồi nhấn **Tạo tài khoản Manager** thì kết quả vẫn là một Manager. Có thể cần chuyển về tab Manager để thấy người vừa tạo.

**Trong code** · [Nút tạo · L28](../../src/main/webapp/WEB-INF/views/admin/accounts.jsp#L28) mở `mode=create` → [hộp nhập · L117](../../src/main/webapp/WEB-INF/views/admin/accounts.jsp#L117) → `POST /admin/accounts`, `action=create` → [doPost() · L100](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L100) → [createManager() · L21](../../src/main/java/com/carenest/management/service/AdminAccountService.java#L21) kiểm tra trạng thái, liên hệ, mật khẩu nhân sự và băm mật khẩu → [createManager() · L16](../../src/main/java/com/carenest/management/dao/AdminAccountDAO.java#L16) chèn `Users` với `'MANAGER'` ghi cố định trong SQL. [Redirect · L113](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L113) giữ vai trò, bộ lọc và trang cũ.

### 3.3. Chỉnh thông tin liên hệ · UC114

Admin cập nhật tên, điện thoại và email. Không thể gán vai trò mới hay đổi mật khẩu qua thao tác này. Việc cập nhật liên hệ từ màn Admin xóa OTP đang có, kể cả khi chỉ thay đổi email.

**Trong code**

1. [Sửa · L99](../../src/main/webapp/WEB-INF/views/admin/accounts.jsp#L99) → `mode=edit&userId=42`. [employee-fields · L138](../../src/main/webapp/WEB-INF/views/admin/accounts.jsp#L138) đặt `hidePassword=true` khi sửa. Form gửi `action=edit`.
2. [doPost() · L87](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L87) từ chối cả trường `password` rỗng nếu gửi kèm ngoài thao tác tạo. [updateContact() · L29](../../src/main/java/com/carenest/management/service/AdminAccountService.java#L29) kiểm tra tài khoản thuộc phạm vi rồi dùng lại [validateContact() · L18](../../src/main/java/com/carenest/management/service/AccountValidation.java#L18).
3. [updateContact() · L30](../../src/main/java/com/carenest/management/dao/AdminAccountDAO.java#L30) cập nhật liên hệ và xóa OTP với điều kiện ID cùng năm vai trò. [Nếu lỗi · L117](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L117) controller gán thông báo và gọi `render()` trong cùng yêu cầu. Form lấy lại dữ liệu `entered`.

### 3.4. Ngừng hoặc khôi phục quyền truy cập · UC115

Admin có thể khóa hoặc mở lại tài khoản thuộc cả năm nhóm. Chỉ Manager, Elderly và Family còn có lựa chọn vô hiệu hóa. Đổi trạng thái không chuyển vai trò và không xóa hồ sơ nghiệp vụ.

[AdminAccountController](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L93) nhận `POST /admin/accounts` với `action=status`. [AdminAccountService.changeStatus()](../../src/main/java/com/carenest/management/service/AdminAccountService.java#L36) đọc vai trò của tài khoản từ cơ sở dữ liệu. Với Caregiver, service dùng [quy tắc chung của điều dưỡng](#trang-thai-dieu-duong). Bốn nhóm còn lại đi qua [ManagedAccountDAO.updateStatus()](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java#L102).

<a id="khoa"></a>

## 4. Khi nào việc khóa có hiệu lực?

Giả sử Staff 42 đã mở đơn thiết bị và Manager vừa khóa tài khoản đó. Trang đang mở có thể vẫn còn trên trình duyệt. Khi Staff bấm **Xác nhận đơn**, yêu cầu mới đi qua bộ lọc, phiên bị hủy và người dùng được đưa về đăng nhập trước khi servlet đơn hàng chạy. Mở khóa cho phép đăng nhập lại. Phiên đã bị hủy không tự khôi phục.

**Trong code**

- [AccountValidation](../../src/main/java/com/carenest/management/service/AccountValidation.java#L12) giới hạn Staff và Caregiver ở `ACTIVE` và `BLOCKED`. Khi đổi trạng thái, hệ thống ghi `Users.status`, bật `is_blocked` chỉ với `BLOCKED`, xóa `otp_code` và `otp_expires_at`.
- [AuthFilter.doFilter() · L109](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L109) đọc lại `Users` khi truy cập tài nguyên được bảo vệ. Tài khoản bị chặn, mất hoặc khác `ACTIVE` dẫn tới `session.invalidate()`, xóa cookie ghi nhớ và chuyển về `/login?error=blocked`. [Trang đăng nhập · L42](../../src/main/java/com/carenest/auth/controller/LoginController.java#L42) giải thích lý do.
- **Đổi mật khẩu là trường hợp riêng.** [Khôi phục đăng nhập bằng cookie · L70](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L70) so phiên bản mật khẩu. [Làm mới session đang hoạt động · L120](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L120) đọc trạng thái và vai trò. Không thấy thao tác hủy mọi session đang mở chỉ vì Manager đổi mật khẩu Staff.

<a id="trang-thai-dieu-duong"></a>

## 5. Quản lý điều dưỡng · UC100 và UC115

Manager chọn **Đổi trạng thái** ở tab Caregiver. Admin chọn cùng thao tác ở màn hình tài khoản. [ManagerCaregiverController](../../src/main/java/com/carenest/management/controller/ManagerCaregiverController.java#L72) và [AdminAccountService](../../src/main/java/com/carenest/management/service/AdminAccountService.java#L36) đều gọi [CaregiverManagementService.changeStatus()](../../src/main/java/com/carenest/management/service/CaregiverManagementService.java#L17). Cả hai giữ lại hồ sơ, báo cáo và lịch sử chăm sóc.

1. [CaregiverManagementDAO](../../src/main/java/com/carenest/management/dao/CaregiverManagementDAO.java#L375) khóa dòng tài khoản và hồ sơ điều dưỡng trong cùng giao dịch. Nếu trạng thái đã đúng như yêu cầu, hệ thống giữ nguyên dữ liệu.
2. Khi khóa tài khoản, hệ thống từ chối nếu có ca `IN_PROGRESS` hoặc `WAIT_REPORT`. Nếu có thể khóa, hệ thống tắt nhận ca và đưa điều dưỡng về ngoại tuyến.
3. [releaseUpcomingConfirmedShifts()](../../src/main/java/com/carenest/management/dao/CaregiverViolationDAO.java#L220) trả các ca chưa tới giờ bắt đầu ở trạng thái `CONFIRMED`, `WAIT_REPLACEMENT_CONFIRM` hoặc `CHECKIN_PENDING_OVERRIDE` về điều phối. Lý do ghi rõ vai trò đã khóa tài khoản. Nhân viên và khách hàng nhận thông báo. Nếu có lỗi, toàn bộ giao dịch được hoàn tác.
4. Mở khóa đặt `is_available = 1`, giữ nguyên thời hạn tạm đình chỉ và không tự bật trạng thái trực tuyến. Hệ thống không tự gán lại các ca đã chuyển đi.

Manager có thể vào cùng trang **Nhân sự** để quản lý hồ sơ chuyên môn điều dưỡng. Tệp chứng chỉ và phạm vi dịch vụ thuộc nhánh `CAREGIVER`. Khi có nhiều chứng chỉ, hệ thống giữ ngày hết hạn sớm nhất trên hồ sơ, đồng thời lưu thông tin từng chứng chỉ để tra cứu.

[Form điều dưỡng](../../src/main/webapp/WEB-INF/views/manager/fragments/manager-caregiver.jspf#L64) gửi `POST /manager/caregivers`. [ManagerCaregiverController](../../src/main/java/com/carenest/management/controller/ManagerCaregiverController.java#L219) thu các tệp được giữ và mới, kiểm tra ngày hết hạn rồi chọn ngày sớm nhất. [CaregiverManagementDAO](../../src/main/java/com/carenest/management/dao/CaregiverManagementDAO.java) ghi hồ sơ, dịch vụ và `CaregiverCertificates` trong giao dịch. Nhánh [update_services](../../src/main/java/com/carenest/management/controller/ManagerCaregiverController.java#L119) chỉ cập nhật phạm vi dịch vụ.

## 6. Tình huống kiểm tra khi trình bày

| Tình huống | Kết quả mong đợi | Nơi dừng |
|---|---|---|
| Manager mở sửa bằng ID của một Family | Không có Staff phù hợp, không mở form sửa cho Family | [requireStaff() · L43](../../src/main/java/com/carenest/management/service/StaffManagementService.java#L43) |
| Sửa Staff 42 và giữ nguyên điện thoại | Không báo trùng với chính 42 | [existsByPhoneExcludingUser() · L63](../../src/main/java/com/carenest/auth/dao/AuthDAO.java#L63) |
| Tạo Manager bằng email đã dùng cho Staff | Báo trùng liên hệ, không tạo thêm tài khoản | [validateContact() · L31](../../src/main/java/com/carenest/management/service/AccountValidation.java#L31) |
| Admin gửi trường mật khẩu trong yêu cầu sửa | HTTP 400 trước khi vào service | [Kiểm tra action · L87](../../src/main/java/com/carenest/management/controller/AdminAccountController.java#L87) |
| Staff đang đăng nhập bị chuyển thành `BLOCKED` | Lần truy cập tiếp theo vào trang được bảo vệ sẽ về đăng nhập | [Kiểm tra trạng thái · L112](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L112) |
| Admin hoặc Manager khóa Caregiver có ca đang làm hoặc chờ báo cáo | Từ chối đổi trạng thái, giữ nguyên ca và tài khoản | [Kiểm tra ca](../../src/main/java/com/carenest/management/dao/CaregiverManagementDAO.java#L364) |
| Admin và Manager lần lượt khóa cùng một Caregiver có ca sắp tới | Chuyển ca về điều phối và thông báo một lần | [Kiểm tra trạng thái hiện tại](../../src/main/java/com/carenest/management/dao/CaregiverManagementDAO.java#L387) |

[Đơn thiết bị](01-thiet-bi.md) · [Điểm thưởng và thanh toán dịch vụ](03-diem-thuong.md)
