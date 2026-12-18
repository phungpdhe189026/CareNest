<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <script src="${pageContext.request.contextPath}/assets/js/carenest-map.js?v=20261217-1"></script>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Xác nhận Check-out &amp; Hoàn tất ca</h1>
        <p class="text-sm text-slate-500">
          Hoàn tất ca làm việc sau khi đã nộp Báo cáo sau ca và khách hàng đã thanh toán (không giới hạn khoảng cách).
        </p>
      </div>
      <a href="${pageContext.request.contextPath}/caregiver/shifts"
         class="px-4 py-2 rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-sm font-semibold transition inline-flex items-center gap-1.5">
        <i class="fa-solid fa-arrow-left"></i> Quay lại danh sách ca
      </a>
    </div>

    <c:if test="${not empty checkoutError}">
      <div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-circle-exclamation mr-1.5"></i> <c:out value="${checkoutError}" />
      </div>
    </c:if>

    <c:if test="${detail.completedAlready}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800 flex flex-wrap items-center justify-between gap-3">
        <div>
          <i class="fa-solid fa-circle-check mr-1.5"></i>
          Ca làm việc này đã hoàn tất Check-out
          <c:if test="${not empty detail.checkoutTime}">
            lúc <strong><fmt:formatDate value="${detail.checkoutTime}" pattern="HH:mm dd/MM/yyyy" /></strong>
          </c:if>.
        </div>
        <a href="${pageContext.request.contextPath}/caregiver/shifts?tab=history"
           class="px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold transition">
          Xem lịch sử ca
        </a>
      </div>
    </c:if>

    <c:if test="${!detail.completedAlready && !detail.readyToCheckout}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm font-medium text-amber-900 space-y-1">
        <div>
          <i class="fa-solid fa-lock mr-1.5"></i>
          <strong>Chưa đủ điều kiện mở Check-out:</strong>
        </div>
        <ul class="list-disc pl-5 text-xs space-y-0.5 text-amber-800">
          <c:if test="${!detail.hasReport}">
            <li>Cần nộp <strong>Báo cáo sau ca</strong> trước khi Check-out.</li>
          </c:if>
          <c:if test="${!detail.paid}">
            <li>Khách hàng cần <strong>hoàn tất thanh toán</strong> trước khi Check-out.</li>
          </c:if>
          <c:if test="${detail.hasReport && detail.paid && !detail.readyStatus}">
            <li>Ca làm chưa sẵn sàng để Check-out lúc này.</li>
          </c:if>
        </ul>
      </div>
    </c:if>

    <!-- Tóm tắt ca, Báo cáo sau ca & Thanh toán -->
    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <div class="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
        <div>
          <div class="flex flex-wrap items-center gap-2">
            <span class="px-2.5 py-1 rounded-full bg-slate-100 text-slate-800 text-xs font-extrabold">#<c:out value="${detail.bookingCode}" /></span>
            <span class="px-2.5 py-1 rounded-full text-xs font-bold ${detail.bookingMode == 'INSTANT' ? 'bg-amber-50 text-amber-700' : 'bg-indigo-50 text-indigo-700'}">
              ${detail.bookingMode == 'INSTANT' ? 'Đặt ngay' : 'Đặt trước'}
            </span>
            <span class="px-2.5 py-1 rounded-full text-xs font-bold ${detail.paid ? 'bg-emerald-100 text-emerald-800' : 'bg-orange-100 text-orange-800'}">
              <i class="fa-solid ${detail.paid ? 'fa-circle-check' : 'fa-clock'} mr-1"></i>
              ${detail.paid ? 'Đã thanh toán' : 'Chưa thanh toán'}
            </span>
            <span class="px-2.5 py-1 rounded-full text-xs font-bold ${detail.hasReport ? 'bg-indigo-100 text-indigo-800' : 'bg-slate-100 text-slate-600'}">
              <i class="fa-solid fa-file-medical mr-1"></i>
              ${detail.hasReport ? 'Đã nộp báo cáo sau ca' : 'Chưa có báo cáo sau ca'}
            </span>
          </div>
          <h2 class="text-lg font-extrabold text-slate-900 mt-2"><c:out value="${detail.serviceName}" /></h2>
          <div class="text-xs text-slate-600 mt-1 flex flex-wrap gap-x-5 gap-y-1">
            <span>
              <i class="fa-regular fa-clock text-brand-600 mr-1"></i>
              Lịch đặt (dự kiến):
              <fmt:formatDate value="${detail.startTime}" pattern="HH:mm dd/MM/yyyy" /> &ndash;
              <fmt:formatDate value="${detail.endTime}" pattern="HH:mm" />
            </span>
            <c:if test="${not empty detail.checkinTime}">
              <span class="text-emerald-700 font-semibold">
                <i class="fa-solid fa-right-to-bracket mr-1"></i>
                Đã Check-in: <fmt:formatDate value="${detail.checkinTime}" pattern="HH:mm dd/MM" />
                <c:if test="${not empty detail.checkinMethodDisplay}">(${detail.checkinMethodDisplay})</c:if>
              </span>
              <span class="text-brand-700 font-bold">
                <i class="fa-solid fa-stopwatch mr-1"></i>
                Thời gian phục vụ: ${detail.elapsedDurationDisplay}
              </span>
            </c:if>
          </div>
        </div>

        <div class="text-right text-xs text-slate-500 space-y-0.5">
          <div>Khách đặt: <strong class="text-slate-800"><c:out value="${detail.customerName}" /></strong></div>
          <div>SĐT liên hệ: <strong class="text-slate-800"><c:out value="${detail.customerPhone}" /></strong></div>
          <c:if test="${detail.estimatedPayout != null}">
            <div class="pt-1 text-teal-700 font-bold">
              Thù lao ca (${100 - detail.commissionPct}%):
              <fmt:formatNumber value="${detail.estimatedPayout}" type="number" maxFractionDigits="0" /> VNĐ
            </div>
          </c:if>
        </div>
      </div>

      <div class="grid sm:grid-cols-2 gap-4 text-sm">
        <div class="rounded-2xl bg-slate-50 border border-slate-200/80 p-4">
          <div class="text-xs font-bold uppercase tracking-wider text-slate-400">Người cao tuổi</div>
          <div class="font-bold text-slate-900 mt-1"><c:out value="${detail.recipientName}" /></div>
          <c:if test="${not empty detail.recipientPhone}">
            <div class="text-xs text-slate-600 mt-0.5">SĐT nhà: <c:out value="${detail.recipientPhone}" /></div>
          </c:if>
        </div>
        <div class="rounded-2xl bg-slate-50 border border-slate-200/80 p-4">
          <div class="text-xs font-bold uppercase tracking-wider text-slate-400">Địa điểm chăm sóc</div>
          <div class="font-semibold text-slate-800 mt-1">
            <i class="fa-solid fa-location-dot text-rose-500 mr-1"></i>
            <c:out value="${detail.pickupAddress}" />
          </div>
        </div>
      </div>

      <c:if test="${not empty detail.earlyCheckinReason}">
        <div class="rounded-2xl bg-sky-50 border border-sky-200 p-3.5 text-xs text-sky-900">
          <i class="fa-solid fa-comment-dots text-sky-600 mr-1"></i>
          <strong>Lý do Check-in sớm:</strong> <c:out value="${detail.earlyCheckinReason}" />
        </div>
      </c:if>

      <c:if test="${detail.hasReport}">
        <div class="rounded-2xl border border-indigo-200/80 bg-indigo-50/60 p-4 text-xs space-y-1.5">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <span class="font-extrabold text-indigo-900">
              <i class="fa-solid fa-clipboard-check mr-1"></i> Báo cáo sau ca đã bàn giao
            </span>
            <c:if test="${detail.reportAbnormalTrend}">
              <span class="px-2 py-0.5 rounded-full bg-rose-100 text-rose-800 font-bold">Có dấu hiệu bất thường</span>
            </c:if>
          </div>
          <c:if test="${not empty detail.reportSummary}">
            <div class="text-slate-800 whitespace-pre-line"><c:out value="${detail.reportSummary}" /></div>
          </c:if>
          <c:if test="${not empty detail.reportIncidents}">
            <div class="text-amber-900"><strong>Sự cố nhỏ:</strong> <c:out value="${detail.reportIncidents}" /></div>
          </c:if>
        </div>
      </c:if>
    </section>

    <c:if test="${detail.readyToCheckout}">
      <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div>
            <h2 class="text-lg font-extrabold text-slate-900">
              <i class="fa-solid fa-flag-checkered text-brand-600 mr-1.5"></i> Hoàn tất Check-out ca làm
            </h2>
            <p class="text-sm text-slate-600 mt-1">
              Khi bấm xác nhận, ca làm sẽ chuyển sang <strong>Hoàn thành</strong> và lịch của bạn được giải phóng để nhận đơn mới.
              Bạn có thể bấm ngay tại nhà hoặc tạm giữ trạng thái này để nghỉ ngơi trước khi nhận ca tiếp theo.
            </p>
          </div>
        </div>

        <form id="confirmCheckoutForm" action="${pageContext.request.contextPath}/caregiver/checkout" method="POST"
              class="flex flex-wrap items-center gap-3">
          <input type="hidden" name="bookingId" value="${detail.bookingId}" />
          <input type="hidden" name="mode" value="confirm" />
          <input type="hidden" id="gpsLat" name="lat" />
          <input type="hidden" id="gpsLng" name="lng" />

          <button id="checkoutSubmitBtn" type="submit"
                  class="px-6 py-3.5 rounded-2xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition inline-flex items-center justify-center gap-2">
            <i class="fa-solid fa-circle-check"></i> Xác nhận Check-out &amp; Hoàn tất ca
          </button>
          <a href="${pageContext.request.contextPath}/caregiver/shifts"
             class="px-5 py-3.5 rounded-2xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-sm font-semibold transition">
            Để sau (Nghỉ ngơi)
          </a>
          <span id="checkoutGpsNote" class="text-xs text-slate-500"></span>
        </form>
      </section>
    </c:if>
  </main>

  <script>
    const GPS_CHECKOUT_READY = ${detail.gpsCheckoutReady};
    const TOO_EARLY_CHECKOUT = false;

    document.addEventListener('DOMContentLoaded', () => {
      if (!GPS_CHECKOUT_READY || !window.CareNestMap) return;
      CareNestMap.acquireBrowserGps(
        pos => {
          const latEl = document.getElementById('gpsLat');
          const lngEl = document.getElementById('gpsLng');
          const noteEl = document.getElementById('checkoutGpsNote');
          if (latEl) latEl.value = pos.coords.latitude.toFixed(7);
          if (lngEl) lngEl.value = pos.coords.longitude.toFixed(7);
          if (noteEl) noteEl.textContent = 'Đã ghi nhận kèm tọa độ vị trí hiện tại.';
        },
        () => {}
      );
    });
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
