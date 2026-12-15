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
    <c:choose>
    <c:when test="${paymentType == 'DEVICE'}">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Thanh toán thiết bị</h1>
        <p class="text-sm text-slate-500">Mã đơn hàng: <strong><c:out value="${deviceOrder.order_code}"/></strong></p>
      </div>
      <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
        <div><h2 class="font-bold text-slate-900"><c:out value="${deviceOrder.device_name}"/></h2><p class="text-sm text-slate-500">Model: <c:out value="${deviceOrder.model}"/> · Số lượng: 1</p></div>
        <dl class="grid grid-cols-1 sm:grid-cols-2 gap-4 text-sm">
          <div><dt class="text-slate-500">Người nhận</dt><dd class="font-semibold"><c:out value="${deviceOrder.receiver_name}"/></dd></div>
          <div><dt class="text-slate-500">Số điện thoại</dt><dd class="font-semibold"><c:out value="${deviceOrder.receiver_phone}"/></dd></div>
          <div class="sm:col-span-2"><dt class="text-slate-500">Địa chỉ nhận hàng</dt><dd class="font-semibold"><c:out value="${deviceOrder.delivery_address}"/></dd></div>
          <div><dt class="text-slate-500">Tổng tiền</dt><dd class="font-extrabold text-brand-600 text-lg"><fmt:formatNumber value="${deviceOrder.total_amount}" maxFractionDigits="2"/> VNĐ</dd></div>
          <div><dt class="text-slate-500">Phương thức thanh toán</dt><dd class="font-semibold"><c:out value="${deviceOrder.payment_method == 'COD' ? 'Thanh toán khi nhận hàng (COD)' : deviceOrder.payment_method}"/></dd></div>
          <div><dt class="text-slate-500">Trạng thái thanh toán</dt><dd class="font-semibold">${deviceOrder.payment_status == 'PAID' ? 'Đã thanh toán' : 'Chưa thanh toán'}</dd></div>
        </dl>
        <c:choose>
          <c:when test="${deviceOrder.payment_status == 'PAID'}"><p class="p-4 rounded-2xl bg-emerald-50 text-emerald-800 text-sm">Đã ghi nhận thanh toán. Đơn hàng đang chờ hoàn thành giao hàng.</p></c:when>
          <c:when test="${deviceOrder.payment_method == 'COD'}"><p class="p-4 rounded-2xl bg-slate-50 text-slate-600 text-sm">Vui lòng thanh toán khi nhận hàng. Nhân viên sẽ cập nhật trạng thái sau khi nhận đủ tiền thực tế.</p></c:when>
          <c:otherwise><p class="p-4 rounded-2xl bg-amber-50 text-amber-800 text-sm">Thanh toán trực tuyến cho thiết bị chưa khả dụng. Vui lòng liên hệ nhân viên hỗ trợ.</p></c:otherwise>
        </c:choose>
        <div class="flex flex-wrap justify-end gap-3 pt-2">
          <a href="${pageContext.request.contextPath}/customer/devices" class="px-6 py-2.5 rounded-xl bg-slate-100 hover:bg-slate-200 text-sm font-semibold">Quay lại</a>
          <button type="button" disabled class="px-6 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold opacity-50 cursor-not-allowed">${deviceOrder.payment_status == 'PAID' ? 'Đã thanh toán' : deviceOrder.payment_method == 'COD' ? 'Thanh toán khi nhận hàng' : 'Thanh toán trực tuyến'}</button>
        </div>
      </section>
    </c:when>
    <c:otherwise>
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Chọn hình thức thanh toán</h1>
      <p class="text-sm text-slate-500">Mã đặt lịch: <strong>${booking.bookingCode}</strong> — Tổng tiền: <strong class="text-brand-600">${booking.totalAmount} VNĐ</strong></p>
    </div>

    <form action="${pageContext.request.contextPath}/customer/booking" method="POST"
          class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
      <input type="hidden" name="bookingId" value="${booking.bookingId}" />
      <input type="hidden" name="action" value="choose_payment" />

      <label class="flex items-start gap-3 p-4 rounded-2xl border border-slate-200 cursor-pointer hover:border-brand-500">
        <input type="radio" name="paymentMethod" value="PAY_NOW" checked class="mt-1" />
        <div>
          <span class="font-bold text-slate-900 block">Thanh toán ngay qua VNPAY Sandbox (Pay Now)</span>
          <span class="text-sm text-slate-500">Chuyển hướng sang cổng thanh toán VNPAY để hoàn tất ngay.</span>
        </div>
      </label>

      <label class="flex items-start gap-3 p-4 rounded-2xl border border-slate-200 cursor-pointer hover:border-brand-500">
        <input type="radio" name="paymentMethod" value="PAY_LATER" class="mt-1" />
        <div>
          <span class="font-bold text-slate-900 block">Thanh toán sau khi hoàn thành dịch vụ (Pay Later)</span>
          <span class="text-sm text-slate-500">Bạn có thể hủy trước khi Caregiver bắt đầu ca, và thanh toán bằng tiền mặt hoặc VNPAY sau ca.</span>
        </div>
      </label>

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
