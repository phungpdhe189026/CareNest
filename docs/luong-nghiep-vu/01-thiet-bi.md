# 01 · Từ nhập kho đến giao hoặc hủy đơn thiết bị

[Mục lục](README.md) · [Kho](#kho) · [Đặt mua](#dat-mua) · [Thanh toán và giao](#thu-tien) · [Hủy và hoàn](#huy) · [Ca kiểm tra](#kiem-tra) · [Đánh giá và chức năng còn thiếu](04-danh-gia-mua-thiet-bi.md)

<a id="vi-du"></a>

## Một đơn mua hai máy đi qua những trạng thái nào?

Giả sử kho còn 3 máy cùng loại và giá 500.000 đ/chiếc. Khách có 250 điểm, chọn dùng điểm và trả tiền mặt. Theo [cấu hình mặc định](03-diem-thuong.md#cong-thuc), khách được giảm 50.000 đ, còn phải trả 950.000 đ. Hệ thống tính trước 95 điểm thưởng.

| Thao tác vừa xong | Đơn hàng | Thanh toán | Máy có sẵn / đang giữ / đã bán | Số dư điểm |
|---|---|---|---|---|
| Xem sản phẩm | Chưa có đơn | — | 3 / 0 / 0 | 250 |
| Khách đặt hai máy | `PENDING` | `UNPAID` | 1 / 2 / 0 | 0 |
| Staff xác nhận | `CONFIRMED` | `UNPAID` | 1 / 2 / 0 | 0 |
| Staff thu đủ 950.000 đ | `CONFIRMED` | `PAID` | 1 / 2 / 0 | 0 |
| Staff ghi nhận giao đủ | `DELIVERED` | `PAID` | 1 / 0 / 2 | 95 |

**Nếu rẽ sang hủy sau khi thu tiền**, Staff hủy trước lúc giao. Kho trở lại 3 / 0 / 0, khách nhận lại 250 điểm đã dùng và đơn mang `CANCELLED + REFUND_REQUIRED`. Sau khi hoàn 950.000 đ bên ngoài hệ thống, Staff ghi nhận `REFUNDED_EXTERNAL`. Khách không nhận 95 điểm dự kiến.

**Trong code** · Đặt điểm dừng tại [DeviceOrderDAO.createOrder() · L191](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L191) để xem `id` và `stock`, rồi tại [transition() · L290](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L290) để theo dõi từng `action`. [LoyaltyService.settle() · L146](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L146) quyết định cộng hoặc hoàn điểm theo trạng thái sau khi cập nhật.

<a id="kho"></a>

## 1. Manager quản lý kho

### 1.1. Tra cứu và xem chi tiết máy · UC080

Manager cần biết còn bao nhiêu máy có thể bán, bao nhiêu máy đang được giữ cho các đơn và đã bán bao nhiêu. Có thể tìm theo mã, tên hoặc model, lọc trạng thái rồi mở chi tiết một máy. Các ô thống kê tính trên toàn kho. Số kết quả và phân trang tính theo bộ lọc. Trang kho chỉ có tra cứu và nhập hàng.

**Trong code**

1. [devices.jsp · bộ lọc · L62](../../src/main/webapp/WEB-INF/views/device/devices.jsp#L62) gửi `GET /manager/devices?q=...&status=...&page=...`. [Liên kết chi tiết · L117](../../src/main/webapp/WEB-INF/views/device/devices.jsp#L117) bổ sung `viewId`.
2. [DeviceInventoryController.doGet() · L24](../../src/main/java/com/carenest/device/controller/DeviceInventoryController.java#L24) yêu cầu `MANAGER`, trả 403 nếu cố mở `tab=orders`. [prepareInventory() · L45](../../src/main/java/com/carenest/device/controller/DeviceInventoryController.java#L45) đọc bộ lọc → [DeviceOrderService.getInventory() · L34](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L34) kiểm tra lại quyền.
3. [DeviceOrderDAO.getInventory() · L49](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L49) đếm `total`, `available`, `reserved_count`, `sold` và `matched`. Truy vấn lấy danh sách theo ngày nhập rồi ID, 20 máy/trang theo [Pagination.PAGE_SIZE · L5](../../src/main/java/com/carenest/common/util/Pagination.java#L5). Máy được chọn cũng phải khớp bộ lọc. [Hộp chi tiết · L191](../../src/main/webapp/WEB-INF/views/device/devices.jsp#L191) đọc `selectedRow`.

### 1.2. Nhập một lô và cấp mã riêng cho từng máy · UC081

Khi kho trống, Manager thiết lập tên thiết bị, model và giá bán. Tên và model bắt buộc, tối đa 100 ký tự mỗi trường. Giá phải lớn hơn 0, tối đa 9.999.999.999,99 đ và có tối đa 2 chữ số thập phân.

Từ lần sau, Manager chỉ nhập số lượng (1–1.000 máy), ngày nhập (không sau hôm nay) và ghi chú tùy chọn (tối đa 2.000 ký tự). Form hiển thị thông tin cố định của máy có `device_id` nhỏ nhất, kể cả máy đã bán hoặc tạo từ dữ liệu mẫu. Nhập lùi ngày không đổi thông tin này. Nếu kho cũ có nhiều giá, các máy đã lưu giữ giá cũ.

**Trong code**

1. [Form nhập kho](../../src/main/webapp/WEB-INF/views/device/devices.jsp#L138) gửi `POST /manager/devices` với `action=import`, `csrfToken`, số lượng, ngày nhập và ghi chú. Form cũng gửi tên, model và giá bán. Từ lần nhập thứ hai, ba ô này chỉ cho phép đọc và máy chủ đối chiếu giá trị với dữ liệu đã lưu.
2. [DeviceInventoryController.doPost() · L84](../../src/main/java/com/carenest/device/controller/DeviceInventoryController.java#L84) kiểm tra vai trò, hành động và token → [DeviceOrderService.importDevices() · L188](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L188) kiểm tra từng trường. Lỗi nhập liệu đưa Manager về form kèm lý do.
3. [DeviceOrderDAO.importDevices() · L112](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L112) lấy khóa MySQL `carenest_device_import` tối đa 5 giây. Sau khi có khóa, DAO đọc lại tên, model và giá bán. Nếu một Manager khác vừa khởi tạo kho với thông tin khác, hệ thống yêu cầu kiểm tra lại và chưa ghi lô này. DAO tìm số lớn nhất trong các mã dạng `DEV` kèm số. [insertDevices() · L152](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L152) sinh mã liên tiếp như `DEV00001`, `DEV00002`, ghi hàng loạt với `created_by` là ID Manager. [Devices · L683](../../database/schema.sql#L683) đặt mặc định `AVAILABLE` và yêu cầu mã duy nhất.
4. Ghi đủ lô mới `commit`. Nếu lỗi, DAO `rollback` rồi nhả khóa trong `finally`. [Controller sau khi lưu · L101](../../src/main/java/com/carenest/device/controller/DeviceInventoryController.java#L101) chuyển về danh sách và giữ bộ lọc.

<a id="dat-mua"></a>

## 2. Khách đặt mua và hệ thống giữ máy

### 2.1. Chọn lô bán và tạo báo giá · UC082

`FAMILY` và `ELDERLY` thấy một sản phẩm tại một thời điểm. Hệ thống ưu tiên máy có sẵn nhập sớm nhất. Tồn dùng để đặt là số máy có cùng tên, model, giá và trạng thái của máy đó. Với dữ liệu cũ có nhiều giá, nếu còn 2 máy giá 500.000 đ và 5 máy giá 550.000 đ, trang có thể chỉ cho mua 2 dù Staff thấy 7 máy có sẵn. Khi hết hàng, trang ẩn phần đặt mua.

**Trong code**

1. [Menu mua thiết bị · L44](../../src/main/webapp/WEB-INF/jspf/navbar.jspf#L44) → `GET /customer/devices` → [DeviceOrderController.doGet() · L23](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L23) → [renderPage() · L72](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L72) nạp điểm, sản phẩm và địa chỉ. [authorize() · L234](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L234) phân biệt URL của khách và Staff.
2. [DeviceOrderDAO.getProduct()](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L39) đếm số máy cùng lô rồi ưu tiên `AVAILABLE`, `import_date`, `device_id`. Khi mở form, [quote()](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L113) tạo `checkoutToken` ngẫu nhiên và lưu báo giá trong phiên của khách. [remember()](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L97) giữ tối đa 16 báo giá gần nhất cho mỗi khách.
3. [device-orders.jsp · L53](../../src/main/webapp/WEB-INF/views/device/device-orders.jsp#L53) chọn một trong ba phần hiển thị. Mặc định là [mua máy · L16](../../src/main/webapp/WEB-INF/views/device/device-checkout.jspf#L16), `?tab=orders` hiện [thẻ đơn](#danh-sach), `?pay=ID` mở [thanh toán tiếp](#tra-tiep). [checkoutReady() · L15](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L15) kiểm tra bảng chi tiết và hai cột `quantity`, `transfer_reported_at`. Nếu thiếu, trang báo tạm ngưng và máy chủ cũng chặn cập nhật.

### 2.2. Chọn số lượng, người nhận, thanh toán và điểm · UC083, UC117

Khách mua từ 1 đến 10 máy mỗi đơn, trong giới hạn lô đang bán. Có thể tự nhận hoặc nhập thông tin người thân. Người nhận khác người mua vẫn dùng số dư của tài khoản mua. Địa chỉ gợi ý chỉ được tìm cho `ELDERLY` có hồ sơ chưa bị chặn. Hai phương thức lưu trong DB là `COD` và `BANK_TRANSFER`. VNPAY đi qua nhánh thứ hai.

**Trong code**

1. [Số lượng · L29](../../src/main/webapp/WEB-INF/views/device/device-checkout.jspf#L29), [người nhận · L51](../../src/main/webapp/WEB-INF/views/device/device-checkout.jspf#L51) và [phương thức · L82](../../src/main/webapp/WEB-INF/views/device/device-checkout.jspf#L82) nằm trong cùng form. [defaultAddress() · L72](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L72) gọi [truy vấn CareRecipients · L28](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L28) cho người cao tuổi. [device-orders.js · L81](../../src/main/webapp/assets/js/device-orders.js#L81) giữ tạm nội dung riêng khi chuyển người nhận. Java chỉ lưu tên, điện thoại, địa chỉ và ghi chú của người nhận.
2. [update() · L40](../../src/main/webapp/assets/js/device-orders.js#L40) tính giá nhân số lượng và gọi [window.updateLoyalty() · L7](../../src/main/webapp/assets/js/loyalty.js#L7) để cập nhật số tiền dự kiến. Đến đây kho và điểm chưa thay đổi.
3. [Form Đặt hàng · L6](../../src/main/webapp/WEB-INF/views/device/device-checkout.jspf#L6) gửi `POST /customer/devices`, `action=create`, `checkoutToken`, `csrfToken`, `quantity`, `receiverName`, `receiverPhone`, `deliveryAddress`, `note`, `paymentMethod` và lựa chọn điểm. [doPost() · L180](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L180) kiểm tra danh sách hành động theo vai trò, token và cấu trúc DB. [Nhánh create · L207](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L207) tìm báo giá theo `checkoutToken` trong session và gọi [LoyaltyView.choice() · L55](../../src/main/java/com/carenest/loyalty/controller/LoyaltyView.java#L55).
4. [DeviceOrderService.createOrder() · L125](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L125) kiểm tra họ tên 1–100, điện thoại Việt Nam tối đa 20 ký tự, địa chỉ 1–255, ghi chú tối đa 2.000, số nguyên dương, giới hạn 10, phương thức và tồn trong báo giá. [Khối xử lý lỗi · L243](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L243) trả lỗi theo trường hoặc báo phiên đặt đã hết hạn.

### 2.3. Chống đặt trùng, chốt giá, trừ điểm và giữ đủ máy · UC083

Hai khách có thể cùng nhìn thấy chiếc cuối. Máy chỉ thuộc về đơn đặt thành công trước. Mỗi form có một token riêng. Khi khách gửi lại cùng form trong lúc báo giá còn trong phiên, hệ thống trả về đơn đã tạo. Khi báo giá hết hiệu lực, khách cần mở lại trang đặt hàng.

**Trong code**

1. [DeviceOrderService.createOrder()](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L167) xử lý lần lượt các yêu cầu dùng cùng một báo giá. Sau khi giao dịch thành công, service lưu ID đơn vào đối tượng `Checkout` trong phiên. Lần gửi tiếp theo trả về `OrderCreation(id, false)` và bỏ qua bước tạo đơn.
2. [DeviceOrderDAO.createOrder()](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L174) khóa dòng `Users` của người mua và chọn đủ máy `AVAILABLE` đúng báo giá theo ngày nhập và ID. DAO tính tổng tiền từ giá trong kho và số lượng. Nếu không đủ máy, giao dịch dừng.
3. Vì [order_code](../../database/schema.sql#L712) bắt buộc và duy nhất, DAO chèn đơn với mã tạm `TMP-` ghép với token. MySQL cấp `device_order_id` tự tăng. DAO lấy ID qua `getGeneratedKeys()` rồi [tạo mã chính thức](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L210) bằng `String.format(Locale.ROOT, "DO%06d", id)`. ID 15 cho mã `DO000015`. Khi ID có hơn 6 chữ số, mã giữ đủ các chữ số. Đơn cũ giữ nguyên mã.
4. Trong cùng giao dịch, [LoyaltyService.checkout()](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L104) tính lại giá sau giảm và ghi điểm. [reserve()](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L223) ghi từng cặp đơn–máy vào `DeviceOrderItems` rồi chuyển máy sang `RESERVED`. Nếu một bước thất bại, DAO hoàn tác toàn bộ giao dịch.
5. [Sau khi DAO trả về · L213](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L213) đọc lại đơn của khách. Đơn mới còn đủ điều kiện trả online chuyển tới VNPAY. COD, đơn đã trả hết bằng điểm hoặc bản gửi lặp quay lại `?tab=orders&notice=...`. [historyRedirect() · L153](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L153) tạo mã thông báo riêng để các tab không lấy nhầm thông báo của nhau.

<a id="danh-sach"></a>

### 2.4. Xem đơn và các máy cần giao · UC084, UC089

Khách xem lịch sử của mình. Staff xem đơn của mọi khách, người nhận, số tiền, thời điểm thanh toán, mã từng máy và tổng máy còn bán được. Thứ tự hiển thị là đơn mới nhất trước.

**Trong code** · `GET /customer/devices?tab=orders` hoặc `GET /staff/devices` → [renderPage() · L58](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L58) → [getOrders() · L45](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L45) → [DeviceOrderDAO.getOrders() · L83](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L83). Với khách, SQL có `WHERE o.customer_id = ?`. Với Staff, service truyền `null` và DAO ghép `DeviceOrderItems` với `Devices` bằng `GROUP_CONCAT` khi đã có bảng chi tiết. [Thẻ đơn · L28](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L28) chỉ in danh sách mã máy cho Staff. Khi truy cập từng đơn, [getCustomerOrder() · L53](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L53) kiểm tra lại chủ đơn.

<a id="thu-tien"></a>

## 3. Staff xử lý đơn, thu tiền và giao hàng

Mỗi nút trên thẻ gửi một `POST /staff/devices` riêng với `id`, `action` và `csrfToken`. [Controller · L161](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L161) giới hạn hành động. [Service · L169](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L169) còn bắt buộc `acknowledged=yes` khi thu COD, xác nhận chuyển khoản, ghi nhận giao đủ hoặc hoàn tiền. [DAO.transition() · L267](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L267) khóa dòng đơn, đọc lại trạng thái và kiểm tra chủ đơn nếu người thao tác là khách. [Cuối giao dịch · L363](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L363) xử lý điểm rồi mới lưu.

### 3.1. Xác nhận có đủ máy · UC090

Staff xác nhận đơn đang `PENDING`, kể cả khi khách đã trả qua VNPAY. Phải có đủ máy đúng trạng thái giữ. Xác nhận đơn chỉ chuyển sang `CONFIRMED`. Tiền và tình trạng máy giữ nguyên với đơn tạo theo luồng mới.

**Trong code** · [Xác nhận đơn · L47](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L47) → `action=confirm` → [DeviceOrderDAO.transition() · confirm · L309](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L309). SQL khóa các máy trong đơn, so số dòng với `quantity` và yêu cầu từng máy là `RESERVED`. DAO lưu `staff_id` và ID máy đầu tiên vào `DeviceOrders.device_id`. Danh sách đầy đủ vẫn ở `DeviceOrderItems`. Đơn cũ một máy chưa có dòng chi tiết được tìm và giữ máy khi xác nhận. Thiếu máy thì báo lỗi và giữ nguyên đơn.

### 3.2. Thu tiền mặt khi giao · UC093

Staff chỉ ghi nhận đã thu đủ tiền cho đơn `COD + CONFIRMED + UNPAID`. Sau khi thu, đơn vẫn cần thao tác giao đủ. Với đơn được giảm hết tiền, hệ thống đã ghi `PAID` và bỏ qua lần thu.

**Trong code** · [Ô xác nhận và nút thu tiền · L55](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L55) → `action=receive_cod` → [kiểm tra acknowledged · L172](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L172) → [receive_cod · L329](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L329). DAO ghi `payment_status='PAID'`, `paid_at` và `staff_id`. [Nhánh tổng tiền bằng 0 · L119](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L119) ghi đã trả ngay khi tạo đơn thiết bị nếu điểm bù toàn bộ giá.

### 3.3. Thanh toán qua VNPAY và nhận kết quả · UC085

Khách có thể trả trước khi Staff xác nhận. Đơn phải thuộc khách, là `BANK_TRANSFER`, còn `UNPAID`, đang `PENDING` hoặc `CONFIRMED`, chưa báo chuyển thủ công và còn hạn nếu đã có hạn. Việc mở cổng thanh toán chưa chứng minh đã thu được tiền.

**Trong code**

1. `GET /payment/vnpay/create?type=DEVICE&id=...` → [VnpayCreateController.doGet() · L32](../../src/main/java/com/carenest/payment/controller/VnpayCreateController.java#L32) kiểm tra loại và ID → [deviceCheckout() · L74](../../src/main/java/com/carenest/payment/controller/VnpayCreateController.java#L74) đọc đơn đúng chủ, gọi [canPayOnline() · L60](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L60). Đơn người khác trả 404. Đơn không còn đủ điều kiện quay về lịch sử.
2. [deviceReference() · L99](../../src/main/java/com/carenest/payment/service/VnpayConfig.java#L99) tạo mã tham chiếu `DEV...` gắn với ID, mã đơn và số tiền. [paymentUrl() · L78](../../src/main/java/com/carenest/payment/service/VnpayConfig.java#L78) tạo URL thanh toán, đưa số tiền về đơn vị nhân 100 và giới hạn thời gian theo mốc sớm hơn giữa hạn đơn và 15 phút từ hiện tại. Nhánh thiết bị ghi kết quả trên `DeviceOrders`. Nhánh [booking](03-diem-thuong.md#booking) tạo thêm bản ghi `Payments`.
3. Trình duyệt quay về `/payment/vnpay/return` hoặc cổng gửi thông báo máy chủ tại `/payment/vnpay/ipn`. [VnpayReturnController.doGet() · L50](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L50) gọi [verifyCallback() · L124](../../src/main/java/com/carenest/payment/service/VnpayConfig.java#L124) kiểm tra chữ ký, mã đơn vị và hai mã kết quả. [payDevice() · L95](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L95) so mã tham chiếu, phương thức và số tiền thực tế của đơn. Kết quả thất bại hoặc không khớp không ghi `PAID`.
4. [recordOnlinePayment() · L223](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L223) khóa đơn, kiểm tra lại số tiền. [onlinePaymentStatus() · L249](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L249) giữ nguyên trạng thái đã ghi nhận trước đó, tránh ghi lặp khi cả Return và IPN cùng tới. Nếu đơn còn mở và chưa trả, DAO ghi `PAID`, lưu `paid_at` và xóa dấu báo chuyển. Nếu đã hủy hoặc bị từ chối, DAO ghi `REFUND_REQUIRED`. IPN nhận JSON, trình duyệt về lịch sử.

**Trường hợp phải đối soát.** Kiểm tra hạn diễn ra khi mở cổng và khi quét hết hạn. Hàm nhận tiền thiết bị xét trạng thái hiện tại, không so lại với hạn. Nếu quá hạn nhưng tác vụ hủy chưa chạy, đơn còn mở vẫn có thể thành `PAID`. Nếu đã hủy, [payDevice() · L110](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L110) vẫn trả `Result.PAID` khi DAO vừa ghi mới `REFUND_REQUIRED`. [Redirect · L77](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L77) có thể mang `payment=success`. Khi đó cần đọc [hai nhãn trên thẻ đơn · L16](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L16) để xác định có phải hoàn tiền hay không.

<a id="tra-tiep"></a>

### 3.4. Thanh toán tiếp hoặc báo chuyển khoản thủ công · UC084, UC086

Nếu chưa hoàn tất online, khách mở **Đơn của tôi → Tiếp tục thanh toán**. Khách có thể quay lại VNPAY. Khi có đủ thông tin ngân hàng, khách còn có thể chuyển khoản bên ngoài, dùng mã đơn làm nội dung rồi báo đã chuyển. Sau khi báo, màn hình hiện **Chờ đối soát**. Tiền vẫn là `UNPAID`.

**Trong code**

1. [Tiếp tục thanh toán · L42](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L42) → `GET /customer/devices?pay=ID` → [renderPage() · L35](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L35) kiểm tra lại ID, chủ đơn và khả năng trả. [/payment?type=DEVICE&id=... · L42](../../src/main/java/com/carenest/payment/controller/PaymentViewController.java#L42) cũng chuyển về trang này với đơn chuyển khoản.
2. [bankDetails() · L77](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L77) đọc `CARENEST_DEVICE_BANK`, `CARENEST_DEVICE_ACCOUNT` và `CARENEST_DEVICE_HOLDER`. [device-transfer.jspf · L24](../../src/main/webapp/WEB-INF/views/device/device-transfer.jspf#L24) hiện nút báo thủ công khi đủ thông tin ngân hàng và DB sẵn sàng. Điều kiện cấu hình này nằm ở giao diện, nhánh DAO kiểm tra trạng thái đơn.
3. `POST /customer/devices?tab=orders`, `action=report_transfer` → [report_transfer · L291](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L291). DAO yêu cầu đơn chuyển khoản thuộc khách đang chờ hoặc đã xác nhận, chưa trả, chưa báo. Khi ghi `transfer_reported_at=NOW()`, SQL kiểm tra lại hạn. Form mở từ trước nhưng gửi sau hạn sẽ bị từ chối.

### 3.5. Đối soát tiền chuyển thủ công · UC092

Staff cần xác nhận đơn trước khi đối soát. Trong lúc chờ kiểm tra, hệ thống chặn hủy, từ chối, tự hết hạn và mở thanh toán tiếp. Nếu thấy đủ tiền thì ghi nhận đã trả. Nếu chưa tìm thấy giao dịch thì gỡ thông báo để khách có thể trả lại khi còn hạn.

**Trong code** · [Các nút đối soát · L50](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L50) gửi một trong hai hành động cho đơn `CONFIRMED + BANK_TRANSFER + UNPAID` có `transfer_reported_at`.

- [verify_transfer · L329](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L329) yêu cầu xác nhận thực tế và ghi `PAID`, `paid_at`, `staff_id`. Dấu báo chuyển vẫn giữ làm thông tin chi tiết. [Biến reported · L5](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L5) chỉ bật nhãn chờ khi còn `UNPAID`.
- [unmatched_transfer · L304](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L304) xóa `transfer_reported_at` và ghi Staff thực hiện. Hạn cũ không được gia hạn, nên đơn đã quá giờ có thể bị hủy ở lần quét tới.

### 3.6. Ghi nhận giao đủ và cộng thưởng · UC094, UC118

Chỉ hoàn tất khi đơn đã xác nhận, đã thanh toán và Staff xác nhận giao đủ. Toàn bộ máy của đơn phải đi từ đang giữ sang đã bán cùng lúc. Nếu thiếu một máy ở trạng thái giữ, giao dịch thất bại và không cộng điểm.

**Trong code** · [Hoàn tất giao hàng · L58](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L58) → `action=complete` → [complete · L334](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L334) gọi [moveStock() · L213](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L213) để đổi `RESERVED → SOLD` theo `DeviceOrderItems`, kiểm tra số dòng, ghi `DELIVERED`, `delivered_at`, `staff_id` → [settle() · L363](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L363) → [EARN · L151](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L151) cộng `expected_points` nếu dương. [Schema · L759](../../database/schema.sql#L759) có `SHIPPING` nhưng [các hành động hiện có · L161](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L161) chưa tạo bước chuyển sang trạng thái này. Code đang giao thẳng từ `CONFIRMED` sang `DELIVERED`.

<a id="huy"></a>

## 4. Hủy, hết hạn và hoàn tiền

### 4.1. Ai được dừng đơn trước khi giao? · UC087, UC091

| Người thực hiện | Hành động | Điều kiện khi ghi | Kết quả |
|---|---|---|---|
| Khách | `cancel` | Đơn của mình, `PENDING`, chưa trả, chưa báo chuyển | `CANCELLED` |
| Staff | `reject` | `PENDING`, chưa trả, chưa báo chuyển | `REJECTED` |
| Staff | `cancel` | `PENDING` hoặc `CONFIRMED`, chưa trả hoặc đã trả, không chờ đối soát | `CANCELLED` |

**Trong code** · [Từ chối · L48](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L48) và [Hủy đơn · L63](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L63) quyết định nút hiển thị. [transition() · L271](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L271) kiểm tra ID chủ đơn, [giới hạn quyền khách · L287](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L287) và [điều kiện chung · L339](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L339). DAO gọi `moveStock(RESERVED, AVAILABLE)` khi đơn đã xác nhận hoặc có chi tiết giữ máy. Các dòng chi tiết vẫn còn. [settle() · L154](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L154) hoàn số điểm đã đổi ngay trong giao dịch hủy. Đơn đã giao không có nhánh hủy tại đây.

### 4.2. Tự hủy đơn quá hạn · UC088

Đơn chuyển khoản mới có số tiền còn phải trả được cấp 15 phút. Nếu hết hạn mà khách chưa trả và chưa báo chuyển, hệ thống tự hủy dù Staff đã xác nhận. COD thông thường không có hạn này.

**Trong code** · [checkout() · L109](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L109) đặt `payment_deadline_at` → [PlatformSchedulerListener · L35](../../src/main/java/com/carenest/common/listener/PlatformSchedulerListener.java#L35) đợi 5 giây để chạy lần đầu, nghỉ 5 giây sau mỗi lượt → [runTickSafely() · L50](../../src/main/java/com/carenest/common/listener/PlatformSchedulerListener.java#L50) gọi [expireUnpaid() · L255](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L255) lấy tối đa 100 đơn đến hạn → `transition(id, 0, true, "expire")`. [Kiểm tra sau khi khóa · L283](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L283) bỏ qua đơn vừa được trả, vừa báo chuyển hoặc đã đóng. [Nhánh expire · L343](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L343) kiểm tra lại phương thức và hạn rồi chạy chung phần hủy. Mốc dự phòng 24 giờ chỉ nằm trong nhánh này. Truy vấn quét không chọn đơn có hạn `NULL`.

### 4.3. Xác nhận hoàn tiền thực tế · UC095, UC119

Hủy đơn đã thu tiền với tổng sau giảm lớn hơn 0 tạo nghĩa vụ hoàn tiền. Nếu toàn bộ tiền được bù bằng điểm, hủy sẽ trả điểm và xóa mốc đã trả, không phát sinh khoản tiền phải hoàn. Staff thực hiện hoàn tiền bên ngoài rồi mới xác nhận trên hệ thống.

**Trong code** · [UPDATE khi hủy · L351](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L351) đặt `REFUND_REQUIRED` nếu đã thu số tiền dương, còn lại đặt `UNPAID`. [Staff tích Đã hoàn tiền thực tế · L55](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L55) → `action=refund` → [refund · L357](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L357) chỉ chấp nhận `CANCELLED` hoặc `REJECTED` kèm `REFUND_REQUIRED`. DAO ghi `REFUNDED_EXTERNAL` và `staff_id`. Việc gọi lại [change() · L173](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L173) gặp dòng `REFUND` đã có sẽ bỏ qua, tránh hoàn điểm lần hai.

<a id="kiem-tra"></a>

## 5. Tình huống kiểm tra khi trình bày

| Thao tác thử | Kết quả cần quan sát | Nơi dừng |
|---|---|---|
| Hai khách cùng mua máy cuối với hai báo giá còn hiệu lực | Một đơn giữ máy, đơn còn lại nhận lỗi tồn kho, không mất điểm | [Chọn và khóa máy · L168](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L168) |
| Gửi lại đúng form đã đặt thành công, báo giá vẫn còn trong phiên | Cùng ID đơn, `created=false`, không trừ thêm điểm | [Đơn đã có · L167](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L167) |
| Giao khi chưa trả tiền hoặc bỏ tích xác nhận | Không ghi `DELIVERED`. Kiểm tra riêng ô xác nhận và trạng thái | [Service · L172](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L172), [DAO · L335](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L335) |
| Khách báo chuyển, sau đó quá hạn | Tác vụ quét bỏ qua. Gỡ báo chuyển sau hạn thì lần quét kế tiếp có thể hủy | [Truy vấn hết hạn · L258](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L258) |
| Cổng gửi cùng kết quả thành công hai lần | Lần sau giữ nguyên trạng thái, không tự giao hàng | [Ghi tiền lặp · L232](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L232) |

[Tiếp theo · Tài khoản và phân quyền](02-tai-khoan.md) · [Cách tính và ghi lịch sử điểm](03-diem-thuong.md)
