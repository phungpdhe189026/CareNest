# CareNest · Danh mục 121 use case

[Phạm vi, tác nhân và luồng nghiệp vụ](README.md) · [Màn hình và servlet](02-man-hinh.md) · [ERD](03-erd.md) · [Quy tắc và phần cần xác nhận](04-quy-tac.md)

## Phạm vi đếm

Có **111 use case có người dùng khởi phát hoặc tham gia trực tiếp**, **3 use case do hệ thống ngoài khởi phát** (UC031, UC033, UC062) và **7 xử lý nền** (UC037, UC044, UC048, UC063, UC088, UC118, UC119). Nếu mẫu SRS chỉ tính mục tiêu có tác nhân bên ngoài ranh giới ứng dụng, dùng **114**, đưa 7 xử lý nền vào phần quy tắc tự động. Tổng 121 dùng để truy vết toàn bộ yêu cầu trong bộ tài liệu này. Các mã còn lại giữ nguyên thứ tự sau khi bỏ chức năng xóa tài khoản điều dưỡng.

Mỗi dòng mô tả một mục tiêu hoặc kết quả nghiệp vụ có thể kiểm tra. Gộp các biến thể dùng cùng biểu mẫu và cùng điều kiện xử lý, chẳng hạn tạo và sửa lịch thuốc. Tách các quyết định khác quyền, khác trạng thái hoặc khác kết quả, chẳng hạn điều dưỡng xin duyệt và khách xác nhận đến nơi. Không tách riêng từng nút, thao tác lọc, hàm Java, hay phương thức HTTP.

**Ký hiệu**  G là khách chưa đăng nhập, E là người cao tuổi, F là người thân, C là điều dưỡng, S là nhân viên CSKH, M là quản lý, A là quản trị viên. K gồm E và F. U gồm cả sáu vai trò đã đăng nhập. HT là tác vụ nội bộ. “F phụ thuộc” chỉ F quản lý người phụ thuộc không có tài khoản E.

Các UC yêu cầu phiên hợp lệ theo vai trò trừ chức năng công khai, callback và tác vụ nền. Cột màn hình ghi nơi thực hiện hoặc nơi thấy kết quả. Các bảng là dữ liệu chính, không bao gồm việc xác thực phiên chung. Bảng thứ hai của mỗi nhóm nối UC với luồng BF, màn hình SC và tên bảng vật lý. Mã số được đặt riêng cho bộ SRS này.

| Nhóm | Dải mã | Số UC |
|---|---|---:|
| Tài khoản, truy cập và thông báo | UC001–UC013 | 13 |
| Mạng lưới gia đình, hồ sơ và thuốc | UC014–UC028 | 15 |
| Đồng hồ, sinh hiệu và SOS | UC029–UC040 | 12 |
| Đặt dịch vụ và tìm điều dưỡng | UC041–UC048 | 8 |
| Ca điều dưỡng và xác minh EVV | UC049–UC059 | 11 |
| Thanh toán dịch vụ, đối soát và đánh giá | UC060–UC070 | 11 |
| Điều phối của nhân viên | UC071–UC079 | 9 |
| Kho, mua và giao thiết bị | UC080–UC095 | 16 |
| Nhân sự, dịch vụ và báo cáo quản lý | UC096–UC100, UC102–UC111 | 15 |
| Quản trị tài khoản và điểm thưởng | UC112–UC122 | 11 |
| **Tổng** | | **121** |

### Tra cứu use case theo tác nhân

Bảng này liệt kê mọi UC mà tác nhân tham gia, có tính phần dùng chung. Một UC có thể xuất hiện ở nhiều hàng nên không cộng các hàng để tính tổng. UC033 do thiết bị gửi mẫu và hệ thống đánh giá, do đó thuộc cả hai hàng. Các UC trước khi mở phiên nằm ở hàng khách chưa đăng nhập. Điều kiện riêng của từng bản ghi vẫn áp dụng.

| Tác nhân | Số UC có tham gia | Mã UC |
|---|---:|---|
| Khách chưa đăng nhập | 5 | UC001–UC005 |
| Người cao tuổi | 44 | UC001, UC006–UC013, UC016, UC017, UC021–UC030, UC032, UC034–UC036, UC041–UC043, UC045–UC047, UC057, UC060, UC061, UC066, UC067, UC082–UC087, UC116, UC117 |
| Người thân | 45 | UC001, UC006–UC010, UC012–UC015, UC018–UC030, UC032, UC034, UC038, UC041–UC043, UC045–UC047, UC057, UC060, UC061, UC066, UC067, UC082–UC087, UC116, UC117 |
| Điều dưỡng | 19 | UC001, UC006–UC010, UC012, UC013, UC049–UC056, UC058, UC059, UC061 |
| Nhân viên CSKH | 31 | UC001, UC006–UC010, UC012, UC013, UC039, UC040, UC064, UC065, UC068–UC079, UC089–UC095 |
| Quản lý | 25 | UC001, UC006–UC010, UC012, UC013, UC080, UC081, UC096–UC100, UC102–UC111 |
| Quản trị viên | 14 | UC001, UC006, UC008–UC010, UC012, UC013, UC112–UC115, UC120–UC122 |
| Đồng hồ | 3 | UC031, UC033, UC034 |
| Cổng thanh toán | 2 | UC062, UC085 |
| Tác vụ bên trong | 8 | UC033, UC037, UC044, UC048, UC063, UC088, UC118, UC119 |

### Đối chiếu ký hiệu cũ trong mã

Các chú thích cũ UC-01, UC-02, UC-03, UC-04 lần lượt liên quan đến đăng ký (UC002), đăng nhập và đăng xuất (UC003, UC004, UC006), hồ sơ và mật khẩu (UC008–UC011), khôi phục (UC005). UC-05 chỉ cụm hồ sơ sức khỏe (UC021–UC024). Dashboard gộp UC-13/14/15 vào thẻ đồng hồ và an toàn. Chưa có bảng ánh xạ đầy đủ từ mã cũ sang mã mới, vì vậy nên giữ cùng một bộ mã khi trích sang SRS.

## 1. Tài khoản, truy cập và thông báo

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC001 | Xem trang giới thiệu | G, U | Mở trang chủ hoặc chọn xem giới thiệu | Xem nhóm dịch vụ và liên kết liên hệ, đăng nhập, đăng ký | Đã có phiên có thể được chuyển về trang theo vai trò |
| UC002 | Đăng ký tài khoản khách | G | Chọn E hoặc F, nhập liên hệ và mật khẩu xác nhận | Tạo Users ACTIVE, đăng nhập và bật sẵn chữ lớn cho E | Sai vai trò, trùng liên hệ, số bị khóa hoặc mật khẩu không đạt |
| UC003 | Đăng nhập bằng mật khẩu | G | Nhập điện thoại hoặc email và mật khẩu, tùy chọn ghi nhớ | Mở phiên mới và chuyển tới đích hợp lệ hoặc trang theo vai trò | Sai thông tin, hết số lần thử, tài khoản không hoạt động |
| UC004 | Đăng nhập bằng OTP | G (K) | Có tài khoản E hoặc F, yêu cầu và nhập mã qua email hoặc SMS | Xác thực, xóa OTP và tạo phiên | Sai vai trò, kênh chưa cấu hình, mã sai hoặc hết hạn |
| UC005 | Khôi phục mật khẩu | G | Yêu cầu OTP, có phiên xác minh và mật khẩu mới | Ghi mật khẩu mới, xóa OTP và quay lại đăng nhập | Mã sai hoặc hết hạn, thiếu phiên, mật khẩu không hợp lệ |
| UC006 | Đăng xuất | U | Chọn đăng xuất trên thanh điều hướng | Hủy phiên, xóa cookie ghi nhớ đăng nhập | GET chỉ điều hướng, thao tác đăng xuất dùng POST |
| UC007 | Mở bảng điều khiển | E, F, C, S, M | Có phiên và mở trang đúng vai trò | Xem các lối vào chức năng phù hợp | A dùng SC45, sai tiền tố có thể nhận 403 |
| UC008 | Xem và sửa liên hệ cá nhân | U | Mở hồ sơ, nhập họ tên, điện thoại, email | Lưu thông tin vào tài khoản và cập nhật phiên | Họ tên quá ngắn, sai định dạng hoặc liên hệ đã dùng |
| UC009 | Đổi mật khẩu khi đã đăng nhập | U | Nhập mật khẩu hiện tại, mật khẩu mới và xác nhận | Lưu giá trị băm mới | Mật khẩu cũ sai, xác nhận lệch hoặc không đạt quy tắc |
| UC010 | Bật hoặc tắt chữ lớn | U | Chọn chế độ hiển thị từ thanh điều hướng hoặc hồ sơ | Lưu easy_mode cho tài khoản và phiên | Phiên hết hạn phải đăng nhập lại |
| UC011 | Cập nhật thông tin hành chính | E | Có hồ sơ, nhập giấy tờ, ngày, nơi cấp, nghề nghiệp | Cập nhật phần hành chính của biểu mẫu khám | Chưa có hồ sơ thì mở biểu mẫu tạo |
| UC012 | Xem thông báo và mở nội dung liên quan | U | Mở trung tâm hoặc chuông của K, S xem số việc chờ | Hiển thị tin cá nhân hoặc số sự cố và SOS chờ theo vai trò | Danh sách có thể rỗng, từng đích vẫn kiểm tra quyền |
| UC013 | Đánh dấu và dọn thông báo | U | Chọn tin riêng hoặc cả nhóm đã đọc | Đánh dấu một hoặc tất cả, xóa một hoặc xóa tin đã đọc | Không tác động tin của người khác |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC001 | BF01 | SC01 | Không ghi bảng nghiệp vụ riêng |
| UC002 | BF01 | SC02 | Users |
| UC003 | BF02 | SC03 | Users |
| UC004 | BF02 | SC04, SC05 | Users |
| UC005 | BF02 | SC06–SC08 | Users |
| UC006 | BF02 | SC09, SC10, SC45 | Không ghi bảng nghiệp vụ riêng |
| UC007 | BF01, BF02 | SC09 | Users |
| UC008 | BF03 | SC10 | Users |
| UC009 | BF03 | SC10 | Users |
| UC010 | BF03 | SC09, SC10, SC45 | Users |
| UC011 | BF03, BF07 | SC10, SC13 | CareRecipients |
| UC012 | BF04, BF10, BF11 | SC09, SC11, SC19 | Notifications, Bookings, SOSAlerts |
| UC013 | BF04 | SC11 | Notifications |

**Mã nguồn**  [AuthFilter](../../src/main/java/com/carenest/common/filter/AuthFilter.java) · [AuthSessionHelper](../../src/main/java/com/carenest/auth/controller/AuthSessionHelper.java) · [AuthDAO](../../src/main/java/com/carenest/auth/dao/AuthDAO.java) · [PasswordUtil](../../src/main/java/com/carenest/common/util/PasswordUtil.java) · [OtpDeliveryService](../../src/main/java/com/carenest/auth/service/OtpDeliveryService.java) · [NotificationServlet](../../src/main/java/com/carenest/common/controller/NotificationServlet.java) · [NotificationController](../../src/main/java/com/carenest/common/controller/NotificationController.java)

## 2. Mạng lưới gia đình, hồ sơ và thuốc

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC014 | Mời chia sẻ hồ sơ | F | Nhập số điện thoại của E đang hoạt động | Tạo lời mời PENDING | Không tìm thấy, đã liên kết hoặc trùng lời mời chờ cùng cặp |
| UC015 | Theo dõi và hủy lời mời đã gửi | F | Chọn lời mời của mình | Xem tình trạng, có thể xóa lời mời đang chờ | Không thể hủy lời mời đã phản hồi |
| UC016 | Phản hồi lời mời chia sẻ | E | Mở lời mời chờ gửi đúng tài khoản, chọn chấp nhận hoặc từ chối | Ghi ACCEPTED hoặc DECLINED. Khi chấp nhận, gắn người giám hộ vào hồ sơ hiện hữu hoặc mới | Từ chối cập nhật nếu sai người, đã xử lý hoặc đã có người giám hộ khi đồng ý |
| UC017 | Thu hồi quyền chia sẻ | E | Có người giám hộ đang liên kết | Bỏ guardian_user_id và đặt link_status về NONE | Không có liên kết đang hiệu lực |
| UC018 | Tra cứu người phụ thuộc | F | Chọn danh sách người do mình quản lý trực tiếp | Hiện hồ sơ phụ thuộc không có tài khoản E | Hồ sơ E chia sẻ không nằm trong danh sách này |
| UC019 | Tạo hoặc sửa hồ sơ người phụ thuộc | F | Nhập nhân thân, thông tin sức khỏe, địa chỉ, vĩ độ và kinh độ | Lưu hồ sơ phụ thuộc thuộc F | Sai tọa độ, sai thông tin hoặc sửa ngoài phạm vi |
| UC020 | Xóa người phụ thuộc | F | Chọn hồ sơ trực thuộc chưa có booking và SOS | Xóa hồ sơ đủ điều kiện, áp dụng các FK liên quan | Có lịch sử booking hoặc SOS thì giữ nguyên |
| UC021 | Tra cứu hồ sơ sức khỏe | K | E mở hồ sơ mình, F mở hồ sơ được giám hộ | Xem thông tin, tiền sử và chi tiết khám | Không có quyền hoặc chưa có hồ sơ |
| UC022 | Tạo hoặc cập nhật hồ sơ sức khỏe | K | Nhập nhân thân, địa chỉ, tiền sử, chỉ số, thông tin khám và thuốc | Lưu CareRecipients và biểu mẫu khám. Hồ sơ mới do F tạo là người phụ thuộc | E đã có hồ sơ, dữ liệu sai hoặc hồ sơ ngoài phạm vi |
| UC023 | Đọc và điền hồ sơ từ PDF | K | Chọn phiếu PDF và yêu cầu quét | Xem văn bản và các trường gợi ý để kiểm tra trước khi lưu | Quá dung lượng hoặc số trang, không có chữ, OCR lỗi hoặc không khớp trường |
| UC024 | Lưu và mở lại phiếu khám | K | Đính kèm tệp khi lưu hoặc chọn mở PDF của hồ sơ được phép | Lưu nội dung và tên tệp, hoặc trả lại PDF đã lưu | Tệp sai định dạng, thiếu tệp đã lưu hoặc không có quyền |
| UC025 | Xem lịch thuốc và nhận nhắc | K | Chọn hồ sơ, mở trang lịch và cấp quyền nếu muốn nhận thông báo | Xem thuốc còn áp dụng, kết quả hôm nay và nhận nhắc tại trình duyệt | Chưa có lịch, trang đóng hoặc chưa có quyền thông báo |
| UC026 | Thêm, sửa hoặc tắt lịch thuốc | E, F phụ thuộc | Nhập tên thuốc, liều, giờ, ngày áp dụng, ghi chú hoặc chọn lịch cần tắt | Lưu lịch hoặc đặt is_active về 0 và giữ lịch sử | F chỉ xem lịch của E có tài khoản, ngày kết thúc không được sớm hơn ngày bắt đầu |
| UC027 | Đồng bộ thuốc từ hồ sơ | E, F phụ thuộc | Lưu hồ sơ có tên thuốc, liều và giờ cụ thể | Tạo hoặc cập nhật lịch cho từng giờ phân biệt | Thiếu giờ, liều, quyền hoặc lỗi đồng bộ không làm mất hồ sơ đã lưu |
| UC028 | Ghi nhận uống hoặc bỏ thuốc | E, F phụ thuộc | Chọn một lịch còn hiệu lực hôm nay | Lưu TAKEN hoặc SKIPPED và người ghi. Ghi lại cập nhật cùng ngày | Lịch chưa tới ngày, hết hạn, đã tắt hoặc không được quản lý |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC014 | BF05 | SC16 | Users, CareRecipients, FamilyLinkInvitations |
| UC015 | BF05 | SC16 | FamilyLinkInvitations |
| UC016 | BF05 | SC17 | Users, CareRecipients, FamilyLinkInvitations |
| UC017 | BF05 | SC17 | CareRecipients |
| UC018 | BF06 | SC15 | CareRecipients |
| UC019 | BF06 | SC15 | CareRecipients |
| UC020 | BF06 | SC15 | CareRecipients, Bookings, SOSAlerts |
| UC021 | BF03, BF05–BF08 | SC10, SC13 | CareRecipients |
| UC022 | BF06, BF07 | SC13 | CareRecipients |
| UC023 | BF07 | SC13 | Không ghi bảng nghiệp vụ riêng |
| UC024 | BF07 | SC13 | CareRecipients |
| UC025 | BF08 | SC14 | CareRecipients, MedicationReminders, MedicationIntakeLogs |
| UC026 | BF08 | SC14 | CareRecipients, MedicationReminders |
| UC027 | BF07, BF08 | SC13, SC14 | CareRecipients, MedicationReminders |
| UC028 | BF08 | SC14 | MedicationReminders, MedicationIntakeLogs |

**Mã nguồn**  [FamilyLinkInvitationDAO](../../src/main/java/com/carenest/health/dao/FamilyLinkInvitationDAO.java) · [HealthProfileController](../../src/main/java/com/carenest/health/controller/HealthProfileController.java) · [HealthProfileService](../../src/main/java/com/carenest/health/service/HealthProfileService.java) · [HealthProfileDAO](../../src/main/java/com/carenest/health/dao/HealthProfileDAO.java) · [HealthPdfScanController](../../src/main/java/com/carenest/health/controller/HealthPdfScanController.java) · [MedicationReminderService](../../src/main/java/com/carenest/health/service/MedicationReminderService.java) · [MedicationReminderDAO](../../src/main/java/com/carenest/health/dao/MedicationReminderDAO.java)

## 3. Đồng hồ, sinh hiệu và SOS

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC029 | Ghép hoặc ngắt đồng hồ | E, F | Nhập mã máy cho hồ sơ quản lý. E có thể yêu cầu ngắt | Gắn mã duy nhất, cập nhật cấu hình ghép hoặc bỏ mã của E | Mã sai, trùng, sai hồ sơ. F không có thao tác ngắt riêng |
| UC030 | Cấu hình theo dõi và ngưỡng cá nhân | E, F | Chọn theo dõi, chế độ vận động, cấu hình có sẵn, tùy chỉnh hoặc mặc định | Lưu cờ và ngưỡng hiệu lực theo hồ sơ | Tổ hợp ngưỡng sai hoặc ngoài phạm vi quản lý |
| UC031 | Tiếp nhận dữ liệu đồng hồ | ESP32 | Gửi JSON có mã máy và mẫu đo hoặc cờ SOS | Trả trạng thái, ngưỡng, kết quả lưu và thông tin cảnh báo nếu có | JSON hoặc chỉ số sai, máy chưa ghép, lỗi ghi dữ liệu |
| UC032 | Xem sinh hiệu và lịch sử | E, F | Mở trang giám sát của bản thân hoặc gia đình | Xem đo gần nhất, trạng thái kết nối và lịch sử theo quyền | Chưa ghép, không có mẫu hoặc mẫu đã cũ |
| UC033 | Phát hiện và xử lý cảnh báo tự động | ESP32, HT | Có chuỗi mẫu đủ điều kiện, bật giám sát để tạo mới | Tạo cảnh báo vượt ngưỡng hoặc tự đóng cảnh báo sinh hiệu đủ điều kiện phục hồi | Không tạo trùng cảnh báo mở, không tự đóng SOS thủ công hoặc đã lên S |
| UC034 | Phát SOS chủ động | E, F, ESP32 | Nhấn nút trên web hoặc đồng hồ, chọn đúng hồ sơ, vị trí nếu có | Tạo hoặc nhận lại cảnh báo đang mở, thông báo cho tầng liên quan | Sai mã máy hoặc hồ sơ, vị trí thiếu có thể dùng tọa độ hồ sơ |
| UC035 | Xác nhận bản thân an toàn | E | Có cảnh báo mở của mình, chọn Tôi ổn | Đóng cảnh báo, lưu thời điểm và thông báo bên liên quan | Cảnh báo đã đóng hoặc sai chủ thể |
| UC036 | Yêu cầu hỗ trợ ngay | E | Có cảnh báo WAITING_ELDERLY, chọn báo ngay | Chuyển tới F hoặc tới S nếu không có F | Không còn ở tầng chờ E |
| UC037 | Chuyển cấp cảnh báo quá hạn | HT | Đã tới next_escalate_at ở tầng E hoặc F | Cập nhật cấp và hạn tương ứng, tạo thông báo | Đã giải quyết thì bỏ qua, thiếu F chuyển thẳng S |
| UC038 | Xác nhận an toàn cho người thân | F | Chọn cảnh báo mở của hồ sơ đang giám hộ và nhập kết quả | Đóng cảnh báo, lưu ghi chú, cập nhật và báo cho bên liên quan | Mất quyền giám hộ hoặc cảnh báo đã đóng |
| UC039 | Theo dõi hàng đợi SOS | S | Mở trung tâm cảnh báo | Xem các tầng, liên hệ, vị trí, chỉ số và lịch sử, ưu tiên ESCALATED_STAFF | Danh sách rỗng hoặc đọc dữ liệu lỗi |
| UC040 | Xử lý và đóng SOS | S | Chọn cảnh báo còn mở, ghi kết quả liên hệ | Lưu RESOLVED, nhân viên, thời điểm và ghi chú xử lý | Cảnh báo không tồn tại hoặc đã xử lý |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC029 | BF09 | SC18, SC19 | CareRecipients |
| UC030 | BF09 | SC18, SC19 | CareRecipients, SystemRules |
| UC031 | BF09–BF11 | SC18, SC19 | CareRecipients, DeviceTelemetry, SOSAlerts |
| UC032 | BF09, BF10 | SC18, SC19 | CareRecipients, DeviceTelemetry, SOSAlerts |
| UC033 | BF10 | SC18, SC19, SC35 | SystemRules, CareRecipients, DeviceTelemetry, SOSAlerts, Notifications |
| UC034 | BF11 | SC18, SC19 | CareRecipients, Bookings, SOSAlerts, Notifications |
| UC035 | BF10, BF11 | SC18 | CareRecipients, SOSAlerts, Notifications |
| UC036 | BF10, BF11 | SC18 | CareRecipients, SOSAlerts, Notifications |
| UC037 | BF10, BF11 | SC18, SC19, SC35 | SystemRules, CareRecipients, SOSAlerts, Notifications |
| UC038 | BF10, BF11 | SC19 | CareRecipients, SOSAlerts, Notifications |
| UC039 | BF10, BF11 | SC35 | CareRecipients, DeviceTelemetry, SOSAlerts |
| UC040 | BF10, BF11 | SC35 | CareRecipients, SOSAlerts, Notifications |

**Mã nguồn**  [IotTelemetryServlet](../../src/main/java/com/carenest/health/controller/IotTelemetryServlet.java) · [TelemetrySosService](../../src/main/java/com/carenest/health/service/TelemetrySosService.java) · [TelemetrySosDAO](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java) · [TelemetryLiveCache](../../src/main/java/com/carenest/health/dao/TelemetryLiveCache.java) · [VitalThresholdPolicy](../../src/main/java/com/carenest/health/service/VitalThresholdPolicy.java) · [PlatformSchedulerListener](../../src/main/java/com/carenest/common/listener/PlatformSchedulerListener.java)

## 4. Đặt dịch vụ và tìm điều dưỡng

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC041 | Chọn dịch vụ và điểm chăm sóc | K | Mở mẫu đặt, chọn gói còn hoạt động, người nhận và địa chỉ hoặc GPS | Hiện thời lượng, giá, vị trí và dự tính thanh toán | Không có gói hoặc hồ sơ phù hợp, GPS bị từ chối có thể dùng tọa độ hồ sơ |
| UC042 | Đặt chăm sóc ngay | K | Gửi mẫu một lần với chế độ INSTANT, dịch vụ, người nhận và cách trả | Lưu mã booking, giờ hiện tại, giờ kết thúc, tiền và trạng thái theo thanh toán | Mẫu trùng, dữ liệu dịch vụ, người nhận hoặc điểm không hợp lệ |
| UC043 | Đặt chăm sóc trước | K | Chọn SCHEDULED với ngày giờ hợp lệ, dịch vụ, người nhận và cách trả | Lưu lịch hẹn tương lai, đủ điều kiện thì mở cho điều dưỡng nhận | Thiếu hoặc sai giờ, lịch cách hiện tại dưới 5 phút, trùng mẫu |
| UC044 | Tự động tìm và gán điều dưỡng | HT | Đơn cần tìm người còn hạn hoặc lịch chưa có người đến giờ | Chọn ứng viên đủ điều kiện, ghi phân công, thời điểm và mã EVV | Chưa có người thì tiếp tục tìm trong hạn, gỡ ca tới giờ nếu vướng ca khác đang mở |
| UC045 | Xem tiến độ tìm người | K | Người tạo hoặc trả tiền mở đơn | Nhận trạng thái, lý do hủy hoặc liên hệ và thông tin người được gán | Không thuộc đơn thì bị từ chối xem trạng thái |
| UC046 | Tra cứu lịch hẹn và mã EVV | K | Là người tạo, trả tiền hoặc E nhận chăm sóc | Xem đơn theo nhóm, chi tiết, chỉ dẫn thời gian và OTP khi được phép | Không hiện mã ở giai đoạn không phù hợp |
| UC047 | Hủy đơn chăm sóc | K | Người tạo hoặc trả tiền chọn hủy đơn được phép, nhập lý do | Ghi CANCELLED, phân loại khoản cần hoàn và hoàn điểm đã dùng | Không đúng chủ thể hoặc đơn đã qua giai đoạn được hủy |
| UC048 | Đóng đơn quá hạn tìm hoặc trả trước | HT | Đơn chưa gán hết hạn tìm hoặc quá hạn PAY_NOW chưa trả | Đánh dấu hủy có lý do, xử lý hoàn tiền và điểm tương ứng | Không hủy nếu trạng thái đã đổi khi kiểm tra lại |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC041 | BF12, BF13 | SC20 | CareRecipients, Services |
| UC042 | BF12 | SC20, SC21 | CareRecipients, Services, Bookings, LoyaltyTransactions |
| UC043 | BF13 | SC20, SC21 | CareRecipients, Services, Bookings, LoyaltyTransactions |
| UC044 | BF12–BF14, BF19 | SC21, SC23, SC28 | Users, SystemRules, Caregivers, CaregiverServices, Bookings, BookingExcludedCaregivers |
| UC045 | BF12, BF13 | SC21 | Users, Caregivers, Bookings |
| UC046 | BF12, BF13, BF15–BF17 | SC23 | Users, CareRecipients, Caregivers, Services, Bookings, PostShiftReports |
| UC047 | BF18 | SC21, SC23 | Bookings, LoyaltyTransactions |
| UC048 | BF12, BF13, BF18 | SC21, SC23, SC34 | Bookings, LoyaltyTransactions |

**Mã nguồn**  [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java) · [BookingService](../../src/main/java/com/carenest/booking/service/BookingService.java) · [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java) · [PaymentDAO](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java) · [PlatformSchedulerListener](../../src/main/java/com/carenest/common/listener/PlatformSchedulerListener.java)

## 5. Ca điều dưỡng và xác minh EVV

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC049 | Đặt trạng thái trực tuyến | C | Chọn bật hoặc tắt trực tuyến, có thể kèm GPS | Cập nhật is_online và vị trí hợp lệ | Bật trực tuyến chưa bảo đảm đủ điều kiện nhận đơn |
| UC050 | Cập nhật vị trí và xem bản đồ | C | Cấp định vị hoặc mở bản đồ ca | Ghi vị trí hiện tại, thời điểm, hiển thị vị trí và điểm việc | GPS thiếu hoặc sai thì không ghi tọa độ mới |
| UC051 | Xem lịch cá nhân và chợ đơn | C | Vào trạm điều dưỡng | Xem ca được gán, tình trạng bận, việc gần và danh sách đặt trước phù hợp | Không có ca hoặc chưa đủ điều kiện xem đơn đang mở |
| UC052 | Nhận đơn còn trống | C | Chọn nhận lịch từ chợ đơn với đúng dịch vụ và lịch rảnh | Ghi người nhận, thời điểm, mã EVV và CONFIRMED | Đã có người nhận, bị loại, trùng lịch, hết hạn hoặc không đủ điều kiện |
| UC053 | Nhả ca đã nhận | C | Chọn ca xác nhận chưa bắt đầu và nêu lý do | Ghi loại trừ người cũ và mở lại đơn phù hợp | Không phải ca của mình, trạng thái không hợp lệ. Lưu ý riêng về yêu cầu duyệt đang chờ |
| UC054 | Xem bệnh án được phân công | C | Hợp đồng lao động, đúng đơn và trạng thái cho phép | Đọc hồ sơ và dữ liệu khám phục vụ ca | Cộng tác viên, sai phân công hoặc ca hết quyền |
| UC055 | Check-in bằng GPS hoặc OTP | C | Ca thuộc C, có tọa độ hợp lệ gần điểm hẹn hoặc mã EVV đúng | Ghi phương thức, thời gian, vị trí nếu có và IN_PROGRESS | Trùng ca, quá sớm với GPS, ngoài bán kính hoặc sai OTP |
| UC056 | Xin xác nhận đến nơi từ xa | C | Ca CONFIRMED, cần khách duyệt thay cho tự xác minh | Ghi CHECKIN_PENDING_OVERRIDE cùng vị trí nếu có | Yêu cầu trùng, đang bận hoặc xung đột lịch sớm |
| UC057 | Duyệt hoặc từ chối check-in từ xa | K | Người tạo, người trả hoặc E của đơn có yêu cầu chờ | Duyệt ghi REMOTE_APPROVE và bắt đầu ca. Từ chối trả về CONFIRMED | Không có quyền, trạng thái đã đổi hoặc lịch xung đột khi duyệt |
| UC058 | Nộp báo cáo sau ca | C | Ca của mình đang IN_PROGRESS hoặc WAIT_REPORT, nhập chỉ số và nhận xét | Lưu một báo cáo theo đơn, xác định còn chờ tiền hay sẵn sàng kết thúc | Sai phân công hoặc giai đoạn không nhận báo cáo |
| UC059 | Check-out và xác lập tiền công | C | Đủ báo cáo, đã trả, đúng trạng thái, có GPS hoặc OTP | Lưu kết thúc, tiền công, COMPLETED, thông báo và tích điểm đủ điều kiện | Thiếu báo cáo, chưa trả, GPS vượt bán kính hoặc quá sớm, OTP sai |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC049 | BF14 | SC28 | Caregivers |
| UC050 | BF14 | SC28 | Caregivers, Bookings |
| UC051 | BF13–BF15 | SC28 | CareRecipients, Caregivers, Services, CaregiverServices, Bookings, BookingExcludedCaregivers, PostShiftReports |
| UC052 | BF13, BF14 | SC28 | Users, Caregivers, CaregiverServices, Bookings, BookingExcludedCaregivers |
| UC053 | BF14, BF19 | SC28 | Bookings, BookingExcludedCaregivers |
| UC054 | BF15 | SC28–SC30 | CareRecipients, Caregivers, Bookings |
| UC055 | BF15 | SC29 | SystemRules, Bookings |
| UC056 | BF15 | SC23, SC29 | Bookings |
| UC057 | BF15 | SC23 | CareRecipients, Bookings |
| UC058 | BF16 | SC28 | Bookings, PostShiftReports |
| UC059 | BF16 | SC28, SC31 | SystemRules, Bookings, PostShiftReports, Notifications, LoyaltyTransactions |

**Mã nguồn**  [CaregiverShiftController](../../src/main/java/com/carenest/shift/controller/CaregiverShiftController.java) · [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java) · [HealthProfileDAO](../../src/main/java/com/carenest/health/dao/HealthProfileDAO.java) · [CheckinService](../../src/main/java/com/carenest/shift/service/CheckinService.java) · [CheckinDAO](../../src/main/java/com/carenest/shift/dao/CheckinDAO.java) · [CheckoutService](../../src/main/java/com/carenest/shift/service/CheckoutService.java) · [CheckoutDAO](../../src/main/java/com/carenest/shift/dao/CheckoutDAO.java)

## 6. Thanh toán dịch vụ, đối soát và đánh giá

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC060 | Chọn hoặc tiếp tục thanh toán dịch vụ | K | Chủ đơn chọn trả ngay, trả sau hoặc mở lại đơn chưa thanh toán | Hiện số phải thu và lựa chọn hợp lệ, có thể chuyển sang trả sau trước khi kích hoạt | Đơn không hợp lệ, hết hạn hoặc có giao dịch đang chờ |
| UC061 | Khởi tạo thanh toán dịch vụ qua VNPay | K, C | Chủ đơn trả trước hoặc trả sau, C được phân công có thể mở thanh toán ở giai đoạn trả sau | Tạo lần thanh toán PENDING, tham chiếu, hạn và URL cổng | Sai chủ thể, đã thu, thay đổi giá, có giao dịch chờ hoặc hết hạn |
| UC062 | Ghi nhận kết quả VNPay dịch vụ | VNPay | Return hoặc IPN có tham chiếu, chữ ký, số tiền và kết quả | Đối chiếu và cập nhật giao dịch, đơn, tình trạng tìm người hoặc sẵn sàng kết thúc | Sai chữ ký, sai tiền, lặp, thất bại hoặc thành công muộn cần đối soát |
| UC063 | Xử lý giao dịch dịch vụ hết hạn | HT | Lần trả PENDING đã đến hạn | Đánh dấu EXPIRED và cho thử lại nếu đơn còn hợp lệ | Đơn trả trước hết hạn có thể bị hủy, kết quả muộn phải kiểm tra riêng |
| UC064 | Tra cứu sự cố hoàn tiền dịch vụ | S | Có đơn hủy đã trả hoặc liên quan hoàn tiền | Xem thông tin khách, lý do, tiền và lịch sử xử lý | Khoản thu dư chỉ đánh dấu ở Payments có thể vắng mặt trong danh sách này |
| UC065 | Xác nhận hoàn tiền dịch vụ ngoài hệ thống | S | Đã hoàn thực tế cho booking hủy đủ điều kiện | Lưu REFUNDED_EXTERNAL ở đơn | Sai mã, trạng thái thay đổi hoặc đã xử lý |
| UC066 | Xem báo cáo và phản hồi sau ca | K | Có quyền liên quan tới ca | Xem báo cáo khi có, đánh giá hiện tại và phản hồi nhân viên | Đơn sai hoặc không được phép. Ca đóng ngoại lệ có thể thiếu báo cáo |
| UC067 | Gửi hoặc sửa đánh giá | K | Đơn COMPLETED có điều dưỡng, chọn sao, tiêu chí và bình luận | Ghi một đánh giá theo đơn và tính lại số lượt, điểm trung bình | Đơn chưa xong, thiếu điều dưỡng hoặc không có quyền liên quan |
| UC068 | Tra cứu và lọc đánh giá | S | Nhập từ khóa, mức sao hoặc trạng thái phản hồi | Xem tổng hợp và danh sách theo tiêu chí, ưu tiên đánh giá thấp | Không có đánh giá khớp |
| UC069 | Phản hồi đánh giá | S | Chọn đánh giá và nhập phản hồi | Lưu nội dung mới nhất, nhân viên và thời điểm | Nội dung rỗng hoặc không tìm thấy đánh giá |
| UC070 | Ẩn hoặc hiện đánh giá | S | Chọn thay đổi hiển thị, cung cấp lý do nếu ẩn | Cập nhật cờ và lý do ẩn | Không có đánh giá, dùng lý do mặc định khi thiếu |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC060 | BF12, BF13, BF16, BF17 | SC20, SC22, SC23 | Bookings, Payments, LoyaltyTransactions |
| UC061 | BF12, BF13, BF16, BF17, BF20 | SC20, SC22, SC28 | Bookings, Payments |
| UC062 | BF12, BF13, BF16–BF18, BF20 | SC21, SC23, SC28, SC34 | Bookings, Payments, Notifications, LoyaltyTransactions |
| UC063 | BF12, BF13, BF17 | SC22, SC23 | Bookings, Payments |
| UC064 | BF18, BF20 | SC34 | Users, Services, Bookings |
| UC065 | BF18, BF20 | SC34 | Bookings |
| UC066 | BF16, BF21 | SC23, SC24 | CareRecipients, Bookings, PostShiftReports, Reviews |
| UC067 | BF21 | SC24 | Caregivers, Bookings, Reviews |
| UC068 | BF21 | SC36 | Users, Bookings, Reviews |
| UC069 | BF21 | SC36 | Users, Reviews |
| UC070 | BF21 | SC36 | Reviews |

**Mã nguồn**  [PaymentViewController](../../src/main/java/com/carenest/payment/controller/PaymentViewController.java) · [VnpayCreateController](../../src/main/java/com/carenest/payment/controller/VnpayCreateController.java) · [VnpayReturnController](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java) · [PaymentDAO](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java) · [BookingDAO](../../src/main/java/com/carenest/booking/dao/BookingDAO.java) · [ReviewService](../../src/main/java/com/carenest/shift/service/ReviewService.java) · [ShiftDAO](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java) · [StaffReviewTicketDAO](../../src/main/java/com/carenest/management/dao/StaffReviewTicketDAO.java)

## 7. Điều phối của nhân viên

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC071 | Theo dõi đơn cần điều phối | S | Chọn tab, ngày, loại, tình trạng trễ hoặc từ khóa | Xem số lượng, tiến độ, thông tin ca và sự cố nhân sự | Đơn ngoài phạm vi truy vấn không hiện |
| UC072 | Tra cứu ứng viên thay ca | S | Mở hộp thoại chọn điều dưỡng cho một booking | Trả danh sách và thông tin ứng viên để lựa chọn | Không có ứng viên hoặc đơn không hợp lệ |
| UC073 | Gán hoặc thay điều dưỡng thủ công | S | Chọn đơn, người phù hợp và lý do | Ghi phân công CONFIRMED, làm mới thông tin check-in, ghi loại trừ khi thay và thông báo | Quá giờ kết thúc, đã báo cáo, đang chờ trả trước, sai dịch vụ hoặc trùng ca |
| UC074 | Khôi phục đơn hủy do sự cố nhân sự | S | Chọn đơn hủy phù hợp trong hàng đợi và ứng viên mới | Gán lại người, xử lý trạng thái tiền và trừ lại điểm đã hoàn nếu cần | Đã hoàn tiền ngoài, còn giao dịch chờ liên quan, thiếu điểm hoặc hết thời gian |
| UC075 | Thu hồi đơn đặt trước về chợ | S | Đơn SCHEDULED đã gán còn có thể thu hồi, chọn lý do và loại trừ nếu cần | Bỏ phân công, mở nhận lịch hoặc đưa vào tìm người khi đã tới giờ | Sai loại đơn, đã xong, đã hủy, đã có báo cáo hoặc quá giờ |
| UC076 | Hủy đơn đặt ngay do sự cố | S | Đơn INSTANT chưa kết thúc và chưa có báo cáo, lý do và lựa chọn loại trừ | Lưu hủy, điều chỉnh tiền và điểm, thông báo | Sai loại đơn hoặc không còn được hủy |
| UC077 | Hủy ca quá giờ chưa check-in | S | Quá giờ kết thúc, chưa check-in, chọn lý do | Ghi hủy do vắng mặt, xử lý loại trừ, tiền và điểm theo đơn | Còn thời gian hoặc ca đã bắt đầu |
| UC078 | Đóng ca quá hạn đang thực hiện | S | IN_PROGRESS đã quá giờ kết thúc, chọn tình trạng thu tiền | Ghi giờ đóng, hoàn tất nếu đã thu hoặc để PENDING_FINAL_PAYMENT | Không quá hạn, sai trạng thái hoặc đang có giao dịch chờ khi xác nhận thu ngoài |
| UC079 | Xem và gỡ loại trừ điều dưỡng | S | Tra theo đơn, ngày, nhân sự và chọn cặp cần mở khóa | Hiện nhật ký hoặc xóa ràng buộc loại trừ của cặp này | Cặp không tồn tại hoặc đã bị xóa |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC071 | BF19, BF20 | SC32 | Users, CareRecipients, Caregivers, Services, Bookings, BookingExcludedCaregivers |
| UC072 | BF19 | SC32 | Users, Caregivers, CaregiverServices, Bookings, BookingExcludedCaregivers |
| UC073 | BF19 | SC32 | Users, Caregivers, CaregiverServices, Bookings, BookingExcludedCaregivers, Notifications |
| UC074 | BF19 | SC32 | Bookings, BookingExcludedCaregivers, Payments, Notifications, LoyaltyTransactions |
| UC075 | BF19 | SC32 | Bookings, BookingExcludedCaregivers, Notifications |
| UC076 | BF18, BF20 | SC32 | Bookings, BookingExcludedCaregivers, Notifications, LoyaltyTransactions |
| UC077 | BF18, BF20 | SC32 | Bookings, BookingExcludedCaregivers, Notifications, LoyaltyTransactions |
| UC078 | BF20 | SC32 | SystemRules, Bookings, Payments, Notifications, LoyaltyTransactions |
| UC079 | BF19, BF20 | SC33 | Caregivers, Bookings, BookingExcludedCaregivers |

**Mã nguồn**  [StaffDispatchController](../../src/main/java/com/carenest/management/controller/StaffDispatchController.java) · [StaffDispatchService](../../src/main/java/com/carenest/management/service/StaffDispatchService.java) · [StaffDispatchDAO](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java) · [LoyaltyService](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java)

## 8. Kho, mua và giao thiết bị

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC080 | Tra cứu kho thiết bị | M | Tìm theo từ khóa, trạng thái, trang hoặc mã bản ghi | Xem thống kê, từng máy, mẫu, lô giá và ngày nhập | Mã xem chi tiết sai vẫn có thể hiện danh sách |
| UC081 | Nhập kho theo lô | M | Nhập số lượng, ngày và ghi chú tùy chọn. Khi kho trống, thêm tên thiết bị, model và giá bán. | Lô bổ sung dùng thông tin của máy có ID nhỏ nhất. Mỗi máy có mã DEV riêng, người nhập và trạng thái AVAILABLE. | Dữ liệu sai, thông tin thiết bị khác với kho, kho đang bị khóa hoặc lỗi ghi lô |
| UC082 | Xem thiết bị đang bán | K | Vào trang mua thiết bị | Xem sản phẩm, giá và số máy khả dụng cùng mẫu và giá | Không có hàng hoặc thiếu cấu trúc cho phép đặt |
| UC083 | Đặt mua và giữ thiết bị | K | Có báo giá trong phiên, nhập số lượng, người nhận, nơi giao, phương thức và điểm | Tạo đơn PENDING, giữ từng máy RESERVED và ghi danh sách máy | Trùng mã được nhận lại đơn cũ, không đủ hàng, giá đổi hoặc sai thông tin |
| UC084 | Theo dõi đơn thiết bị của mình | K | Mở Đơn của tôi | Xem tình trạng tiền, giao hàng và thao tác tiếp theo được phép | Không có đơn hoặc không thuộc người xem |
| UC085 | Thanh toán thiết bị bằng VNPay | K, VNPay | Đơn BANK_TRANSFER còn hạn, chưa thu và chưa báo chuyển thủ công | Tạo yêu cầu online, cập nhật tiền trực tiếp trên đơn qua callback hợp lệ | Sai tham chiếu, chữ ký hoặc tiền. Thành công sau hủy hoặc từ chối cần hoàn |
| UC086 | Báo đã chuyển khoản thủ công | K | Có cấu hình nhận tiền, đơn chuyển khoản còn được phép, khách xác nhận đã chuyển | Lưu thời điểm báo chuyển để nhân viên kiểm tra | Không dùng cho COD, đã thu hoặc đã báo chuyển |
| UC087 | Hủy đơn mua của mình | K | Đơn PENDING chưa trả và chưa báo chuyển | Hủy đơn, giải phóng tồn và hoàn điểm đã đổi | Không đúng chủ, đơn đã xác nhận hoặc đã báo chuyển |
| UC088 | Hủy đơn thiết bị hết hạn trả trước | HT | Đơn chờ hoặc đã xác nhận, chưa thu, đến hạn và chưa báo chuyển | Hủy, trả máy về tồn và hoàn điểm | Bỏ qua đơn đã báo chuyển chờ đối soát, COD không có hạn trả trước |
| UC089 | Tra cứu đơn và mã máy cần giao | S | Mở danh sách đơn thiết bị | Xem đơn của khách, trạng thái, thông tin giao, máy gắn với đơn và tồn | Chưa có đơn hoặc không có mã máy đã gắn |
| UC090 | Xác nhận đơn thiết bị | S | Chọn đơn PENDING và kiểm tra đủ máy | Lưu người xử lý, máy đại diện và CONFIRMED | Máy giữ không đủ hoặc sai trạng thái |
| UC091 | Từ chối hoặc hủy đơn thiết bị | S | Chọn từ chối đơn chờ chưa trả hoặc hủy đơn còn đủ điều kiện | Ghi REJECTED hoặc CANCELLED, trả tồn, hoàn điểm và phân loại tiền cần hoàn | Đã giao, sai trạng thái hoặc chờ kiểm tra khoản chuyển |
| UC092 | Đối soát chuyển khoản thủ công | S | Đơn đã xác nhận, có báo chuyển và chưa thu | Xác nhận PAID sau đối chiếu hoặc xóa dấu báo khi chưa thấy giao dịch | Thiếu xác nhận đã nhận tiền, sai loại hoặc sai trạng thái |
| UC093 | Xác nhận thu tiền COD | S | Đơn COD đã xác nhận, chưa thu, đánh dấu đã nhận đủ tiền | Ghi PAID, thời điểm và nhân viên | Chưa xác nhận thực thu hoặc đã ghi tiền |
| UC094 | Ghi nhận giao đủ thiết bị | S | Đơn CONFIRMED đã trả, nhân viên xác nhận đã giao đủ | Ghi DELIVERED, thời điểm giao, chuyển máy sang SOLD và tích điểm | Thiếu xác nhận, chưa trả hoặc số máy không khớp |
| UC095 | Xác nhận hoàn tiền thiết bị | S | Đơn đã hủy hoặc bị từ chối, REFUND_REQUIRED và đã hoàn thực tế | Ghi REFUNDED_EXTERNAL trên đơn thiết bị | Chưa xác nhận hoàn hoặc trạng thái không phù hợp |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC080 | BF22 | SC44 | Devices |
| UC081 | BF22 | SC44 | Users, Devices |
| UC082 | BF22, BF23 | SC25 | Devices |
| UC083 | BF23 | SC25, SC27 | Devices, DeviceOrders, DeviceOrderItems, LoyaltyTransactions |
| UC084 | BF23–BF25 | SC27 | Devices, DeviceOrders |
| UC085 | BF23, BF24 | SC25–SC27 | DeviceOrders |
| UC086 | BF23, BF24 | SC26, SC27 | DeviceOrders |
| UC087 | BF25 | SC27 | Devices, DeviceOrders, DeviceOrderItems, LoyaltyTransactions |
| UC088 | BF25 | SC27, SC37 | Devices, DeviceOrders, DeviceOrderItems, LoyaltyTransactions |
| UC089 | BF24, BF25 | SC37 | Devices, DeviceOrders, DeviceOrderItems |
| UC090 | BF24 | SC37 | Devices, DeviceOrders, DeviceOrderItems |
| UC091 | BF25 | SC37 | Devices, DeviceOrders, DeviceOrderItems, LoyaltyTransactions |
| UC092 | BF24 | SC37 | DeviceOrders |
| UC093 | BF24 | SC37 | DeviceOrders |
| UC094 | BF24 | SC37 | Devices, DeviceOrders, DeviceOrderItems, LoyaltyTransactions |
| UC095 | BF25 | SC37 | DeviceOrders |

**Mã nguồn**  [DeviceInventoryController](../../src/main/java/com/carenest/device/controller/DeviceInventoryController.java) · [DeviceOrderController](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java) · [DeviceOrderService](../../src/main/java/com/carenest/device/service/DeviceOrderService.java) · [DeviceOrderDAO](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java) · [VnpayReturnController](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java) · [LoyaltyService](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java)

## 9. Nhân sự, dịch vụ và báo cáo quản lý

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC096 | Tra cứu điều dưỡng | M | Chọn bộ lọc hoặc xem chi tiết nhân sự | Xem liên hệ, hợp đồng, kinh nghiệm, dịch vụ, chứng chỉ và đánh giá | Không tìm thấy hồ sơ phù hợp |
| UC097 | Tạo hoặc sửa hồ sơ điều dưỡng | M | Nhập tài khoản, nghề nghiệp, hợp đồng, địa chỉ và thông tin xác thực | Ghi tài khoản CAREGIVER và hồ sơ dùng chung khóa | Trùng điện thoại, email hoặc vi phạm điều kiện dữ liệu |
| UC098 | Quản lý chứng chỉ điều dưỡng | M | Chọn tệp mới, tệp giữ lại và ngày hết hạn khi lưu hồ sơ | Lưu danh sách tệp, các hạn và hạn sớm nhất trên hồ sơ | Tệp quá giới hạn, ngày sai hoặc lỗi ghi tệp |
| UC099 | Phân dịch vụ cho điều dưỡng | M | Chọn các gói điều dưỡng có thể thực hiện | Cập nhật các cặp điều dưỡng và dịch vụ làm căn cứ ghép ca | Mã dịch vụ hoặc nhân sự không hợp lệ |
| UC100 | Đổi trạng thái tài khoản điều dưỡng | M | Chọn tài khoản và trạng thái đích | Khóa hoặc mở khóa, xóa OTP khi đổi trạng thái. Khi khóa, ngừng nhận ca và chuyển các ca sắp tới đủ điều kiện về điều phối. Giữ lịch sử chăm sóc. | Không thể khóa khi có ca đang thực hiện hoặc chờ báo cáo |
| UC102 | Tra cứu nhân viên CSKH | M | Tìm tên hoặc liên hệ, lọc trạng thái và trang | Xem thống kê và danh sách tài khoản STAFF | Không có bản ghi phù hợp |
| UC103 | Tạo hoặc sửa nhân viên CSKH | M | Nhập họ tên, điện thoại, email, mật khẩu và trạng thái tạo | Lưu tài khoản STAFF, có thể đổi mật khẩu khi cập nhật | Sai định dạng, trùng liên hệ, thiếu quyền hoặc token sai |
| UC104 | Đổi trạng thái nhân viên CSKH | M | Chọn nhân viên và trạng thái hợp lệ | Cập nhật ACTIVE hoặc BLOCKED | Sai tài khoản, trạng thái hoặc token |
| UC105 | Quản lý nhóm dịch vụ | M | Xem, thêm, đổi tên hoặc xóa nhóm | Nhóm mới được giữ trong ứng dụng, đổi tên cập nhật dịch vụ liên quan | Không xóa được nhóm đang có dịch vụ |
| UC106 | Tra cứu gói dịch vụ | M | Lọc tên, nhóm hoặc trạng thái | Hiển thị gói đang bán và gói ngừng hoạt động | Bộ lọc có thể không khớp gói nào |
| UC107 | Tạo, sửa hoặc đổi trạng thái gói | M | Nhập thông tin gói, nhóm, giá, thời lượng, mô tả và trạng thái | Cập nhật dịch vụ và danh sách gói có thể đặt | Giá âm, thời lượng không dương hoặc thiếu nhóm |
| UC108 | Xóa gói dịch vụ | M | Chọn gói không có liên kết chặn xóa | Xóa gói trong cơ sở dữ liệu | Đã được tham chiếu bởi booking hoặc dịch vụ điều dưỡng |
| UC109 | Giám sát ca theo nhân sự | M | Lọc theo ngày, trạng thái, khả dụng, dịch vụ, từ khóa và thứ tự | Hiện thống kê, thời gian, nhân sự và trạng thái từng ca | Danh sách rỗng, trạng thái lọc sai dùng mặc định |
| UC110 | Phân tích và đối soát ca | M | Chọn kỳ, địa bàn, gói, điều dưỡng và tình trạng | Xem KPI, so sánh kỳ, xu hướng, cơ cấu và chi tiết ca, báo cáo, đánh giá | Khoảng ngày được chuẩn hóa, có thể không có dữ liệu |
| UC111 | Xuất hoặc in báo cáo | M | Đang xem bộ lọc báo cáo, chọn CSV hoặc in | Tải bảng đối soát CSV hoặc mở hộp thoại in của trình duyệt | Lưu PDF phụ thuộc trình duyệt và lựa chọn in |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC096 | BF26 | SC38 | Users, Caregivers, Services, CaregiverServices, CaregiverCertificates |
| UC097 | BF26 | SC38 | Users, Caregivers |
| UC098 | BF26 | SC38 | Caregivers, CaregiverCertificates |
| UC099 | BF26 | SC38 | Caregivers, Services, CaregiverServices |
| UC100 | BF26 | SC38 | Users, Caregivers, Bookings, BookingExcludedCaregivers, Notifications |
| UC102 | BF27 | SC39 | Users |
| UC103 | BF27 | SC39 | Users |
| UC104 | BF27 | SC39 | Users |
| UC105 | BF28 | SC40 | Services |
| UC106 | BF28 | SC41 | Services |
| UC107 | BF28 | SC41 | Services |
| UC108 | BF28 | SC41 | Services, CaregiverServices, Bookings |
| UC109 | BF29 | SC42 | Users, CareRecipients, Caregivers, Services, Bookings |
| UC110 | BF29 | SC43 | CareRecipients, Caregivers, Services, Bookings, PostShiftReports, Reviews |
| UC111 | BF29 | SC43 | Bookings, PostShiftReports, Reviews |

**Mã nguồn**  [ManagerViewController](../../src/main/java/com/carenest/management/controller/ManagerViewController.java) · [ManagerCaregiverController](../../src/main/java/com/carenest/management/controller/ManagerCaregiverController.java) · [CaregiverManagementDAO](../../src/main/java/com/carenest/management/dao/CaregiverManagementDAO.java) · [StaffManagementService](../../src/main/java/com/carenest/management/service/StaffManagementService.java) · [ManagerServiceController](../../src/main/java/com/carenest/management/controller/ManagerServiceController.java) · [ServiceDAO](../../src/main/java/com/carenest/management/dao/ServiceDAO.java) · [ManagerLiveShiftDAO](../../src/main/java/com/carenest/management/dao/ManagerLiveShiftDAO.java) · [ManagerReportService](../../src/main/java/com/carenest/management/service/ManagerReportService.java) · [ManagerReportDAO](../../src/main/java/com/carenest/management/dao/ManagerReportDAO.java)

## 10. Quản trị tài khoản và điểm thưởng

| Mã | Mục tiêu | Tác nhân | Điều kiện và đầu vào | Kết quả kiểm chứng được | Ngoại lệ hoặc giới hạn |
|---|---|---|---|---|---|
| UC112 | Tra cứu tài khoản toàn hệ thống | A | Tìm theo liên hệ, vai trò, trạng thái, trang | Xem số liệu và năm nhóm tài khoản thuộc quyền quản lý | Loại các tài khoản ADMIN khỏi kết quả |
| UC113 | Tạo tài khoản quản lý | A | Nhập liên hệ, mật khẩu và trạng thái | Tạo Users có vai trò MANAGER | Sai liên hệ, trùng, mật khẩu yếu hoặc token sai |
| UC114 | Sửa liên hệ tài khoản được quản lý | A | Chọn tài khoản trong phạm vi, nhập họ tên, điện thoại và email | Lưu liên hệ, giữ vai trò và mật khẩu | Không cho đổi mật khẩu qua thao tác này, trùng liên hệ hoặc sai đối tượng |
| UC115 | Đổi trạng thái tài khoản được quản lý | A | Chọn một trong năm nhóm và trạng thái hợp lệ theo vai trò | Cập nhật trạng thái, cờ khóa và xóa OTP. Với điều dưỡng áp dụng cùng quy tắc như UC100. | Không áp dụng cho ADMIN. Từ chối trạng thái hoặc token sai, từ chối khóa điều dưỡng đang thực hiện ca hoặc chờ báo cáo. |
| UC116 | Xem điểm thưởng cá nhân | K | Mở hồ sơ hoặc biểu mẫu áp dụng điểm | Hiện số dư và quy đổi theo cấu hình | Khi chương trình tạm dừng, số dư được bảo lưu |
| UC117 | Đổi điểm giảm giá | K | Đơn đủ điều kiện, khách chọn dùng mức điểm tối đa hợp lệ | Ghi REDEEM, trừ số dư, lưu mức giảm và số tiền còn thu | Mức giảm thay đổi, thiếu điểm, đã đổi, đang chờ trả hoặc chương trình tắt |
| UC118 | Tích điểm khi hoàn tất đơn | HT | Đơn đã thu và đạt COMPLETED hoặc DELIVERED, có điểm dự kiến | Ghi EARN và tăng số dư người trả dịch vụ hoặc người mua thiết bị | Bỏ qua đơn cũ thiếu cấu hình, không đủ một điểm hoặc đã ghi nhận |
| UC119 | Hoàn hoặc trừ lại điểm khi thay đổi đơn | HT | Đơn đã dùng điểm bị hủy, từ chối hoặc booking được khôi phục | Ghi REFUND hoặc REDEEM theo chu kỳ, cập nhật số dư | Không ghi trùng cùng chu kỳ, thiếu điểm thì dừng khôi phục |
| UC120 | Đối chiếu số dư khách hàng | A | Lọc khách, vai trò và trang | Tổng hợp điểm, số dư và mức đã dùng theo khách | Không có khách khớp |
| UC121 | Tra cứu lịch sử điểm | A | Chọn khách, loại giao dịch, nguồn hoặc từ khóa | Xem từng lần tích, đổi, hoàn và số dư sau giao dịch | Không có giao dịch phù hợp |
| UC122 | Cấu hình chương trình điểm | A | Chọn bật hoặc tắt, đơn vị tích, bước đổi, giá trị và trần | Lưu năm quy tắc vào SystemRules | Giá trị hoặc tỷ lệ sai, token không hợp lệ |

**Đối chiếu yêu cầu**

| Mã | Luồng | Màn hình | Bảng chính |
|---|---|---|---|
| UC112 | BF30 | SC45 | Users |
| UC113 | BF30 | SC45 | Users |
| UC114 | BF30 | SC45 | Users |
| UC115 | BF30 | SC45 | Users, Caregivers, Bookings, BookingExcludedCaregivers, Notifications |
| UC116 | BF03, BF12, BF13, BF17, BF23, BF31 | SC10, SC20, SC22, SC25 | Users, SystemRules |
| UC117 | BF12, BF13, BF17, BF23, BF31 | SC20, SC22, SC25 | Users, SystemRules, Bookings, DeviceOrders, LoyaltyTransactions |
| UC118 | BF16, BF17, BF20, BF24, BF31 | SC10, SC46, SC47 | Users, Bookings, DeviceOrders, LoyaltyTransactions |
| UC119 | BF18–BF20, BF25, BF31 | SC10, SC32, SC47 | Users, Bookings, DeviceOrders, LoyaltyTransactions |
| UC120 | BF32 | SC46 | Users, LoyaltyTransactions |
| UC121 | BF32 | SC47 | Users, Bookings, DeviceOrders, LoyaltyTransactions |
| UC122 | BF32 | SC48 | SystemRules |

**Mã nguồn**  [AdminAccountController](../../src/main/java/com/carenest/management/controller/AdminAccountController.java) · [AdminAccountService](../../src/main/java/com/carenest/management/service/AdminAccountService.java) · [ManagedAccountDAO](../../src/main/java/com/carenest/management/dao/ManagedAccountDAO.java) · [AdminAccountDAO](../../src/main/java/com/carenest/management/dao/AdminAccountDAO.java) · [AdminLoyaltyController](../../src/main/java/com/carenest/loyalty/controller/AdminLoyaltyController.java) · [LoyaltyService](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java) · [LoyaltyReportDAO](../../src/main/java/com/carenest/loyalty/dao/LoyaltyReportDAO.java)

## 11. Các thao tác có mã xử lý nhưng chưa thấy lối vào trực tiếp trên giao diện

Các mục dưới đây đứng ngoài tổng 121 để tránh cam kết có nút trên giao diện hiện tại. Có thể ghi vào phần giới hạn hoặc yêu cầu chờ xác nhận.

| Mã đối chiếu | Tác nhân | Nghiệp vụ | Bằng chứng và giới hạn |
|---|---|---|---|
| BE01 | K | Đổi người chăm sóc | [BookingController](../../src/main/java/com/carenest/booking/controller/BookingController.java#L255) nhận `change_caregiver`, kiểm tra chủ đơn và trạng thái, loại người cũ rồi mở lại đơn. Không thấy nút gửi action này trong trang lịch hoặc xác nhận đang dùng. |
| BE02 | K | Yêu cầu tìm lại ngay | BookingController nhận `rescan` từ chủ đơn. UC044 đã bao gồm việc tự quét lại. |
| BE03 | K | Ghi nhận tiền mặt dịch vụ sau ca | [PostPaymentController](../../src/main/java/com/carenest/payment/controller/PostPaymentController.java#L35) nhận `channel=CASH` cho đơn của người tạo hoặc trả tiền đang PENDING_FINAL_PAYMENT và UNPAID. SC22 dùng choose_payment, không thấy biểu mẫu gọi đường dẫn này. COD thiết bị có giao diện riêng. |
| BE04 | M | Bật hoặc tắt khả dụng của điều dưỡng | [ManagerShiftController](../../src/main/java/com/carenest/management/controller/ManagerShiftController.java#L44) có POST `toggle_available`. SC42 hiển thị và lọc khả dụng, chưa thấy biểu mẫu gọi thao tác này. Phân biệt với UC049 do C tự bật trực tuyến. |

Một số action khác là đường gọi tương đương. `confirm_caregiver` mở SC22, `claim` dùng cùng xử lý với `accept`, `settings` cập nhật cờ theo dõi, `update_services` cập nhật quan hệ dịch vụ. Chúng đã có mục tiêu tương ứng trong danh mục.
