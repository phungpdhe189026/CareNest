<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-2xl w-full mx-auto px-4 py-8 space-y-6">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Chọn hình thức thanh toán</h1>
      <p class="text-sm text-slate-500">Mã đặt lịch: <strong>${booking.bookingCode}</strong> — Giá hiện tại: <strong class="text-brand-600">${booking.totalAmount} VNĐ</strong></p>
    </div>

    <c:choose>
      <c:when test="${paymentExpired || not empty pendingUntil}">
        <div class="rounded-2xl border border-amber-200 bg-amber-50 p-5 text-amber-900 space-y-3" role="status">
          <c:choose>
            <c:when test="${paymentExpired}">
              <p>Đơn đã hết hạn thanh toán. Hệ thống sẽ tự hủy đơn và hoàn lại điểm đã dùng.</p>
            </c:when>
            <c:otherwise>
              <p>Giao dịch đang chờ kết quả đến ${pendingUntil}. Hãy hoàn tất ở trang thanh toán đã mở.</p>
              <p>Nếu bạn đã đóng trang đó, hãy kiểm tra lại sau khi giao dịch hết hạn. Nếu tài khoản đã bị trừ tiền, vui lòng liên hệ hỗ trợ trước khi thử lại.</p>
            </c:otherwise>
          </c:choose>
          <a class="inline-block font-bold underline" href="${pageContext.request.contextPath}/customer/appointments">Xem lịch hẹn</a>
        </div>
      </c:when>
      <c:otherwise>
        <form action="${pageContext.request.contextPath}/customer/booking" method="POST"
              class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
          <input type="hidden" name="bookingId" value="${booking.bookingId}" />
          <input type="hidden" name="action" value="choose_payment" />
          <%@ include file="/WEB-INF/views/common/loyalty-checkout.jspf" %>
          <p class="flex justify-between font-bold">Cần thanh toán <span id="paymentNet">${booking.totalAmount} VNĐ</span></p>

          <label class="flex items-start gap-3 p-4 rounded-2xl border border-slate-200 cursor-pointer hover:border-brand-500">
            <input type="radio" name="paymentMethod" value="PAY_NOW" checked class="mt-1" />
            <div>
              <span class="font-bold text-slate-900 block">Thanh toán ngay qua VNPAY Sandbox (Pay Now)</span>
              <span class="text-sm text-slate-500">Chuyển hướng sang cổng thanh toán VNPAY để hoàn tất ngay.</span>
            </div>
          </label>

          <c:if test="${booking.bookingStatus == 'PENDING_PAYMENT'}">
          <label class="flex items-start gap-3 p-4 rounded-2xl border border-slate-200 cursor-pointer hover:border-brand-500">
            <input type="radio" name="paymentMethod" value="PAY_LATER" class="mt-1" />
            <div>
              <span class="font-bold text-slate-900 block">Thanh toán sau khi hoàn thành dịch vụ (Pay Later)</span>
              <span class="text-sm text-slate-500">Bạn có thể hủy trước khi Caregiver bắt đầu ca, và thanh toán bằng tiền mặt hoặc VNPAY sau ca.</span>
            </div>
          </label>

          </c:if>
          <div class="flex justify-end gap-3 pt-2">
            <button type="submit" class="px-6 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition">
              Tiếp tục
            </button>
          </div>
        </form>
      </c:otherwise>
    </c:choose>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
