# Đặc tả yêu cầu CareNest · AnTâmCare

**Bản đối chiếu mã nguồn ngày 18/12/2026** · Toàn bộ tài liệu ở dạng Markdown văn bản.

CareNest kết nối người cao tuổi và gia đình với điều dưỡng theo yêu cầu hoặc lịch hẹn. Gia đình có thể quản lý người phụ thuộc, theo dõi sức khỏe, đặt dịch vụ, mua thiết bị và tiếp nhận cảnh báo. Nhân sự vận hành điều phối ca, xử lý ngoại lệ và theo dõi chất lượng. Quản trị viên quản lý quyền truy cập và điểm thưởng.

## 1. Tài liệu để đưa vào SRS

| Phần | Nội dung |
|---|---|
| Tổng quan và ranh giới | Mục 2 và 3 bên dưới, gồm tác nhân và Context Diagram bằng chữ |
| Main Business Flow | Mục 4 gồm 32 tên luồng và mã UC liên quan |
| [Danh mục use case](01-use-case.md) | 121 mục với tác nhân, điều kiện, đầu vào, kết quả, ngoại lệ và bảng truy vết |
| [Screen list và giao diện backend](02-man-hinh.md) | 48 màn hình logic, đường dẫn, JSP, vai trò, UC và 45 servlet với 61 ánh xạ URL |
| [ERD và từ điển dữ liệu](03-erd.md) | 28 bảng, 315 cột, 55 quan hệ FK, bội số, khóa và các ràng buộc |
| [Quy tắc, trạng thái và giới hạn](04-quy-tac.md) | Điều kiện phân quyền, giá, thời gian, dữ liệu, yêu cầu phi chức năng quan sát được, khác biệt và tiêu chí kiểm tra |

**Cách chốt số liệu**  Bộ tài liệu dùng 121 mã để bao phủ cả xử lý tự động. Nếu chỉ đưa use case có tác nhân ngoài ranh giới phần mềm vào sơ đồ use case, có **114** mục, gồm 111 mục có người dùng và 3 mục do thiết bị hoặc cổng thanh toán khởi phát. Bảy xử lý nền còn lại có thể đặt trong phần quy tắc nghiệp vụ. Có **47 màn hình chức năng và một trang 403**. Không cộng thêm 4 thao tác chỉ thấy ở backend hay chức năng chỉ được nhắc trong README.

Các mã BF, UC, SC, E, R và BR do người phân tích đặt để tham chiếu giữa các phần. Một vài chú thích UC cũ trong mã dùng số khác. Cách đếm này là phương án phân rã nghiệp vụ cho SRS, không phải tổng số được khai báo sẵn trong dự án.

## 2. Phạm vi và thuật ngữ

**Ranh giới chọn để lập đặc tả**  Xét ứng dụng web cùng phần xử lý máy chủ, dữ liệu MySQL, lịch chạy nền và mã giao diện do dự án quản lý là một hệ thống. Xem đồng hồ vật lý và firmware là tác nhân thiết bị vì giao tiếp với ứng dụng qua HTTP. Mã firmware trong dự án được dùng để đối chiếu giao tiếp này.

| Thuật ngữ | Cách hiểu trong dự án |
|---|---|
| Khách hàng | Nhóm người cao tuổi và người thân. CUSTOMER không phải giá trị role trong Users. |
| Người nhận chăm sóc | Một CareRecipients, có thể là người cao tuổi tự quản, người đã chia sẻ hồ sơ hoặc người phụ thuộc không có tài khoản. |
| Người tạo, người trả, người nhận | Ba tư cách trên đơn. Biểu mẫu đặt hiện tại gán người tạo và người trả là tài khoản thao tác. Người nhận có thể khác. |
| Điều dưỡng | CAREGIVER, có tài khoản và hồ sơ chuyên môn. Hợp đồng lao động và hợp đồng cộng tác có quyền xem bệnh án khác nhau. |
| Đơn chăm sóc và ca | Cùng một bản ghi Bookings. Đặt ngay là INSTANT, đặt trước là SCHEDULED. Chợ đơn là danh sách lịch còn có thể nhận. |
| EVV | Xác minh việc đến và kết thúc ca bằng GPS hoặc mã theo đơn. Bắt đầu ca còn có xác nhận từ xa. |
| OTP | Mã xác thực tài khoản và mã EVV theo booking có phạm vi, nơi lưu và chính sách khác nhau. |
| SOS và telemetry | Cảnh báo cần kiểm tra và các mẫu chỉ số đồng hồ gửi về. Một mẫu đo không nhất thiết tạo cảnh báo hay một dòng MySQL. |
| Điểm thưởng | Đơn vị ưu đãi dùng để giảm giá hoặc ghi thưởng. Khoản hoàn tiền thực tế được xử lý riêng bên ngoài ứng dụng. |
| IPN | Thông báo kết quả thanh toán từ cổng tới máy chủ. Return là đường trình duyệt quay về. |

**Giới hạn phạm vi**  Không có bằng chứng về ứng dụng di động riêng, ví tiền nội bộ, tự chuyển hoàn tiền qua ngân hàng, hệ thống tự đặt xe cấp cứu, kết nối hồ sơ bệnh viện hay tự chuyển tiền công cho điều dưỡng. Màn hình báo cáo ghi nhận tiền công tính được. Nội dung hướng dẫn và dữ liệu ví dụ không tạo ra nghĩa vụ nghiệp vụ nếu chưa có mã thực hiện.

## 3. Context Diagram bằng văn bản

### 3.1. Tác nhân và ranh giới

```text
[G  Khách chưa đăng nhập]       <--> [P0 CareNest]
[E  Người cao tuổi]             <--> [P0 CareNest]
[F  Người thân / giám hộ]       <--> [P0 CareNest]
[C  Điều dưỡng]                 <--> [P0 CareNest]
[S  Nhân viên CSKH / điều phối] <--> [P0 CareNest]
[M  Quản lý]                    <--> [P0 CareNest]
[A  Quản trị viên]              <--> [P0 CareNest]

[P0 CareNest] <--> [X1 Đồng hồ ESP32]
[P0 CareNest] <--> [X2 VNPay Sandbox]
[P0 CareNest] <--> [X3 Máy chủ email SMTP]
[P0 CareNest] <--> [X4 Dịch vụ SMS TextBee]
[P0 CareNest] <--> [X5 OpenStreetMap và Nominatim]
[P0 CareNest] <--> [X6 Trình duyệt và dịch vụ hệ điều hành]
[P0 CareNest]  --> [X7 Google Maps qua liên kết mở ngoài]
```

Mọi ký hiệu P0 ở trên là cùng một tiến trình. G là trạng thái chưa đăng nhập. Sáu vai trò còn lại là giá trị lưu trong Users. Người phụ thuộc không có tài khoản là đối tượng được quản lý. Không tạo tác nhân đăng nhập riêng cho người phụ thuộc, người giao hàng hoặc ngân hàng xử lý thủ công.

### 3.2. Dữ liệu trao đổi với con người

| Tác nhân | Dữ liệu tác nhân gửi cho CareNest | Dữ liệu CareNest trả cho tác nhân |
|---|---|---|
| G · Khách chưa đăng nhập | Yêu cầu xem dịch vụ, đăng ký, thông tin đăng nhập, yêu cầu mã, OTP và mật khẩu mới | Trang giới thiệu, kết quả xác thực, lỗi và trang đích |
| E · ELDERLY | Hồ sơ bản thân, phản hồi chia sẻ, lịch thuốc, đơn dịch vụ, xác nhận EVV, đánh giá, đơn thiết bị, ngưỡng, SOS và phản hồi an toàn | Lời mời, lịch nhắc, ca và người được gán, mã EVV, kết quả thanh toán, báo cáo, điểm, số đo, cảnh báo |
| F · FAMILY | Số điện thoại mời, hồ sơ phụ thuộc, thông tin chăm sóc, đặt hộ, xác nhận ca, đánh giá, mua hàng, cấu hình giám sát và kết quả xác minh SOS | Tình trạng chia sẻ, hồ sơ trong quyền, lịch thuốc, kết quả đơn, báo cáo, điểm, số đo và SOS gia đình |
| C · CAREGIVER | Online, vị trí, nhận hoặc nhả ca, bằng chứng EVV, báo cáo, yêu cầu mở thanh toán | Lịch phù hợp, điểm hẹn, bệnh án được phép, trạng thái xác nhận, thanh toán và hoàn tất ca |
| S · STAFF | Chỉ định hoặc thay người, gỡ loại trừ, xử lý quá hạn, hoàn tiền, phản hồi đánh giá, xử lý SOS và xác nhận đơn thiết bị | Hàng đợi, ứng viên, tình trạng chậm, giao dịch cần đối soát, đánh giá, liên hệ SOS, tồn và tình trạng giao |
| M · MANAGER | Dữ liệu nhân sự, hợp đồng, tệp chứng chỉ, dịch vụ, lô thiết bị và bộ lọc báo cáo | Danh sách nhân sự, gói, tồn, ca, KPI, báo cáo và tệp CSV |
| A · ADMIN | Tiêu chí tra cứu, thông tin quản lý mới, liên hệ, trạng thái tài khoản và quy tắc điểm | Tài khoản trong phạm vi, thống kê khách, số dư, lịch sử và cấu hình chương trình |

Mọi vai trò đã đăng nhập có thể sử dụng hồ sơ cá nhân, mật khẩu, chế độ chữ lớn và đăng xuất. Quyền truy cập thông báo chung và việc hiển thị chuông theo vai trò được tách riêng tại SC11.

### 3.3. Dữ liệu trao đổi với thiết bị và hệ thống ngoài

| Biên | CareNest gửi ra | CareNest nhận về | Điểm tích hợp |
|---|---|---|---|
| X1 · Đồng hồ ESP32 | Kết quả tiếp nhận, ngưỡng, cờ cảnh báo và thông tin trạng thái | Mã thiết bị, nhịp tim, SpO2 và nút SOS. API còn nhận tọa độ tùy chọn | [Firmware](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L101), [IotTelemetryServlet](../../src/main/java/com/carenest/health/controller/IotTelemetryServlet.java) |
| X2 · VNPay Sandbox | Mã tham chiếu, giá trị VND quy đổi, thông tin đơn, hạn, URL quay lại và chữ ký | Kết quả Return hoặc IPN, mã giao dịch, tiền, mã phản hồi, trạng thái, chữ ký | [VnpayConfig](../../src/main/java/com/carenest/payment/service/VnpayConfig.java), [VnpayReturnController](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java) |
| X3 · SMTP, mặc định Gmail | Địa chỉ nhận và nội dung OTP đăng nhập hoặc khôi phục | Kết quả gửi hoặc lỗi kết nối, xác thực | [EmailUtil](../../src/main/java/com/carenest/common/util/EmailUtil.java) |
| X4 · TextBee | Điện thoại nhận và nội dung OTP qua SMS | Phản hồi yêu cầu gửi hoặc lỗi | [SmsUtil](../../src/main/java/com/carenest/common/util/SmsUtil.java) |
| X5 · OpenStreetMap, Nominatim | Yêu cầu ô bản đồ và truy vấn địa chỉ theo tọa độ | Dữ liệu bản đồ, địa chỉ | [carenest-map.js](../../src/main/webapp/assets/js/carenest-map.js) và [booking.jsp](../../src/main/webapp/WEB-INF/views/customer/booking.jsp) |
| X6 · Trình duyệt và hệ điều hành | Xin quyền GPS và thông báo, nội dung nhắc thuốc, yêu cầu in, mở liên kết điện thoại | Quyền cho phép hoặc từ chối, tọa độ hay lỗi, thao tác chọn tệp | Geolocation, Notification, in, chọn tệp, tel |
| X7 · Google Maps | Liên kết chứa tọa độ khi người dùng chọn mở bản đồ ngoài | Không thấy nhận kết quả điều hướng về ứng dụng | Liên kết trên giao diện |

MySQL, bộ nhớ đệm, bộ lập lịch, PDFBox và các lớp Java thuộc P0. Thư viện bản đồ, biểu đồ, nhận dạng chữ và các CDN là phụ thuộc kỹ thuật. Giao diện chuyển khoản thủ công chỉ trình bày thông tin nhận tiền và nhận xác nhận của người dùng hoặc nhân viên. Liên kết gọi điện không tự tạo bản ghi SOS.

## 4. Main Business Flow

Danh sách chỉ ghi tên luồng và các UC liên quan. Dấu gạch nối giữa hai mã biểu thị toàn bộ dải liên tiếp, kể cả hai đầu. Các mã là tập chức năng có thể tham gia, bao gồm nhánh tùy chọn và ngoại lệ. Thứ tự mã không biểu thị thứ tự thực hiện.

| Mã | Tên luồng nghiệp vụ | Use case liên quan |
|---|---|---|
| BF01 | Tiếp cận dịch vụ và đăng ký khách hàng | UC001, UC002, UC007 |
| BF02 | Đăng nhập, khôi phục quyền truy cập và đăng xuất | UC003–UC007 |
| BF03 | Quản lý hồ sơ tài khoản và chế độ chữ lớn | UC008–UC011, UC021, UC116 |
| BF04 | Tiếp nhận và quản lý thông báo | UC012, UC013 |
| BF05 | Thiết lập và thu hồi liên kết gia đình | UC014–UC017, UC021 |
| BF06 | Quản lý người phụ thuộc | UC018–UC022 |
| BF07 | Lập và cập nhật hồ sơ sức khỏe từ phiếu khám | UC011, UC021–UC024, UC027 |
| BF08 | Quản lý lịch thuốc và ghi nhận dùng thuốc | UC021, UC025–UC028 |
| BF09 | Kết nối đồng hồ và theo dõi sinh hiệu | UC029–UC032 |
| BF10 | Cảnh báo tự động từ đồng hồ | UC012, UC031–UC033, UC035–UC040 |
| BF11 | Phát SOS chủ động và xử lý theo cấp | UC012, UC031, UC034–UC040 |
| BF12 | Đặt chăm sóc ngay cho bản thân hoặc người thân | UC041, UC042, UC044–UC046, UC048, UC060–UC063, UC116, UC117 |
| BF13 | Đặt trước và nhận lịch chăm sóc | UC041, UC043–UC046, UC048, UC051, UC052, UC060–UC063, UC116, UC117 |
| BF14 | Điều dưỡng nhận việc và quản lý lịch cá nhân | UC044, UC049–UC053 |
| BF15 | Xác minh đến nơi và truy cập bệnh án theo ca | UC046, UC051, UC054–UC057 |
| BF16 | Báo cáo sau ca và xác minh kết thúc ca | UC046, UC058–UC062, UC066, UC118 |
| BF17 | Thanh toán dịch vụ trả trước hoặc trả sau | UC046, UC060–UC063, UC116–UC118 |
| BF18 | Hủy lịch và hoàn tiền dịch vụ | UC047, UC048, UC062, UC064, UC065, UC076, UC077, UC119 |
| BF19 | Thay người và khôi phục lịch gặp sự cố | UC044, UC053, UC071–UC075, UC079, UC119 |
| BF20 | Điều phối ngoại lệ và xử lý ca quá hạn | UC061, UC062, UC064, UC065, UC071, UC076–UC079, UC118, UC119 |
| BF21 | Đánh giá chất lượng và phản hồi sau ca | UC066–UC070 |
| BF22 | Nhập và kiểm tra kho thiết bị | UC080–UC082 |
| BF23 | Đặt mua và thanh toán thiết bị | UC082–UC086, UC116, UC117 |
| BF24 | Xác nhận, đối soát và giao thiết bị | UC084–UC086, UC089, UC090, UC092–UC094, UC118 |
| BF25 | Hủy, từ chối và hoàn tiền thiết bị | UC084, UC087–UC089, UC091, UC095, UC119 |
| BF26 | Quản lý điều dưỡng, chứng chỉ và phạm vi dịch vụ | UC096–UC100 |
| BF27 | Quản lý nhân viên chăm sóc khách hàng | UC102–UC104 |
| BF28 | Quản lý danh mục và gói dịch vụ | UC105–UC108 |
| BF29 | Giám sát ca và lập báo cáo vận hành | UC109–UC111 |
| BF30 | Quản trị truy cập và tài khoản quản lý | UC112–UC115 |
| BF31 | Tích, đổi và hoàn điểm trên hai loại đơn | UC116–UC119 |
| BF32 | Quản trị và đối soát chương trình điểm | UC120–UC122 |

Tra từng mã tại [danh mục use case](01-use-case.md). Bảng đối chiếu trong từng nhóm cho phép tra ngược từ UC sang BF, SC và bảng dữ liệu.

## 5. Nguồn và mức độ xác minh

- Mốc Git `ac098e2` và trạng thái thư mục làm việc ngày 18/12/2026, bao gồm các thay đổi cục bộ sẵn có trong `manager/accounts.jsp` và `manager/fragments/manager-toast.jspf`.
- Đã rà soát [backend](../../src/main/java/com/carenest/), [frontend](../../src/main/webapp/), [cấu hình build](../../pom.xml), [web.xml](../../src/main/webapp/WEB-INF/web.xml), cấu hình mẫu, [SQL](../../database/), [firmware](../../iot/AnTamCare_Watch/) và [README dự án](../../README.md). Phạm vi mã gồm 145 tệp Java, 35 JSP, 13 JSPF, 5 tag, 5 JavaScript, 3 CSS, 3 SQL và 1 chương trình đồng hồ. Không tính bản sao biên dịch trong target.
- Ưu tiên đối chiếu điều khiển giao diện, servlet, service, DAO và SQL. Cấu trúc lấy từ [schema.sql](../../database/schema.sql) cùng các ALTER đang có hiệu lực. [seed1.sql](../../database/seed1.sql) và [data.sql](../../database/data.sql) cung cấp tình huống mẫu. Không lấy tài khoản mẫu, khóa hoặc thông tin kết nối làm dữ liệu yêu cầu.
- Đây là phân tích tĩnh của mã trong dự án. Chưa đối chiếu MySQL đang chạy, chưa chạy thử Tomcat, thanh toán, gửi OTP hoặc thiết bị thật. [Các điểm cần chốt](04-quy-tac.md) phân biệt hành vi thấy trong mã với đề xuất cần chủ dự án xác nhận.
