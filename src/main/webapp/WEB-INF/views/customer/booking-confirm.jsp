<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-3xl w-full mx-auto px-4 py-8 space-y-6">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Trạng thái đơn chăm sóc</h1>
      <p class="text-sm text-slate-500">
        Mã đặt lịch: <span class="font-bold text-slate-800">${booking.bookingCode}</span>
        &bull; Hình thức: <strong>${booking.bookingMode == 'INSTANT' ? 'Đặt ngay' : 'Đặt trước'}</strong>
      </p>
    </div>

    <c:if test="${not empty error}">
      <div class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700 font-medium">
        ${error}
      </div>
    </c:if>

    <c:choose>
      <c:when test="${booking.bookingStatus == 'CANCELLED'}">
        <div id="caregiverLoadingBox" class="rounded-2xl bg-slate-50 border border-slate-200 p-6 flex items-center gap-3 text-sm text-slate-600">
          <i class="fa-solid fa-circle-notch fa-spin text-brand-600 text-lg"></i>
          <span class="font-medium">Hệ thống đang tìm kiếm và phân công Caregiver phù hợp nhất cho bạn...</span>
        </div>
        <div id="caregiverCancelBox" class="hidden rounded-2xl bg-rose-50 border border-rose-200 px-5 py-4 text-rose-900 flex items-center gap-3">
          <i class="fa-solid fa-circle-xmark text-2xl text-rose-600"></i>
          <div>
            <h2 class="text-base font-extrabold">Hiện tại không có Caregiver sẵn làm dịch vụ đó</h2>
            <p class="text-xs text-rose-800 mt-0.5">Đơn của bạn đã bị hủy. Vui lòng thử đặt lại sau.</p>
          </div>
        </div>
        <script>
          setTimeout(() => {
            const loading = document.getElementById('caregiverLoadingBox');
            const cancelBox = document.getElementById('caregiverCancelBox');
            if (loading) loading.classList.add('hidden');
            if (cancelBox) cancelBox.classList.remove('hidden');
          }, 2000);
        </script>
      </c:when>
      <c:when test="${booking.bookingStatus == 'WAIT_CAREGIVER_ACCEPT'}">
        <div class="rounded-2xl bg-sky-50 border border-sky-200 px-5 py-4 text-sky-900 flex items-center gap-3">
          <i class="fa-regular fa-clock text-2xl text-sky-600"></i>
          <div>
            <h2 class="text-base font-extrabold">Đơn Đặt trước đã lên Danh sách đơn Điều dưỡng!</h2>
            <p class="text-xs text-sky-800 mt-0.5">Điều dưỡng sẽ chủ động xem lịch và nhận đơn. Nếu tới giờ hẹn vẫn chưa có người nhận, hệ thống sẽ tự động quét như Đặt ngay.</p>
          </div>
        </div>
      </c:when>
      <c:when test="${booking.bookingStatus == 'CONFIRMED'}">
        <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-5 py-4 text-emerald-900 flex items-center gap-3">
          <i class="fa-solid fa-circle-check text-2xl text-emerald-600"></i>
          <div>
            <h2 class="text-base font-extrabold">Đã tìm thấy và phân công Điều dưỡng!</h2>
            <p class="text-xs text-emerald-800 mt-0.5">Điều dưỡng đã được gán cho đơn của bạn và chuẩn bị Check-in ca làm.</p>
          </div>
        </div>
      </c:when>
    </c:choose>

    <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
      <div class="flex items-start justify-between gap-4 border-b border-slate-100 pb-4">
        <div>
          <span class="text-xs font-semibold uppercase tracking-wider text-brand-600">Dịch vụ đã chọn</span>
          <h2 class="text-lg font-bold text-slate-900">${service.serviceName}</h2>
          <p class="text-sm text-slate-500">Thời gian: ${booking.startTime} - ${booking.endTime}</p>
          <p class="text-xs text-slate-500 mt-0.5">Thanh toán: ${booking.paymentMethod} &bull; ${booking.paymentStatus == 'PAID' ? 'Đã thanh toán' : 'Thanh toán sau (Pay Later)'}</p>
        </div>
        <div class="text-right">
          <span class="text-xs text-slate-500 block">Tổng chi phí</span>
          <span class="text-xl font-extrabold text-brand-600">${booking.totalAmount} VNĐ</span>
        </div>
      </div>

      <c:if test="${not empty assignedCaregiver}">
        <div id="caregiverLoadingBox" class="rounded-2xl bg-slate-50 border border-slate-200 p-6 flex items-center gap-3 text-sm text-slate-600">
          <i class="fa-solid fa-circle-notch fa-spin text-brand-600 text-lg"></i>
          <span class="font-medium">Hệ thống đang tìm kiếm và phân công Caregiver phù hợp nhất cho bạn...</span>
        </div>
        <div id="caregiverInfoBox" class="hidden rounded-2xl bg-slate-50 border border-slate-200 p-5 space-y-2">
          <div class="flex items-center justify-between">
            <h3 class="text-base font-bold text-slate-900">
              <i class="fa-solid fa-user-nurse text-brand-600 mr-1.5"></i> ${assignedCaregiver.fullName}
            </h3>
            <span class="text-sm font-semibold text-amber-600">
              <i class="fa-solid fa-star mr-1"></i> ${assignedCaregiver.ratingAvg} (${assignedCaregiver.totalReviews} đánh giá)
            </span>
          </div>
          <p class="text-sm text-slate-600">Kinh nghiệm: <strong>${assignedCaregiver.experienceYears} năm</strong> | Chứng chỉ: ${assignedCaregiver.licenseNumber}</p>
          <p class="text-sm text-slate-600">SĐT: ${assignedCaregiver.phone} | Email: ${assignedCaregiver.email}</p>
          <p class="text-sm text-slate-500 italic">${assignedCaregiver.bio}</p>
        </div>
        <script>
          setTimeout(() => {
            const loading = document.getElementById('caregiverLoadingBox');
            const info = document.getElementById('caregiverInfoBox');
            if (loading) loading.classList.add('hidden');
            if (info) info.classList.remove('hidden');
          }, 2500);
        </script>
      </c:if>

      <div class="flex flex-wrap justify-end gap-3 pt-2">
        <%-- Chuyển sang trang Lịch hẹn (CustomerViewController GET /customer/appointments) --%>
        <a href="${pageContext.request.contextPath}/customer/appointments"
           class="px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold transition inline-flex items-center gap-2">
          <i class="fa-solid fa-list-check"></i> Theo dõi Lịch hẹn
        </a>

        <c:if test="${booking.bookingStatus == 'SEARCHING_CAREGIVER' || booking.bookingStatus == 'WAIT_CAREGIVER_ACCEPT' || booking.bookingStatus == 'CONFIRMED' || booking.bookingStatus == 'PENDING_PAYMENT'}">
          <%-- Gửi yêu cầu hủy đơn (action=cancel) lên BookingController qua POST /customer/booking --%>
          <form action="${pageContext.request.contextPath}/customer/booking" method="POST"
                onsubmit="return confirm('Bạn có chắc chắn muốn hủy đơn ${booking.bookingCode}? Nếu đã thanh toán, hệ thống sẽ đánh dấu hoàn tiền thủ công ngoài hệ thống.');">
            <input type="hidden" name="bookingId" value="${booking.bookingId}" />
            <input type="hidden" name="from" value="appointments" />
            <input type="hidden" name="action" value="cancel" />
            <button type="submit" class="px-4 py-2.5 rounded-xl border border-red-300 text-red-600 text-sm font-semibold hover:bg-red-50 transition">
              Hủy đơn
            </button>
          </form>
        </c:if>
        <a href="${pageContext.request.contextPath}/customer/booking"
           class="px-5 py-2.5 rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-sm font-semibold transition inline-flex items-center gap-2">
          <i class="fa-solid fa-arrow-left"></i> Đặt đơn khác
        </a>
      </div>
    </div>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
