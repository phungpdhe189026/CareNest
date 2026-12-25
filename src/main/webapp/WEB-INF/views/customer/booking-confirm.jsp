<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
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
      <div data-auto-dismiss="5000" class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700 font-medium">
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
      <c:when test="${booking.bookingStatus == 'SEARCHING_CAREGIVER'}">
        <div id="searchingBanner" class="rounded-2xl bg-amber-50 border border-amber-200 px-5 py-4 text-amber-900 flex items-center gap-3">
          <i class="fa-solid fa-circle-notch fa-spin text-2xl text-amber-600"></i>
          <div>
            <h2 class="text-base font-extrabold">Đang tìm người chăm sóc đang hoạt động gần bạn</h2>
            <p class="text-xs text-amber-800 mt-0.5">Hệ thống đang quét liên tục để tìm và phân công Caregiver phù hợp nhất cho bạn...</p>
          </div>
        </div>
        <div id="confirmedBanner" class="hidden rounded-2xl bg-emerald-50 border border-emerald-200 px-5 py-4 text-emerald-900 flex items-center gap-3">
          <i class="fa-solid fa-circle-check text-2xl text-emerald-600"></i>
          <div>
            <h2 class="text-base font-extrabold">Đã tìm thấy và phân công Điều dưỡng!</h2>
            <p class="text-xs text-emerald-800 mt-0.5">Điều dưỡng đã được gán cho đơn của bạn và chuẩn bị Check-in ca làm.</p>
          </div>
        </div>
        <div id="cancelledBanner" class="hidden rounded-2xl bg-rose-50 border border-rose-200 px-5 py-4 text-rose-900 flex items-center gap-3">
          <i class="fa-solid fa-circle-xmark text-2xl text-rose-600"></i>
          <div>
            <h2 class="text-base font-extrabold">Không tìm thấy caregiver phù hợp</h2>
            <p class="text-xs text-rose-800 mt-0.5">Đơn của bạn đã bị hủy do hết thời gian quét. Vui lòng thử đặt lại sau.</p>
          </div>
        </div>
        <div id="dynamicCaregiverBox" class="hidden rounded-2xl bg-slate-50 border border-slate-200 p-5 space-y-2">
          <div class="flex items-center justify-between">
            <h3 class="text-base font-bold text-slate-900">
              <i class="fa-solid fa-user-nurse text-brand-600 mr-1.5"></i> <span id="dynCgName"></span>
            </h3>
            <span id="dynCgRating" class="text-xs font-semibold text-amber-600"></span>
          </div>
          <div id="dynCgMeta" class="text-xs text-slate-600"></div>
          <div id="dynCgBio" class="text-xs text-slate-500"></div>
        </div>
        <script>
          (function() {
            const statusUrl = '${pageContext.request.contextPath}/customer/booking?action=status&bookingId=${booking.bookingId}';
            const timer = setInterval(async () => {
              try {
                const res = await fetch(statusUrl, { headers: { 'Accept': 'application/json' } });
                if (!res.ok) return;
                const data = await res.json();
                if (data.bookingStatus === 'CONFIRMED') {
                  clearInterval(timer);
                  document.getElementById('searchingBanner')?.classList.add('hidden');
                  document.getElementById('confirmedBanner')?.classList.remove('hidden');
                  if (data.caregiver) {
                    document.getElementById('dynCgName').textContent = data.caregiver.fullName || '';
                    document.getElementById('dynCgRating').innerHTML = '<i class="fa-solid fa-star"></i> ' + (data.caregiver.ratingAvg || '5.0') + ' (' + (data.caregiver.totalReviews || 0) + ' đánh giá)';
                    document.getElementById('dynCgMeta').textContent = 'SĐT: ' + (data.caregiver.phone || '') + ' • Kinh nghiệm: ' + (data.caregiver.experienceYears || 0) + ' năm';
                    document.getElementById('dynCgBio').textContent = data.caregiver.bio || '';
                    document.getElementById('dynamicCaregiverBox')?.classList.remove('hidden');
                  }
                } else if (data.bookingStatus === 'CANCELLED') {
                  clearInterval(timer);
                  document.getElementById('searchingBanner')?.classList.add('hidden');
                  document.getElementById('cancelledBanner')?.classList.remove('hidden');
                }
              } catch (e) { /* ignore transient network error */ }
            }, 5000);
          })();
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
          <p class="text-sm text-slate-500">
            Thời gian:
            <c:set var="stStr" value="${booking.startTime}" />
            <c:set var="etStr" value="${booking.endTime}" />
            ${fn:substring(stStr, 8, 10)}/${fn:substring(stStr, 5, 7)}/${fn:substring(stStr, 0, 4)}&nbsp;&nbsp;${fn:substring(stStr, 11, 16)} - ${fn:substring(etStr, 11, 16)}
          </p>
          <c:if test="${not empty booking.pickupAddress}">
            <p class="text-sm text-slate-600 mt-0.5">Địa chỉ: <c:out value="${booking.pickupAddress}" /></p>
          </c:if>
          <p class="text-xs text-slate-500 mt-0.5">Thanh toán: ${booking.paymentMethod} &bull; ${booking.paymentStatus == 'PAID' ? 'Đã thanh toán' : 'Thanh toán sau (Pay Later)'}</p>
        </div>
        <div class="text-right">
          <span class="text-xs text-slate-500 block">Tổng chi phí</span>
          <span class="text-xl font-extrabold text-brand-600"><fmt:formatNumber value="${booking.totalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> VNĐ</span>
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
          <%-- Gửi yêu cầu hủy đơn (action=cancel) qua popup chọn lý do tới BookingController (/customer/booking) --%>
          <button type="button" onclick="openCancelModal('${booking.bookingId}', '${booking.bookingCode}')"
                  class="px-4 py-2.5 rounded-xl border border-red-300 text-red-600 text-sm font-semibold hover:bg-red-50 transition">
            Hủy đơn
          </button>
        </c:if>
        <a href="${pageContext.request.contextPath}/customer/booking"
           class="px-5 py-2.5 rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-sm font-semibold transition inline-flex items-center gap-2">
          <i class="fa-solid fa-arrow-left"></i> Đặt đơn khác
        </a>
      </div>
    </div>
  </main>

  <div id="cancelBookingModal" class="fixed inset-0 z-50 hidden bg-slate-900/50 backdrop-blur-sm flex items-center justify-center p-4">
    <div class="bg-white rounded-3xl border border-slate-200 shadow-2xl w-full max-w-md p-6 space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 class="text-base font-bold text-slate-900">Xác nhận hủy đơn <span id="cancelModalCode" class="text-brand-600"></span></h3>
        <button type="button" onclick="closeCancelModal()" class="text-slate-400 hover:text-slate-700 text-lg">&times;</button>
      </div>
      <form action="${pageContext.request.contextPath}/customer/booking" method="POST" onsubmit="return submitCancelModal(event)" class="space-y-4">
        <input type="hidden" name="action" value="cancel" />
        <input type="hidden" name="from" value="appointments" />
        <input type="hidden" id="cancelModalBookingId" name="bookingId" value="" />
        <input type="hidden" id="cancelModalReason" name="reason" value="" />
        <div class="space-y-2 text-sm text-slate-700">
          <p class="font-semibold text-slate-800">Vui lòng chọn lý do hủy:</p>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cancelReasonRadio" value="Thay đổi lịch trình cá nhân" onchange="toggleOtherCancelReason()" class="text-brand-600" />
            <span>Thay đổi lịch trình cá nhân</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cancelReasonRadio" value="Đặt nhầm dịch vụ hoặc thời gian" onchange="toggleOtherCancelReason()" class="text-brand-600" />
            <span>Đặt nhầm dịch vụ hoặc thời gian</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cancelReasonRadio" value="Không còn nhu cầu sử dụng dịch vụ" onchange="toggleOtherCancelReason()" class="text-brand-600" />
            <span>Không còn nhu cầu sử dụng dịch vụ</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cancelReasonRadio" value="OTHER" onchange="toggleOtherCancelReason()" class="text-brand-600" />
            <span>Khác</span>
          </label>
        </div>
        <div id="otherCancelReasonWrap" class="hidden">
          <textarea id="otherCancelReasonInput" rows="3" placeholder="Điền lý do hủy khác..."
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500"></textarea>
        </div>
        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeCancelModal()" class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 text-sm font-semibold hover:bg-slate-50">Đóng</button>
          <button type="submit" class="px-4 py-2 rounded-xl bg-red-600 hover:bg-red-700 text-white text-sm font-semibold">Xác nhận hủy</button>
        </div>
      </form>
    </div>
  </div>
  <script>
    function openCancelModal(bookingId, bookingCode) {
      document.getElementById('cancelModalBookingId').value = bookingId;
      document.getElementById('cancelModalCode').textContent = bookingCode || '';
      document.querySelectorAll('input[name="cancelReasonRadio"]').forEach(r => r.checked = false);
      const otherWrap = document.getElementById('otherCancelReasonWrap');
      const otherInput = document.getElementById('otherCancelReasonInput');
      if (otherWrap) otherWrap.classList.add('hidden');
      if (otherInput) otherInput.value = '';
      document.getElementById('cancelBookingModal').classList.remove('hidden');
    }
    function closeCancelModal() {
      document.getElementById('cancelBookingModal').classList.add('hidden');
    }
    function toggleOtherCancelReason() {
      const selected = document.querySelector('input[name="cancelReasonRadio"]:checked');
      const isOther = selected && selected.value === 'OTHER';
      document.getElementById('otherCancelReasonWrap').classList.toggle('hidden', !isOther);
    }
    function submitCancelModal(e) {
      const selected = document.querySelector('input[name="cancelReasonRadio"]:checked');
      if (!selected) {
        e.preventDefault();
        alert('Vui lòng chọn lý do hủy đơn.');
        return false;
      }
      let reason = selected.value;
      if (reason === 'OTHER') {
        const otherVal = (document.getElementById('otherCancelReasonInput').value || '').trim();
        if (!otherVal) {
          e.preventDefault();
          alert('Vui lòng điền lý do hủy khác.');
          return false;
        }
        reason = otherVal;
      }
      document.getElementById('cancelModalReason').value = reason;
      return true;
    }
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
