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

  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl sm:text-3xl font-extrabold text-slate-900">Trung tâm Cảnh báo SOS (CSKH Tầng 3)</h1>
        <p class="text-sm text-slate-500 mt-1">
          Tiếp nhận, gọi xác minh và đóng các cảnh báo SOS từ Smartwatch hoặc nút khẩn cấp (Mặc định hệ thống: ${rules.minHeartRate}–${rules.maxHeartRate} bpm, SpO2 ≥ 90%).
        </p>
      </div>
      <span class="px-3.5 py-2 rounded-xl bg-white border border-slate-200 text-xs font-semibold text-slate-600">
        <i class="fa-solid fa-rotate text-brand-600 mr-1.5"></i> Tự động làm mới mỗi 4 giây
      </span>
    </div>

    <c:if test="${param.msg == 'resolved'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-semibold text-emerald-800 flex items-center gap-2">
        <i class="fa-solid fa-circle-check"></i>
        <span>Đã xác nhận xử lý xong và đóng cảnh báo SOS an toàn.</span>
      </div>
    </c:if>
    <c:if test="${param.err == 'not_found'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-semibold text-rose-800 flex items-center gap-2">
        <i class="fa-solid fa-triangle-exclamation"></i>
        <span>Cảnh báo không tồn tại hoặc đã được người cao tuổi / gia đình đóng trước đó.</span>
      </div>
    </c:if>

    <section class="space-y-4">
      <h2 class="text-lg font-extrabold text-slate-900">
        <i class="fa-solid fa-tower-broadcast text-rose-600 mr-1.5"></i> Cảnh báo đang mở cần theo dõi / xử lý
      </h2>

      <c:set var="hasOpenAlert" value="false" />
      <c:forEach var="a" items="${alerts}">
        <c:if test="${a.status != 'RESOLVED'}">
          <c:set var="hasOpenAlert" value="true" />
          <div class="rounded-3xl border-2 ${a.status == 'ESCALATED_STAFF' ? 'border-rose-400 bg-rose-50' : (a.status == 'ESCALATED_FAMILY' ? 'border-amber-400 bg-amber-50' : 'border-sky-300 bg-sky-50')} p-6 shadow-sm space-y-4">
            <div class="flex flex-wrap items-start justify-between gap-4">
              <div class="space-y-1.5">
                <div class="flex flex-wrap items-center gap-2">
                  <span class="px-3 py-1 rounded-full text-xs font-extrabold uppercase tracking-wider ${a.status == 'ESCALATED_STAFF' ? 'bg-rose-600 text-white' : (a.status == 'ESCALATED_FAMILY' ? 'bg-amber-600 text-white' : 'bg-sky-700 text-white')}">
                    <c:out value="${a.statusDisplay}" />
                  </span>
                  <span class="text-xs font-semibold text-slate-600">
                    #<c:out value="${a.alertId}" /> • <fmt:formatDate value="${a.createdAt}" pattern="HH:mm:ss dd/MM/yyyy" />
                  </span>
                </div>
                <h3 class="text-xl font-extrabold text-slate-900">
                  <c:out value="${a.recipientName}" /> — <span class="text-rose-700"><c:out value="${a.sourceDisplay}" /></span>
                </h3>
                <div class="text-xs sm:text-sm text-slate-700 flex flex-wrap gap-4">
                  <c:if test="${not empty a.homePhone}">
                    <a href="tel:${a.homePhone}" class="font-bold text-brand-700 hover:underline">
                      <i class="fa-solid fa-phone mr-1"></i> Gọi ngay: <c:out value="${a.homePhone}" />
                    </a>
                  </c:if>
                  <c:if test="${not empty a.nearestHospitalPhone}">
                    <a href="tel:${a.nearestHospitalPhone}" class="font-bold text-rose-700 hover:underline">
                      <i class="fa-solid fa-truck-medical mr-1"></i> Gọi <c:out value="${not empty a.nearestHospitalName ? a.nearestHospitalName : 'Bệnh viện gần nhất'}" />: <c:out value="${a.nearestHospitalPhone}" />
                    </a>
                  </c:if>
                  <a href="tel:115" class="font-bold text-rose-700 hover:underline">
                    <i class="fa-solid fa-kit-medical mr-1"></i> Cấp cứu 115
                  </a>
                  <c:if test="${not empty a.address}">
                    <span><i class="fa-solid fa-location-dot text-rose-500 mr-1"></i> <c:out value="${a.address}" /></span>
                  </c:if>
                  <c:if test="${a.alertLat != null && a.alertLng != null}">
                    <a target="_blank" rel="noopener" href="https://www.google.com/maps?q=${a.alertLat},${a.alertLng}"
                       class="font-semibold text-sky-700 hover:underline">
                      Xem vị trí Maps <i class="fa-solid fa-arrow-up-right-from-square"></i>
                    </a>
                  </c:if>
                  <c:if test="${not empty a.activeBookingCode}">
                    <span class="font-mono text-xs bg-white px-2 py-0.5 rounded-lg border border-slate-200">Booking #<c:out value="${a.activeBookingCode}" /></span>
                  </c:if>
                </div>
                <c:if test="${a.latestHeartRate != null}">
                  <div class="text-xs font-semibold text-slate-700 pt-1">
                    Sinh tồn mới nhất: <span class="text-rose-700 font-bold">${a.latestHeartRate} bpm</span>
                    <c:if test="${a.latestSpo2 != null}"> • SpO2: <span class="text-brand-700 font-bold">${a.latestSpo2}%</span></c:if>
                    <c:if test="${a.alertSource == 'SMARTWATCH_HR' && a.thresholds != null && a.latestHeartRate ge a.thresholds.minHeartRate && a.latestHeartRate le a.thresholds.effectiveMaxHeartRate && (a.latestSpo2 == null || a.latestSpo2 ge a.thresholds.safeRecoveryMinSpo2)}">
                      <span class="ml-2 inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-emerald-100 text-emerald-800 text-[11px] font-bold">
                        <i class="fa-solid fa-heart-circle-check"></i> Chỉ số hiện đã về ngưỡng an toàn
                      </span>
                    </c:if>
                  </div>
                </c:if>
                <c:if test="${a.thresholds != null}">
                  <div class="text-xs text-slate-700 flex flex-wrap items-center gap-2 pt-0.5">
                    <span class="px-2.5 py-0.5 rounded-full bg-white border border-slate-200 font-semibold text-slate-800">
                      <i class="fa-solid fa-sliders text-brand-600 mr-1"></i>
                      Ngưỡng áp dụng: <c:out value="${a.thresholds.summaryText}" />
                    </span>
                    <c:if test="${not empty a.chronicConditions}">
                      <span class="px-2.5 py-0.5 rounded-full bg-white border border-slate-200 text-slate-700">
                        Bệnh nền: <c:out value="${a.chronicConditions}" />
                      </span>
                    </c:if>
                  </div>
                </c:if>
                <c:if test="${a.status != 'ESCALATED_STAFF'}">
                  <div class="text-xs text-slate-700 font-semibold">
                    Đang ở tầng thấp hơn — còn <span class="staff-sos-timer font-extrabold" data-alert-id="${a.alertId}">${a.secondsRemaining}</span> giây trước khi leo thang tiếp.
                  </div>
                </c:if>
              </div>
            </div>

            <form method="POST" action="${pageContext.request.contextPath}/staff/sos" class="grid sm:grid-cols-12 gap-3 pt-3 border-t border-black/10">
              <input type="hidden" name="action" value="resolve" />
              <input type="hidden" name="alertId" value="${a.alertId}" />
              <div class="sm:col-span-8">
                <input type="text" name="resolutionNote" maxlength="450"
                       placeholder="Ghi chú xác minh của CSKH (VD: Đã gọi hỏi thăm, gia đình báo bác đã ổn)..."
                       class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
              </div>
              <div class="sm:col-span-4">
                <button type="submit"
                        class="w-full px-4 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-bold shadow-sm transition">
                  <i class="fa-solid fa-shield-check mr-1.5"></i> Đã liên hệ &amp; xử lý xong
                </button>
              </div>
            </form>
          </div>
        </c:if>
      </c:forEach>

      <c:if test="${!hasOpenAlert}">
        <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm text-center py-10 text-slate-500">
          <div class="w-14 h-14 rounded-2xl bg-emerald-50 text-emerald-600 flex items-center justify-center mx-auto mb-3">
            <i class="fa-solid fa-shield-heart text-2xl"></i>
          </div>
          <p class="font-semibold text-slate-700">Hiện không có cảnh báo SOS mới cần xử lý</p>
          <p class="text-sm mt-1">Hệ thống đang giám sát liên tục các tín hiệu từ thiết bị Smartwatch.</p>
        </div>
      </c:if>
    </section>

    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <h2 class="text-lg font-extrabold text-slate-900">Lịch sử Cảnh báo SOS gần đây</h2>
      <c:choose>
        <c:when test="${empty alerts}">
          <p class="text-sm text-slate-500">Chưa phát sinh lịch sử cảnh báo SOS nào.</p>
        </c:when>
        <c:otherwise>
          <div class="overflow-x-auto border border-slate-200 rounded-2xl">
            <table class="w-full text-sm text-left">
              <thead class="bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th class="px-4 py-2.5">Thời gian</th>
                  <th class="px-4 py-2.5">Người cao tuổi</th>
                  <th class="px-4 py-2.5">Nguồn</th>
                  <th class="px-4 py-2.5">Trạng thái</th>
                  <th class="px-4 py-2.5">Ghi chú xử lý</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <c:forEach var="a" items="${alerts}">
                  <tr>
                    <td class="px-4 py-2.5 text-xs text-slate-600"><fmt:formatDate value="${a.createdAt}" pattern="HH:mm dd/MM/yyyy" /></td>
                    <td class="px-4 py-2.5 font-bold text-slate-900"><c:out value="${a.recipientName}" /></td>
                    <td class="px-4 py-2.5 text-slate-700"><c:out value="${a.sourceDisplay}" /></td>
                    <td class="px-4 py-2.5">
                      <span class="px-2.5 py-1 rounded-full text-xs font-bold ${a.status == 'RESOLVED' ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'}">
                        <c:out value="${a.statusDisplay}" />
                      </span>
                    </td>
                    <td class="px-4 py-2.5 text-xs text-slate-600"><c:out value="${not empty a.resolutionNote ? a.resolutionNote : '--'}" /></td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
          </div>
        </c:otherwise>
      </c:choose>
    </section>
  </main>

  <script>
    const STAFF_SOS_POLL_URL = '${pageContext.request.contextPath}/staff/sos?format=json';
    const initialStaffOpen = '<c:forEach var="a" items="${alerts}"><c:if test="${a.status != 'RESOLVED'}">${a.alertId}:${a.status},</c:if></c:forEach>';

    function pollStaffSos() {
      fetch(STAFF_SOS_POLL_URL, { headers: { 'Accept': 'application/json' } })
        .then(r => r.ok ? r.json() : null)
        .then(data => {
          if (!data) return;
          const nextOpen = (data.alerts || [])
            .filter(a => a.status !== 'RESOLVED')
            .map(a => a.alertId + ':' + a.status + ',')
            .join('');
          if (nextOpen !== initialStaffOpen) {
            window.location.reload();
            return;
          }
          (data.alerts || []).forEach(a => {
            const el = document.querySelector('.staff-sos-timer[data-alert-id="' + a.alertId + '"]');
            if (el) el.textContent = a.secondsRemaining;
          });
        })
        .catch(() => {});
    }

    document.addEventListener('DOMContentLoaded', () => {
      setInterval(pollStaffSos, 4000);
    });
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
