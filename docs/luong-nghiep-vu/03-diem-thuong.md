# 03 · Điểm thưởng trên đơn thiết bị và lịch chăm sóc

[Mục lục](README.md) · [Công thức](#cong-thuc) · [Lịch chăm sóc](#booking) · [Hủy và khôi phục](#hoan) · [Admin đối soát và cấu hình](#quan-tri)

**Một đơn có thể trừ điểm lúc đặt nhưng chưa cộng thưởng khi thu tiền.** Ba loại biến động đều đi qua [LoyaltyService.change() · L173](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L173). Để giải thích một số dư, cần tra cả trạng thái đơn và loại giao dịch.

| Thời điểm | Đơn thiết bị | Đơn dịch vụ | Biến động |
|---|---|---|---|
| Khách đổi điểm thành công | Lúc tạo đơn | Khi tạo hoặc bổ sung trên booking đủ điều kiện | `REDEEM` trừ ngay số điểm đã dùng |
| Đã trả, chưa giao hoặc chưa kết ca | `PAID`, chưa `DELIVERED` | `PAID`, chưa `COMPLETED` | Chưa có `EARN` |
| Hoàn thành và đã trả | `DELIVERED + PAID` | `COMPLETED + PAID` | `EARN` nếu số điểm dự kiến dương |
| Hủy hoặc từ chối hợp lệ | `CANCELLED` hoặc `REJECTED` | `CANCELLED` | `REFUND` trả lại điểm từng dùng |
| Khôi phục đơn đã hủy có dùng điểm | Không có nhánh này | Staff gán lại điều dưỡng thành công | `REDEEM` ở chu kỳ tiếp theo |

**Trong code** · [Source · L63](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L63) xác định bảng, cột ID, chủ điểm và trạng thái hoàn tất. `DEVICE` dùng `DeviceOrders.customer_id`. `BOOKING` dùng `Bookings.payer_user_id`. [settle() · L146](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L146) đọc lại đơn khi chốt. Người nhận đồng hồ, người được chăm sóc hoặc người mở liên kết VNPAY có thể khác chủ điểm.

<a id="doi-diem"></a>

## 1. Xem và đổi điểm

### 1.1. Khách có bao nhiêu điểm? · UC116

`ELDERLY` và `FAMILY` xem số dư và giá trị quy đổi trong hồ sơ. Giá trị tương đương tính theo số mốc đổi đủ trong tài khoản. Mỗi đơn còn bị giới hạn theo phần trăm giá trị đơn. Vì vậy khách có thể dùng ít hơn số tiền quy đổi ghi ở hồ sơ.

**Trong code** · `GET /profile` → [populateProfileViewModel() · L69](../../src/main/java/com/carenest/auth/controller/ProfileController.java#L69) → [LoyaltyView.load() · L16](../../src/main/java/com/carenest/loyalty/controller/LoyaltyView.java#L16) đọc [rules() · L37](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L37) và [balance() · L45](../../src/main/java/com/carenest/loyalty/dao/LoyaltyDAO.java#L45) → [Rules.display() · L31](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L31) tính giá trị tương đương → [profile.jsp · L25](../../src/main/webapp/WEB-INF/views/common/profile.jsp#L25) hiển thị. Nơi lấy số dư là `Users.loyalty_points`.

**Điểm mẫu đến từ đâu?** [Users.loyalty_points · L835](../../database/schema.sql#L835) mặc định 0. [registerCustomer() · L118](../../src/main/java/com/carenest/auth/dao/AuthDAO.java#L118) không cấp điểm riêng khi đăng ký. [seed1.sql · L61](../../database/seed1.sql#L61) có lệnh đặt số dư mẫu tương đương 50.000 đ cho khách đủ điều kiện khi chạy script. Yêu cầu số dư bằng 0, chưa từng có dòng lịch sử, giá trị mỗi mốc dương và 50.000 đ chia hết cho giá trị đó. Theo cấu hình mặc định, số dư là 250 điểm. Lệnh này sửa thẳng số dư nên lịch sử có thể không có dòng `EARN` tương ứng.

<a id="cong-thuc"></a>

### 1.2. Khách được giảm bao nhiêu? · UC117

Khách có hai lựa chọn trên form hiện tại, giữ nguyên điểm hoặc dùng mức tối đa hợp lệ theo mốc. Với cấu hình mặc định, 10 điểm giảm 2.000 đ, tối đa 20% giá ban đầu. Mỗi 10.000 đ sau giảm tạo 1 điểm dự kiến. Chỉ tính mốc trọn vẹn.

| Cách tính | Đơn hai máy giá 1.000.000 đ | Lịch chăm sóc giá 185.000 đ |
|---|---|---|
| Giả sử mỗi lần đều bắt đầu với 250 điểm | 25 mốc có thể đổi | 25 mốc có thể đổi |
| Giới hạn tiền giảm theo giá gốc | 200.000 đ, đủ 100 mốc | 37.000 đ, đủ 18 mốc trọn vẹn |
| Lấy số mốc nhỏ hơn | 25 mốc, dùng 250 điểm | 18 mốc, dùng 180 điểm |
| Tiền thực thu | 1.000.000 − 50.000 = **950.000 đ** | 185.000 − 36.000 = **149.000 đ** |
| Điểm còn ngay sau khi đổi | 0 | 70 |
| Thưởng khi hoàn thành và đã trả | 95 điểm | 14 điểm, bỏ phần lẻ |
| Số dư sau hoàn thành nếu không có giao dịch khác | **95** | **84** |

**Trong code**

1. [Năm giá trị mặc định · L885](../../database/schema.sql#L885) được đọc từ `SystemRules`. [loyalty-checkout.jspf · L9](../../src/main/webapp/WEB-INF/views/common/loyalty-checkout.jspf#L9) cung cấp dữ liệu cho [update() · L7](../../src/main/webapp/assets/js/loyalty.js#L7). JavaScript lấy số nhỏ hơn giữa số mốc từ số dư và số mốc từ trần giảm. Nếu chưa đủ một mốc, ô đổi điểm bị ẩn. Nếu chọn dùng, form gửi `usePoints=yes`, `pointsToken`, `points` và `discount`.
2. [choice() · L45](../../src/main/java/com/carenest/loyalty/controller/LoyaltyView.java#L45) lấy ID khách từ phía server, kiểm tra token và dữ liệu số. Bỏ chọn trả về lựa chọn 0 điểm. [checkout() · L81](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L81) khóa đơn, yêu cầu đúng chủ điểm, `UNPAID`, `points_used=0` và đọc cấu hình. Nếu khách đổi điểm, [điều kiện đổi · L101](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L101) khóa số dư, tính lại bằng [Rules.maximum() · L25](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L25) và so cả điểm lẫn tiền giảm. Chỉ cần một giá trị không khớp, yêu cầu bị từ chối.
3. [checkout() tính giá sau giảm · L106](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L106) rồi ghi `loyalty_unit`, `points_used`, `points_discount`, `expected_points` và `total_amount`. Đơn trả trước mới còn số tiền dương có hạn 15 phút. Giá trước giảm có thể lấy lại bằng `total_amount + points_discount`.
4. [Nếu có dùng điểm · L117](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L117) gọi `change(..., "REDEEM", -points, ...)`. [change() · L173](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L173) yêu cầu đang trong giao dịch, khóa số dư, kiểm tra trùng, cập nhật `Users` rồi chèn `LoyaltyTransactions` gồm biến động, số dư sau và nguồn. [Ràng buộc DB · L875](../../database/schema.sql#L875) buộc mỗi dòng thuộc một loại đơn và duy nhất theo ID đơn, loại biến động, chu kỳ.

### 1.3. Khi nào khách mua máy nhận được điểm? · UC118

Điểm được trừ ngay lúc đặt để không thể dùng tiếp ở đơn khác. Khi VNPAY hoặc Staff ghi nhận tiền, số thưởng vẫn chỉ là dự kiến. Sau khi Staff giao đủ máy, hệ thống mới cộng số điểm đã tính sẵn.

**Trong code** · [DeviceOrderDAO.createOrder() · L191](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L191) gọi `checkout(DEVICE)` trước khi giữ kho và cùng giao dịch với kho. [recordOnlinePayment() · L223](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L223) ghi tiền online. [complete · L334](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L334) chuyển máy sang `SOLD`, đổi đơn sang `DELIVERED` rồi [gọi settle() · L363](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L363). [Nhánh EARN · L151](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L151) yêu cầu đồng thời đã hoàn tất và `PAID`. Xem [đơn mẫu từng bước](01-thiet-bi.md#vi-du).

<a id="booking"></a>

## 2. Dùng điểm và thanh toán lịch chăm sóc

### 2.1. Đổi điểm ngay khi đặt · UC117

Khách chọn dịch vụ, người được chăm sóc, thời gian, địa chỉ, điểm và cách trả. Đơn áp dụng giá dịch vụ do máy chủ đọc. Trả sau cho phép bắt đầu tìm điều dưỡng khi chưa thu tiền. Trả trước còn tiền thì chờ thanh toán. Khi điểm bù hết giá, đơn được đánh dấu đã trả và có thể điều phối ngay.

**Trong code**

1. [BookingController.doGet() · L105](../../src/main/java/com/carenest/booking/controller/BookingController.java#L105) cấp `bookingCode` và nạp điểm. [Form đặt lịch · L65](../../src/main/webapp/WEB-INF/views/customer/booking.jsp#L65) nhúng [phần đổi điểm · L188](../../src/main/webapp/WEB-INF/views/customer/booking.jsp#L188), cập nhật số tiền khi [chọn dịch vụ · L406](../../src/main/webapp/WEB-INF/views/customer/booking.jsp#L406) và gửi `POST /customer/booking`, `action=create`.
2. [handleCreateBooking() · L167](../../src/main/java/com/carenest/booking/controller/BookingController.java#L167) kiểm tra dịch vụ còn hoạt động, lấy mã form ra khỏi session để tránh gửi trùng. [Khởi tạo Booking · L285](../../src/main/java/com/carenest/booking/controller/BookingController.java#L285) gán người tạo và người trả là tài khoản thao tác, lưu người nhận riêng và lấy `service.getBasePrice()`.
3. [BookingDAO.createBooking() · L160](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L160) khóa người trả khi có dùng điểm → [insertBooking() · L125](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L125) tạo `PENDING_PAYMENT + UNPAID` → `LoyaltyService.checkout(BOOKING, ..., true)` ghi giá sau giảm. Cả ba bước chung một giao dịch.
4. [activate() · L195](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L195) được gọi ngay nếu `PAY_LATER` hoặc giá sau giảm bằng 0. Đặt ngay hoặc đã tới giờ chuyển sang `SEARCHING_CAREGIVER` và thử gán ngay. Đặt trước chưa tới giờ chuyển sang `WAIT_CAREGIVER_ACCEPT`. [Controller trả kết quả · L312](../../src/main/java/com/carenest/booking/controller/BookingController.java#L312) mở xác nhận cho hai trường hợp này, còn `PAY_NOW` phải thu tiền thì chuyển tới VNPAY.

### 2.2. Đổi điểm bổ sung khi đã có booking · UC117

Đơn chưa dùng điểm có thể bổ sung điểm ở bước chọn thanh toán nếu đang `PENDING_PAYMENT` hoặc `PENDING_FINAL_PAYMENT`, chưa trả, chưa hết hạn, đủ điều kiện tích điểm và không có giao dịch thành công hoặc giao dịch còn chờ hiệu lực. Đơn thiết bị không có bước đổi điểm bổ sung này.

**Trong code**

1. [GET /payment?type=BOOKING&id=... · L52](../../src/main/java/com/carenest/payment/controller/PaymentViewController.java#L52) kiểm tra người tạo hoặc người trả, trạng thái và khoản chưa trả. [LoyaltyView.load() · L20](../../src/main/java/com/carenest/loyalty/controller/LoyaltyView.java#L20) tìm người trả, hạn và giao dịch đang chờ. [booking-payment.jsp · L19](../../src/main/webapp/WEB-INF/views/customer/booking-payment.jsp#L19) thông báo hết hạn hoặc đang chờ. [Ô điểm đã dùng · L2](../../src/main/webapp/WEB-INF/views/common/loyalty-checkout.jspf#L2) bị khóa.
2. [Form chọn thanh toán · L34](../../src/main/webapp/WEB-INF/views/customer/booking-payment.jsp#L34) gửi `action=choose_payment` → [handleChoosePayment() · L384](../../src/main/java/com/carenest/booking/controller/BookingController.java#L384) → [applyPoints() · L178](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L178) → [checkout(..., false) · L91](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L91). [canChangePayment() · L37](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L37) kiểm tra lại trên DB. Chủ điểm vẫn phải là người trả. Chỉ `PENDING_PAYMENT` được chọn chuyển sang trả sau.
3. Nếu tiền về 0, [activate() · L186](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L186) xử lý booking trước ca. Với khoản cuối ca, [checkout() · L122](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L122) ghi `PAID + READY_TO_CHECKOUT` và thử hoàn tất ca đã được Staff đóng. Nếu vẫn phải trả ngay, controller chuyển đến cổng.

**Điểm dễ nhầm khi demo.** [Nút Thanh toán VNPAY trong Lịch hẹn · L293](../../src/main/webapp/WEB-INF/views/customer/appointments.jsp#L293) đi thẳng tới `/payment/vnpay/create?bookingId=...`. Nó bỏ qua form chọn điểm bổ sung. [Nút Thanh toán sau · L300](../../src/main/webapp/WEB-INF/views/customer/appointments.jsp#L300) gửi `choose_payment` nhưng chỉ gửi lựa chọn trả sau. Quy tắc bổ sung trên nằm ở màn thanh toán riêng. Muốn minh họa đổi điểm từ giao diện chính, có thể chọn điểm ngay trên form đặt lịch.

### 2.3. Thu tiền dịch vụ và xử lý kết quả đến muộn

Khi trả qua VNPAY, mỗi lần thử của booking có mã giao dịch riêng và lưu số tiền sau giảm. Giao dịch hợp lệ có thể kích hoạt tìm điều dưỡng hoặc mở bước kết ca. Nếu giao dịch cũ được báo thành công sau khi khoản phải trả đã thay đổi, cần đối soát tiền đó riêng.

**Trong code**

1. [bookingCheckout() · L90](../../src/main/java/com/carenest/payment/controller/VnpayCreateController.java#L90) kiểm tra người tạo, người trả hoặc điều dưỡng được phân công, giai đoạn thanh toán và `UNPAID`. [createPayment() · L53](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L53) khóa booking, kiểm tra giá, hạn, trạng thái và tạo `Payments` ở `PENDING`. Hạn liên kết tối đa 15 phút, giới hạn thêm bởi hạn booking nếu có. [expirePending() · L20](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L20) đánh dấu lần thử quá hạn là `EXPIRED`.
2. [payBooking() · L113](../../src/main/java/com/carenest/payment/controller/VnpayReturnController.java#L113) so số tiền và kết quả cổng. Nếu thất bại, [markPaymentFailed() · L219](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L219) chuyển lần thử đang chờ sang `FAILED`. Nếu thành công, [confirm() · L139](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L139) khóa đơn và lần thử. Giao dịch đã thành công được nhận diện để tránh ghi hai lần. Giao dịch VNPAY đã `EXPIRED` vẫn được đối chiếu khi có kết quả về sau.
3. [Nhánh thu tiền hợp lệ · L199](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L199) ghi `PAID` và cộng `gateway_paid`. Từ `PENDING_PAYMENT`, chuyển sang tìm điều dưỡng hoặc chờ nhận lịch. Từ `PENDING_FINAL_PAYMENT`, chuyển sang `READY_TO_CHECKOUT` và thử hoàn tất ca đã đóng. Từ `WAIT_REPORT` thì giữ trạng thái ca. Ghi nhận tiền chưa đủ điều kiện để cộng thưởng.
4. [Khoản về lệch giá hoặc đơn đã được trả · L169](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L169) ghi `Payments.status='REFUND_REQUIRED'` cho lần thử và thông báo Staff, giữ nguyên booking. [Khoản khớp nhưng booking đã hủy hoặc hết hạn trả trước · L184](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L184) ghi nghĩa vụ hoàn trên `Bookings`. Nếu chính callback làm đơn hết hạn chuyển sang hủy, DAO cũng hoàn điểm.

**Trường hợp tiền mặt sau ca.** [POST /customer/booking/post-payment · L27](../../src/main/java/com/carenest/payment/controller/PostPaymentController.java#L27) có nhánh `channel=CASH` cho người tạo hoặc người trả khi `PENDING_FINAL_PAYMENT + UNPAID`. [Nhánh CASH · L46](../../src/main/java/com/carenest/payment/controller/PostPaymentController.java#L46) tạo và xác nhận thanh toán qua `PaymentDAO`. Trong [Lịch hẹn · L293](../../src/main/webapp/WEB-INF/views/customer/appointments.jsp#L293) chỉ thấy nút trả VNPAY và tùy trạng thái có lựa chọn chuyển sang trả sau. Không thấy form gọi trực tiếp nhánh tiền mặt này trong JSP khách hàng hiện tại.

**Chỗ cần kiểm tra trước khi thử thanh toán lại.** [cancelPendingVnpay() · L49](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L49) và [createPayment() · L72](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L72) dùng `Payments.status='CANCELLED'` để hủy lần chờ cũ khi chuyển cách trả hoặc tạo liên kết mới. [chk_payment_window_status · L899](../../database/schema.sql#L899) chỉ liệt kê `PENDING`, `SUCCESS`, `FAILED`, `EXPIRED`, `REFUND_REQUIRED`. Nếu DB đang áp đúng ràng buộc này và có dòng `PENDING` bị cập nhật, câu lệnh có thể bị từ chối. Đây là khác biệt giữa Java và SQL trong kho mã, chưa xác minh trên DB triển khai.

### 2.4. Kết ca và cộng điểm · UC118

Điều dưỡng phải phụ trách đúng ca, có báo cáo sau ca, tiền đã thu và trạng thái cho phép kết ca. Sau khi hoàn tất, người trả nhận điểm theo số tiền sau giảm. Tiền công điều dưỡng được tính từ giá trước giảm và tỷ lệ hoa hồng.

**Trong code**

1. [ShiftDAO.submitPostShiftReport() · L462](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L462) lưu báo cáo và [đặt WAIT_REPORT · L505](../../src/main/java/com/carenest/shift/dao/ShiftDAO.java#L505). [Màn ca làm việc · L515](../../src/main/webapp/WEB-INF/views/caregiver/shifts.jsp#L515) hiện nút kết ca khi đã trả và đủ điều kiện hiển thị. [Nút thanh toán của điều dưỡng · L522](../../src/main/webapp/WEB-INF/views/caregiver/shifts.jsp#L522) có thể mở VNPAY cho ca chưa trả ở các giai đoạn [isPayLaterStage() · L256](../../src/main/java/com/carenest/common/entity/Booking.java#L256).
2. [Form xác nhận · L177](../../src/main/webapp/WEB-INF/views/caregiver/checkout.jsp#L177) → `POST /caregiver/checkout` → [CaregiverCheckoutController.doPost() · L46](../../src/main/java/com/carenest/shift/controller/CaregiverCheckoutController.java#L46) → [processCaregiverCheckout() · L87](../../src/main/java/com/carenest/shift/service/CheckoutService.java#L87). [lockForCheckout() · L63](../../src/main/java/com/carenest/shift/dao/CheckoutDAO.java#L63) khóa đúng ca theo ID điều dưỡng, kiểm tra tồn tại báo cáo và đọc `total_amount + points_discount`. [validateCheckoutGates() · L134](../../src/main/java/com/carenest/shift/service/CheckoutService.java#L134) chấp nhận `READY_TO_CHECKOUT` hoặc `WAIT_REPORT` khi thỏa các điều kiện còn lại.
3. [computePayout() · L124](../../src/main/java/com/carenest/shift/service/CheckoutService.java#L124) tính tiền công → [markBookingCompleted() · L100](../../src/main/java/com/carenest/shift/dao/CheckoutDAO.java#L100) ghi `COMPLETED`, `checkout_time`, `caregiver_payout` và xóa OTP của ca. [Service · L114](../../src/main/java/com/carenest/shift/service/CheckoutService.java#L114) ghi thông báo rồi gọi `loyaltySettler.settle()` trong cùng giao dịch. [Hàm được gắn ở constructor · L46](../../src/main/java/com/carenest/shift/service/CheckoutService.java#L46) chính là `LoyaltyService.settle(BOOKING)`.
4. Với ví dụ giá 185.000 đ, sau giảm còn 149.000 đ và [hoa hồng 20%](../../database/schema.sql#L817), người trả nhận 14 điểm. Tiền công tính trên 185.000 đ nên bằng 148.000 đ.

### 2.5. Staff đã đóng ca quá hạn trước lúc thu tiền · UC118

Khi Staff đóng ca đang thực hiện đã qua giờ kết thúc, có hai kết quả. Đã trả hoặc đã xác nhận thu bên ngoài thì hoàn thành và xét thưởng ngay. Còn nợ thì ghi nhận giờ kết thúc, chờ thanh toán cuối và chưa cộng thưởng. Khi thu đủ về sau, hệ thống có thể hoàn tất mà không bắt điều dưỡng kết ca lần nữa.

**Trong code** · [Form đóng ca · L743](../../src/main/webapp/WEB-INF/views/staff/dispatch.jsp#L743) → `POST /staff/dispatch`, `action=force_close` → [StaffDispatchController · L109](../../src/main/java/com/carenest/management/controller/StaffDispatchController.java#L109) → [forceCloseOverdueShift() · L117](../../src/main/java/com/carenest/management/service/StaffDispatchService.java#L117) → [DAO kiểm tra trạng thái và giờ kết thúc · L779](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L779). Chưa được xác nhận đã thu ngoài nếu còn giao dịch chờ hiệu lực. [Hai câu UPDATE · L740](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L740) đều ghi `checkout_time`, nhánh chưa thu ghi `PENDING_FINAL_PAYMENT`. [settle() · L820](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L820) chỉ thưởng nếu đủ điều kiện. Sau đó [khi thu tiền · L215](../../src/main/java/com/carenest/payment/dao/PaymentDAO.java#L215) hoặc [khi dùng điểm bù hết · L122](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L122) gọi [completeClosedShift() · L136](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L136) kiểm tra `checkout_time IS NOT NULL`, `READY_TO_CHECKOUT` và `PAID` trước khi chuyển `COMPLETED` và xét thưởng.

<a id="hoan"></a>

## 3. Hủy, hoàn điểm và khôi phục đơn · UC119

### 3.1. Hoàn điểm khi đơn dừng trước lúc hoàn thành

Nếu đơn từng sử dụng điểm, hủy hợp lệ sẽ hoàn đúng số đã đổi. Khoản tiền đã thu có quy trình hoàn riêng. Khi chỉ một lần thử thanh toán thất bại mà đơn còn mở, điểm đã dùng vẫn gắn với đơn đó.

**Trong code**

| Nguồn thay đổi | Nơi thực hiện và điều kiện chính |
|---|---|
| Khách hủy lịch | [Hộp hủy lịch · L378](../../src/main/webapp/WEB-INF/views/customer/appointments.jsp#L378) → `POST /customer/booking`, `action=cancel` → [handleCancelBooking() · L353](../../src/main/java/com/carenest/booking/controller/BookingController.java#L353) → [cancelBooking() · L348](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L348). Phải là người tạo hoặc người trả và thuộc [các trạng thái cho phép hủy · L44](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L44). Chỉ khi đổi thành công mới gọi `settle()`. |
| Hết hạn thanh toán hoặc tìm điều dưỡng | [Tác vụ nền · L45](../../src/main/java/com/carenest/common/listener/PlatformSchedulerListener.java#L45) → [processPlatformDispatchTick() · L445](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L445) → [expire() · L452](../../src/main/java/com/carenest/booking/dao/BookingDAO.java#L452). Kiểm tra lại điều kiện khi cập nhật, hủy, hoàn điểm và ghi thông báo. |
| Staff hủy do sự cố hoặc quá giờ chưa tới | [Điều phối · L101](../../src/main/java/com/carenest/management/controller/StaffDispatchController.java#L101) gọi các nhánh hủy. [Hủy đơn đặt ngay · L719](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L719) và [hủy do quá hạn · L935](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L935) đều gọi `settle()` trước khi lưu. |
| Đơn thiết bị dừng | [cancel, reject, expire · L339](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L339) nhả máy, đổi trạng thái rồi gọi [settle(DEVICE) · L363](../../src/main/java/com/carenest/device/dao/DeviceOrderDAO.java#L363). |

[settle() · L154](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L154) kiểm tra `CANCELLED` hoặc `REJECTED`, đọc `points_used`, `points_discount` và chu kỳ. Khi `points_used > 0`, hàm ghi `REFUND` dương. Nếu chưa đổi điểm thì không phát sinh dòng hoàn. Không cần đợi Staff xác nhận đã hoàn tiền ngoài hệ thống mới nhận lại điểm.

### 3.2. Staff khôi phục lịch đã dùng điểm

Ví dụ lịch giá 185.000 đ dùng 180 điểm, sau đó bị hủy do sự cố. Khách nhận lại 180 điểm. Nếu Staff khôi phục và gán điều dưỡng mới, hệ thống cần trừ lại 180 điểm để giữ mức giá đã giảm. Khách đã dùng mất số điểm đó và hiện còn dưới 180 thì không thể khôi phục theo cách này.

**Trong code** · [Khôi phục và gán người mới · L451](../../src/main/webapp/WEB-INF/views/staff/dispatch.jsp#L451) → [action=assign · L838](../../src/main/webapp/WEB-INF/views/staff/dispatch.jsp#L838) → [StaffDispatchController · L77](../../src/main/java/com/carenest/management/controller/StaffDispatchController.java#L77) → [assignOrReplaceCaregiver() · L86](../../src/main/java/com/carenest/management/service/StaffDispatchService.java#L86) → [StaffDispatchDAO · L327](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L327) khóa booking. [Các điều kiện chặn · L393](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L393) gồm đã có báo cáo, đã qua giờ kết thúc, đã hoàn tiền ngoài hoặc đang chờ thanh toán theo điều kiện trong DAO. Với đơn `CANCELLED`, [DAO gọi restore() · L420](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L420).

[restore() · L161](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L161) bỏ qua đơn không dùng điểm, khóa và so số dư với điểm cũ, tăng `loyalty_cycle` rồi ghi `REDEEM` của chu kỳ mới. Nếu không đủ điểm, DAO hủy giao dịch. Khi gán hợp lệ, [UPDATE booking · L350](../../src/main/java/com/carenest/management/dao/StaffDispatchDAO.java#L350) đưa đơn về `CONFIRMED`, xóa lý do hủy và điều chỉnh trạng thái tiền. Nếu việc gán thất bại trong giao dịch, thay đổi điểm cũng bị hoàn tác.

| Sự kiện giả định | Loại | Chu kỳ | Thay đổi | Số dư |
|---|---|---|---|---|
| Ban đầu có 250 điểm | — | — | — | 250 |
| Đổi điểm lúc đặt | `REDEEM` | 1 | −180 | 70 |
| Hủy | `REFUND` | 1 | +180 | 250 |
| Khôi phục và gán lại | `REDEEM` | 2 | −180 | 70 |
| Hủy lần nữa nếu đủ điều kiện | `REFUND` | 2 | +180 | 250 |

**Vì sao cần chu kỳ?** [change() · L177](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L177) tìm theo đơn, loại biến động và chu kỳ. Hai lần xử lý cùng một lần hủy chỉ có một dòng hoàn. Lần hủy sau khi khôi phục có chu kỳ mới nên vẫn hoàn được. [EARN · L153](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L153) luôn dùng chu kỳ 1 để mỗi đơn chỉ nhận thưởng hoàn tất một lần.

<a id="quan-tri"></a>

## 4. Admin đối soát và quản lý chính sách

### 4.1. Tra số dư và lịch sử từng khách · UC120, UC121

Admin xem khách nào đang có điểm, tổng điểm đang lưu hành và các lần tích, đổi, hoàn. Khi cần giải thích một số dư, chọn **Xem lịch sử** của khách, lọc theo nguồn và mã đơn rồi đọc biến động cùng số dư sau từng lần. Chỉ số “Đã đổi trước hoàn điểm” cộng tất cả lần đổi, kể cả các lần sau đó đã được hoàn.

**Trong code**

1. [Menu Admin · L105](../../src/main/webapp/WEB-INF/jspf/navbar.jspf#L105) → `GET /admin/loyalty` → [AdminLoyaltyController.doGet() · L26](../../src/main/java/com/carenest/loyalty/controller/AdminLoyaltyController.java#L26) kiểm tra quyền, đọc thống kê và tab → [overview() · L11](../../src/main/java/com/carenest/loyalty/dao/LoyaltyReportDAO.java#L11) đếm khách có số dư dương và tổng số dư, tính `EARN` và `REDEEM` từ lịch sử. Các ô [tổng quan · L24](../../src/main/webapp/WEB-INF/views/admin/loyalty-management.jsp#L24) không thay đổi theo bộ lọc bảng.
2. [page() · L20](../../src/main/java/com/carenest/loyalty/dao/LoyaltyReportDAO.java#L20) lấy danh sách `FAMILY`, `ELDERLY` kể cả khách 0 điểm. [Xem lịch sử · L133](../../src/main/webapp/WEB-INF/views/admin/loyalty-management.jsp#L133) mở `?tab=history&customer=ID`. [Nhánh lịch sử · L33](../../src/main/java/com/carenest/loyalty/dao/LoyaltyReportDAO.java#L33) nối `LoyaltyTransactions` với `Users`, `Bookings`, `DeviceOrders` để lấy mã đơn. Bộ lọc gồm `q`, `role`, `customer`, `kind`, `source` và `page`.
3. [Kết quả · L124](../../src/main/webapp/WEB-INF/views/admin/loyalty-management.jsp#L124) hiển thị nguồn, mã đơn, loại, điểm tăng giảm, số dư sau và thời điểm. Lịch sử xếp ID giao dịch giảm dần. Khi đối chiếu từ số dư đầu, đọc từ cũ tới mới và tính cả [điểm mẫu](#doi-diem). POST ở màn này chỉ lưu cấu hình, chưa có thao tác cộng trừ tùy ý cho một khách.

### 4.2. Bật, tắt và sửa tỷ lệ điểm · UC122

Admin quyết định chính sách cho giao dịch mới. Đơn đã chốt có sẵn số điểm dự kiến và số đã đổi. Thay đổi cấu hình không tự tính lại các đơn đó khi giao hoặc hủy.

| Trường trên form | Khóa trong `SystemRules` | Mặc định | Điều kiện |
|---|---|---|---|
| `enabled` | `LOYALTY_ENABLED` | 1 | 0 tắt, 1 bật |
| `unit` | `LOYALTY_EARN_UNIT` | 10.000 | Số đồng nguyên dương để tích 1 điểm |
| `step` | `LOYALTY_REDEEM_STEP` | 10 | Số điểm nguyên dương mỗi mốc |
| `value` | `LOYALTY_REDEEM_VALUE` | 2.000 | Số đồng nguyên dương, không vượt `unit × step` |
| `cap` | `LOYALTY_MAX_DISCOUNT_PCT` | 20 | Phần trăm nguyên từ 1 đến 100 |

**Trong code**

1. [Form Cấu hình · L43](../../src/main/webapp/WEB-INF/views/admin/loyalty-management.jsp#L43) → `POST /admin/loyalty?tab=settings` → [doPost() · L54](../../src/main/java/com/carenest/loyalty/controller/AdminLoyaltyController.java#L54) kiểm tra Admin và `rulesToken`, đọc số nguyên rồi dựng [LoyaltyService.Rules · L15](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L15). Giá trị sai trả thông báo ngay tại trang.
2. [save() · L49](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L49) cập nhật năm khóa trong cùng giao dịch, đọc lại để so khớp rồi `commit`. Lỗi dẫn tới `rollback`. [rules() · L37](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L37) yêu cầu đủ cả năm khóa.
3. [checkout() · L89](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L89) ghi `loyalty_unit=0` khi tạo đơn lúc chương trình tắt. Đơn cũ có `loyalty_unit=NULL` được [settle() · L148](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L148) bỏ qua. Đơn đã tính thưởng trước khi tắt vẫn dùng `expected_points` đã lưu khi hoàn thành. Riêng booking chưa dùng điểm muốn đổi bổ sung sẽ giữ đơn vị tích cũ nhưng kiểm tra bật/tắt, mốc đổi, giá trị và trần giảm hiện hành tại lúc đổi.

## 5. Tình huống kiểm tra khi trình bày

| Thử thay đổi | Kết quả cần quan sát | Nơi dừng |
|---|---|---|
| Số dư 9 điểm ở cấu hình mặc định | Chưa đủ một mốc, ẩn lựa chọn đổi | [Tính mốc · L9](../../src/main/webapp/assets/js/loyalty.js#L9) |
| Mở hai form, dùng hết điểm trên form thứ nhất rồi gửi form thứ hai với giá cũ | Máy chủ tính lại, từ chối lựa chọn cũ nếu không còn khớp | [Kiểm tra số dư · L101](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L101) |
| Cùng đơn vừa nhận tiền nhưng chưa giao hoặc kết ca | Chưa có dòng `EARN` | [Điều kiện thưởng · L151](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L151) |
| Gọi lại xử lý hoàn điểm trong cùng chu kỳ | Số dư không tăng thêm | [Chặn ghi trùng · L177](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L177) |
| Tắt chương trình giữa lúc đặt và lúc giao đơn đã chốt thưởng | Đơn cũ nhận số dự kiến, đơn mới có `loyalty_unit=0` | [Chốt đơn vị · L90](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L90), [đọc thưởng · L152](../../src/main/java/com/carenest/loyalty/service/LoyaltyService.java#L152) |

[Đơn thiết bị](01-thiet-bi.md) · [Quyền Admin và Manager](02-tai-khoan.md) · [Mục lục](README.md)
