# CareNest · Nghiệp vụ và đường đi trong mã nguồn

**Bắt đầu bằng một đơn mua hai đồng hồ.** Khi khách đặt thành công, số máy có sẵn giảm hai chiếc dù Staff chưa xác nhận. Sau khi thu tiền, hai máy vẫn đang được giữ. Chỉ khi Staff xác nhận giao đủ, hệ thống mới ghi nhận bán máy và cộng điểm. [Theo dõi đơn này qua từng lần bấm](01-thiet-bi.md#vi-du).

| Người thao tác | Muốn biết điều gì | Phần phân tích | Mã trong SRS |
|---|---|---|---|
| Manager | Nhập máy, sinh mã, tìm và đếm tồn, chọn giá bán | [Kho thiết bị](01-thiet-bi.md#kho) | BF22 |
| Family, Elderly | Chọn người nhận, dùng điểm, tạo đơn, xem đơn của mình | [Đặt mua](01-thiet-bi.md#dat-mua) | BF23 |
| Staff, khách, VNPAY | Xác nhận, thu COD, trả online, đối soát, giao đủ | [Xử lý đơn và thanh toán](01-thiet-bi.md#thu-tien) | BF23–24 |
| Khách, Staff, tác vụ nền | Hủy, từ chối, hết hạn, nhả kho, hoàn điểm và tiền | [Kết thúc đơn chưa giao](01-thiet-bi.md#huy) | BF25 |
| Manager | Tìm, tạo, sửa, đổi mật khẩu, khóa và mở lại Staff | [Nhân sự Staff](02-tai-khoan.md#staff) | BF27 |
| Admin | Đăng nhập, tạo Manager, sửa liên hệ và đổi trạng thái năm nhóm tài khoản | [Quản trị tài khoản](02-tai-khoan.md#admin) | BF30 |
| Khách, điều dưỡng, Staff | Dùng, tích, hoàn điểm và khôi phục đơn dịch vụ | [Điểm trên hai loại đơn](03-diem-thuong.md#doi-diem) | BF31 |
| Admin | Tra lịch sử, đối soát số dư, thay đổi chính sách | [Quản trị điểm](03-diem-thuong.md#quan-tri) | BF32 |

## Đọc code từ một thao tác

1. **Xác định yêu cầu.** Trong JSP, xem `href` hoặc `<form action=... method=...>`. Trong form, trường `name="action"` chọn nghiệp vụ. Ví dụ [device-order-card.jspf · L39](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L39) gửi tới URL theo vai trò, còn nút [Xác nhận đơn · L47](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L47) gửi giá trị `confirm`.
2. **Tìm nơi nhận.** [web.xml · L6](../../src/main/webapp/WEB-INF/web.xml#L6) khai báo trang chào và cấu hình phiên. Các URL nghiệp vụ được gắn bằng `@WebServlet`, ví dụ [DeviceOrderController · L18](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L18). [AuthFilter.ROLE_PREFIX_RULES · L37](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L37) kiểm tra nhóm quyền trước khi servlet xử lý yêu cầu được bảo vệ.
3. **Tìm điều kiện và kết quả.** Với `confirm`, [doPost() · L205](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L205) đọc ID → [DeviceOrderService.transition() · L169](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L169) kiểm tra quyền → [DeviceOrderDAO.transition() · L309](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L309) kiểm tra đơn và máy rồi chạy `UPDATE`. Các truy vấn nằm cả trong DAO và trong một số service như [LoyaltyService.checkout() · L81](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L81).
4. **Theo dõi yêu cầu kế tiếp.** `forward` chuyển nội bộ trong cùng yêu cầu. `sendRedirect` trả địa chỉ để trình duyệt gọi lại. Khách đặt hàng, Staff xác nhận và VNPAY trả kết quả là các yêu cầu riêng, cùng tra lại một ID đơn trong MySQL. Tác vụ nền có thể thay đổi đơn khi không ai mở trang.

## Tìm đúng dữ liệu khi kiểm tra kết quả

| Câu hỏi | Vị trí trong MySQL | Cách đọc |
|---|---|---|
| Còn máy nào bán được? | [Devices · L683](../../database/schema.sql#L683) | Một dòng mỗi máy. Chỉ `AVAILABLE` được chọn để bán. |
| Khách đã trả tiền và đã nhận máy chưa? | [DeviceOrders · L710](../../database/schema.sql#L710) | Đọc riêng `payment_status`, `order_status` và `transfer_reported_at`. |
| Đơn gồm những máy nào? | [DeviceOrderItems · L786](../../database/schema.sql#L786) | Tra theo `device_order_id` rồi nối `Devices`. Kiểm tra cả trạng thái đơn vì liên kết vẫn còn sau hủy. |
| Ai có quyền truy cập? | [Users · L52](../../database/schema.sql#L52) | `role`, `status` và `is_blocked` cùng quyết định quyền. |
| Điểm thuộc về ai và thay đổi vì đâu? | [Users và hai loại đơn · L835](../../database/schema.sql#L835), [LoyaltyTransactions · L860](../../database/schema.sql#L860) | So số dư hiện tại với biến động theo `booking_id` hoặc `device_order_id` và chu kỳ. |
| Tiền dịch vụ nằm ở đâu? | [Bookings · L351](../../database/schema.sql#L351), [Payments · L443](../../database/schema.sql#L443) | Một booking có thể có nhiều lần thử trả. Thanh toán thiết bị được ghi trực tiếp vào `DeviceOrders`. |

## Bốn tình huống cần chốt khi hoàn thiện nghiệp vụ

Xem [đánh giá riêng luồng mua thiết bị](04-danh-gia-mua-thiet-bi.md) để biết kết quả 18 kiểm tra ngoại tuyến, những điểm cần sửa trước khi thu tiền thật và các chức năng cần thêm nếu có vận chuyển hoặc ghép đồng hồ sau khi giao.

Các đề xuất ở cột cuối là tiêu chí kiểm tra cho lần hoàn thiện tiếp theo. Hai cột đầu mô tả những gì có thể xảy ra theo mã hiện tại.

| Tình huống | Nơi xử lý hiện tại | Kết quả nên kiểm tra |
|---|---|---|
| Tiền mua máy đến sau khi đơn đã hủy | [onlinePaymentStatus() · L249](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L249) ghi cần hoàn, nhưng [payDevice() · L110](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L110) có thể trả kết quả thành công cho trang quay về. | Trang kết quả và thẻ đơn cùng thông báo cần hoàn tiền. Máy đã trả về kho không bị giữ lại. |
| Đổi cách trả khi booking còn một giao dịch VNPAY đang chờ | [PaymentDAO · L49](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L49) ghi `CANCELLED` trong khi [ràng buộc Payments · L899](../../database/schema.sql#L899) chưa liệt kê trạng thái này. | Java và DB dùng cùng bộ trạng thái. Lần chờ cũ được kết thúc trước khi mở cách trả mới. |
| Khách báo chuyển khoản thủ công rồi chưa được xử lý | [Quét hết hạn · L258](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L258) bỏ qua đơn có dấu báo chuyển. [Gỡ báo chuyển · L304](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L304) cần Staff xác nhận đơn trước. | Có người theo dõi các đơn chờ đối soát. Chốt thời hạn nhắc Staff để tránh giữ máy vô thời hạn. |
| Nhập số điện thoại của nhân sự | [Form · L22](../../src/main/webapp/WEB-INF/tags/manager/employee-fields.tag#L22) giới hạn 10 chữ số. [Java · L27](../../src/main/java/com/carenest/auth/service/OtpDeliveryService.java#L27) nhận 10 hoặc 11 chữ số sau chuẩn hóa và ràng buộc chữ số thứ hai. | Dùng cùng tập số hợp lệ ở cả hai lớp khi tạo Staff hoặc Manager. |

## Căn cứ và phạm vi

Đối chiếu mã nguồn tại `27e1df2` trên nhánh `feature/device-purchase` với lịch sử đóng góp trong Git, [tài liệu đọc code hiện có](../../readme.nd) và [danh mục luồng của SRS](../srs/README.md#L120). Các mã UC đi theo [bảng use case](../srs/01-use-case.md#L296). Các phần dùng chung như đăng nhập, điều phối, kết ca và thanh toán được trình bày ở đoạn liên quan đến các nghiệp vụ trên. Các mục tích hợp mô tả đường đi của dữ liệu qua phần dùng chung của nhóm. Màn hình cấu hình điểm nằm tại [/admin/loyalty · L14](../../src/main/java/com/carenest/loyalty/controller/AdminLoyaltyController.java#L14). [ManagerViewController · L15](../../src/main/java/com/carenest/management/controller/ManagerViewController.java#L15) hiện chỉ ánh xạ danh mục và nhân sự, nên tài liệu không tính màn quản lý quy tắc cũ `/manager/rules` là chức năng đang hoạt động.

Tài liệu phản ánh logic tĩnh của phiên bản trên. Các ví dụ là tình huống giả định để kiểm tra, chưa chạy trên Tomcat, MySQL hay VNPAY. Giá trị mặc định trong SQL có thể khác cấu hình môi trường đang dùng. URL tính từ gốc ứng dụng. Nếu chạy dưới `/CareNest`, hãy ghép tiền tố này vào đầu URL. Mỗi liên kết mã nguồn có số dòng để mở trực tiếp hoặc tìm bằng Ctrl+G trong VS Code.
