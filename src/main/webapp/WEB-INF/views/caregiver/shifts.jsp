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

  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Quản lý Ca làm việc &amp; Báo cáo sau ca</h1>
        <p class="text-sm text-slate-500">Danh sách các ca chăm sóc được phân công riêng cho bạn theo booking.</p>
      </div>
      <a href="${pageContext.request.contextPath}/caregiver/register-shifts"
         class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition inline-flex items-center gap-2 self-start sm:self-auto">
        <i class="fa-solid fa-calendar-plus"></i>
        <span>Đăng ký ca &amp; Quản lý số ca</span>
      </a>
    </div>

    <!-- Thông báo kết quả thao tác -->
    <c:if test="${param.started == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800">
        <i class="fa-solid fa-circle-check mr-2"></i>Check-in thành công! Ca làm việc đã bắt đầu.
      </div>
    </c:if>
    <c:if test="${param.cancelled == '1'}">
      <div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-ban mr-2"></i>Đã gửi yêu cầu hủy ca thành công.
      </div>
    </c:if>
    <c:if test="${not empty param.completed && param.completed != 'error'}">
      <div class="rounded-2xl bg-teal-50 border border-teal-200 px-4 py-3 text-sm font-medium text-teal-800">
        <i class="fa-solid fa-check-double mr-2"></i>Hoàn thành ca! Trạng thái tiếp theo: <strong>${param.completed}</strong>.
      </div>
    </c:if>
    <c:if test="${param.reported == '1'}">
      <div class="rounded-2xl bg-brand-50 border border-brand-200 px-4 py-3 text-sm font-medium text-brand-800">
        <i class="fa-solid fa-file-medical mr-2"></i>Đã nộp báo cáo sau ca (Post-Shift Status Report) thành công.
      </div>
    </c:if>
    <c:if test="${param.claimed == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800">
        <i class="fa-solid fa-circle-check mr-2"></i>Nhận ca đặt trước thành công! Ca đã được chuyển sang tab Ca được phân công.
      </div>
    </c:if>
    <c:if test="${param.claimError == 'conflict'}">
      <div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-triangle-exclamation mr-2"></i>Không thể nhận ca vì bị trùng hoặc quá gần thời gian (cần cách tối thiểu 60 phút) với ca khác của bạn.
      </div>
    </c:if>

    <!-- 3 Mini Tabs -->
    <div class="flex flex-wrap gap-2 bg-slate-200/70 p-1.5 rounded-2xl w-fit">
      <button type="button" onclick="switchShiftTab('assigned', this)" class="shift-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm">
        <i class="fa-solid fa-briefcase-medical mr-1.5"></i>Ca được phân công
      </button>
      <button type="button" onclick="switchShiftTab('open', this)" class="shift-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900">
        <i class="fa-regular fa-calendar-check mr-1.5"></i>Đặt trước chưa có Caregiver (${openFutureBookings.size()})
      </button>
      <button type="button" onclick="switchShiftTab('history', this)" class="shift-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900">
        <i class="fa-solid fa-clock-rotate-left mr-1.5"></i>Lịch sử
      </button>
    </div>

    <!-- Tab 1 & Tab 3: Danh sách ca được phân công / Lịch sử -->
    <div id="tab-assigned" class="shift-panel">
    <c:choose>
      <c:when test="${empty shifts}">
        <div class="bg-white rounded-3xl border border-slate-200 p-10 text-center shadow-sm">
          <i class="fa-regular fa-calendar-xmark text-4xl text-slate-300 mb-3"></i>
          <h2 class="text-lg font-bold text-slate-700">Chưa có ca làm việc nào được phân công</h2>
          <p class="text-sm text-slate-500 mt-1">Khi có khách hàng đặt lịch với bạn, thông tin ca làm việc sẽ hiển thị tại đây.</p>
        </div>
      </c:when>
      <c:otherwise>
        <div class="space-y-4">
          <c:forEach var="s" items="${shifts}">
            <div data-status="${s.bookingStatus}" class="shift-card bg-white rounded-3xl border border-slate-200 p-6 shadow-sm flex flex-col lg:flex-row lg:items-center justify-between gap-6 ${s.startTime.time > nowMillis ? 'opacity-75' : ''}">
              <!-- Cột trái: Thông tin ca -->
              <div class="space-y-3 flex-1">
                <!-- Hàng 1: Mã ca, Trạng thái ca, Thanh toán -->
                <div class="flex flex-wrap items-center gap-2">
                  <span class="px-3 py-1 rounded-full bg-slate-100 text-slate-800 text-xs font-extrabold tracking-wide">
                    #${s.bookingCode}
                  </span>

                  <c:choose>
                    <c:when test="${s.bookingStatus == 'CONFIRMED' || s.bookingStatus == 'CHECKIN_PENDING_OVERRIDE'}">
                      <span class="px-3 py-1 rounded-full bg-amber-100 text-amber-800 text-xs font-bold">
                        Chờ Check-in
                      </span>
                    </c:when>
                    <c:when test="${s.bookingStatus == 'IN_PROGRESS'}">
                      <span class="px-3 py-1 rounded-full bg-emerald-100 text-emerald-800 text-xs font-bold">
                        Đang thực hiện
                      </span>
                    </c:when>
                    <c:when test="${s.bookingStatus == 'WAIT_REPORT'}">
                      <span class="px-3 py-1 rounded-full bg-indigo-100 text-indigo-800 text-xs font-bold">
                        Chờ báo cáo sau ca
                      </span>
                    </c:when>
                    <c:when test="${s.bookingStatus == 'COMPLETED'}">
                      <span class="px-3 py-1 rounded-full bg-teal-100 text-teal-800 text-xs font-bold">
                        Đã hoàn thành
                      </span>
                    </c:when>
                    <c:when test="${s.bookingStatus == 'CANCELLED'}">
                      <span class="px-3 py-1 rounded-full bg-rose-100 text-rose-800 text-xs font-bold">
                        Đã hủy
                      </span>
                    </c:when>
                    <c:otherwise>
                      <span class="px-3 py-1 rounded-full bg-slate-100 text-slate-700 text-xs font-bold">
                        ${s.bookingStatus}
                      </span>
                    </c:otherwise>
                  </c:choose>

                  <c:choose>
                    <c:when test="${s.paymentStatus == 'PAID'}">
                      <span class="px-3 py-1 rounded-full bg-emerald-50 text-emerald-700 border border-emerald-200 text-xs font-semibold">
                        <i class="fa-solid fa-circle-check mr-1"></i>${s.paymentDisplay}
                      </span>
                    </c:when>
                    <c:otherwise>
                      <span class="px-3 py-1 rounded-full bg-orange-50 text-orange-700 border border-orange-200 text-xs font-semibold">
                        <i class="fa-regular fa-clock mr-1"></i>${s.paymentDisplay}
                      </span>
                    </c:otherwise>
                  </c:choose>
                </div>

                <!-- Hàng 2: Người cao tuổi & Dịch vụ -->
                <div>
                  <h2 class="text-lg font-extrabold text-slate-900">
                    ${s.recipientDisplay}
                    <span class="text-sm font-semibold text-brand-700 ml-2">&bull; ${s.serviceName}</span>
                  </h2>
                </div>

                <!-- Hàng 3: Khung giờ & Địa chỉ -->
                <div class="flex flex-wrap gap-x-6 gap-y-1 text-sm text-slate-600">
                  <div class="flex items-center gap-1.5">
                    <i class="fa-regular fa-clock text-brand-600"></i>
                    <span class="font-semibold">
                      <fmt:formatDate value="${s.startTime}" pattern="HH:mm dd/MM/yyyy"/>
                      &ndash;
                      <fmt:formatDate value="${s.endTime}" pattern="HH:mm"/>
                    </span>
                  </div>
                  <c:if test="${not empty s.pickupAddress}">
                    <div class="flex items-center gap-1.5">
                      <i class="fa-solid fa-location-dot text-rose-500"></i>
                      <span>${s.pickupAddress}</span>
                    </div>
                  </c:if>
                </div>

                <!-- Hàng 4: Bệnh nền & Ghi chú chăm sóc -->
                <div class="grid sm:grid-cols-2 gap-3 pt-1">
                  <div class="rounded-2xl bg-slate-50 border border-slate-200/80 px-3.5 py-2.5">
                    <div class="text-[11px] font-bold uppercase tracking-wider text-slate-400">Bệnh nền</div>
                    <div class="text-sm text-slate-800 font-medium mt-0.5">
                      <c:out value="${not empty s.chronicConditions ? s.chronicConditions : 'Không ghi nhận'}"/>
                    </div>
                  </div>
                  <div class="rounded-2xl bg-amber-50/60 border border-amber-200/70 px-3.5 py-2.5">
                    <div class="text-[11px] font-bold uppercase tracking-wider text-amber-700/80">Ghi chú chăm sóc</div>
                    <div class="text-sm text-slate-800 mt-0.5">
                      <c:out value="${not empty s.healthNotes ? s.healthNotes : 'Không có ghi chú thêm'}"/>
                    </div>
                  </div>
                </div>
              </div>

              <!-- Cột phải: Nút thao tác -->
              <div class="flex flex-col sm:flex-row lg:flex-col gap-2.5 lg:w-52 shrink-0 justify-end">
                <c:if test="${s.bookingStatus != 'CANCELLED' && s.bookingStatus != 'WAIT_REPORT' && s.bookingStatus != 'COMPLETED'}">
                  <a href="${pageContext.request.contextPath}/caregiver/health-profile?bookingId=${s.bookingId}"
                     class="w-full px-4 py-2.5 rounded-xl bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-200 text-sm font-bold transition flex items-center justify-center gap-2">
                    <i class="fa-solid fa-file-medical"></i> Xem hồ sơ bệnh án
                  </a>
                </c:if>
                <c:choose>
                  <c:when test="${s.bookingStatus == 'CONFIRMED' || s.bookingStatus == 'CHECKIN_PENDING_OVERRIDE'}">
                    <form action="${pageContext.request.contextPath}/caregiver/shift" method="POST">
                      <input type="hidden" name="bookingId" value="${s.bookingId}" />
                      <button type="submit" name="action" value="start"
                              class="w-full px-4 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-bold shadow-sm transition flex items-center justify-center gap-2">
                        <i class="fa-solid fa-play"></i> Check-in Bắt đầu ca
                      </button>
                    </form>
                    <form action="${pageContext.request.contextPath}/caregiver/shift" method="POST"
                          onsubmit="return confirm('Bạn chắc chắn muốn yêu cầu hủy ca #${s.bookingCode}?');">
                      <input type="hidden" name="bookingId" value="${s.bookingId}" />
                      <button type="submit" name="action" value="cancel"
                              class="w-full px-4 py-2.5 rounded-xl bg-white hover:bg-rose-50 text-rose-600 border border-rose-500 text-sm font-bold transition flex items-center justify-center gap-2">
                        <i class="fa-solid fa-xmark"></i> Yêu cầu hủy ca
                      </button>
                    </form>
                  </c:when>

                  <c:when test="${s.bookingStatus == 'IN_PROGRESS'}">
                    <form action="${pageContext.request.contextPath}/caregiver/shift" method="POST">
                      <input type="hidden" name="bookingId" value="${s.bookingId}" />
                      <button type="submit" name="action" value="complete"
                              class="w-full px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition flex items-center justify-center gap-2">
                        <i class="fa-solid fa-flag-checkered"></i> Hoàn thành ca
                      </button>
                    </form>
                  </c:when>

                  <c:when test="${s.bookingStatus == 'WAIT_REPORT'}">
                    <button type="button"
                            onclick="openReportModal('${s.bookingId}', '${s.bookingCode}')"
                            class="w-full px-4 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-bold shadow-sm transition flex items-center justify-center gap-2">
                      <i class="fa-solid fa-file-medical"></i> Nộp báo cáo sau ca
                    </button>
                  </c:when>
                </c:choose>
              </div>
            </div>
          </c:forEach>
        </div>
      </c:otherwise>
    </c:choose>
    </div>

    <!-- Tab 2: Đặt trước chưa có Caregiver -->
    <div id="tab-open" class="hidden space-y-4">
      <c:choose>
        <c:when test="${empty openFutureBookings}">
          <div class="bg-white rounded-3xl border border-slate-200 p-10 text-center shadow-sm">
            <i class="fa-regular fa-calendar text-4xl text-slate-300 mb-3"></i>
            <h2 class="text-lg font-bold text-slate-700">Hiện không có booking đặt trước nào đang chờ</h2>
            <p class="text-sm text-slate-500 mt-1">Các lịch đặt trước chưa có Caregiver nhận sẽ hiển thị tại đây.</p>
          </div>
        </c:when>
        <c:otherwise>
          <c:forEach var="ob" items="${openFutureBookings}">
            <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm flex flex-col lg:flex-row lg:items-center justify-between gap-6">
              <div class="space-y-2 flex-1">
                <div class="flex flex-wrap items-center gap-2">
                  <span class="px-3 py-1 rounded-full bg-slate-100 text-slate-800 text-xs font-extrabold">#${ob.bookingCode}</span>
                  <span class="px-3 py-1 rounded-full bg-sky-100 text-sky-800 text-xs font-bold">Đặt trước - Chờ nhận</span>
                </div>
                <h3 class="text-lg font-bold text-slate-900">${ob.serviceName}</h3>
                <div class="text-sm text-slate-600 flex flex-wrap gap-x-5 gap-y-1">
                  <span><i class="fa-regular fa-clock mr-1 text-slate-400"></i> ${ob.startTime} - ${ob.endTime}</span>
                  <span><i class="fa-solid fa-location-dot mr-1 text-slate-400"></i> ${ob.pickupAddress}</span>
                  <span><i class="fa-solid fa-user mr-1 text-slate-400"></i> ${ob.recipientName}</span>
                </div>
              </div>
              <form action="${pageContext.request.contextPath}/caregiver/shift" method="POST">
                <input type="hidden" name="action" value="claim" />
                <input type="hidden" name="bookingId" value="${ob.bookingId}" />
                <button type="submit" class="px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition">
                  <i class="fa-solid fa-hand-holding-medical mr-1.5"></i> Nhận ca
                </button>
              </form>
            </div>
          </c:forEach>
        </c:otherwise>
      </c:choose>
    </div>
  </main>

  <!-- Modal Nộp Post-Shift Status Report -->
  <div id="reportModal" class="fixed inset-0 z-50 hidden items-center justify-center bg-slate-900/50 p-4">
    <div class="bg-white rounded-3xl max-w-2xl w-full p-6 shadow-2xl space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h2 class="text-lg font-extrabold text-slate-900">
          Nộp Báo cáo sau ca <span id="reportBookingCode" class="text-brand-600"></span>
        </h2>
        <button type="button" onclick="closeReportModal()" class="text-slate-400 hover:text-slate-600 text-xl">&times;</button>
      </div>

      <form action="${pageContext.request.contextPath}/caregiver/shift" method="POST" class="space-y-4">
        <input type="hidden" name="action" value="submit_report" />
        <input type="hidden" name="bookingId" id="reportBookingId" />

        <div class="grid sm:grid-cols-4 gap-3">
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Huyết áp tâm thu</label>
            <input type="number" name="systolicBp" placeholder="120" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Huyết áp tâm trương</label>
            <input type="number" name="diastolicBp" placeholder="80" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Nhịp tim (bpm)</label>
            <input type="number" name="heartRate" placeholder="75" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Nhiệt độ (°C)</label>
            <input type="number" step="0.1" name="temperature" placeholder="36.6" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Sự cố nhỏ (nếu có)</label>
          <input type="text" name="minorIncidents" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Tóm tắt tình trạng sức khỏe</label>
          <textarea name="healthSummary" rows="3" required class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"></textarea>
        </div>

        <label class="inline-flex items-center gap-2 text-sm text-slate-700">
          <input type="checkbox" name="hasAbnormalTrend" value="true" class="rounded border-slate-300 text-rose-600" />
          Có dấu hiệu bất thường cần lưu ý
        </label>

        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeReportModal()" class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 text-sm font-semibold">
            Đóng
          </button>
          <button type="submit" class="px-6 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold">
            Nộp báo cáo
          </button>
        </div>
      </form>
    </div>
  </div>

  <script>
    function openReportModal(bookingId, bookingCode) {
      document.getElementById('reportBookingId').value = bookingId;
      document.getElementById('reportBookingCode').textContent = '#' + bookingCode;
      const modal = document.getElementById('reportModal');
      modal.classList.remove('hidden');
      modal.classList.add('flex');
    }
    function closeReportModal() {
      const modal = document.getElementById('reportModal');
      modal.classList.add('hidden');
      modal.classList.remove('flex');
    }

    function switchShiftTab(tab, btn) {
      document.querySelectorAll('.shift-tab').forEach(b => {
        b.className = 'shift-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900';
      });
      btn.className = 'shift-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm';

      const assignedPanel = document.getElementById('tab-assigned');
      const openPanel = document.getElementById('tab-open');
      if (tab === 'open') {
        assignedPanel.classList.add('hidden');
        openPanel.classList.remove('hidden');
      } else {
        openPanel.classList.add('hidden');
        assignedPanel.classList.remove('hidden');
        document.querySelectorAll('.shift-card').forEach(card => {
          const s = card.dataset.status;
          const isHist = (s === 'COMPLETED' || s === 'CANCELLED');
          card.style.display = (tab === 'history' ? isHist : !isHist) ? '' : 'none';
        });
      }
    }
    document.addEventListener('DOMContentLoaded', () => {
      const firstBtn = document.querySelector('.shift-tab');
      if (firstBtn) switchShiftTab('assigned', firstBtn);
    });
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
