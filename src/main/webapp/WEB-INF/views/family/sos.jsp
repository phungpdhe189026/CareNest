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

  <main class="flex-1 max-w-6xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl sm:text-3xl font-extrabold text-slate-900">Giám sát Smartwatch &amp; Cảnh báo SOS (Gia đình)</h1>
        <p class="text-sm text-slate-500 mt-1">
          Theo dõi chỉ số sinh tồn từ xa và xử lý cảnh báo leo thang Tầng 2 trước khi đẩy lên CSKH (Staff).
        </p>
      </div>
      <div class="flex flex-wrap gap-2">
        <a href="${pageContext.request.contextPath}/notifications"
           class="px-4 py-2.5 rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-xs font-bold transition">
          <i class="fa-solid fa-bell mr-1 text-amber-500"></i> Trung tâm Thông báo
        </a>
        <a href="${pageContext.request.contextPath}/family/links"
           class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold transition">
          <i class="fa-solid fa-user-group mr-1"></i> Kết nối người thân
        </a>
      </div>
    </div>

    <!-- Feedback Banners -->
    <c:if test="${not empty param.msg}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-semibold text-emerald-800 flex items-center gap-2">
        <i class="fa-solid fa-circle-check"></i>
        <span>
          <c:choose>
            <c:when test="${param.msg == 'resolved'}">Đã xác nhận người thân an toàn và đóng cảnh báo SOS.</c:when>
            <c:when test="${param.msg == 'sos_sent'}">Đã kích hoạt cảnh báo SOS Tầng 2 cho người thân.</c:when>
            <c:when test="${param.msg == 'bound'}">Đã gắn mã đồng hồ ESP32 cho người phụ thuộc thành công!</c:when>
            <c:when test="${param.msg == 'thresholds_saved'}">Đã lưu ngưỡng cảnh báo nhịp tim &amp; SpO2 cho người thân!</c:when>
            <c:otherwise>Đã cập nhật trạng thái.</c:otherwise>
          </c:choose>
        </span>
      </div>
    </c:if>
    <c:if test="${not empty param.err}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-semibold text-rose-800 flex items-center gap-2">
        <i class="fa-solid fa-triangle-exclamation"></i>
        <span>
          <c:choose>
            <c:when test="${param.err == 'invalid_code'}">Mã thiết bị Smartwatch không hợp lệ (cần 4–50 ký tự A-Z, 0-9, -, _).</c:when>
            <c:when test="${param.err == 'duplicate_device'}">Mã thiết bị này đang được gắn cho hồ sơ khác.</c:when>
            <c:when test="${param.err == 'invalid_profile'}">Chế độ ngưỡng sức khỏe không hợp lệ.</c:when>
            <c:when test="${param.err == 'invalid_threshold_range'}">Ngưỡng nhịp tim phải nằm trong biên an toàn (Min: 40–80 bpm, Max: 85–140 bpm).</c:when>
            <c:when test="${param.err == 'threshold_too_narrow'}">Khoảng nhịp tim Min–Max phải cách nhau ít nhất 15 bpm để tránh báo giả.</c:when>
            <c:when test="${param.err == 'invalid_spo2_threshold'}">Ngưỡng cảnh báo SpO2 phải nằm trong khoảng 86%–94%.</c:when>
            <c:otherwise>Không tìm thấy hồ sơ hoặc cảnh báo đã được xử lý trước đó.</c:otherwise>
          </c:choose>
        </span>
      </div>
    </c:if>

    <!-- Active Alerts Requiring Family Action -->
    <section class="space-y-4">
      <div class="flex items-center justify-between">
        <h2 class="text-lg font-extrabold text-slate-900">
          <i class="fa-solid fa-siren-on text-rose-600 mr-1.5"></i> Cảnh báo SOS cần theo dõi / xử lý
        </h2>
        <span class="text-xs text-slate-500">Tự động cập nhật mỗi 4 giây</span>
      </div>

      <c:set var="hasOpenAlert" value="false" />
      <c:forEach var="a" items="${alerts}">
        <c:if test="${a.status != 'RESOLVED'}">
          <c:set var="hasOpenAlert" value="true" />
          <div class="rounded-3xl border-2 ${a.status == 'ESCALATED_FAMILY' ? 'border-rose-400 bg-rose-50' : (a.status == 'ESCALATED_STAFF' ? 'border-amber-400 bg-amber-50' : 'border-sky-300 bg-sky-50')} p-6 shadow-sm space-y-4">
            <div class="flex flex-wrap items-start justify-between gap-4">
              <div class="space-y-1">
                <div class="flex flex-wrap items-center gap-2">
                  <span class="px-3 py-1 rounded-full text-xs font-extrabold uppercase tracking-wider ${a.status == 'ESCALATED_FAMILY' ? 'bg-rose-600 text-white' : (a.status == 'ESCALATED_STAFF' ? 'bg-amber-600 text-white' : 'bg-sky-700 text-white')}">
                    <c:out value="${a.statusDisplay}" />
                  </span>
                  <span class="text-xs font-semibold text-slate-600"><fmt:formatDate value="${a.createdAt}" pattern="HH:mm:ss dd/MM/yyyy" /></span>
                </div>
                <h3 class="text-xl font-extrabold text-slate-900 mt-1">
                  <c:out value="${a.recipientName}" /> — <span class="text-rose-700"><c:out value="${a.sourceDisplay}" /></span>
                </h3>
                <div class="text-xs sm:text-sm text-slate-700 flex flex-wrap gap-4 pt-1">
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
                </div>
                <c:if test="${a.latestHeartRate != null}">
                  <div class="text-xs font-semibold text-slate-700 pt-1">
                    Sinh tồn mới nhất: <span class="text-rose-700 font-bold">${a.latestHeartRate} bpm</span>
                    <c:if test="${a.latestSpo2 != null}"> • SpO2: <span class="text-brand-700 font-bold">${a.latestSpo2}%</span></c:if>
                    <c:if test="${a.alertSource == 'SMARTWATCH_HR' && a.thresholds != null && a.latestHeartRate ge a.thresholds.minHeartRate && a.latestHeartRate le a.thresholds.effectiveMaxHeartRate && (a.latestSpo2 == null || a.latestSpo2 ge a.thresholds.safeRecoveryMinSpo2)}">
                      <span class="ml-2 inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-emerald-100 text-emerald-800 text-[11px] font-bold">
                        <i class="fa-solid fa-heart-circle-check"></i> Đã về ngưỡng an toàn
                      </span>
                    </c:if>
                  </div>
                </c:if>
                <c:if test="${a.thresholds != null}">
                  <div class="text-[11px] text-slate-600">
                    Ngưỡng áp dụng: <strong><c:out value="${a.thresholds.summaryText}" /></strong>
                    <c:if test="${not empty a.chronicConditions}"> • Bệnh nền: <c:out value="${a.chronicConditions}" /></c:if>
                  </div>
                </c:if>
                <c:if test="${a.status == 'ESCALATED_FAMILY' || a.status == 'WAITING_ELDERLY'}">
                  <div class="text-xs text-rose-800 font-semibold pt-1">
                    Thời gian đếm ngược leo thang tầng tiếp theo: <span class="sos-timer font-extrabold" data-alert-id="${a.alertId}">${a.secondsRemaining}</span> giây
                  </div>
                </c:if>
              </div>
            </div>

            <c:if test="${a.status != 'RESOLVED'}">
              <form method="POST" action="${pageContext.request.contextPath}/family/sos" class="grid sm:grid-cols-12 gap-3 pt-2 border-t border-black/10">
                <input type="hidden" name="alertId" value="${a.alertId}" />
                <div class="sm:col-span-8">
                  <input type="text" name="resolutionNote" maxlength="450"
                         placeholder="Nhập ghi chú tình trạng (VD: Đã gọi hỏi thăm, bác đã ổn)..."
                         class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
                </div>
                <div class="sm:col-span-4">
                  <button type="submit" name="action" value="resolve"
                          class="w-full px-4 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs sm:text-sm font-bold shadow-sm transition">
                    <i class="fa-solid fa-shield-check mr-1"></i> Đã kiểm tra — An toàn
                  </button>
                </div>
              </form>
            </c:if>
          </div>
        </c:if>
      </c:forEach>

      <c:if test="${!hasOpenAlert}">
        <div class="rounded-3xl border border-slate-200 bg-white p-6 text-center text-slate-500 text-sm">
          <i class="fa-solid fa-circle-check text-emerald-500 text-2xl mb-2 block"></i>
          Hiện không có cảnh báo SOS khẩn cấp nào cần xử lý.
        </div>
      </c:if>
    </section>

    <!-- Monitored Relatives Cards -->
    <section class="space-y-4">
      <h2 class="text-lg font-extrabold text-slate-900">Hồ sơ Người thân đang giám sát</h2>
      <c:choose>
        <c:when test="${empty overviews}">
          <div class="rounded-3xl border border-slate-200 bg-white p-8 text-center space-y-3">
            <p class="text-sm text-slate-600">Bạn chưa liên kết tài khoản Người cao tuổi hoặc tạo hồ sơ người phụ thuộc nào.</p>
            <div class="flex flex-wrap justify-center gap-2">
              <a href="${pageContext.request.contextPath}/family/links" class="px-4 py-2 rounded-xl bg-brand-600 text-white text-xs font-bold">Mời liên kết Người cao tuổi</a>
              <a href="${pageContext.request.contextPath}/family/recipients" class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 text-xs font-bold">Tạo hồ sơ phụ thuộc</a>
            </div>
          </div>
        </c:when>
        <c:otherwise>
          <div class="grid md:grid-cols-2 gap-5">
            <c:forEach var="ov" items="${overviews}">
              <c:set var="r" value="${ov.recipient}" />
              <c:set var="latest" value="${ov.latestTelemetry}" />
              <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
                <div class="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <div class="flex items-center gap-2">
                      <h3 class="text-lg font-extrabold text-slate-900"><c:out value="${r.fullName}" /></h3>
                      <span class="px-2 py-0.5 rounded-full text-[11px] font-bold ${r.dependent ? 'bg-indigo-50 text-indigo-700' : 'bg-teal-50 text-teal-700'}">
                        ${r.dependent ? 'Phụ thuộc' : 'Tài khoản liên kết'}
                      </span>
                    </div>
                    <p class="text-xs text-slate-500 mt-0.5"><c:out value="${r.address}" /></p>
                  </div>
                  <span class="px-2.5 py-1 rounded-full text-xs font-bold ${ov.deviceOnline ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600'}">
                    ${ov.deviceOnline ? 'ESP32 Online' : 'Chờ tín hiệu'}
                  </span>
                </div>

                <div class="grid grid-cols-3 gap-3 bg-slate-50 rounded-2xl p-3.5 text-center">
                  <div>
                    <div class="text-[11px] font-semibold text-slate-500">Nhịp tim</div>
                    <div class="text-xl font-extrabold text-rose-600 mt-0.5" data-rec-hr="${r.recipientId}">
                      ${latest != null ? latest.heartRate : '--'} <span class="text-xs font-normal">bpm</span>
                    </div>
                  </div>
                  <div>
                    <div class="text-[11px] font-semibold text-slate-500">SpO2</div>
                    <div class="text-xl font-extrabold text-brand-600 mt-0.5" data-rec-spo2="${r.recipientId}">
                      ${latest != null && latest.spo2 != null ? latest.spo2 : '--'}<span class="text-xs font-normal">%</span>
                    </div>
                  </div>
                  <div>
                    <div class="text-[11px] font-semibold text-slate-500">Mã đồng hồ</div>
                    <div class="text-xs font-mono font-bold text-slate-800 mt-2 truncate">
                      <c:out value="${not empty r.smartwatchDeviceCode ? r.smartwatchDeviceCode : 'Chưa gắn'}" />
                    </div>
                  </div>
                </div>

                <div class="flex flex-wrap items-center justify-between gap-2">
                  <span class="text-xs text-slate-400">
                    Cập nhật: <span data-rec-time="${r.recipientId}"><c:choose><c:when test="${latest != null}"><fmt:formatDate value="${latest.recordedAt}" pattern="HH:mm:ss dd/MM" /></c:when><c:otherwise>--</c:otherwise></c:choose></span>
                  </span>
                  <form method="POST" action="${pageContext.request.contextPath}/family/sos">
                    <input type="hidden" name="action" value="trigger_sos" />
                    <input type="hidden" name="recipientId" value="${r.recipientId}" />
                    <button type="submit" class="px-3.5 py-2 rounded-xl bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 text-xs font-bold transition">
                      <i class="fa-solid fa-bell mr-1"></i> Phát SOS kiểm tra
                    </button>
                  </form>
                </div>

                <c:if test="${r.elderlyUserId == null}">
                  <form method="POST" action="${pageContext.request.contextPath}/family/sos" class="pt-3 border-t border-slate-100 space-y-2">
                    <input type="hidden" name="action" value="bind_dependent" />
                    <input type="hidden" name="recipientId" value="${r.recipientId}" />
                    <input type="hidden" name="safetyMonitoringEnabled" value="true" />
                    <div class="flex flex-wrap gap-2">
                      <input type="text" name="deviceCode" required maxlength="50"
                             value="<c:out value='${r.smartwatchDeviceCode}' />"
                             placeholder="Gắn mã ESP32 (VD: ANTAM-ESP32-02)"
                             class="flex-1 min-w-44 rounded-xl border border-slate-300 px-3 py-2 text-xs font-mono uppercase" />
                      <button type="submit" class="px-3.5 py-2 rounded-xl bg-slate-900 hover:bg-slate-800 text-white text-xs font-bold transition">
                        Lưu mã
                      </button>
                    </div>
                  </form>
                </c:if>

                <div class="rounded-2xl bg-slate-50 border border-slate-200 p-3 text-xs text-slate-700 space-y-1">
                  <div class="flex flex-wrap items-center justify-between gap-1">
                    <span class="font-bold text-slate-800">Ngưỡng đang áp dụng:</span>
                    <span class="px-2 py-0.5 rounded-full text-[11px] font-bold ${ov.thresholds.personalized ? 'bg-indigo-50 text-indigo-700' : 'bg-teal-50 text-teal-700'}">
                      <c:out value="${ov.thresholds.profileLabel}" />
                    </span>
                  </div>
                  <div class="font-semibold text-slate-900"><c:out value="${ov.thresholds.summaryText}" /></div>
                  <c:if test="${not empty r.chronicConditions}">
                    <div class="text-[11px] text-slate-500">Bệnh nền: <c:out value="${r.chronicConditions}" /></div>
                  </c:if>
                </div>

                <details class="pt-2 border-t border-slate-100">
                  <summary class="cursor-pointer text-xs font-bold text-brand-700 hover:text-brand-800 select-none flex items-center gap-1.5">
                    <i class="fa-solid fa-sliders"></i> Cấu hình ngưỡng nhịp tim / SpO2 &amp; Giám sát
                  </summary>
                  <form method="POST" action="${pageContext.request.contextPath}/family/sos" class="mt-3 space-y-3">
                    <input type="hidden" name="action" value="update_thresholds" />
                    <input type="hidden" name="recipientId" value="${r.recipientId}" />

                    <div class="grid sm:grid-cols-2 gap-2">
                      <label class="flex items-center gap-2 p-2.5 rounded-xl border border-slate-200 bg-slate-50 text-xs font-semibold text-slate-800 cursor-pointer">
                        <input type="checkbox" name="safetyMonitoringEnabled" value="true"
                               ${r.safetyMonitoringEnabled ? 'checked' : ''}
                               class="w-4 h-4 accent-brand-600 rounded" />
                        <span>Giám sát SOS tự động</span>
                      </label>
                      <label class="flex items-center gap-2 p-2.5 rounded-xl border border-slate-200 bg-slate-50 text-xs font-semibold text-slate-800 cursor-pointer">
                        <input type="checkbox" name="activeMode" value="true"
                               ${r.activeMode ? 'checked' : ''}
                               class="w-4 h-4 accent-brand-600 rounded" />
                        <span>Chế độ vận động (+20 bpm)</span>
                      </label>
                    </div>

                    <c:set var="vtThresholds" value="${ov.thresholds}" />
                    <c:set var="vtRules" value="${ov.rules}" />
                    <%@ include file="/WEB-INF/jspf/vital-threshold-fields.jspf" %>

                    <div class="flex flex-wrap gap-2">
                      <button type="submit" name="thresholdMode" value="save"
                              class="flex-1 px-3.5 py-2 rounded-xl bg-slate-900 hover:bg-slate-800 text-white text-xs font-bold transition">
                        <i class="fa-solid fa-check mr-1"></i> Lưu ngưỡng
                      </button>
                      <c:if test="${ov.thresholds.personalized}">
                        <button type="submit" name="thresholdMode" value="reset_default"
                                class="px-3 py-2 rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold transition">
                          Khôi phục mặc định
                        </button>
                      </c:if>
                    </div>
                  </form>
                </details>
              </div>
            </c:forEach>
          </div>
        </c:otherwise>
      </c:choose>
    </section>

    <!-- Family Alert History -->
    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <h2 class="text-lg font-extrabold text-slate-900">Lịch sử Cảnh báo SOS Gia đình</h2>
      <c:choose>
        <c:when test="${empty alerts}">
          <p class="text-sm text-slate-500">Chưa có lịch sử cảnh báo nào.</p>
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
    const FAMILY_POLL_URL = '${pageContext.request.contextPath}/family/sos?format=json';
    const initialOpenIds = '<c:forEach var="a" items="${alerts}"><c:if test="${a.status != 'RESOLVED'}">${a.alertId}:${a.status},</c:if></c:forEach>';

    function pollFamilyMonitoring() {
      fetch(FAMILY_POLL_URL, { headers: { 'Accept': 'application/json' } })
        .then(r => r.ok ? r.json() : null)
        .then(data => {
          if (!data) return;
          const nextOpenIds = (data.alerts || [])
            .filter(a => a.status !== 'RESOLVED')
            .map(a => a.alertId + ':' + a.status + ',')
            .join('');
          if (nextOpenIds !== initialOpenIds) {
            window.location.reload();
            return;
          }
          (data.overviews || []).forEach(ov => {
            if (!ov.recipient || !ov.latestTelemetry) return;
            const rid = ov.recipient.recipientId;
            const hrEl = document.querySelector('[data-rec-hr="' + rid + '"]');
            const spo2El = document.querySelector('[data-rec-spo2="' + rid + '"]');
            const timeEl = document.querySelector('[data-rec-time="' + rid + '"]');
            if (hrEl) hrEl.innerHTML = ov.latestTelemetry.heartRate + ' <span class="text-xs font-normal">bpm</span>';
            if (spo2El) spo2El.innerHTML = (ov.latestTelemetry.spo2 != null ? ov.latestTelemetry.spo2 : '--') + '<span class="text-xs font-normal">%</span>';
            if (timeEl && ov.latestTelemetry.recordedAt) timeEl.textContent = ov.latestTelemetry.recordedAt;
          });
          (data.alerts || []).forEach(a => {
            const timerEl = document.querySelector('.sos-timer[data-alert-id="' + a.alertId + '"]');
            if (timerEl) timerEl.textContent = a.secondsRemaining;
          });
        })
        .catch(() => {});
    }

    document.addEventListener('DOMContentLoaded', () => {
      setInterval(pollFamilyMonitoring, 4000);
    });
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
