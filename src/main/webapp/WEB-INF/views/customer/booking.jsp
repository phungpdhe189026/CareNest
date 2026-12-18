<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <%@ include file="/WEB-INF/jspf/leaflet-head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8 space-y-6">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Đặt dịch vụ chăm sóc</h1>
      <p class="text-sm text-slate-500">Chọn <strong>Đặt ngay</strong> để quét Điều dưỡng đang rảnh quanh bạn hoặc <strong>Đặt trước</strong> để đăng lịch lên Danh sách đơn.</p>
    </div>

    <c:if test="${not empty error}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700 font-medium">
        <i class="fa-solid fa-circle-exclamation mr-1.5"></i> ${error}
      </div>
    </c:if>
    <c:if test="${param.cancelled == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium">
        Đã hủy yêu cầu đặt lịch.
      </div>
    </c:if>
    <c:if test="${param.confirmed == '1' || param.payment == 'success'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đặt lịch thành công!
      </div>
    </c:if>
    <c:if test="${param.payment == 'failed'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700 font-medium">
        Thanh toán VNPAY thất bại. Vui lòng thử lại hoặc chọn Thanh toán sau.
      </div>
    </c:if>

    <div>
      <label class="block text-sm font-semibold text-slate-700 mb-2">Hình thức đặt dịch vụ</label>
      <div class="grid sm:grid-cols-2 gap-3">
        <label class="flex items-start gap-3 p-4 rounded-2xl border-2 border-brand-500 bg-brand-50/40 cursor-pointer transition bg-white" id="cardModeInstant">
          <input type="radio" name="bookingModeRadio" value="INSTANT" checked onchange="toggleBookingMode()" class="mt-1 text-brand-600 focus:ring-brand-500" />
          <div>
            <div class="text-sm font-extrabold text-slate-900">
              <i class="fa-solid fa-bolt text-amber-500 mr-1"></i> Đặt ngay (Quét tìm tức thì)
            </div>
            <div class="text-xs text-slate-600 mt-0.5">Hệ thống quét Điều dưỡng đang Online, gần nhất và không kẹt ca ngay lập tức.</div>
          </div>
        </label>
        <label class="flex items-start gap-3 p-4 rounded-2xl border border-slate-200 cursor-pointer hover:border-brand-400 transition bg-white" id="cardModeScheduled">
          <input type="radio" name="bookingModeRadio" value="SCHEDULED" onchange="toggleBookingMode()" class="mt-1 text-brand-600 focus:ring-brand-500" />
          <div>
            <div class="text-sm font-extrabold text-slate-900">
              <i class="fa-regular fa-calendar-check text-brand-600 mr-1"></i> Đặt trước (Theo lịch hẹn)
            </div>
            <div class="text-xs text-slate-600 mt-0.5">Đăng lịch lên Danh sách đơn để Điều dưỡng chủ động nhận; đến giờ chưa có người nhận sẽ tự động quét.</div>
          </div>
        </label>
      </div>
    </div>

    <%-- Gửi form tạo đơn (INSTANT hoặc SCHEDULED) lên BookingController qua POST /customer/booking --%>
    <form action="${pageContext.request.contextPath}/customer/booking" method="POST"
          class="bg-white rounded-3xl border border-slate-200 p-6 sm:p-8 shadow-sm space-y-6">
      <input type="hidden" name="action" value="create" />
      <input type="hidden" name="bookingCode" value="${bookingCode}" />
      <input type="hidden" id="bookingModeHidden" name="bookingMode" value="INSTANT" />

      <div class="rounded-2xl bg-slate-50 border border-slate-200 p-4 grid sm:grid-cols-3 gap-4 text-sm">
        <div>
          <label class="text-slate-500 block mb-1 font-medium">Họ và tên người đặt</label>
          <input type="text" name="contactName" required value="${currentUser.fullName}"
                 class="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-900 focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
        </div>
        <div>
          <label class="text-slate-500 block mb-1 font-medium">Số điện thoại</label>
          <input type="text" name="contactPhone" required value="${currentUser.phone}"
                 class="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-900 focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
        </div>
        <div>
          <label class="text-slate-500 block mb-1 font-medium">Email</label>
          <input type="email" name="contactEmail" value="${currentUser.email}"
                 class="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-900 focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
        </div>
      </div>

      <div class="grid sm:grid-cols-2 gap-5">
        <c:if test="${currentUser.role == 'FAMILY'}">
          <div class="sm:col-span-2">
            <label class="block text-sm font-semibold text-slate-700 mb-1.5">Người được chăm sóc</label>
            <select id="recipientSelect" name="recipientId" required onchange="onRecipientChanged()"
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
              <option value="">-- Chọn hồ sơ người cao tuổi --</option>
              <c:forEach var="r" items="${recipients}">
                <option value="${r.recipientId}" data-lat="${r.lat}" data-lng="${r.lng}" data-address="<c:out value='${r.address}' />">${r.fullName} - ${r.address}</option>
              </c:forEach>
            </select>
          </div>
        </c:if>
        <div class="sm:col-span-2 grid grid-cols-1 md:grid-cols-[3fr_2fr] gap-4 items-end">
              <div>
                <div class="flex flex-wrap items-center justify-between gap-2 mb-1.5">
                  <label class="block text-sm font-semibold text-slate-700">Địa chỉ chăm sóc</label>
                  <div class="flex items-center gap-3">
                    <button type="button" onclick="captureBookingGps()"
                            class="text-xs font-bold text-brand-700 hover:text-brand-800 inline-flex items-center gap-1">
                      <i class="fa-solid fa-location-crosshairs"></i> Lấy GPS hiện tại
                    </button>
                  </div>
                </div>
                <input type="text" id="pickupAddressInput" name="pickupAddress" required maxlength="255"
                       value="${not empty param.pickupAddress ? param.pickupAddress : (selfRecipient != null ? selfRecipient.address : '')}"
                       placeholder="Nhập địa chỉ chăm sóc..."
                       oninvalid="this.setCustomValidity('Vui lòng nhập địa chỉ chăm sóc hợp lệ')"
                       oninput="this.setCustomValidity('')"
                       onchange="this.value = this.value.trim(); geocodeBookingAddress()"
                       class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
                <input type="hidden" id="bookingPickupLat" name="pickupLat" value="" />
                <input type="hidden" id="bookingPickupLng" name="pickupLng" value="" />
                <div id="bookingGpsHint" class="text-[11px] text-slate-500 mt-1 hidden"></div>
              </div>
              <div>
                <div id="scheduledTimeWrapper" class="hidden">
                  <label class="block text-sm font-semibold text-slate-700 mb-1.5">Thời gian bắt đầu (Đặt trước)</label>
                  <div class="grid grid-cols-2 gap-2.5">
                    <input type="date" id="startDateInput" onchange="syncStartTime();"
                           class="w-full rounded-xl border border-slate-300 px-3 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
                    <input type="time" id="startClockInput" onchange="syncStartTime()"
                           class="w-full rounded-xl border border-slate-300 px-3 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
                  </div>
                  <input type="hidden" id="startTimeHidden" name="startTime" />
                </div>
                <div id="instantTimeHint" class="flex items-center gap-2 rounded-xl bg-slate-50 border border-slate-200 px-3.5 py-2.5 min-h-[42px] text-xs text-slate-600">
                  <i class="fa-solid fa-bolt text-brand-600 shrink-0"></i>
                  <span><strong>Bắt đầu ngay lúc này</strong> — Hệ thống sẽ tự động tìm điều dưỡng gần bạn nhất.</span>
                </div>
              </div>
            </div>

        <div class="sm:col-span-2 grid grid-cols-1 md:grid-cols-5 gap-4">
          <div class="md:col-span-2">
            <label class="block text-sm font-semibold text-slate-700 mb-1.5">Danh mục</label>
            <select id="categoryFilter" onchange="filterServices()"
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
              <option value="">-- Tất cả danh mục --</option>
              <c:forEach var="cat" items="${categories}">
                <option value="${cat}">${cat}</option>
              </c:forEach>
            </select>
          </div>

          <div class="md:col-span-3">
            <label class="block text-sm font-semibold text-slate-700 mb-1.5">Gói dịch vụ chăm sóc</label>
            <select id="serviceSelect" name="serviceId" required onchange="updateBookingSummary()"
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
              <option value="">-- Chọn dịch vụ --</option>
              <c:forEach var="s" items="${services}">
                <option value="${s.serviceId}" data-type="${s.serviceType}" data-price="${s.basePrice}" data-duration="${s.durationHours}" data-desc="<c:out value='${s.description}'/>" ${param.serviceId == s.serviceId ? 'selected' : ''}>
                  ${s.serviceName} ( ~<c:choose><c:when test="${s.durationHours < 1}"><fmt:formatNumber value="${s.durationHours * 60}" maxFractionDigits="0" /> phút</c:when><c:otherwise><fmt:formatNumber value="${s.durationHours}" maxFractionDigits="2" /> giờ</c:otherwise></c:choose> - <fmt:formatNumber value="${s.basePrice}" type="number" groupingUsed="true" maxFractionDigits="0" /> VNĐ)
                </option>
              </c:forEach>
            </select>
          </div>

          <div id="serviceDescriptionBox" class="hidden col-span-full rounded-xl bg-brand-50/70 border border-brand-200 px-3.5 py-2.5 text-xs text-slate-700 leading-relaxed">
            <span class="font-semibold text-brand-700"><i class="fa-solid fa-circle-info mr-1"></i>Mô tả dịch vụ:</span>
            <span id="serviceDescriptionText"></span>
          </div>
        </div>

        <div id="bookingMapWrap" class="hidden sm:col-span-2 rounded-2xl border border-slate-200 bg-slate-50 p-3.5 space-y-2">
          <div class="flex flex-wrap items-center justify-between gap-2 text-xs">
            <span class="font-bold text-slate-700">
              <i class="fa-solid fa-map-location-dot text-brand-600 mr-1"></i>
              Bản đồ điểm hẹn (bấm hoặc kéo ghim để chỉnh đúng vị trí)
            </span>
            <a id="bookingGmapsLink" target="_blank" rel="noopener" href="https://www.google.com/maps?q=21.028511,105.854444"
               class="font-semibold text-brand-700 hover:underline">
              Mở Google Maps <i class="fa-solid fa-arrow-up-right-from-square ml-0.5"></i>
            </a>
          </div>
          <div id="bookingMap" class="carenest-map-frame w-full h-56 rounded-xl border border-slate-200 overflow-hidden bg-slate-100"></div>
          <div id="bookingMapAddressText" class="text-[11px] text-slate-500"></div>
        </div>

        <%@ include file="/WEB-INF/views/common/loyalty-checkout.jspf" %>
        <div class="sm:col-span-2 rounded-2xl bg-brand-50 border border-brand-200 px-4 py-3.5 flex flex-wrap items-center justify-between gap-2">
          <div>
            <span class="text-xs font-semibold uppercase tracking-wider text-brand-700 block">Tổng tiền thanh toán</span>
            <span id="summaryDuration" class="text-xs text-slate-600">Vui lòng chọn gói dịch vụ</span>
          </div>
          <div id="summaryTotalAmount" class="text-xl font-extrabold text-brand-700">0 VNĐ</div>
        </div>

        <div class="sm:col-span-2">
          <label class="block text-sm font-semibold text-slate-700 mb-2">Phương thức thanh toán</label>
          <div class="grid sm:grid-cols-2 gap-3">
            <label class="flex items-center gap-3 p-3.5 rounded-xl border border-slate-200 cursor-pointer hover:border-brand-400">
              <input type="radio" name="paymentMethod" value="PAY_LATER" checked class="text-brand-600 focus:ring-brand-500" />
              <div>
                <div class="text-sm font-semibold text-slate-900">Thanh toán sau (Pay Later)</div>
                <div class="text-xs text-slate-500">Điều dưỡng báo cáo xong mới thanh toán để Check-out</div>
              </div>
            </label>
            <label class="flex items-center gap-3 p-3.5 rounded-xl border border-slate-200 cursor-pointer hover:border-brand-400">
              <input type="radio" name="paymentMethod" value="PAY_NOW" class="text-brand-600 focus:ring-brand-500" />
              <div>
                <div class="text-sm font-semibold text-slate-900">Thanh toán trước (VNPAY)</div>
                <div class="text-xs text-slate-500">Nếu hủy đơn hoặc hết giờ quét, hệ thống đánh dấu hoàn tiền ngoài</div>
              </div>
            </label>
          </div>
        </div>
      </div>

      <div class="flex justify-end gap-3 pt-2">
        <a href="${pageContext.request.contextPath}/"
           class="px-5 py-2.5 rounded-xl border border-slate-300 text-slate-700 text-sm font-semibold hover:bg-slate-50 transition">
          Quay lại
        </a>
        <button type="submit"
                class="px-6 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition">
          <i class="fa-solid fa-check-circle mr-1.5"></i> Xác nhận đặt đơn
        </button>
      </div>
    </form>
  </main>

  <script>
    (function restoreFormState() {
      const savedMode = '<c:out value="${param.bookingMode}" />';
      if (savedMode === 'SCHEDULED' || savedMode === 'INSTANT') {
        const radio = document.querySelector('input[name="bookingModeRadio"][value="' + savedMode + '"]');
        if (radio) radio.checked = true;
      }
      const savedRecipient = '<c:out value="${param.recipientId}" />';
      if (savedRecipient) {
        const recSel = document.getElementById('recipientSelect');
        if (recSel) recSel.value = savedRecipient;
      }
      const savedAddr = '<c:out value="${param.pickupAddress}" />';
      if (savedAddr) {
        const addrInput = document.getElementById('bookingPickupAddress');
        if (addrInput) addrInput.value = savedAddr;
      }
      const savedLat = '<c:out value="${param.pickupLat}" />';
      const savedLng = '<c:out value="${param.pickupLng}" />';
      if (savedLat && savedLng) {
        const latEl = document.getElementById('bookingPickupLat');
        const lngEl = document.getElementById('bookingPickupLng');
        if (latEl) latEl.value = savedLat;
        if (lngEl) lngEl.value = savedLng;
      }
      const savedPay = '<c:out value="${param.paymentMethod}" />';
      if (savedPay) {
        const payRadio = document.querySelector('input[name="paymentMethod"][value="' + savedPay + '"]');
        if (payRadio) payRadio.checked = true;
      }
    })();

    (function initStartDateTime() {
      const dateInput = document.getElementById('startDateInput');
      const clockInput = document.getElementById('startClockInput');
      if (!dateInput) return;
      const now = new Date();
      const yyyy = now.getFullYear();
      const mm = String(now.getMonth() + 1).padStart(2, '0');
      const dd = String(now.getDate()).padStart(2, '0');
      const todayStr = yyyy + '-' + mm + '-' + dd;
      dateInput.min = todayStr;

      const savedStart = '<c:out value="${param.startTime}" />';
      if (savedStart && savedStart.includes('T')) {
        const parts = savedStart.split('T');
        dateInput.value = parts[0];
        if (clockInput && parts[1]) clockInput.value = parts[1].substring(0, 5);
      } else {
        dateInput.value = todayStr;
      }
      updateHourOptions();
      toggleBookingMode();
      if (typeof updateBookingSummary === 'function') updateBookingSummary();

      const form = document.querySelector('form[action*="/customer/booking"]');
      if (form) {
        form.addEventListener('submit', function (e) {
          const mode = document.getElementById('bookingModeHidden')?.value || 'INSTANT';
          if (mode === 'SCHEDULED') {
            if (typeof syncStartTime === 'function') syncStartTime();
            const dVal = dateInput.value;
            const tVal = clockInput ? clockInput.value : '';
            if (!dVal || !tVal) {
              e.preventDefault();
              alert('Vui lòng chọn đầy đủ ngày và giờ bắt đầu cho lịch đặt trước.');
              return;
            }
            const selected = new Date(dVal + 'T' + tVal);
            const minAllowed = new Date(Date.now() + 5 * 60 * 1000);
            if (isNaN(selected.getTime()) || selected.getTime() < minAllowed.getTime()) {
              e.preventDefault();
              alert('Lịch đặt trước cần cách hiện tại ít nhất 5 phút. Vui lòng chọn giờ hợp lệ hoặc chọn Đặt ngay.');
              if (clockInput) clockInput.focus();
            }
          }
        });
      }
    })();

    function toggleBookingMode() {
      const modeInput = document.querySelector('input[name="bookingModeRadio"]:checked');
      const modeVal = modeInput ? modeInput.value : 'INSTANT';
      const hiddenMode = document.getElementById('bookingModeHidden');
      if (hiddenMode) hiddenMode.value = modeVal;
      const isInstant = modeVal === 'INSTANT';
      const schedWrap = document.getElementById('scheduledTimeWrapper');
      const instantHint = document.getElementById('instantTimeHint');
      const dateInput = document.getElementById('startDateInput');
      const hourSelect = document.getElementById('startClockInput');
      const cardInst = document.getElementById('cardModeInstant');
      const cardSched = document.getElementById('cardModeScheduled');

      if (isInstant) {
        schedWrap.classList.add('hidden');
        instantHint.classList.remove('hidden');
        if (dateInput) dateInput.required = false;
        if (hourSelect) hourSelect.required = false;
        cardInst.className = 'flex items-start gap-3 p-4 rounded-2xl border-2 border-brand-500 bg-brand-50/40 cursor-pointer transition';
        cardSched.className = 'flex items-start gap-3 p-4 rounded-2xl border border-slate-200 cursor-pointer hover:border-brand-400 transition';
      } else {
        schedWrap.classList.remove('hidden');
        instantHint.classList.add('hidden');
        if (dateInput) dateInput.required = true;
        if (hourSelect) hourSelect.required = true;
        cardSched.className = 'flex items-start gap-3 p-4 rounded-2xl border-2 border-brand-500 bg-brand-50/40 cursor-pointer transition';
        cardInst.className = 'flex items-start gap-3 p-4 rounded-2xl border border-slate-200 cursor-pointer hover:border-brand-400 transition';
        syncStartTime();
      }
    }

    function updateHourOptions() {
      const dateInput = document.getElementById('startDateInput');
      const hourSelect = document.getElementById('startHourInput');
      if (!dateInput || !hourSelect) return;

      const now = new Date();
      const todayStr = now.getFullYear() + '-' + String(now.getMonth() + 1).padStart(2, '0') + '-' + String(now.getDate()).padStart(2, '0');
      const isToday = dateInput.value === todayStr;
      const currentHour = now.getHours();
      const prevVal = hourSelect.value;

      hourSelect.innerHTML = '<option value="">-- Chọn giờ --</option>';
      for (let h = 0; h < 24; h++) {
        if (isToday && h <= currentHour) continue;
        const hh = String(h).padStart(2, '0');
        const opt = document.createElement('option');
        opt.value = hh;
        opt.textContent = hh + ' giờ';
        hourSelect.appendChild(opt);
      }
      if (prevVal && Array.from(hourSelect.options).some(o => o.value === prevVal)) {
        hourSelect.value = prevVal;
      } else if (hourSelect.options.length > 1) {
        hourSelect.selectedIndex = 1;
      }
      syncStartTime();
    }

    function syncStartTime() {
      const dateVal = document.getElementById('startDateInput').value;
      const clockVal = document.getElementById('startClockInput')?.value || '';
      document.getElementById('startTimeHidden').value = (dateVal && clockVal) ? (dateVal + 'T' + clockVal) : '';
    }

    function updateBookingSummary() {
      const select = document.getElementById('serviceSelect');
      const opt = select.options[select.selectedIndex];
      const totalEl = document.getElementById('summaryTotalAmount');
      const durEl = document.getElementById('summaryDuration');
      const descBox = document.getElementById('serviceDescriptionBox');
      const descText = document.getElementById('serviceDescriptionText');
      if (!opt || !opt.value) {
        totalEl.textContent = '0 VNĐ';
        window.updateLoyalty?.(0);
        durEl.textContent = 'Vui lòng chọn gói dịch vụ';
        if (descBox) descBox.classList.add('hidden');
        return;
      }
      if (descBox && descText) {
        const desc = opt.dataset.desc || '';
        descText.textContent = desc;
        descBox.classList.toggle('hidden', !desc);
      }
      const catSelect = document.getElementById('categoryFilter');
      if (catSelect && opt.dataset.type && catSelect.value !== opt.dataset.type) {
        catSelect.value = opt.dataset.type;
        document.querySelectorAll('#serviceSelect option[data-type]').forEach(o => {
          o.style.display = (o.dataset.type === opt.dataset.type) ? '' : 'none';
        });
      }
      const price = Number(opt.dataset.price || 0);
      const duration = Number(opt.dataset.duration || 0);
      const durationLabel = duration < 1 ? (Math.round(duration * 60) + ' phút') : (duration + ' giờ');
      totalEl.textContent = price.toLocaleString('vi-VN') + ' VNĐ';
      window.updateLoyalty?.(price);
      durEl.textContent = 'Thời lượng dự kiến: ~' + durationLabel + ' (linh hoạt theo thực tế hoàn thành)';
    }

    function filterServices() {
      const type = document.getElementById('categoryFilter').value;
      const options = document.querySelectorAll('#serviceSelect option[data-type]');
      options.forEach(opt => {
        opt.style.display = (!type || opt.dataset.type === type) ? '' : 'none';
      });
      document.getElementById('serviceSelect').value = '';
      updateBookingSummary();
    }

    let bookingMap = null;
    let bookingPin = null;
    const DEFAULT_MAP_LAT = Number('${selfRecipient != null ? selfRecipient.lat : 21.028511}');
    const DEFAULT_MAP_LNG = Number('${selfRecipient != null ? selfRecipient.lng : 105.854444}');

    function ensureBookingMap(lat, lng) {
      const wrap = document.getElementById('bookingMapWrap');
      if (wrap) wrap.classList.remove('hidden');

      const useLat = CareNestMap.isValidLatLng(lat, lng) ? lat : DEFAULT_MAP_LAT;
      const useLng = CareNestMap.isValidLatLng(lat, lng) ? lng : DEFAULT_MAP_LNG;

      if (!bookingMap) {
        bookingMap = CareNestMap.createMap('bookingMap', useLat, useLng, 16);
        if (!bookingMap) return;
        const icon = CareNestMap.createPinIcon('#0D9488', 'fa-solid fa-location-dot');
        bookingPin = L.marker([useLat, useLng], { icon, draggable: true }).addTo(bookingMap);
        bookingPin.bindPopup('<strong>Điểm hẹn chăm sóc</strong><br/>Kéo ghim hoặc bấm trên bản đồ để điều chỉnh.');
        bookingPin.on('dragend', e => {
          const pos = e.target.getLatLng();
          applyPickedBookingCoords(pos.lat, pos.lng, true);
        });
        bookingMap.on('click', e => {
          applyPickedBookingCoords(e.latlng.lat, e.latlng.lng, true);
        });
      } else {
        bookingMap.setView([useLat, useLng], 16);
        if (bookingPin) bookingPin.setLatLng([useLat, useLng]);
      }
      setTimeout(() => { if (bookingMap) bookingMap.invalidateSize(); }, 150);
    }

    function applyPickedBookingCoords(lat, lng, saveToInputs) {
      if (bookingPin) bookingPin.setLatLng([lat, lng]);
      if (bookingMap) bookingMap.panTo([lat, lng]);
      const link = document.getElementById('bookingGmapsLink');
      if (link) link.href = CareNestMap.googleMapsUrl(lat.toFixed(6), lng.toFixed(6));

      if (saveToInputs) {
        document.getElementById('bookingPickupLat').value = lat.toFixed(7);
        document.getElementById('bookingPickupLng').value = lng.toFixed(7);
        const hint = document.getElementById('bookingGpsHint');
        if (hint) {
          hint.className = 'text-[11px] text-emerald-700 font-semibold mt-1';
          hint.textContent = 'Đã gắn tọa độ trên bản đồ (' + lat.toFixed(5) + ', ' + lng.toFixed(5) + ') để quét Điều dưỡng gần nhất.';
        }
      }
      CareNestMap.reverseGeocode(lat, lng, document.getElementById('bookingMapAddressText'));
    }

    function toggleBookingMap() {
      const wrap = document.getElementById('bookingMapWrap');
      if (!wrap) return;
      if (!wrap.classList.contains('hidden')) {
        wrap.classList.add('hidden');
        return;
      }
      const curLat = Number(document.getElementById('bookingPickupLat').value);
      const curLng = Number(document.getElementById('bookingPickupLng').value);
      if (CareNestMap.isValidLatLng(curLat, curLng)) {
        ensureBookingMap(curLat, curLng);
        applyPickedBookingCoords(curLat, curLng, false);
        return;
      }
      const sel = document.getElementById('recipientSelect');
      if (sel && sel.selectedIndex > 0) {
        onRecipientChanged(true);
        return;
      }
      ensureBookingMap(DEFAULT_MAP_LAT, DEFAULT_MAP_LNG);
      applyPickedBookingCoords(DEFAULT_MAP_LAT, DEFAULT_MAP_LNG, false);
    }

    function onRecipientChanged(forceShowMap) {
      const sel = document.getElementById('recipientSelect');
      if (!sel || sel.selectedIndex <= 0) return;
      const opt = sel.options[sel.selectedIndex];
      const addrInput = document.getElementById('pickupAddressInput');
      if (addrInput && opt.dataset.address !== undefined) {
        addrInput.value = opt.dataset.address || '';
      }
      const lat = Number(opt.dataset.lat);
      const lng = Number(opt.dataset.lng);
      if (CareNestMap.isValidLatLng(lat, lng)) {
        ensureBookingMap(lat, lng);
        applyPickedBookingCoords(lat, lng, true);
      } else {
        document.getElementById('bookingPickupLat').value = '';
        document.getElementById('bookingPickupLng').value = '';
        const hint = document.getElementById('bookingGpsHint');
        if (hint) hint.className = 'text-[11px] text-slate-500 mt-1 hidden';
      }
    }

    function geocodeBookingAddress() {
      const input = document.getElementById('pickupAddressInput');
      if (!input) return;
      const addr = input.value.trim();
      if (addr.length < 4) return;
      const hint = document.getElementById('bookingGpsHint');
      if (hint) {
        hint.className = 'text-[11px] text-slate-500 mt-1';
        hint.textContent = 'Đang tìm vị trí trên bản đồ...';
      }
      fetch('https://nominatim.openstreetmap.org/search?format=json&limit=1&q=' + encodeURIComponent(addr))
        .then(r => r.json())
        .then(data => {
          if (data && data.length > 0) {
            const lat = Number(data[0].lat);
            const lng = Number(data[0].lon);
            if (CareNestMap.isValidLatLng(lat, lng)) {
              ensureBookingMap(lat, lng);
              applyPickedBookingCoords(lat, lng, true);
              return;
            }
          }
          if (hint) {
            hint.className = 'text-[11px] text-amber-700 mt-1';
            hint.textContent = 'Không tìm thấy tọa độ chính xác cho địa chỉ này.';
          }
        })
        .catch(() => {});
    }

    function captureBookingGps() {
      const hint = document.getElementById('bookingGpsHint');
      if (!navigator.geolocation) {
        if (hint) {
          hint.className = 'text-[11px] text-rose-600 mt-1';
          hint.textContent = 'Trình duyệt không hỗ trợ định vị GPS.';
        }
        return;
      }
      if (hint) {
        hint.className = 'text-[11px] text-slate-500 mt-1';
        hint.textContent = 'Đang lấy tọa độ GPS hiện tại...';
      }
      CareNestMap.acquireBrowserGps(
        pos => {
          const lat = pos.coords.latitude;
          const lng = pos.coords.longitude;
          ensureBookingMap(lat, lng);
          applyPickedBookingCoords(lat, lng, true);
          const addrInput = document.getElementById('pickupAddressInput');
          if (addrInput) {
            fetch('https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=' + lat + '&lon=' + lng + '&accept-language=vi')
              .then(r => r.json())
              .then(d => {
                if (d && d.display_name) {
                  addrInput.value = d.display_name;
                }
              })
              .catch(() => {});
          }
        },
        () => {
          if (hint) {
            hint.className = 'text-[11px] text-amber-700 mt-1';
            hint.textContent = 'Chưa lấy được GPS — hệ thống sẽ dùng tọa độ hồ sơ đã lưu.';
          }
        }
      );
    }
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
