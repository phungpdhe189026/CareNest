<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <%@ include file="/WEB-INF/jspf/leaflet-head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-4xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <a href="${pageContext.request.contextPath}/caregiver/shifts"
           class="inline-flex items-center gap-1.5 text-xs font-bold text-brand-700 hover:underline mb-1.5">
          <i class="fa-solid fa-arrow-left"></i> Quay lại Trạm Điều phối
        </a>
        <h1 class="text-2xl font-extrabold text-slate-900">
          Check-in GPS &amp; Xác minh EVV <span class="text-brand-600">#<c:out value="${detail.bookingCode}" /></span>
        </h1>
        <p class="text-sm text-slate-500 mt-0.5">
          Hệ thống xác minh bạn đang ở gần địa điểm chăm sóc (&le; ${detail.evvRadiusMeters} m) hoặc qua mã EVV OTP 6 số từ khách hàng.
        </p>
      </div>
    </div>

    <c:if test="${not empty checkinError}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-triangle-exclamation mr-1.5"></i> <c:out value="${checkinError}" />
      </div>
    </c:if>

    <c:if test="${param.pending == '1' || detail.pendingOverride}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm font-medium text-amber-900 flex flex-wrap items-center justify-between gap-3">
        <div>
          <i class="fa-solid fa-clock mr-1.5"></i>
          Đã gửi yêu cầu xác nhận từ xa. Hãy nhờ khách hàng bấm <strong>"Xác nhận Điều dưỡng đã đến"</strong> trên trang Lịch hẹn (hoặc đọc mã EVV OTP 6 số cho bạn nhập bên dưới).
        </div>
        <a href="${pageContext.request.contextPath}/caregiver/checkin?bookingId=${detail.bookingId}"
           class="px-3.5 py-1.5 rounded-xl bg-amber-600 hover:bg-amber-700 text-white text-xs font-bold transition shrink-0">
          <i class="fa-solid fa-rotate mr-1"></i> Kiểm tra lại
        </a>
      </div>
    </c:if>

    <c:if test="${detail.checkedInAlready}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800 flex flex-wrap items-center justify-between gap-3">
        <div>
          <i class="fa-solid fa-circle-check mr-1.5"></i>
          Ca làm việc này đã Check-in (trạng thái: <strong>${detail.bookingStatus}</strong>).
        </div>
        <a href="${pageContext.request.contextPath}/caregiver/shifts"
           class="px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold transition">
          Về danh sách ca làm
        </a>
      </div>
    </c:if>

    <c:if test="${detail.busyWithOtherShift}">
      <div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-ban mr-1.5"></i>
        Bạn đang có một ca khác chưa hoàn tất Check-out. Vui lòng hoàn tất Báo cáo &amp; Check-out ca đang chạy trước khi Check-in ca mới.
      </div>
    </c:if>

    <c:if test="${detail.earlyCheckin && !detail.checkedInAlready}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm font-medium text-amber-900 space-y-1">
        <div>
          <i class="fa-regular fa-hourglass-half mr-1.5"></i>
          Hiện còn sớm <strong>${detail.earlyMinutes} phút</strong> so với giờ hẹn
          (<fmt:formatDate value="${detail.startTime}" pattern="dd/MM/yyyy  HH:mm" />).
          Nút <strong>Check-in GPS tự động (&le; ${detail.evvRadiusMeters} m)</strong> chỉ mở trong vòng <strong>${detail.leadWindowMinutes} phút</strong> trước giờ hẹn để tránh tự ý check-in một phía.
        </div>
        <p class="text-xs text-amber-800">
          Nếu bạn đã liên hệ và được khách hàng đồng ý làm sớm, hãy dùng <strong>Mã EVV OTP 6 số</strong> do khách cung cấp hoặc gửi <strong>Yêu cầu khách xác nhận từ xa</strong> ở cột bên phải.
          <c:if test="${detail.crossDayEarlyCheckin}">
            <strong>Lưu ý:</strong> Ca này thuộc lịch ngày khác — khi khách đồng ý Check-in sớm, hệ thống sẽ tự cập nhật giờ ca sang bắt đầu ngay bây giờ.
          </c:if>
        </p>
      </div>
    </c:if>

    <c:if test="${detail.earlyScheduleConflict && !detail.checkedInAlready}">
      <div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-calendar-xmark mr-1.5"></i>
        Không thể Check-in sớm lúc này vì ca làm nếu bắt đầu ngay sẽ bị trùng lịch (kèm đệm di chuyển ${detail.bufferBetweenShiftsMinutes} phút) với một ca khác bạn đã nhận.
      </div>
    </c:if>

    <c:if test="${!detail.checkedInAlready && detail.bookingStatus != 'CONFIRMED' && detail.bookingStatus != 'CHECKIN_PENDING_OVERRIDE'}">
      <div class="rounded-2xl bg-slate-100 border border-slate-300 px-4 py-3 text-sm font-medium text-slate-700">
        <i class="fa-solid fa-circle-info mr-1.5"></i>
        Ca làm việc đang ở trạng thái <strong>${detail.bookingStatus}</strong> nên không thể Check-in.
      </div>
    </c:if>

    <!-- Thông tin ca & địa điểm hẹn -->
    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <div class="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
        <div>
          <div class="flex flex-wrap items-center gap-2">
            <span class="px-2.5 py-1 rounded-full text-xs font-bold ${detail.bookingMode == 'INSTANT' ? 'bg-amber-50 text-amber-700' : 'bg-indigo-50 text-indigo-700'}">
              ${detail.bookingMode == 'INSTANT' ? 'Đặt ngay' : 'Đặt trước'}
            </span>
            <span class="px-2.5 py-1 rounded-full text-xs font-bold ${detail.laborContract ? 'bg-sky-50 text-sky-700 border border-sky-200' : 'bg-amber-50 text-amber-800 border border-amber-200'}">
              <i class="fa-solid ${detail.laborContract ? 'fa-id-card-clip' : 'fa-user-tag'} mr-1"></i>
              ${detail.laborContract ? 'Hợp đồng lao động' : 'Hợp đồng cộng tác viên'}
            </span>
          </div>
          <h2 class="text-lg font-extrabold text-slate-900 mt-2"><c:out value="${detail.serviceName}" /></h2>
          <div class="text-xs text-slate-500 mt-1">
            <i class="fa-regular fa-clock text-brand-600 mr-1"></i>
            <fmt:formatDate value="${detail.startTime}" pattern="HH:mm dd/MM/yyyy" /> &ndash;
            <fmt:formatDate value="${detail.endTime}" pattern="HH:mm" />
          </div>
        </div>
        <div class="text-right text-xs text-slate-500">
          <div>Khách đặt: <strong class="text-slate-800"><c:out value="${detail.customerName}" /></strong></div>
          <div>SĐT liên hệ: <strong class="text-slate-800"><c:out value="${detail.customerPhone}" /></strong></div>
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
          <div class="text-xs font-bold uppercase tracking-wider text-slate-400">Điểm hẹn chăm sóc</div>
          <div class="font-semibold text-slate-800 mt-1">
            <i class="fa-solid fa-location-dot text-rose-500 mr-1"></i>
            <c:out value="${detail.pickupAddress}" />
          </div>
          <div class="text-[11px] font-mono text-slate-500 mt-1">
            Tọa độ điểm hẹn: ${detail.pickupLat}, ${detail.pickupLng}
          </div>
        </div>
      </div>

      <!-- Quyền xem hồ sơ bệnh án theo loại hợp đồng của điều dưỡng -->
      <div class="rounded-2xl border p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 ${detail.canViewHealthProfile ? 'bg-sky-50/70 border-sky-200' : 'bg-slate-50 border-slate-200'}">
        <div class="space-y-1">
          <div class="text-xs font-extrabold uppercase tracking-wider ${detail.canViewHealthProfile ? 'text-sky-800' : 'text-slate-600'}">
            <i class="fa-solid fa-file-medical mr-1"></i> Hồ sơ bệnh án người bệnh
          </div>
          <c:choose>
            <c:when test="${detail.canViewHealthProfile}">
              <p class="text-xs text-sky-900/90">
                Bạn thuộc nhóm <strong>Hợp đồng lao động chính thức</strong> — được phép xem đầy đủ hồ sơ bệnh án người bệnh trong ca này.
              </p>
            </c:when>
            <c:when test="${!detail.laborContract}">
              <p class="text-xs text-slate-600">
                <i class="fa-solid fa-lock text-amber-600 mr-1"></i>
                Tài khoản hiện tại thuộc <strong>Hợp đồng cộng tác viên</strong> nên <strong>không được phép xem hồ sơ bệnh án</strong>. Chỉ điều dưỡng Hợp đồng lao động chính thức mới có quyền xem thông tin y tế chi tiết.
              </p>
            </c:when>
            <c:otherwise>
              <p class="text-xs text-slate-600">
                Hồ sơ bệnh án chỉ mở trong giai đoạn ca làm đang chờ hoặc đang thực hiện chăm sóc.
              </p>
            </c:otherwise>
          </c:choose>
        </div>

        <c:choose>
          <c:when test="${detail.canViewHealthProfile}">
            <a href="${pageContext.request.contextPath}/caregiver/health-profile?bookingId=${detail.bookingId}&amp;from=checkin"
               class="px-4 py-2.5 rounded-xl bg-sky-600 hover:bg-sky-700 text-white text-xs font-bold shadow-sm transition inline-flex items-center justify-center gap-2 shrink-0">
              <i class="fa-solid fa-file-medical"></i> Xem hồ sơ bệnh án
            </a>
          </c:when>
          <c:when test="${!detail.laborContract}">
            <span class="px-3.5 py-2 rounded-xl bg-slate-200/80 text-slate-600 text-xs font-bold inline-flex items-center justify-center gap-1.5 shrink-0 select-none">
              <i class="fa-solid fa-lock"></i> Không có quyền xem
            </span>
          </c:when>
        </c:choose>
      </div>
    </section>

    <c:if test="${!detail.checkedInAlready}">
      <div class="grid lg:grid-cols-2 gap-6">
        <!-- Phương án 1: Check-in bằng GPS -->
        <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm flex flex-col justify-between space-y-4">
          <div class="space-y-3">
            <div class="flex items-center justify-between gap-2">
              <h2 class="text-base font-extrabold text-slate-900">
                <i class="fa-solid fa-satellite-dish text-emerald-600 mr-1.5"></i> 1. Check-in theo GPS thực tế
              </h2>
              <button type="button" onclick="refreshGps()"
                      class="px-3 py-1.5 rounded-xl border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 transition">
                <i class="fa-solid fa-arrows-rotate mr-1"></i> Lấy lại GPS
              </button>
            </div>

            <div id="gpsStatusBox" class="rounded-2xl border border-slate-200 bg-slate-50 p-4 text-xs text-slate-700 space-y-1.5">
              <div class="font-bold text-slate-800">
                <i class="fa-solid fa-spinner fa-spin mr-1 text-brand-600"></i> Đang lấy tọa độ GPS từ thiết bị...
              </div>
              <p class="text-slate-500">Vui lòng bấm <strong>Cho phép (Allow)</strong> truy cập vị trí trên trình duyệt.</p>
            </div>

            <div class="space-y-1.5">
              <div id="checkinMap"
                   class="carenest-map-frame w-full h-56 rounded-2xl border border-slate-200 overflow-hidden bg-slate-100"></div>
              <div class="flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-500">
                <div class="flex flex-wrap items-center gap-3">
                  <span class="inline-flex items-center gap-1"><span class="w-2.5 h-2.5 rounded-full bg-rose-600 inline-block"></span> Điểm hẹn + vòng ${detail.evvRadiusMeters} m</span>
                  <span class="inline-flex items-center gap-1"><span class="w-2.5 h-2.5 rounded-full bg-teal-600 inline-block"></span> Vị trí của bạn</span>
                </div>
                <a id="checkinGmapsLink" target="_blank" rel="noopener"
                   href="https://www.google.com/maps?q=${detail.pickupLat},${detail.pickupLng}"
                   class="font-semibold text-brand-700 hover:underline">
                  Mở Google Maps <i class="fa-solid fa-arrow-up-right-from-square ml-0.5"></i>
                </a>
              </div>
            </div>
          </div>

          <form id="gpsCheckinForm" action="${pageContext.request.contextPath}/caregiver/checkin" method="POST" class="space-y-3">
            <input type="hidden" name="bookingId" value="${detail.bookingId}" />
            <input type="hidden" name="mode" value="gps" />
            <input type="hidden" id="gpsLat" name="lat" />
            <input type="hidden" id="gpsLng" name="lng" />

            <c:if test="${detail.earlyCheckin}">
              <div class="rounded-xl bg-amber-50 border border-amber-200 px-3 py-2 text-[11px] font-semibold text-amber-800">
                <i class="fa-solid fa-lock mr-1"></i> Tạm khóa Check-in GPS tự động vì còn sớm &gt; ${detail.leadWindowMinutes} phút trước giờ hẹn.
              </div>
            </c:if>

            <button id="gpsSubmitBtn" type="submit" disabled
                    class="w-full px-5 py-3 rounded-2xl bg-emerald-600 hover:bg-emerald-700 disabled:bg-slate-300 disabled:cursor-not-allowed text-white text-sm font-bold shadow-sm transition flex items-center justify-center gap-2">
              <i class="fa-solid fa-location-crosshairs"></i> Xác nhận Check-in GPS (&le; ${detail.evvRadiusMeters} m)
            </button>
          </form>
        </section>

        <!-- Phương án 2: Dự phòng EVV OTP 6 số & Xác nhận từ xa -->
        <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
          <div>
            <h2 class="text-base font-extrabold text-slate-900">
              <i class="fa-solid fa-key text-brand-600 mr-1.5"></i> 2. Nhập mã EVV OTP hoặc Xác nhận từ xa
            </h2>
            <p class="text-xs text-slate-500 mt-1">
              ${detail.earlyCheckin ? 'Bắt buộc dùng 1 trong 2 cách có sự xác nhận của khách khi Check-in sớm (&gt; 30 phút trước giờ hẹn).' : 'Dùng khi đang ở trong nhà sóng GPS yếu hoặc thiết bị chưa mở định vị.'}
            </p>
          </div>

          <form action="${pageContext.request.contextPath}/caregiver/checkin" method="POST" class="space-y-3 border-b border-slate-100 pb-5">
            <input type="hidden" name="bookingId" value="${detail.bookingId}" />
            <input type="hidden" name="mode" value="otp" />
            <input type="hidden" class="shared-lat" name="lat" />
            <input type="hidden" class="shared-lng" name="lng" />

            <div>
              <label for="evvOtpInput" class="block text-xs font-bold text-slate-700 mb-1">
                Mã EVV OTP 6 số (xem trên màn Lịch hẹn của khách)
              </label>
              <input id="evvOtpInput" type="text" name="evvOtp" inputmode="numeric" maxlength="6" pattern="[0-9]{6}" required
                     placeholder="Nhập 6 chữ số OTP..."
                     ${detail.customerVerifiedCheckinReady ? '' : 'disabled'}
                     class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm font-mono tracking-widest focus:ring-2 focus:ring-brand-500 focus:border-brand-500 disabled:bg-slate-100" />
            </div>
            <button type="submit" ${detail.customerVerifiedCheckinReady ? '' : 'disabled'}
                    class="w-full px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 disabled:bg-slate-300 disabled:cursor-not-allowed text-white text-sm font-bold transition flex items-center justify-center gap-2">
              <i class="fa-solid fa-shield-check"></i> ${detail.earlyCheckin ? 'Check-in sớm bằng mã OTP' : 'Check-in bằng mã OTP'}
            </button>
          </form>

          <form action="${pageContext.request.contextPath}/caregiver/checkin" method="POST" class="space-y-2.5">
            <input type="hidden" name="bookingId" value="${detail.bookingId}" />
            <input type="hidden" name="mode" value="remote_request" />
            <input type="hidden" class="shared-lat" name="lat" />
            <input type="hidden" class="shared-lng" name="lng" />

            <p class="text-xs text-slate-600">
              ${detail.earlyCheckin ? 'Hoặc gửi yêu cầu để Người cao tuổi / Người nhà bấm xác nhận đồng ý cho Check-in sớm:' : 'Hoặc gửi thông báo để Người cao tuổi / Người nhà bấm xác nhận từ xa:'}
            </p>
            <button type="submit" ${detail.customerVerifiedCheckinReady && !detail.pendingOverride ? '' : 'disabled'}
                    class="w-full px-4 py-2.5 rounded-xl border border-amber-400 bg-amber-50 hover:bg-amber-100 disabled:opacity-50 disabled:cursor-not-allowed text-amber-900 text-xs font-bold transition flex items-center justify-center gap-2">
              <i class="fa-solid fa-user-check"></i>
              <c:choose>
                <c:when test="${detail.pendingOverride}">Đã gửi yêu cầu — Chờ khách duyệt</c:when>
                <c:when test="${detail.earlyCheckin}">Gửi yêu cầu xin Check-in sớm (trước ${detail.earlyMinutes} phút)</c:when>
                <c:otherwise>Gửi yêu cầu khách xác nhận từ xa</c:otherwise>
              </c:choose>
            </button>
          </form>
        </section>
      </div>
    </c:if>
  </main>

  <script>
    const PICKUP_LAT = Number('${detail.pickupLat}');
    const PICKUP_LNG = Number('${detail.pickupLng}');
    const EVV_RADIUS_M = Number('${detail.evvRadiusMeters}');
    const GPS_WINDOW_READY = ${detail.gpsCheckinReady};
    const EARLY_CHECKIN = ${detail.earlyCheckin};

    let checkinMap = null;
    let caregiverPin = null;

    function initCheckinMap() {
      if (!CareNestMap.isValidLatLng(PICKUP_LAT, PICKUP_LNG)) return;
      checkinMap = CareNestMap.createMap('checkinMap', PICKUP_LAT, PICKUP_LNG, 16);
      if (!checkinMap) return;

      const pickupIcon = CareNestMap.createPinIcon('#E11D48', 'fa-solid fa-house-medical');
      L.marker([PICKUP_LAT, PICKUP_LNG], { icon: pickupIcon })
        .addTo(checkinMap)
        .bindPopup('<strong>Điểm hẹn chăm sóc</strong><br/>Phạm vi Check-in: ' + EVV_RADIUS_M + ' m');

      L.circle([PICKUP_LAT, PICKUP_LNG], {
        radius: EVV_RADIUS_M,
        color: '#0D9488',
        fillColor: '#14B8A6',
        fillOpacity: 0.14,
        weight: 2
      }).addTo(checkinMap);
    }

    function updateCaregiverPinOnMap(lat, lng, distM) {
      const link = document.getElementById('checkinGmapsLink');
      if (link) link.href = CareNestMap.googleMapsUrl(lat, lng);
      if (!checkinMap) return;

      if (!caregiverPin) {
        const cgIcon = CareNestMap.createPinIcon('#0D9488', 'fa-solid fa-user-nurse');
        caregiverPin = L.marker([lat, lng], { icon: cgIcon }).addTo(checkinMap);
      } else {
        caregiverPin.setLatLng([lat, lng]);
      }
      caregiverPin.bindPopup('<strong>Vị trí hiện tại của bạn</strong><br/>Cách điểm hẹn ~' + distM + ' m').openPopup();

      const bounds = L.latLngBounds([[PICKUP_LAT, PICKUP_LNG], [lat, lng]]);
      checkinMap.fitBounds(bounds, { padding: [36, 36], maxZoom: 17 });
    }

    function setCoords(lat, lng) {
      const gpsLat = document.getElementById('gpsLat');
      const gpsLng = document.getElementById('gpsLng');
      if (gpsLat) gpsLat.value = lat;
      if (gpsLng) gpsLng.value = lng;
      document.querySelectorAll('.shared-lat').forEach(el => { el.value = lat; });
      document.querySelectorAll('.shared-lng').forEach(el => { el.value = lng; });
    }

    function renderGpsState(html, boxClass, allowSubmit) {
      const box = document.getElementById('gpsStatusBox');
      const btn = document.getElementById('gpsSubmitBtn');
      if (box) {
        box.className = 'rounded-2xl border p-4 text-xs space-y-1.5 ' + boxClass;
        box.innerHTML = html;
      }
      if (btn) {
        btn.disabled = !(allowSubmit && GPS_WINDOW_READY);
      }
    }

    function refreshGps() {
      if (!navigator.geolocation) {
        renderGpsState(
          '<div class="font-bold text-rose-700"><i class="fa-solid fa-circle-xmark mr-1"></i> Trình duyệt không hỗ trợ GPS.</div>'
          + '<p class="text-slate-600">Hãy sử dụng mã EVV OTP 6 số hoặc yêu cầu xác nhận từ xa ở cột bên cạnh.</p>',
          'border-rose-200 bg-rose-50 text-rose-800',
          false
        );
        return;
      }

      renderGpsState(
        '<div class="font-bold text-slate-800"><i class="fa-solid fa-spinner fa-spin mr-1 text-brand-600"></i> Đang xác định vị trí GPS hiện tại...</div>',
        'border-slate-200 bg-slate-50 text-slate-700',
        false
      );

      CareNestMap.acquireBrowserGps(
        pos => {
          const lat = pos.coords.latitude;
          const lng = pos.coords.longitude;
          const acc = Math.round(pos.coords.accuracy || 0);
          setCoords(lat.toFixed(7), lng.toFixed(7));

          const distM = Math.round(CareNestMap.distanceMeters(lat, lng, PICKUP_LAT, PICKUP_LNG));
          updateCaregiverPinOnMap(lat, lng, distM);
          const inRange = distM <= EVV_RADIUS_M;

          if (inRange) {
            const earlyHint = EARLY_CHECKIN
              ? '<div class="text-amber-800 font-semibold">Vì đang Check-in sớm (&gt; 30 phút trước giờ hẹn), nút Check-in GPS tự động tạm khóa — vui lòng dùng mã EVV OTP hoặc gửi yêu cầu khách duyệt.</div>'
              : '';
            renderGpsState(
              '<div class="font-bold text-emerald-800"><i class="fa-solid fa-circle-check mr-1"></i> Vị trí hợp lệ trong vùng EVV!</div>'
              + '<div>Tọa độ của bạn: <span class="font-mono">' + lat.toFixed(6) + ', ' + lng.toFixed(6) + '</span> (&plusmn;' + acc + ' m)</div>'
              + '<div>Khoảng cách tới điểm hẹn: <strong>' + distM + ' m</strong> / ' + EVV_RADIUS_M + ' m</div>'
              + earlyHint,
              'border-emerald-200 bg-emerald-50 text-emerald-900',
              true
            );
          } else {
            renderGpsState(
              '<div class="font-bold text-amber-800"><i class="fa-solid fa-triangle-exclamation mr-1"></i> Ngoài phạm vi EVV (' + distM + ' m &gt; ' + EVV_RADIUS_M + ' m)</div>'
              + '<div>Tọa độ hiện tại: <span class="font-mono">' + lat.toFixed(6) + ', ' + lng.toFixed(6) + '</span> (&plusmn;' + acc + ' m)</div>'
              + '<p class="text-amber-800">Nếu đang dùng máy tính ở nhà để test hoặc GPS bị lệch, hãy nhập <strong>mã EVV OTP 6 số</strong> hoặc gửi yêu cầu xác nhận từ xa.</p>',
              'border-amber-200 bg-amber-50 text-amber-900',
              false
            );
          }
        },
        err => {
          renderGpsState(
            '<div class="font-bold text-rose-700"><i class="fa-solid fa-location-crosshairs mr-1"></i> Không lấy được GPS (' + ((err && err.message) || 'Từ chối quyền vị trí') + ').</div>'
            + '<p class="text-slate-600">Bạn vẫn có thể Check-in bằng mã EVV OTP 6 số hoặc gửi yêu cầu khách xác nhận từ xa.</p>',
            'border-rose-200 bg-rose-50 text-rose-800',
            false
          );
        }
      );
    }

    document.addEventListener('DOMContentLoaded', () => {
      initCheckinMap();
      refreshGps();
    });
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
