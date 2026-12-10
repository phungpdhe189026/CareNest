<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8 space-y-6">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Đặt dịch vụ chăm sóc</h1>
      <p class="text-sm text-slate-500">Chọn <strong>Đặt ngay</strong> để quét Điều dưỡng đang rảnh quanh bạn hoặc <strong>Đặt trước</strong> để đăng lịch lên Chợ đơn.</p>
    </div>

    <c:if test="${not empty error}">
      <div class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700 font-medium">
        <i class="fa-solid fa-circle-exclamation mr-1.5"></i> ${error}
      </div>
    </c:if>
    <c:if test="${param.cancelled == '1'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium">
        Đã hủy yêu cầu đặt lịch.
      </div>
    </c:if>
    <c:if test="${param.confirmed == '1' || param.payment == 'success'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đặt lịch thành công!
      </div>
    </c:if>
    <c:if test="${param.payment == 'failed'}">
      <div class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700 font-medium">
        Thanh toán VNPAY thất bại. Vui lòng thử lại hoặc chọn Thanh toán sau.
      </div>
    </c:if>

    <form action="${pageContext.request.contextPath}/customer/booking" method="POST"
          class="bg-white rounded-3xl border border-slate-200 p-6 sm:p-8 shadow-sm space-y-6">
      <input type="hidden" name="action" value="create" />

      <div>
        <label class="block text-sm font-semibold text-slate-700 mb-2">Hình thức đặt dịch vụ</label>
        <div class="grid sm:grid-cols-2 gap-3">
          <label class="flex items-start gap-3 p-4 rounded-2xl border-2 border-brand-500 bg-brand-50/40 cursor-pointer transition" id="cardModeInstant">
            <input type="radio" name="bookingMode" value="INSTANT" checked onchange="toggleBookingMode()" class="mt-1 text-brand-600 focus:ring-brand-500" />
            <div>
              <div class="text-sm font-extrabold text-slate-900">
                <i class="fa-solid fa-bolt text-amber-500 mr-1"></i> Đặt ngay (Quét tìm tức thì)
              </div>
              <div class="text-xs text-slate-600 mt-0.5">Hệ thống quét Điều dưỡng đang Online, gần nhất và không kẹt ca ngay lập tức.</div>
            </div>
          </label>
          <label class="flex items-start gap-3 p-4 rounded-2xl border border-slate-200 cursor-pointer hover:border-brand-400 transition" id="cardModeScheduled">
            <input type="radio" name="bookingMode" value="SCHEDULED" onchange="toggleBookingMode()" class="mt-1 text-brand-600 focus:ring-brand-500" />
            <div>
              <div class="text-sm font-extrabold text-slate-900">
                <i class="fa-regular fa-calendar-check text-brand-600 mr-1"></i> Đặt trước (Theo lịch hẹn)
              </div>
              <div class="text-xs text-slate-600 mt-0.5">Đăng lịch lên Chợ đơn để Điều dưỡng chủ động nhận; đến giờ chưa có người nhận sẽ tự động quét.</div>
            </div>
          </label>
        </div>
      </div>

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
        <c:choose>
          <c:when test="${currentUser.role == 'FAMILY'}">
            <div>
              <label class="block text-sm font-semibold text-slate-700 mb-1.5">Người được chăm sóc</label>
              <select name="recipientId" required class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
                <option value="">-- Chọn hồ sơ người cao tuổi --</option>
                <c:forEach var="r" items="${recipients}">
                  <option value="${r.recipientId}">${r.fullName} - ${r.address}</option>
                </c:forEach>
              </select>
            </div>
          </c:when>
          <c:otherwise>
            <div>
              <label class="block text-sm font-semibold text-slate-700 mb-1.5">Địa chỉ chăm sóc</label>
              <input type="text" name="pickupAddress" required
                     value="${selfRecipient != null ? selfRecipient.address : ''}"
                     placeholder="Nhập địa chỉ chăm sóc..."
                     class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
            </div>
          </c:otherwise>
        </c:choose>

        <div>
          <label class="block text-sm font-semibold text-slate-700 mb-1.5">Danh mục</label>
          <select id="categoryFilter" onchange="filterServices()"
                  class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
            <option value="">-- Tất cả danh mục --</option>
            <c:forEach var="cat" items="${categories}">
              <option value="${cat}">${cat}</option>
            </c:forEach>
          </select>
        </div>

        <div>
          <label class="block text-sm font-semibold text-slate-700 mb-1.5">Gói dịch vụ chăm sóc</label>
          <select id="serviceSelect" name="serviceId" required onchange="updateBookingSummary()"
                  class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
            <option value="">-- Chọn dịch vụ --</option>
            <c:forEach var="s" items="${services}">
              <option value="${s.serviceId}" data-type="${s.serviceType}" data-price="${s.basePrice}" data-duration="${s.durationHours}">
                ${s.serviceName} (${s.durationHours} giờ - ${s.basePrice} VNĐ)
              </option>
            </c:forEach>
          </select>
        </div>

        <div id="scheduledTimeWrapper" class="hidden">
          <label class="block text-sm font-semibold text-slate-700 mb-1.5">Thời gian bắt đầu (Đặt trước)</label>
          <div class="grid grid-cols-2 gap-2.5">
            <input type="date" id="startDateInput" onchange="updateHourOptions(); syncStartTime();"
                   class="w-full rounded-xl border border-slate-300 px-3 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
            <select id="startHourInput" onchange="syncStartTime()"
                    class="w-full rounded-xl border border-slate-300 px-3 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
              <option value="">-- Chọn giờ --</option>
            </select>
          </div>
          <input type="hidden" id="startTimeHidden" name="startTime" />
        </div>

        <div id="instantTimeHint" class="rounded-2xl bg-amber-50/70 border border-amber-200 px-4 py-3 text-xs text-amber-900 flex items-center gap-2.5">
          <i class="fa-solid fa-radar text-amber-600 text-base"></i>
          <span>Thời gian bắt đầu: <strong>Ngay lúc này</strong> — Quét trong vòng 10 phút với các Điều dưỡng đang Online quanh điểm hẹn.</span>
        </div>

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
    (function initStartDateTime() {
      const dateInput = document.getElementById('startDateInput');
      if (!dateInput) return;
      const now = new Date();
      const yyyy = now.getFullYear();
      const mm = String(now.getMonth() + 1).padStart(2, '0');
      const dd = String(now.getDate()).padStart(2, '0');
      const todayStr = yyyy + '-' + mm + '-' + dd;
      dateInput.min = todayStr;
      dateInput.value = todayStr;
      updateHourOptions();
      toggleBookingMode();
    })();

    function toggleBookingMode() {
      const modeInput = document.querySelector('input[name="bookingMode"]:checked');
      const isInstant = !modeInput || modeInput.value === 'INSTANT';
      const schedWrap = document.getElementById('scheduledTimeWrapper');
      const instantHint = document.getElementById('instantTimeHint');
      const dateInput = document.getElementById('startDateInput');
      const hourSelect = document.getElementById('startHourInput');
      const cardInst = document.getElementById('cardModeInstant');
      const cardSched = document.getElementById('cardModeScheduled');

      if (isInstant) {
        schedWrap.classList.add('hidden');
        instantHint.classList.remove('hidden');
        dateInput.required = false;
        hourSelect.required = false;
        cardInst.className = 'flex items-start gap-3 p-4 rounded-2xl border-2 border-brand-500 bg-brand-50/40 cursor-pointer transition';
        cardSched.className = 'flex items-start gap-3 p-4 rounded-2xl border border-slate-200 cursor-pointer hover:border-brand-400 transition';
      } else {
        schedWrap.classList.remove('hidden');
        instantHint.classList.add('hidden');
        dateInput.required = true;
        hourSelect.required = true;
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
        opt.textContent = hh + ':00';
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
      const hourVal = document.getElementById('startHourInput').value;
      document.getElementById('startTimeHidden').value = (dateVal && hourVal) ? (dateVal + 'T' + hourVal + ':00') : '';
    }

    function updateBookingSummary() {
      const select = document.getElementById('serviceSelect');
      const opt = select.options[select.selectedIndex];
      const totalEl = document.getElementById('summaryTotalAmount');
      const durEl = document.getElementById('summaryDuration');
      if (!opt || !opt.value) {
        totalEl.textContent = '0 VNĐ';
        durEl.textContent = 'Vui lòng chọn gói dịch vụ';
        return;
      }
      const catSelect = document.getElementById('categoryFilter');
      if (catSelect && opt.dataset.type && catSelect.value !== opt.dataset.type) {
        catSelect.value = opt.dataset.type;
        document.querySelectorAll('#serviceSelect option[data-type]').forEach(o => {
          o.style.display = (o.dataset.type === opt.dataset.type) ? '' : 'none';
        });
      }
      const price = Number(opt.dataset.price || 0);
      const duration = opt.dataset.duration || '0';
      totalEl.textContent = price.toLocaleString('vi-VN') + ' VNĐ';
      durEl.textContent = 'Thời lượng ca: ' + duration + ' giờ';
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
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
