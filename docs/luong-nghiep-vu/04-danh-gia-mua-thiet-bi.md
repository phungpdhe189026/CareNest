# Đánh giá luồng mua thiết bị CareNest

[Đọc luồng và vị trí xử lý hiện tại](01-thiet-bi.md) · [Cách tính điểm](03-diem-thuong.md) · [Mục lục](README.md)

**Kết luận tại phiên bản `27e1df2`** · Luồng hiện tại đủ để minh họa bán một loại đồng hồ, giao trực tiếp, thu COD hoặc thanh toán online. Trước khi nhận tiền thật, cần ưu tiên đối soát từng giao dịch, xử lý tiền về muộn và kiểm soát thời gian giữ máy. Nếu có vận chuyển, cần theo dõi máy từ lúc rời kho đến lúc giao hoặc nhận lại.

## Những phần đã có và nên giữ

| Nghiệp vụ | Cách mã hiện tại xử lý |
|---|---|
| Đặt nhiều máy, bảo đảm đúng giá | [createOrder() · L125](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L125) kiểm tra đầu vào và dùng báo giá trong phiên để nhận biết form đã tạo đơn. [DAO · L160](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L160) khóa người mua, khóa đủ máy cùng giá, tạo mã đơn theo ID tự tăng, xử lý điểm và giữ máy trong cùng giao dịch. |
| Quyền xử lý và xác nhận thực tế | [doPost() · L161](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L161) phân biệt hành động theo vai trò. [transition() · L169](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L169) yêu cầu xác nhận thu tiền, giao đủ hoặc hoàn tiền. [DAO · L271](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L271) kiểm tra lại chủ và trạng thái đơn sau khi khóa. |
| Tách thanh toán khỏi giao hàng | [Thu tiền · L329](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L329) chỉ ghi `PAID`. [Giao đủ · L334](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L334) mới đổi máy thành `SOLD` và đơn thành `DELIVERED`. [settle() · L146](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L146) cộng thưởng khi đủ điều kiện. |
| Hủy, từ chối, hoàn điểm và tiền | [Nhánh dừng đơn · L339](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L339) trả máy đã giữ, xét khoản cần hoàn bên ngoài. [refund · L357](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L357) ghi nhận đã hoàn. [change() · L173](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L173) kiểm tra trùng theo đơn, loại và chu kỳ. |

## 1. Ba việc nên xử lý trước khi nhận tiền thật

### 1.1. Phân biệt hai lần thu tiền với hai lần báo cùng một giao dịch

**Tình huống.** Khách mở VNPAY ở hai thời điểm trước khi ứng dụng ghi nhận lần trả đầu. Nếu có hai khoản thu khác mã cùng về cho một đơn, Staff cần biết khoản nào phải đối soát. Trường hợp tương tự có thể xảy ra khi khách chuyển thủ công rồi một liên kết online cũ trả kết quả thành công.

**Trong code.** [deviceCheckout() · L74](../../src/main/java/com/carenest/payment/controller/VnpayCreateController.java#L74) tạo tham chiếu nhưng không lập bản ghi cho từng lần thử của thiết bị. [Controller · L63](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L63) kiểm tra định dạng mã giao dịch, rồi [payDevice() · L110](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L110) chỉ truyền ID đơn và số tiền vào [recordOnlinePayment() · L223](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L223). Khi tiền đã là `PAID`, các lần sau đều bị coi là đã ghi nhận. Bảng [Payments · L443](../../database/schema.sql#L443) hiện yêu cầu `booking_id`.

**Đề xuất và tiêu chí đạt.** Lưu từng lần thanh toán thiết bị với mã tham chiếu, mã giao dịch cổng, số tiền, thời điểm, phương thức và kết quả. Cùng giao dịch được báo qua Return và IPN chỉ ghi thu một lần. Hai mã giao dịch thành công khác nhau phải truy ra được cả hai khoản, cảnh báo Staff về khoản thừa và giữ nguyên số máy, điểm thưởng. Không mặc định khách đã bị trừ hai lần chỉ vì họ mở hai liên kết.

### 1.2. Xử lý thống nhất khoản tiền đến sát hạn hoặc sau khi hủy

**Tình huống.** Hai đơn cùng hết hạn. Nếu thông báo thành công đến ngay trước lượt quét hủy, đơn có thể thành `PAID`. Nếu đến sau lượt quét, đơn thành `CANCELLED + REFUND_REQUIRED`. Trang quay về vẫn có thể nhận `payment=success` trong cả hai trường hợp.

**Trong code.** [canPayOnline() · L60](../../src/main/java/com/carenest/device/service/DeviceOrderService.java#L60) kiểm tra hạn khi mở cổng. [expireUnpaid() · L255](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L255) hủy ở lượt quét. [onlinePaymentStatus() · L249](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L249) chỉ xét trạng thái đơn và tiền. [payDevice() · L110](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L110) diễn giải mọi lần ghi mới là `PAID`. [Chuyển hướng · L77](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L77) và [thông báo trên JSP · L50](../../src/main/webapp/WEB-INF/views/device/device-orders.jsp#L50) chưa phân biệt kết quả cần hoàn của thiết bị.

**Đề xuất và tiêu chí đạt.** Chốt quy tắc xử lý theo thời điểm thanh toán mà cổng xác nhận, phân biệt với thời điểm hệ thống nhận thông báo. Nếu chưa xác định được khoản thu có hợp lệ, đưa vào hàng chờ đối soát. Đơn đã hủy và nhả kho phải giữ trạng thái hủy. Trả kết quả riêng cho đã thu, đã ghi trước đó, cần đối soát và cần hoàn. Trang của khách phải nêu đúng kết quả cho từng đơn.

### 1.3. Kiểm soát các đơn giữ máy chưa có người xử lý

**Tình huống.** Một đơn COD chưa xác nhận hoặc đơn đã báo chuyển thủ công có thể giữ máy rất lâu. Khi nhiều máy bị giữ, khách khác có thể thấy hết hàng dù chưa giao được chiếc nào.

**Trong code.** [checkout() · L109](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L109) chỉ cấp hạn 15 phút cho đơn thiết bị chuyển khoản còn tiền phải thu. [Truy vấn hết hạn · L258](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L258) bỏ qua đơn không có hạn và đơn đã báo chuyển. [unmatched_transfer · L304](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L304) cần đơn đã xác nhận. [Nút Thanh toán sau · L23](../../src/main/webapp/WEB-INF/views/device/device-transfer.jspf#L23) chỉ quay về danh sách, không chuyển đơn sang COD hay kéo dài hạn.

**Đề xuất và tiêu chí đạt.** Hiển thị giờ hết hạn và đổi nhãn nút thành “Quay lại đơn hàng”. Thêm danh sách chờ xác nhận COD, chờ đối soát, người phụ trách và thời gian chờ. Chốt thời hạn xử lý COD với bộ phận vận hành. Đơn báo chuyển quá lâu phải được nhắc đối soát, tránh tự nhả máy khi chưa xác minh khoản tiền. Khi Staff xác nhận chưa thấy giao dịch và hạn cũ đã qua, kiểm tra máy cùng điểm được trả đúng một lần.

## 2. Chức năng còn thiếu theo cách vận hành

### 2.1. Nếu giao tận nhà, bổ sung bước xuất giao và xử lý giao thất bại

**Rủi ro.** Hiện tại một máy đã giao cho đơn vị vận chuyển vẫn có thể nằm trong đơn `CONFIRMED`. Nếu Staff bấm hủy, máy được trả về `AVAILABLE` dù chưa về kho. Khách khác có thể mua chính máy đó.

**Trong code.** [Schema · L759](../../database/schema.sql#L759) có `SHIPPING` và [controller · L64](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L64) có nhãn “Đang giao”, nhưng [danh sách action · L161](../../src/main/java/com/carenest/device/controller/DeviceOrderController.java#L161) chưa có hành động xuất giao. [complete · L334](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L334) đi thẳng từ `CONFIRMED` đến `DELIVERED`. [cancel · L348](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L348) nhả máy đang giữ.

**Đề xuất.** Nếu Staff giao trực tiếp và cập nhật ngay khi bàn giao, có thể giữ luồng ngắn. Nếu có vận chuyển, cần thêm các bước sau.

- Staff xác nhận mã máy thực xuất, người giao, thời gian và mã vận đơn. Đơn chuyển sang `SHIPPING`, máy vẫn chưa bán lại được.
- Giao thành công cần ghi nhận thu đủ tiền và bàn giao. Cập nhật điều kiện của `receive_cod`, `complete` và giao diện để thao tác được từ trạng thái mới.
- Giao thất bại cho phép hẹn lại hoặc chờ hàng trở về. Chỉ sau khi nhận lại và kiểm tra từng máy mới trả về `AVAILABLE` hoặc chuyển sang kiểm tra hư hỏng. Đơn đã thu tiền cần theo dõi hoàn tiền riêng.

### 2.2. Nếu đồng hồ bán ra dùng để theo dõi sức khỏe, nối mã kho với mã máy thật

**Khoảng trống.** Với một đơn hai máy giao cho hai người thân, cần xác định từng máy vật lý tương ứng với dòng hàng nào và ai đang sử dụng. Người mua có thể khác người đeo.

**Trong code.** [Nhập kho · L139](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L139) sinh mã `DEV00001`. [Thẻ đơn · L36](../../src/main/webapp/WEB-INF/views/device/device-order-card.jspf#L36) chỉ hiển thị danh sách mã cho Staff. [Firmware mẫu](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L13) đặt mã riêng. [Ghép cho người cao tuổi](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L91) và [ghép cho người phụ thuộc](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L117) kiểm tra định dạng, hồ sơ và mã đã được dùng hay chưa. Chưa thấy nối với các máy trong `DeviceOrderItems`.

**Đề xuất.** Ghi liên kết giữa mã quản lý kho và mã phần cứng. Tại đơn đã giao, cho khách xác nhận từng máy rồi chọn hồ sơ có quyền quản lý. Kiểm tra hai máy gán cho hai hồ sơ khác nhau. Nếu chấp nhận đồng hồ mua bên ngoài, giữ luồng ghép riêng cho trường hợp đó.

### 2.3. Báo cáo, lịch sử xử lý và công cụ cho Staff

| Nhu cầu | Hiện tại trong code | Đề xuất |
|---|---|---|
| Phân biệt máy đã thu tiền và máy đã giao | [Báo cáo · L441](../../src/main/java/com/carenest/management/dao/ManagerReportDAO.java#L441) đếm `PAID` hoặc `DELIVERED` theo ngày tạo. [Màn hình · L201](../../src/main/webapp/WEB-INF/views/manager/reports.jsp#L201) ghi “Đã bán” khi kho có thể còn `RESERVED`. | Tách tiền thu theo `paid_at`, số máy giao theo `delivered_at` và khoản chờ hoàn. Đơn trả hôm nay và giao ngày mai phải xuất hiện đúng ở từng chỉ tiêu. |
| Truy vết khi khách khiếu nại | [Xác nhận · L326](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L326), [thu tiền · L332](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L332) và [hoàn tiền · L359](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L359) cùng ghi đè `staff_id`. | Lưu từng lần chuyển trạng thái, người thao tác, thời gian, lý do từ chối hoặc hủy, mã tham chiếu và số tiền hoàn. |
| Tìm đơn đang cần xử lý | [getOrders() · L83](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L83) tải toàn bộ đơn của Staff. [JSP · L63](../../src/main/webapp/WEB-INF/views/device/device-orders.jsp#L63) lặp qua các thẻ. | Tìm theo mã đơn, điện thoại, mã máy. Lọc theo trạng thái, phương thức, thời gian chờ. Phân trang và ưu tiên đơn cần đối soát hoặc hoàn. |
| Giải quyết sau giao hàng | [Hủy thông thường · L339](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L339) chỉ áp dụng trước khi giao. [Hoàn tiền · L357](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L357) yêu cầu đơn đã hủy hoặc từ chối. | Nếu có chính sách đổi trả, bảo hành thì tiếp nhận theo từng mã máy, theo dõi nhận lại và kiểm tra, xác định phần tiền và điểm phải điều chỉnh. Không hủy toàn bộ đơn hai máy khi chỉ một máy lỗi. |

## 3. Phạm vi kiểm tra

Đã chạy **18 kiểm tra Java ngoại tuyến** với mã nguồn hiện tại, yêu cầu HTTP giả lập, cấu hình thử, DAO thiết bị lưu tạm trong bộ nhớ và hàm `onlinePaymentStatus()` thật. Các kiểm tra ghi nhận cả hành vi đúng lẫn trường hợp cần sửa. Không gửi yêu cầu tới VNPAY và không thao tác trên MySQL.

| Nhóm | Số kiểm tra | Kết quả quan sát |
|---|---:|---|
| Điều kiện mở thanh toán | 4 | Cho đơn chuyển khoản còn hạn, chặn COD, đã báo chuyển hoặc hết hạn. |
| Xác nhận thao tác và vai trò | 5 | Bốn thao tác của Staff yêu cầu đánh dấu xác nhận, khách không tự xác nhận đơn. |
| Kết quả cổng trả về | 8 | Ghi nhận đúng khoản hợp lệ, bỏ qua sai số tiền, thất bại và thông báo lặp. Tái hiện trường hợp quá hạn chưa hủy, hai giao dịch khác mã, tiền về sau hủy và sau từ chối. |
| Giới hạn đổi điểm | 1 | Giá 185.000 đ, số dư 250 điểm, trần 20% và 10 điểm giảm 2.000 đ cho phép đổi 180 điểm. |

**Còn cần thử trên môi trường tích hợp.** Dùng hai khách tranh máy cuối, gửi lại cùng form trong một phiên, gây lỗi giữa bước trừ điểm và giữ kho, cho tác vụ hết hạn chạy cùng lúc nhận thông báo thanh toán. Đối chiếu `DeviceOrders`, `DeviceOrderItems`, `Devices`, `Users` và `LoyaltyTransactions` sau mỗi tình huống. Chưa có kết quả thực nghiệm về khóa MySQL, hoàn tác giao dịch, trình duyệt hoặc giao dịch thật.
