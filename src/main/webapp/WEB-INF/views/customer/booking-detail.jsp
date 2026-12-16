<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-3xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-5 py-4 text-emerald-900 flex items-center gap-3">
      <i class="fa-solid fa-circle-check text-2xl text-emerald-600"></i>
      <div>
        <h1 class="text-lg font-extrabold">Đặt lịch thành công!</h1>
        <p class="text-sm text-emerald-800">Thông tin đơn chăm sóc của bạn đã được ghi nhận.</p>
      </div>
    </div>

    <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
      <div class="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-4">
        <div>
          <span class="text-xs font-bold uppercase tracking-wider text-slate-400">Mã đơn</span>
          <div class="text-xl font-extrabold text-slate-900">#${booking.bookingCode}</div>
        </div>
        <div class="flex items-center gap-2">
          <span class="px-3 py-1 rounded-full bg-brand-50 text-brand-700 text-xs font-bold">
            ${booking.bookingStatus}
          </span>
          <span class="px-3 py-1 rounded-full bg-orange-50 text-orange-700 text-xs font-semibold">
            ${booking.paymentStatus == 'PAID' ? 'Đã thanh toán' : 'Chưa thanh toán (Pay Later)'}
          </span>
        </div>
      </div>

      <div class="grid sm:grid-cols-2 gap-4 text-sm">
        <div class="rounded-2xl bg-slate-50 p-4">
          <div class="text-xs font-bold uppercase text-slate-400">Dịch vụ</div>
          <div class="font-bold text-slate-900 mt-1">${service.serviceName}</div>
        </div>
        <div class="rounded-2xl bg-slate-50 p-4">
          <div class="text-xs font-bold uppercase text-slate-400">Tổng chi phí</div>
          <div class="font-bold text-brand-700 mt-1">
            <fmt:formatNumber value="${booking.totalAmount}" type="number" maxFractionDigits="0"/> VNĐ
          </div>
        </div>
        <div class="rounded-2xl bg-slate-50 p-4">
          <div class="text-xs font-bold uppercase text-slate-400">Thời gian dự kiến</div>
          <div class="font-semibold text-slate-800 mt-1">
            <fmt:parseDate value="${booking.startTime}" pattern="yyyy-MM-dd'T'HH:mm" var="parsedStartTime" type="both"/>
            <fmt:parseDate value="${booking.endTime}" pattern="yyyy-MM-dd'T'HH:mm" var="parsedEndTime" type="both"/>
            <fmt:formatDate value="${parsedStartTime}" pattern="dd/MM/yyyy  HH:mm"/>
            &ndash;
            <fmt:formatDate value="${parsedEndTime}" pattern="HH:mm"/>
          </div>
        </div>
        <div class="rounded-2xl bg-slate-50 p-4">
          <div class="text-xs font-bold uppercase text-slate-400">Địa chỉ chăm sóc</div>
          <div class="font-semibold text-slate-800 mt-1">${booking.pickupAddress}</div>
        </div>
        <c:if test="${not empty caregiver}">
          <div class="rounded-2xl bg-slate-50 p-4 sm:col-span-2">
            <div class="text-xs font-bold uppercase text-slate-400">Caregiver được phân công</div>
            <div class="font-bold text-slate-900 mt-1">${caregiver.fullName}</div>
            <c:if test="${not empty caregiver.phone}">
              <div class="text-sm text-slate-600 mt-0.5">SĐT: ${caregiver.phone}</div>
            </c:if>
          </div>
        </c:if>
      </div>

      <!-- 3 nút: Đổi Caregiver khác, Hủy Booking, Quay lại -->
      <div class="flex flex-wrap items-center justify-end gap-3 pt-4 border-t border-slate-100">
        <a href="${pageContext.request.contextPath}/customer/booking"
           class="px-5 py-2.5 rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-sm font-semibold transition inline-flex items-center gap-2">
          <i class="fa-solid fa-arrow-left"></i> Quay lại
        </a>

        <form action="${pageContext.request.contextPath}/customer/booking" method="POST"
              onsubmit="return confirm('Bạn chắc chắn muốn hủy booking #${booking.bookingCode}?');">
          <input type="hidden" name="action" value="cancel" />
          <input type="hidden" name="bookingId" value="${booking.bookingId}" />
          <button type="submit"
                  class="px-5 py-2.5 rounded-xl bg-white hover:bg-rose-50 text-rose-600 border border-rose-400 text-sm font-bold transition inline-flex items-center gap-2">
            <i class="fa-solid fa-xmark"></i> Hủy Booking
          </button>
        </form>
      </div>
    </div>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
