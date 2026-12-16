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
    <!-- Feedback banners -->
    <c:if test="${not empty param.msg}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-semibold text-emerald-800 flex items-center gap-2">
        <i class="fa-solid fa-circle-check"></i>
        <span>
          <c:choose>
            <c:when test="${param.msg == 'bound'}">Đã gắn và lưu cấu hình đồng hồ Smartwatch thành công!</c:when>
            <c:when test="${param.msg == 'settings'}">Đã cập nhật cài đặt giám sát an toàn.</c:when>
            <c:when test="${param.msg == 'unbound'}">Đã ngắt kết nối thiết bị Smartwatch khỏi hồ sơ.</c:when>
            <c:when test="${param.msg == 'sos_sent'}">Đã phát tín hiệu SOS khẩn cấp! Nếu bạn an toàn hãy bấm Tôi ổn.</c:when>
            <c:when test="${param.msg == 'safe_confirmed'}">Đã xác nhận Tôi ổn — cảnh báo SOS đã được đóng an toàn.</c:when>
            <c:when test="${param.msg == 'escalated_family'}">Đã gửi cảnh báo khẩn cấp ngay tới Người thân giám hộ!</c:when>
            <c:when test="${param.msg == 'escalated_staff'}">Đã chuyển cảnh báo trực tiếp tới đội ngũ CSKH (Staff) vì chưa có người thân liên kết.</c:when>
            <c:when test="${param.msg == 'thresholds_saved'}">Đã lưu cấu hình ngưỡng cảnh báo nhịp tim &amp; SpO2 cá nhân!</c:when>
            <c:otherwise>Thao tác thành công.</c:otherwise>
          </c:choose>
        </span>
      </div>
    </c:if>
    <c:if test="${not empty param.err}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-semibold text-rose-800 flex items-center gap-2">
        <i class="fa-solid fa-triangle-exclamation"></i>
        <span>
          <c:choose>
            <c:when test="${param.err == 'invalid_code'}">Mã thiết bị không hợp lệ (cần 4–50 ký tự chữ in hoa, số, dấu gạch ngang hoặc gạch dưới).</c:when>
            <c:when test="${param.err == 'duplicate_device'}">Mã thiết bị này đang được gắn cho một hồ sơ khác. Vui lòng kiểm tra lại mã trên đồng hồ.</c:when>
            <c:when test="${param.err == 'locked_by_family'}">Ngưỡng cảnh báo của bạn hiện đang được Người thân giám hộ quản lý.</c:when>
            <c:when test="${param.err == 'invalid_profile'}">Chế độ ngưỡng sức khỏe không hợp lệ.</c:when>
            <c:when test="${param.err == 'invalid_threshold_range'}">Ngưỡng nhịp tim phải nằm trong biên an toàn (Min: 40–80 bpm, Max: 85–140 bpm).</c:when>
            <c:when test="${param.err == 'threshold_too_narrow'}">Khoảng nhịp tim Min–Max phải cách nhau ít nhất 15 bpm để tránh báo giả.</c:when>
            <c:when test="${param.err == 'invalid_spo2_threshold'}">Ngưỡng cảnh báo SpO2 phải nằm trong khoảng 86%–94%.</c:when>
            <c:otherwise>Không tìm thấy yêu cầu hoặc trạng thái cảnh báo đã thay đổi.</c:otherwise>
          </c:choose>
        </span>
      </div>
    </c:if>

    <!-- Header & Manual SOS Trigger -->
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl sm:text-3xl font-extrabold text-slate-900">Smartwatch &amp; An toàn (ESP32 IoT)</h1>
        <p class="text-sm text-slate-500 mt-1">
          Theo dõi nhịp tim, SpO2 thời gian thực và cảnh báo SOS đa tầng (<span id="headerThresholdSummary"><c:out value="${overview.thresholds.summaryText}" /></span>).
        </p>
      </div>
      <form id="manualSosForm" method="POST" action="${pageContext.request.contextPath}/elderly/smartwatch">
        <input type="hidden" name="action" value="sos" />
        <input type="hidden" name="lat" id="sosLat" value="" />
        <input type="hidden" name="lng" id="sosLng" value="" />
        <button type="button" onclick="submitManualSos()"
                class="px-5 py-3.5 rounded-2xl bg-rose-600 hover:bg-rose-700 text-white font-extrabold shadow-md transition inline-flex items-center gap-2">
          <i class="fa-solid fa-bell"></i> GỬI TÍN HIỆU SOS KHẨN CẤP
        </button>
      </form>
    </div>

    <!-- Active SOS Tier-1 / Tier-2 / Tier-3 Alert Banner -->
    <c:set var="active" value="${overview.activeAlert}" />
    <div id="activeSosBanner" class="${empty active ? 'hidden' : ''} rounded-3xl border-2 border-rose-400 bg-rose-50 p-6 shadow-md space-y-4">
      <div class="flex flex-wrap items-start justify-between gap-3">
        <div class="space-y-1">
          <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-rose-600 text-white text-xs font-extrabold uppercase tracking-wider">
            <i class="fa-solid fa-triangle-exclamation animate-pulse"></i>
            <span id="activeSosStatusLabel"><c:out value="${active.statusDisplay}" /></span>
          </div>
          <h2 class="text-xl font-extrabold text-rose-950 mt-2">
            Cảnh báo: <span id="activeSosSourceLabel"><c:out value="${active.sourceDisplay}" /></span>
          </h2>
          <p class="text-sm text-rose-900" id="activeSosDesc">
            <c:choose>
              <c:when test="${active.status == 'WAITING_ELDERLY'}">
                Vui lòng xác nhận trạng thái của bạn. Hệ thống sẽ tự động báo Người thân sau <strong id="sosCountdownText">${active.secondsRemaining}</strong> giây.
              </c:when>
              <c:when test="${active.status == 'ESCALATED_FAMILY'}">
                Cảnh báo đã được chuyển lên tầng Gia đình. Nếu người thân không phản hồi trong <strong id="sosCountdownText">${active.secondsRemaining}</strong> giây, hệ thống sẽ đẩy lên CSKH (Staff).
              </c:when>
              <c:otherwise>
                Cảnh báo đã được đẩy lên Tầng 3 — Đội ngũ CSKH (Staff) đang tiếp nhận hỗ trợ bạn. Nếu bạn đã ổn, hãy bấm nút bên dưới để đóng cảnh báo.
              </c:otherwise>
            </c:choose>
          </p>
          <c:set var="latestPre" value="${overview.latestTelemetry}" />
          <c:set var="isVitalStabilized" value="${not empty active && active.alertSource == 'SMARTWATCH_HR' && latestPre != null && latestPre.heartRate ge overview.thresholds.minHeartRate && latestPre.heartRate le overview.thresholds.effectiveMaxHeartRate && (latestPre.spo2 == null || latestPre.spo2 ge overview.thresholds.safeRecoveryMinSpo2)}" />
          <div id="activeSosRecoveryHint"
               class="${isVitalStabilized ? '' : 'hidden'} mt-2 inline-flex items-center gap-2 px-3 py-1.5 rounded-xl bg-emerald-100 text-emerald-900 text-xs font-semibold border border-emerald-300">
            <i class="fa-solid fa-heart-circle-check text-emerald-700"></i>
            <span id="activeSosRecoveryText">
              <c:choose>
                <c:when test="${active.status == 'ESCALATED_STAFF'}">
                  Chỉ số đo gần nhất đã về ngưỡng an toàn — bạn có thể bấm Tôi đã an toàn để đóng cảnh báo.
                </c:when>
                <c:otherwise>
                  Chỉ số đo gần nhất đã về ngưỡng an toàn — giữ ổn định 6 mẫu liên tiếp (~15–18 giây) hệ thống sẽ tự động đóng, hoặc bấm Tôi ổn ngay.
                </c:otherwise>
              </c:choose>
            </span>
          </div>
        </div>
      </div>

      <div id="waitingElderlyActions" class="${not empty active ? 'flex' : 'hidden'} flex-wrap gap-3">
        <form method="POST" action="${pageContext.request.contextPath}/elderly/smartwatch">
          <input type="hidden" name="action" value="iam_okay" />
          <input type="hidden" name="alertId" id="okayAlertId" value="${active.alertId}" />
          <button type="submit"
                  class="px-6 py-3 rounded-2xl bg-emerald-600 hover:bg-emerald-700 text-white font-extrabold text-base shadow-sm transition inline-flex items-center gap-2">
            <i class="fa-solid fa-heart-circle-check"></i>
            <span>${active.status == 'WAITING_ELDERLY' ? 'TÔI ỔN (Hủy cảnh báo)' : 'TÔI ĐÃ AN TOÀN (Đóng cảnh báo)'}</span>
          </button>
        </form>
        <c:if test="${active.status == 'WAITING_ELDERLY'}">
          <form method="POST" action="${pageContext.request.contextPath}/elderly/smartwatch">
            <input type="hidden" name="action" value="escalate_family" />
            <input type="hidden" name="alertId" id="escalateAlertId" value="${active.alertId}" />
            <button type="submit"
                    class="px-5 py-3 rounded-2xl bg-amber-600 hover:bg-amber-700 text-white font-bold text-sm shadow-sm transition inline-flex items-center gap-2">
              <i class="fa-solid fa-phone-volume"></i> Báo ngay cho Người thân
            </button>
          </form>
        </c:if>
      </div>
    </div>

    <!-- Live Vital KPI Cards -->
    <c:set var="latest" value="${overview.latestTelemetry}" />
    <div class="grid sm:grid-cols-3 gap-4">
      <div class="bg-white rounded-3xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between text-xs font-semibold text-slate-500">
          <span>Nhịp tim hiện tại</span>
          <i class="fa-solid fa-heart-pulse text-rose-500 text-base"></i>
        </div>
        <div class="text-4xl font-extrabold text-rose-600 mt-2">
          <span id="liveHrValue">${latest != null ? latest.heartRate : '--'}</span>
          <span class="text-sm font-medium text-slate-500">bpm</span>
        </div>
        <div id="liveHrBadge" class="text-xs font-semibold mt-2 text-slate-500">
          <c:choose>
            <c:when test="${latest == null}">Chưa có dữ liệu đo</c:when>
            <c:when test="${latest.heartRate lt overview.thresholds.minHeartRate || latest.heartRate gt overview.thresholds.effectiveMaxHeartRate}">
              <span class="text-rose-600">Ngoài ngưỡng an toàn (${overview.thresholds.minHeartRate}–${overview.thresholds.effectiveMaxHeartRate} bpm)</span>
            </c:when>
            <c:otherwise><span class="text-emerald-700">Trong ngưỡng an toàn (${overview.thresholds.minHeartRate}–${overview.thresholds.effectiveMaxHeartRate} bpm)</span></c:otherwise>
          </c:choose>
        </div>
      </div>

      <div class="bg-white rounded-3xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between text-xs font-semibold text-slate-500">
          <span>Nồng độ Oxy (SpO2)</span>
          <i class="fa-solid fa-lungs text-brand-600 text-base"></i>
        </div>
        <div class="text-4xl font-extrabold text-brand-600 mt-2">
          <span id="liveSpo2Value">${latest != null && latest.spo2 != null ? latest.spo2 : '--'}</span>
          <span class="text-sm font-medium text-slate-500">%</span>
        </div>
        <div id="liveSpo2Badge" class="text-xs font-semibold mt-2 text-slate-500">
          <c:choose>
            <c:when test="${latest == null || latest.spo2 == null}">Chưa có dữ liệu SpO2</c:when>
            <c:when test="${latest.spo2 lt overview.thresholds.minSpo2}"><span class="text-rose-600">Cảnh báo SpO2 thấp (&lt; ${overview.thresholds.minSpo2}%)</span></c:when>
            <c:when test="${latest.spo2 lt 95}"><span class="text-amber-600">Cần theo dõi thêm (≥ ${overview.thresholds.minSpo2}%)</span></c:when>
            <c:otherwise><span class="text-emerald-700">Bình thường (95–100%)</span></c:otherwise>
          </c:choose>
        </div>
      </div>

      <div class="bg-white rounded-3xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between text-xs font-semibold text-slate-500">
          <span>Trạng thái thiết bị ESP32</span>
          <i class="fa-solid fa-microchip text-sky-600 text-base"></i>
        </div>
        <div id="liveDeviceStatus" class="text-lg font-extrabold mt-2 ${overview.deviceOnline ? 'text-emerald-700' : 'text-slate-700'}">
          <c:choose>
            <c:when test="${empty overview.recipient.smartwatchDeviceCode}">Chưa gắn mã đồng hồ</c:when>
            <c:when test="${overview.deviceOnline}">Đang kết nối trực tuyến</c:when>
            <c:otherwise>Đã gắn mã — chờ tín hiệu mới</c:otherwise>
          </c:choose>
        </div>
        <div class="text-xs text-slate-500 mt-2 space-y-0.5">
          <div>Mã: <strong class="font-mono text-slate-700" id="liveDeviceCode"><c:out value="${not empty overview.recipient.smartwatchDeviceCode ? overview.recipient.smartwatchDeviceCode : 'Chưa thiết lập'}" /></strong></div>
          <div>Cập nhật: <span id="liveRecordedAt"><c:choose><c:when test="${latest != null}"><fmt:formatDate value="${latest.recordedAt}" pattern="HH:mm:ss dd/MM" /></c:when><c:otherwise>--</c:otherwise></c:choose></span></div>
        </div>
      </div>
    </div>

    <!-- Device Pairing & Monitoring Settings + Live Chart -->
    <div class="grid lg:grid-cols-12 gap-6">
      <section class="lg:col-span-5 bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
        <div>
          <h2 class="text-lg font-extrabold text-slate-900">Kết nối &amp; Cài đặt Smartwatch</h2>
          <p class="text-xs text-slate-500 mt-1">Gắn đúng mã thiết bị <code class="px-1.5 py-0.5 rounded bg-slate-100 font-mono">DEVICE_CODE</code> nạp trong code ESP32 của bạn (VD: <code class="font-mono">ANTAM-ESP32-01</code>).</p>
        </div>

        <form method="POST" action="${pageContext.request.contextPath}/elderly/smartwatch" class="space-y-4">
          <input type="hidden" name="action" value="bind" />
          <div>
            <label for="deviceCodeInput" class="block text-sm font-semibold text-slate-700 mb-1">Mã thiết bị Smartwatch (Device Code)</label>
            <input id="deviceCodeInput" name="deviceCode" type="text" required maxlength="50"
                   value="<c:out value='${overview.recipient.smartwatchDeviceCode}' />"
                   placeholder="VD: ANTAM-ESP32-01"
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm font-mono uppercase focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>

          <label class="flex items-start gap-3 p-3 rounded-2xl border border-slate-200 bg-slate-50/70 cursor-pointer">
            <input type="checkbox" name="safetyMonitoringEnabled" value="true"
                   ${empty overview.recipient.smartwatchDeviceCode || overview.recipient.safetyMonitoringEnabled ? 'checked' : ''}
                   class="mt-1 w-4 h-4 accent-brand-600 rounded" />
            <span class="text-xs text-slate-700">
              <strong class="block text-sm text-slate-900">Bật giám sát cảnh báo tự động</strong>
              Tự động tạo cảnh báo SOS Tầng 1 nếu nhịp tim ngoài khoảng ${overview.thresholds.minHeartRate}–${overview.thresholds.effectiveMaxHeartRate} bpm hoặc SpO2 &lt; ${overview.thresholds.minSpo2}%.
            </span>
          </label>

          <label class="flex items-start gap-3 p-3 rounded-2xl border border-slate-200 bg-slate-50/70 cursor-pointer">
            <input type="checkbox" name="activeMode" value="true"
                   ${overview.recipient.activeMode ? 'checked' : ''}
                   class="mt-1 w-4 h-4 accent-brand-600 rounded" />
            <span class="text-xs text-slate-700">
              <strong class="block text-sm text-slate-900">Chế độ vận động (Active Mode)</strong>
              Tạm nới trần nhịp tim thêm +20 bpm (tối đa 140 bpm) khi đi bộ, tập dưỡng sinh để giảm báo giả.
            </span>
          </label>

          <div class="flex flex-wrap gap-2">
            <button type="submit"
                    class="flex-1 px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition">
              <i class="fa-solid fa-link mr-1"></i> Lưu &amp; Kết nối
            </button>
          </div>
        </form>

        <c:if test="${not empty overview.recipient.smartwatchDeviceCode}">
          <form method="POST" action="${pageContext.request.contextPath}/elderly/smartwatch" class="pt-2 border-t border-slate-100">
            <input type="hidden" name="action" value="unbind" />
            <button type="submit"
                    class="w-full px-4 py-2 rounded-xl border border-rose-200 text-rose-700 hover:bg-rose-50 text-xs font-semibold transition">
              <i class="fa-solid fa-link-slash mr-1"></i> Ngắt kết nối thiết bị này
            </button>
          </form>
        </c:if>

        <!-- Per-recipient Personalized Vital Thresholds -->
        <div class="pt-4 border-t border-slate-100 space-y-3">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <h3 class="text-sm font-extrabold text-slate-900">Ngưỡng cảnh báo cá nhân</h3>
            <span class="px-2.5 py-0.5 rounded-full text-[11px] font-bold ${overview.thresholds.personalized ? 'bg-indigo-50 text-indigo-700' : 'bg-teal-50 text-teal-700'}">
              <c:out value="${overview.thresholds.profileLabel}" />
            </span>
          </div>
          <div class="rounded-2xl bg-slate-50 border border-slate-200 p-3 text-xs text-slate-700 space-y-1">
            <div>Nhịp tim an toàn: <strong class="text-slate-900">${overview.thresholds.minHeartRate}–${overview.thresholds.effectiveMaxHeartRate} bpm</strong>
              <c:if test="${overview.thresholds.activeMode}">
                <span class="ml-1 px-1.5 py-0.5 rounded bg-amber-100 text-amber-800 text-[10px] font-bold">Vận động +20</span>
              </c:if>
            </div>
            <div>Ngưỡng báo SpO2 thấp: <strong class="text-slate-900">&lt; ${overview.thresholds.minSpo2}%</strong></div>
          </div>

          <c:choose>
            <c:when test="${overview.thresholds.editableByElderly}">
              <form method="POST" action="${pageContext.request.contextPath}/elderly/smartwatch" class="space-y-3">
                <input type="hidden" name="action" value="update_thresholds" />
                <c:set var="vtThresholds" value="${overview.thresholds}" />
                <c:set var="vtRules" value="${overview.rules}" />
                <%@ include file="/WEB-INF/jspf/vital-threshold-fields.jspf" %>
                <div class="flex flex-wrap gap-2">
                  <button type="submit" name="thresholdMode" value="save"
                          class="flex-1 px-3.5 py-2 rounded-xl bg-slate-900 hover:bg-slate-800 text-white text-xs font-bold transition">
                    <i class="fa-solid fa-sliders mr-1"></i> Lưu ngưỡng cá nhân
                  </button>
                  <c:if test="${overview.thresholds.personalized}">
                    <button type="submit" name="thresholdMode" value="reset_default"
                            class="px-3 py-2 rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold transition">
                      Khôi phục mặc định
                    </button>
                  </c:if>
                </div>
              </form>
            </c:when>
            <c:otherwise>
              <div class="rounded-2xl bg-sky-50 border border-sky-200 p-3 text-xs text-sky-900 leading-relaxed">
                <i class="fa-solid fa-user-shield mr-1"></i>
                Ngưỡng nhịp tim &amp; SpO2 cá nhân hiện do <strong>Người thân giám hộ</strong> quản lý theo hồ sơ sức khỏe của bạn. Bạn vẫn có thể bật/tắt <strong>Chế độ vận động</strong> ở trên khi tập thể dục.
              </div>
            </c:otherwise>
          </c:choose>
        </div>

        <div class="rounded-2xl bg-slate-900 text-slate-100 p-4 text-xs space-y-1.5">
          <div class="font-bold text-teal-300"><i class="fa-solid fa-code mr-1"></i> Endpoint nhận dữ liệu từ ESP32</div>
          <div class="font-mono break-all text-slate-200">POST ${pageContext.request.scheme}://${pageContext.request.serverName}:${pageContext.request.serverPort}${pageContext.request.contextPath}/api/iot-telemetry</div>
          <div class="font-mono text-[11px] text-slate-400">{"deviceCode":"ANTAM-ESP32-01","heartRate":78,"spo2":98,"sos":false}</div>
        </div>
      </section>

      <!-- Recent Vitals Table & Trend Sparkline -->
      <section class="lg:col-span-7 bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 class="text-lg font-extrabold text-slate-900">Biểu đồ &amp; Lịch sử đo gần đây</h2>
            <p class="text-xs text-slate-500">Tự động cập nhật mỗi 3 giây khi mạch ESP32 gửi dữ liệu về máy chủ.</p>
          </div>
          <span class="text-xs font-bold px-2.5 py-1 rounded-full bg-brand-50 text-brand-700" id="telemetryCountBadge">${overview.recentTelemetry.size()} mẫu gần nhất</span>
        </div>

        <div class="rounded-2xl bg-slate-50 border border-slate-200 p-3 space-y-2">
          <div class="flex flex-wrap items-center justify-between gap-2 text-[11px] font-semibold text-slate-600 px-1">
            <div class="flex flex-wrap items-center gap-3">
              <span class="inline-flex items-center gap-1.5">
                <span class="w-4 border-t-2 border-dashed border-rose-600 inline-block"></span>
                <span class="text-rose-700">Ngưỡng tối đa (<span id="chartMaxHrLegend">${overview.thresholds.effectiveMaxHeartRate}</span> bpm)</span>
              </span>
              <span class="inline-flex items-center gap-1.5">
                <span class="w-4 border-t-2 border-dashed border-amber-600 inline-block"></span>
                <span class="text-amber-700">Ngưỡng tối thiểu (<span id="chartMinHrLegend">${overview.thresholds.minHeartRate}</span> bpm)</span>
              </span>
            </div>
            <div class="flex flex-wrap items-center gap-3">
              <span class="inline-flex items-center gap-1.5">
                <span class="w-2.5 h-2.5 rounded-full bg-teal-700 inline-block"></span> Trong ngưỡng
              </span>
              <span class="inline-flex items-center gap-1.5">
                <span class="w-2.5 h-2.5 rounded-full bg-rose-600 inline-block"></span> Vượt ngưỡng
              </span>
            </div>
          </div>
          <svg id="hrSparkline" viewBox="0 0 640 164" class="w-full h-40 overflow-hidden">
            <text x="336" y="86" text-anchor="middle" fill="#94a3b8" font-size="12">Đang chờ dữ liệu nhịp tim từ ESP32...</text>
          </svg>
        </div>

        <div class="overflow-x-auto max-h-72 overflow-y-auto border border-slate-200 rounded-2xl">
          <table class="w-full text-sm text-left">
            <thead class="bg-slate-50 text-xs uppercase text-slate-500 sticky top-0">
              <tr>
                <th class="px-4 py-2.5">Thời gian</th>
                <th class="px-4 py-2.5">Mã đồng hồ</th>
                <th class="px-4 py-2.5">Nhịp tim</th>
                <th class="px-4 py-2.5">SpO2</th>
              </tr>
            </thead>
            <tbody id="telemetryTableBody" class="divide-y divide-slate-100">
              <c:choose>
                <c:when test="${empty overview.recentTelemetry}">
                  <tr><td colspan="4" class="px-4 py-6 text-center text-slate-400 text-xs">Chưa có dữ liệu từ Smartwatch.</td></tr>
                </c:when>
                <c:otherwise>
                  <c:forEach var="t" items="${overview.recentTelemetry}">
                    <tr class="hover:bg-slate-50">
                      <td class="px-4 py-2 text-xs text-slate-600"><fmt:formatDate value="${t.recordedAt}" pattern="HH:mm:ss dd/MM" /></td>
                      <td class="px-4 py-2 font-mono text-xs text-slate-700"><c:out value="${t.deviceCode}" /></td>
                      <td class="px-4 py-2 font-bold ${t.heartRate lt overview.thresholds.minHeartRate || t.heartRate gt overview.thresholds.effectiveMaxHeartRate ? 'text-rose-600' : 'text-slate-900'}">${t.heartRate} bpm</td>
                      <td class="px-4 py-2 font-semibold ${t.spo2 != null && t.spo2 lt overview.thresholds.minSpo2 ? 'text-rose-600' : 'text-brand-700'}">${t.spo2 != null ? t.spo2 : '--'}%</td>
                    </tr>
                  </c:forEach>
                </c:otherwise>
              </c:choose>
            </tbody>
          </table>
        </div>
      </section>
    </div>

    <!-- Alert History -->
    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <h2 class="text-lg font-extrabold text-slate-900">Lịch sử Cảnh báo SOS</h2>
      <c:choose>
        <c:when test="${empty overview.alertHistory}">
          <p class="text-sm text-slate-500">Chưa phát sinh cảnh báo SOS nào.</p>
        </c:when>
        <c:otherwise>
          <div class="overflow-x-auto border border-slate-200 rounded-2xl">
            <table class="w-full text-sm text-left">
              <thead class="bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th class="px-4 py-2.5">Thời gian</th>
                  <th class="px-4 py-2.5">Nguồn</th>
                  <th class="px-4 py-2.5">Trạng thái</th>
                  <th class="px-4 py-2.5">Ghi chú xử lý</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <c:forEach var="a" items="${overview.alertHistory}">
                  <tr>
                    <td class="px-4 py-2.5 text-xs text-slate-600"><fmt:formatDate value="${a.createdAt}" pattern="HH:mm dd/MM/yyyy" /></td>
                    <td class="px-4 py-2.5 font-semibold text-slate-800"><c:out value="${a.sourceDisplay}" /></td>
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
    let MIN_HR = ${overview.thresholds.minHeartRate};
    let MAX_HR = ${overview.thresholds.effectiveMaxHeartRate};
    let MIN_SPO2 = ${overview.thresholds.minSpo2};
    let REC_SPO2 = ${overview.thresholds.safeRecoveryMinSpo2};
    const POLL_URL = '${pageContext.request.contextPath}/elderly/smartwatch?format=json';

    function submitManualSos() {
      const form = document.getElementById('manualSosForm');
      if (navigator.geolocation) {
        navigator.geolocation.getCurrentPosition(
          pos => {
            document.getElementById('sosLat').value = pos.coords.latitude;
            document.getElementById('sosLng').value = pos.coords.longitude;
            form.submit();
          },
          () => form.submit(),
          { timeout: 2500 }
        );
      } else {
        form.submit();
      }
    }

    function renderSparkline(items) {
      const svg = document.getElementById('hrSparkline');
      if (!svg) return;
      const ordered = (items || []).slice().reverse().filter(it => Number.isFinite(Number(it.heartRate)));
      const hrs = ordered.map(it => Number(it.heartRate));
      const minV = Math.min(40, MIN_HR - 10, ...hrs);
      const maxV = Math.max(140, MAX_HR + 10, ...hrs);
      const span = Math.max(20, maxV - minV);
      const plotLeft = 42, plotRight = 546, plotTop = 22, plotBottom = 142;
      const plotW = plotRight - plotLeft;
      const plotH = plotBottom - plotTop;
      const dataLeft = plotLeft + 10, dataRight = plotRight - 10;
      const dataW = dataRight - dataLeft;
      const yOf = val => plotBottom - ((val - minV) * plotH) / span;

      const yMax = yOf(MAX_HR);
      const yMin = yOf(MIN_HR);
      const safeH = Math.max(1, yMin - yMax);

      const guides = ''
        + '<rect x="' + plotLeft + '" y="' + yMax.toFixed(1) + '" width="' + plotW + '" height="' + safeH.toFixed(1) + '" fill="#ecfdf5" opacity="0.7" />'
        + '<line x1="' + plotLeft + '" y1="' + plotTop + '" x2="' + plotLeft + '" y2="' + plotBottom + '" stroke="#cbd5e1" stroke-width="1" />'
        + '<line x1="' + plotLeft + '" y1="' + yMax.toFixed(1) + '" x2="' + plotRight + '" y2="' + yMax.toFixed(1) + '" stroke="#e11d48" stroke-width="1.6" stroke-dasharray="6 4" />'
        + '<text x="' + (plotLeft - 6) + '" y="' + (yMax + 3.5).toFixed(1) + '" text-anchor="end" fill="#be123c" font-size="11" font-weight="700">' + MAX_HR + '</text>'
        + '<rect x="552" y="' + (yMax - 9).toFixed(1) + '" width="84" height="18" rx="6" fill="#fff1f2" stroke="#fecdd3" stroke-width="1" />'
        + '<text x="594" y="' + (yMax + 3.5).toFixed(1) + '" text-anchor="middle" fill="#be123c" font-size="10" font-weight="700">Tối đa: ' + MAX_HR + '</text>'
        + '<line x1="' + plotLeft + '" y1="' + yMin.toFixed(1) + '" x2="' + plotRight + '" y2="' + yMin.toFixed(1) + '" stroke="#d97706" stroke-width="1.6" stroke-dasharray="6 4" />'
        + '<text x="' + (plotLeft - 6) + '" y="' + (yMin + 3.5).toFixed(1) + '" text-anchor="end" fill="#b45309" font-size="11" font-weight="700">' + MIN_HR + '</text>'
        + '<rect x="552" y="' + (yMin - 9).toFixed(1) + '" width="84" height="18" rx="6" fill="#fffbeb" stroke="#fde68a" stroke-width="1" />'
        + '<text x="594" y="' + (yMin + 3.5).toFixed(1) + '" text-anchor="middle" fill="#b45309" font-size="10" font-weight="700">Tối thiểu: ' + MIN_HR + '</text>';

      if (ordered.length === 0) {
        const midY = ((yMax + yMin) / 2 + 4).toFixed(1);
        svg.innerHTML = guides
          + '<text x="' + ((plotLeft + plotRight) / 2) + '" y="' + midY + '" text-anchor="middle" fill="#94a3b8" font-size="12">Chưa có dữ liệu nhịp tim từ ESP32...</text>';
        return;
      }

      const pts = [];
      let dots = '';
      let alertLabels = '';
      let lastLabelX = -999;

      ordered.forEach((it, idx) => {
        const hr = Number(it.heartRate);
        const x = ordered.length === 1 ? dataLeft + dataW / 2 : dataLeft + (idx * dataW) / (ordered.length - 1);
        const y = yOf(hr);
        const abnormal = hr < MIN_HR || hr > MAX_HR;
        pts.push(x.toFixed(1) + ',' + y.toFixed(1));
        dots += '<circle cx="' + x.toFixed(1) + '" cy="' + y.toFixed(1) + '" r="' + (abnormal ? '4.6' : '3.8') + '" fill="' + (abnormal ? '#e11d48' : '#0f766e') + '" stroke="#ffffff" stroke-width="1.2">'
          + '<title>' + hr + ' bpm' + (it.recordedAt ? ' (' + escapeText(it.recordedAt) + ')' : '') + '</title></circle>';

        if (abnormal && (x - lastLabelX >= 30 || idx === ordered.length - 1)) {
          lastLabelX = x;
          const labelY = hr > MAX_HR ? Math.max(12, y - 7) : Math.min(158, y + 13);
          alertLabels += '<text x="' + x.toFixed(1) + '" y="' + labelY.toFixed(1) + '" text-anchor="middle" fill="#be123c" font-size="10" font-weight="800">' + hr + '</text>';
        }
      });

      const line = ordered.length > 1
        ? '<polyline fill="none" stroke="#0d9488" stroke-width="2.4" stroke-linejoin="round" stroke-linecap="round" points="' + pts.join(' ') + '" />'
        : '';
      svg.innerHTML = guides + line + dots + alertLabels;
    }

    function escapeText(str) {
      const div = document.createElement('div');
      div.textContent = str == null ? '' : String(str);
      return div.innerHTML;
    }

    let currentActiveStatus = '${active != null ? active.status : ""}';

    function pollTelemetry() {
      fetch(POLL_URL, { headers: { 'Accept': 'application/json' } })
        .then(r => r.ok ? r.json() : null)
        .then(data => {
          if (!data) return;
          if (data.thresholds) {
            MIN_HR = data.thresholds.minHeartRate;
            MAX_HR = data.thresholds.effectiveMaxHeartRate;
            MIN_SPO2 = data.thresholds.minSpo2;
            REC_SPO2 = data.thresholds.safeRecoveryMinSpo2;
            const minLeg = document.getElementById('chartMinHrLegend');
            const maxLeg = document.getElementById('chartMaxHrLegend');
            if (minLeg) minLeg.textContent = MIN_HR;
            if (maxLeg) maxLeg.textContent = MAX_HR;
            const hdrSum = document.getElementById('headerThresholdSummary');
            if (hdrSum && data.thresholds.summaryText) {
              hdrSum.textContent = data.thresholds.summaryText;
            }
          }
          const latest = data.latestTelemetry;
          const hrEl = document.getElementById('liveHrValue');
          const spo2El = document.getElementById('liveSpo2Value');
          const devStatus = document.getElementById('liveDeviceStatus');
          const recAt = document.getElementById('liveRecordedAt');

          if (latest) {
            if (hrEl) hrEl.textContent = latest.heartRate;
            if (spo2El) spo2El.textContent = latest.spo2 != null ? latest.spo2 : '--';
            if (recAt && latest.recordedAt) recAt.textContent = latest.recordedAt;
            const hrBadge = document.getElementById('liveHrBadge');
            if (hrBadge) {
              const bad = latest.heartRate < MIN_HR || latest.heartRate > MAX_HR;
              hrBadge.innerHTML = bad
                ? '<span class="text-rose-600">Ngoài ngưỡng an toàn (' + MIN_HR + '–' + MAX_HR + ' bpm)</span>'
                : '<span class="text-emerald-700">Trong ngưỡng an toàn (' + MIN_HR + '–' + MAX_HR + ' bpm)</span>';
            }
            const spo2Badge = document.getElementById('liveSpo2Badge');
            if (spo2Badge) {
              if (latest.spo2 == null) {
                spo2Badge.textContent = 'Chưa có dữ liệu SpO2';
              } else if (latest.spo2 < MIN_SPO2) {
                spo2Badge.innerHTML = '<span class="text-rose-600">Cảnh báo SpO2 thấp (&lt; ' + MIN_SPO2 + '%)</span>';
              } else if (latest.spo2 < 95) {
                spo2Badge.innerHTML = '<span class="text-amber-600">Cần theo dõi thêm (≥ ' + MIN_SPO2 + '%)</span>';
              } else {
                spo2Badge.innerHTML = '<span class="text-emerald-700">Bình thường (95–100%)</span>';
              }
            }
            const recHint = document.getElementById('activeSosRecoveryHint');
            if (recHint && data.activeAlert) {
              const vitalOk = data.activeAlert.alertSource === 'SMARTWATCH_HR'
                && latest.heartRate >= MIN_HR && latest.heartRate <= MAX_HR
                && (latest.spo2 == null || latest.spo2 >= REC_SPO2);
              recHint.classList.toggle('hidden', !vitalOk);
            }
          }
          if (devStatus && data.recipient) {
            if (!data.recipient.smartwatchDeviceCode) {
              devStatus.textContent = 'Chưa gắn mã đồng hồ';
              devStatus.className = 'text-lg font-extrabold mt-2 text-slate-700';
            } else if (data.deviceOnline) {
              devStatus.textContent = 'Đang kết nối trực tuyến';
              devStatus.className = 'text-lg font-extrabold mt-2 text-emerald-700';
            } else {
              devStatus.textContent = 'Đã gắn mã — chờ tín hiệu mới';
              devStatus.className = 'text-lg font-extrabold mt-2 text-slate-700';
            }
          }

          const tbody = document.getElementById('telemetryTableBody');
          const items = data.recentTelemetry || [];
          renderSparkline(items);
          const countBadge = document.getElementById('telemetryCountBadge');
          if (countBadge) countBadge.textContent = items.length + ' mẫu gần nhất';

          if (tbody && items.length > 0) {
            tbody.innerHTML = items.map(t => {
              const bad = t.heartRate < MIN_HR || t.heartRate > MAX_HR;
              return '<tr class="hover:bg-slate-50">'
                + '<td class="px-4 py-2 text-xs text-slate-600">' + escapeText(t.recordedAt || '--') + '</td>'
                + '<td class="px-4 py-2 font-mono text-xs text-slate-700">' + escapeText(t.deviceCode) + '</td>'
                + '<td class="px-4 py-2 font-bold ' + (bad ? 'text-rose-600' : 'text-slate-900') + '">' + t.heartRate + ' bpm</td>'
                + '<td class="px-4 py-2 font-semibold ' + (t.spo2 != null && t.spo2 < MIN_SPO2 ? 'text-rose-600' : 'text-brand-700') + '">' + (t.spo2 != null ? t.spo2 : '--') + '%</td>'
                + '</tr>';
            }).join('');
          }

          const nextStatus = data.activeAlert ? data.activeAlert.status : '';
          if (nextStatus !== currentActiveStatus) {
            window.location.reload();
            return;
          }
          const cd = document.getElementById('sosCountdownText');
          if (cd && data.activeAlert) {
            cd.textContent = data.activeAlert.secondsRemaining;
          }
        })
        .catch(() => {});
    }

    document.addEventListener('DOMContentLoaded', () => {
      pollTelemetry();
      setInterval(pollTelemetry, 3000);
    });
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
