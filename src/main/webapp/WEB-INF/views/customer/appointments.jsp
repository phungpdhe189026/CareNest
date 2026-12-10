<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Lịch sử &amp; Lịch hẹn chăm sóc</h1>
        <p class="text-sm text-slate-500">Theo dõi các ca chăm sóc đã đặt, điều dưỡng được phân công và trạng thái thanh toán.</p>
      </div>
      <a href="${pageContext.request.contextPath}/customer/booking"
         class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition inline-flex items-center gap-2">
        <i class="fa-solid fa-calendar-plus"></i> Đặt lịch mới
      </a>
    </div>

    <c:if test="${param.confirmed == '1' || param.payment == 'success'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đặt lịch và phân công Caregiver thành công!
      </div>
    </c:if>
    <c:if test="${param.caregiverChanged == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-rotate mr-1.5"></i> Đã đổi sang Caregiver phù hợp khác thành công!
      </div>
    </c:if>
    <c:if test="${param.noOtherCaregiver == '1'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium">
        <i class="fa-solid fa-triangle-exclamation mr-1.5"></i> Không còn Caregiver phù hợp khác rảnh trong khung giờ này.
      </div>
    </c:if>
    <c:if test="${param.cancelled == '1'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium">
        <i class="fa-solid fa-ban mr-1.5"></i> Đã hủy booking thành công.
      </div>
    </c:if>

    <div class="flex flex-wrap gap-2 bg-slate-100 p-1.5 rounded-2xl w-fit">
      <button type="button" onclick="filterAppointments('ALL', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition bg-white text-brand-700 shadow-sm">Tất cả</button>
      <button type="button" onclick="filterAppointments('PENDING_PAYMENT', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Chờ thanh toán</button>
      <button type="button" onclick="filterAppointments('CONFIRMED', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Đã xác nhận</button>
      <button type="button" onclick="filterAppointments('IN_PROGRESS', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Đang thực hiện</button>
      <button type="button" onclick="filterAppointments('COMPLETED', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Hoàn thành</button>
      <button type="button" onclick="filterAppointments('CANCELLED', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Đã hủy</button>
    </div>

    <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
      <c:choose>
        <c:when test="${empty bookings}">
          <div class="text-center py-12 text-slate-500">
            <div class="w-16 h-16 rounded-2xl bg-slate-100 text-slate-400 flex items-center justify-center mx-auto mb-3">
              <i class="fa-solid fa-calendar-check text-2xl"></i>
            </div>
            <p class="font-semibold text-slate-700">Chưa có lịch hẹn nào được hiển thị</p>
            <p class="text-sm mt-1">Hãy đặt lịch chăm sóc mới để tìm điều dưỡng phù hợp nhất.</p>
          </div>
        </c:when>
        <c:otherwise>
          <div class="space-y-4">
            <c:forEach var="b" items="${bookings}">
              <div data-status="${b.bookingStatus}" class="appt-card rounded-2xl border border-slate-200 p-5 flex flex-col md:flex-row md:items-center justify-between gap-4 hover:border-brand-300 transition">
                <div class="space-y-1.5">
                  <div class="flex flex-wrap items-center gap-2">
                    <span class="font-mono text-xs font-bold px-2.5 py-1 rounded-lg bg-slate-100 text-slate-700">${b.bookingCode}</span>
                    <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-brand-50 text-brand-700">${b.bookingStatus}</span>
                    <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-slate-100 text-slate-700">${b.paymentMethod} - ${b.paymentStatus}</span>
                  </div>
                  <h3 class="text-base font-bold text-slate-900">${b.serviceName}</h3>
                  <div class="text-sm text-slate-600 flex flex-wrap gap-x-5 gap-y-1">
                    <span><i class="fa-regular fa-clock mr-1 text-slate-400"></i> ${b.startTime} - ${b.endTime}</span>
                    <span><i class="fa-solid fa-location-dot mr-1 text-slate-400"></i> ${b.pickupAddress}</span>
                    <span class="font-semibold text-brand-700">${b.totalAmount} VNĐ</span>
                  </div>
                  <div class="mt-2 rounded-xl bg-slate-50 border border-slate-200 p-3 text-xs text-slate-700 space-y-1">
                    <div class="font-bold text-slate-900">Thông tin Caregiver được gán:</div>
                    <c:choose>
                      <c:when test="${not empty b.caregiverName}">
                        <div class="flex flex-wrap gap-x-4 gap-y-1">
                          <span><strong>Họ tên:</strong> <span class="text-brand-700 font-semibold">${b.caregiverName}</span></span>
                          <span><strong>SĐT:</strong> ${b.caregiverPhone}</span>
                          <c:if test="${not empty b.caregiverGender}">
                            <span><strong>Giới tính:</strong> ${b.caregiverGender == 'FEMALE' ? 'Nữ' : (b.caregiverGender == 'MALE' ? 'Nam' : 'Khác')}</span>
                          </c:if>
                          <c:if test="${not empty b.caregiverAge}">
                            <span><strong>Tuổi:</strong> ${b.caregiverAge}</span>
                          </c:if>
                          <span><strong>Kinh nghiệm:</strong> ${b.caregiverExp} năm</span>
                          <span><strong>Đánh giá:</strong> ★ ${b.caregiverRating}</span>
                        </div>
                        <div class="flex flex-wrap gap-x-4 gap-y-1 text-slate-500">
                          <c:if test="${not empty b.caregiverLicense}">
                            <span><strong>Mã CCHN:</strong> ${b.caregiverLicense}</span>
                          </c:if>
                          <c:if test="${not empty b.caregiverAddress}">
                            <span><strong>Địa chỉ làm việc:</strong> ${b.caregiverAddress}</span>
                          </c:if>
                        </div>
                      </c:when>
                      <c:otherwise>
                        <span class="text-amber-600 font-medium">Đang chờ phân công</span>
                      </c:otherwise>
                    </c:choose>
                  </div>
                </div>

                <div class="flex flex-wrap items-center gap-2 shrink-0">
                  <c:if test="${b.bookingStatus == 'CONFIRMED' || b.bookingStatus == 'PENDING_PAYMENT'}">
                    <form action="${pageContext.request.contextPath}/customer/booking" method="POST"
                          onsubmit="return confirm('Bạn có chắc chắn muốn hủy booking ${b.bookingCode}?');">
                      <input type="hidden" name="action" value="cancel" />
                      <input type="hidden" name="from" value="appointments" />
                      <input type="hidden" name="bookingId" value="${b.bookingId}" />
                      <button type="submit"
                              class="px-3.5 py-2 rounded-xl border border-red-200 text-red-700 hover:bg-red-50 text-xs font-semibold transition">
                        <i class="fa-solid fa-xmark mr-1"></i> Hủy booking
                      </button>
                    </form>
                  </c:if>
                </div>
              </div>
            </c:forEach>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
  </main>

  <script>
    function filterAppointments(status, btn) {
      document.querySelectorAll('.appt-tab').forEach(b => {
        b.className = 'appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900';
      });
      btn.className = 'appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition bg-white text-brand-700 shadow-sm';
      const inProgressSet = ['IN_PROGRESS', 'CHECKIN_PENDING_OVERRIDE', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT'];
      const confirmedSet = ['CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM'];
      document.querySelectorAll('.appt-card').forEach(card => {
        const s = card.dataset.status;
        let show = status === 'ALL' || s === status;
        if (status === 'IN_PROGRESS') show = inProgressSet.includes(s);
        if (status === 'CONFIRMED') show = confirmedSet.includes(s);
        card.style.display = show ? '' : 'none';
      });
    }
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
