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

  <main class="flex-1 w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
    <!-- Header -->
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Quản lý nhân viên đang trong ca làm việc (Online)</h1>
        <p class="text-sm text-slate-500">
          Theo dõi trực tiếp các điều dưỡng đang thực hiện ca chăm sóc, thời gian Check-in, khách hàng và trạng thái hoạt động.
        </p>
      </div>
      <div class="flex items-center gap-2.5">
        <span class="inline-flex items-center gap-2 px-4 py-2 rounded-2xl bg-emerald-50 border border-emerald-200 text-sm font-bold text-emerald-800 shadow-sm">
          <span class="w-2.5 h-2.5 rounded-full bg-emerald-500 animate-pulse"></span>
          <span>Đang trong ca: <strong>${kpis.onlineCount}</strong> nhân viên</span>
        </span>
        <a href="${pageContext.request.contextPath}/manager/shifts?status=${status}"
           class="px-3.5 py-2 rounded-2xl bg-white hover:bg-slate-100 border border-slate-200 text-sm font-semibold text-slate-700 shadow-sm transition inline-flex items-center gap-1.5">
          <i class="fa-solid fa-rotate-right text-brand-600"></i>
          <span>Làm mới</span>
        </a>
      </div>
    </div>

    <!-- Thông báo -->
    <c:if test="${param.toggled == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-brand-50 border border-brand-200 px-4 py-3 text-sm text-brand-800 font-medium flex items-center gap-2">
        <i class="fa-solid fa-sliders"></i>
        <span>Đã cập nhật trạng thái sẵn sàng nhận ca của nhân viên.</span>
      </div>
    </c:if>
    <c:if test="${not empty param.error}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700 font-medium flex items-center gap-2">
        <i class="fa-solid fa-circle-exclamation"></i>
        <span><c:choose>
          <c:when test="${param.error == 'invalid_input'}">Dữ liệu hoặc mã nhân viên không hợp lệ.</c:when>
          <c:otherwise>Thao tác không thành công. Vui lòng thử lại.</c:otherwise>
        </c:choose></span>
      </div>
    </c:if>

    <!-- KPI Cards -->
    <div class="grid sm:grid-cols-2 lg:grid-cols-5 gap-4">
      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-semibold text-slate-500">Đang trong ca (Online)</div>
          <span class="w-8 h-8 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-signal"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-emerald-600 mt-2">${kpis.onlineCount} ca</div>
      </div>

      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-semibold text-slate-500">Chờ Check-in hôm nay</div>
          <span class="w-8 h-8 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center text-sm">
            <i class="fa-regular fa-clock"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-amber-600 mt-2">${kpis.upcomingCount} ca</div>
      </div>

      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-semibold text-slate-500">Chờ báo cáo sau ca</div>
          <span class="w-8 h-8 rounded-xl bg-indigo-50 text-indigo-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-file-medical"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-indigo-600 mt-2">${kpis.waitReportCount} ca</div>
      </div>

      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-semibold text-slate-500">Điều dưỡng sẵn sàng</div>
          <span class="w-8 h-8 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-user-nurse"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-slate-900 mt-2">
          ${kpis.availableCaregivers} <span class="text-sm font-semibold text-slate-400">/ ${kpis.totalCaregivers} người</span>
        </div>
      </div>

      <div class="bg-white rounded-2xl border border-emerald-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-semibold text-slate-500">Đang bật nhận đơn</div>
          <span class="w-8 h-8 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-tower-broadcast"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-emerald-700 mt-2">
          ${kpis.onlineReadyCaregivers} <span class="text-sm font-semibold text-slate-400">/ ${kpis.totalCaregivers} người</span>
        </div>
      </div>
    </div>

    <!-- Thanh tìm kiếm & Bộ lọc -->
    <form id="liveShiftFilterForm" action="${pageContext.request.contextPath}/manager/shifts" method="GET"
          class="bg-white rounded-3xl border border-slate-200 p-5 shadow-sm space-y-4">
      <input type="hidden" name="page" id="pageInput" value="1" />
      <!-- Quick Status Tabs -->
      <div class="flex flex-wrap items-center gap-2 border-b border-slate-100 pb-4">
        <span class="text-xs font-bold uppercase tracking-wider text-slate-400 mr-1">Trạng thái nhanh:</span>
        <a href="${pageContext.request.contextPath}/manager/shifts?status=IN_PROGRESS&q=${q}&serviceType=${serviceType}&availability=${availability}&date=${date}&sort=${sort}"
           class="px-3.5 py-1.5 rounded-xl text-xs font-bold border transition ${status == 'IN_PROGRESS' ? 'bg-emerald-600 text-white border-emerald-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-emerald-50 hover:text-emerald-700'}">
          <i class="fa-solid fa-circle-dot mr-1"></i> Đang trong ca (Online)
        </a>
        <a href="${pageContext.request.contextPath}/manager/shifts?status=UPCOMING&q=${q}&serviceType=${serviceType}&availability=${availability}&date=${date}&sort=${sort}"
           class="px-3.5 py-1.5 rounded-xl text-xs font-bold border transition ${status == 'UPCOMING' ? 'bg-amber-500 text-white border-amber-500 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-amber-50 hover:text-amber-700'}">
          Chờ Check-in
        </a>
        <a href="${pageContext.request.contextPath}/manager/shifts?status=WAIT_REPORT&q=${q}&serviceType=${serviceType}&availability=${availability}&date=${date}&sort=${sort}"
           class="px-3.5 py-1.5 rounded-xl text-xs font-bold border transition ${status == 'WAIT_REPORT' ? 'bg-indigo-600 text-white border-indigo-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-indigo-50 hover:text-indigo-700'}">
          Chờ báo cáo
        </a>
        <a href="${pageContext.request.contextPath}/manager/shifts?status=COMPLETED&q=${q}&serviceType=${serviceType}&availability=${availability}&date=${date}&sort=${sort}"
           class="px-3.5 py-1.5 rounded-xl text-xs font-bold border transition ${status == 'COMPLETED' ? 'bg-teal-600 text-white border-teal-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-teal-50 hover:text-teal-700'}">
          Đã hoàn thành
        </a>
        <a href="${pageContext.request.contextPath}/manager/shifts?status=ALL&q=${q}&serviceType=${serviceType}&availability=${availability}&date=${date}&sort=${sort}"
           class="px-3.5 py-1.5 rounded-xl text-xs font-bold border transition ${status == 'ALL' ? 'bg-slate-800 text-white border-slate-800 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-slate-100'}">
          Tất cả
        </a>
      </div>

      <!-- Detailed Search & Filters -->
      <div class="grid sm:grid-cols-2 lg:grid-cols-6 gap-3 items-end">
        <div class="lg:col-span-2">
          <label class="block text-xs font-semibold text-slate-600 mb-1">Tìm kiếm</label>
          <div class="relative">
            <i class="fa-solid fa-magnifying-glass text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 text-xs"></i>
            <input type="text" name="q" value="${q}"
                   placeholder="Tên nhân viên, SĐT, mã ca, khách hàng, địa chỉ..."
                   class="w-full rounded-xl border border-slate-300 pl-9 pr-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Trạng thái ca</label>
          <select name="status" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
            <option value="IN_PROGRESS" ${status == 'IN_PROGRESS' ? 'selected' : ''}>Đang trong ca (Online)</option>
            <option value="UPCOMING" ${status == 'UPCOMING' ? 'selected' : ''}>Chờ Check-in</option>
            <option value="WAIT_REPORT" ${status == 'WAIT_REPORT' ? 'selected' : ''}>Chờ báo cáo sau ca</option>
            <option value="COMPLETED" ${status == 'COMPLETED' ? 'selected' : ''}>Đã hoàn thành</option>
            <option value="ALL" ${status == 'ALL' ? 'selected' : ''}>Tất cả trạng thái</option>
          </select>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Loại dịch vụ</label>
          <select name="serviceType" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
            <option value="ALL" ${serviceType == 'ALL' ? 'selected' : ''}>Tất cả dịch vụ</option>
            <c:forEach var="st" items="${serviceTypes}">
              <option value="${st}" ${serviceType == st ? 'selected' : ''}>${st}</option>
            </c:forEach>
          </select>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Trạng thái nhận ca</label>
          <select name="availability" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
            <option value="ALL" ${availability == 'ALL' ? 'selected' : ''}>Tất cả</option>
            <option value="AVAILABLE" ${availability == 'AVAILABLE' ? 'selected' : ''}>Đang sẵn sàng</option>
            <option value="UNAVAILABLE" ${availability == 'UNAVAILABLE' ? 'selected' : ''}>Tạm nghỉ</option>
          </select>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Ngày làm việc</label>
          <input type="date" name="date" value="${date}"
                 class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
        </div>
      </div>

      <div class="flex flex-wrap items-center justify-between gap-3 pt-1">
        <div class="flex items-center gap-2">
          <label class="text-xs font-semibold text-slate-600">Sắp xếp:</label>
          <select name="sort" class="rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700">
            <option value="checkin_desc" ${sort == 'checkin_desc' ? 'selected' : ''}>Check-in / Mới nhất</option>
            <option value="start_asc" ${sort == 'start_asc' ? 'selected' : ''}>Giờ bắt đầu (Sớm nhất)</option>
            <option value="name_asc" ${sort == 'name_asc' ? 'selected' : ''}>Tên nhân viên (A–Z)</option>
            <option value="rating_desc" ${sort == 'rating_desc' ? 'selected' : ''}>Đánh giá cao nhất</option>
          </select>
        </div>

        <div class="flex items-center gap-2">
          <a href="${pageContext.request.contextPath}/manager/shifts"
             class="px-4 py-2 rounded-xl border border-slate-300 hover:bg-slate-100 text-xs font-semibold text-slate-700 transition">
            Đặt lại
          </a>
          <button type="submit"
                  class="px-5 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold shadow-sm transition inline-flex items-center gap-1.5">
            <i class="fa-solid fa-filter"></i>
            <span>Tìm kiếm &amp; Lọc</span>
          </button>
        </div>
      </div>
    </form>

    <!-- Danh sách nhân viên đang trong ca / kết quả lọc -->
    <div class="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
      <div class="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
        <h2 class="text-base font-bold text-slate-900">Danh sách nhân viên theo ca làm việc</h2>
        <span class="text-xs font-semibold text-slate-500">
          Hiển thị <strong class="text-slate-800">${startItem}&ndash;${endItem}</strong> / <strong class="text-slate-800">${totalRows}</strong> bản ghi (20 bản ghi/trang)
        </span>
      </div>

      <c:choose>
        <c:when test="${empty shifts}">
          <div class="p-12 text-center text-slate-500">
            <i class="fa-solid fa-user-clock text-4xl text-slate-300 mb-3"></i>
            <p class="text-sm font-bold text-slate-700">Không có nhân viên nào phù hợp với bộ lọc hiện tại</p>
            <p class="text-xs text-slate-500 mt-1">Thử chuyển sang tab "Tất cả" hoặc xóa bộ lọc ngày/từ khóa để xem thêm.</p>
          </div>
        </c:when>
        <c:otherwise>
          <div class="overflow-x-auto">
            <table class="w-full text-sm text-left">
              <thead class="bg-slate-50 text-xs font-bold uppercase text-slate-500 border-b border-slate-200">
                <tr>
                  <th class="px-6 py-3.5">Nhân viên (Caregiver)</th>
                  <th class="px-6 py-3.5">Mã ca &amp; Dịch vụ</th>
                  <th class="px-6 py-3.5">Người cao tuổi &amp; Địa điểm</th>
                  <th class="px-6 py-3.5">Lịch hẹn &amp; Thực tế EVV</th>
                  <th class="px-6 py-3.5">Trạng thái ca</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <c:forEach var="s" items="${shifts}">
                  <tr class="transition ${s.alertTone == 'DANGER' ? 'bg-rose-50/40 hover:bg-rose-50/75' : (s.alertTone == 'WARN' ? 'bg-amber-50/40 hover:bg-amber-50/75' : 'hover:bg-slate-50/70')}">
                    <td class="px-6 py-4">
                      <div class="font-bold text-slate-900"><c:out value="${s.caregiverName}" /></div>
                      <div class="text-xs text-slate-500 mt-0.5">
                        <c:out value="${s.caregiverPhone}" /> &bull;
                        <i class="fa-solid fa-star text-amber-400"></i> ${s.ratingAvg} &bull;
                        ${s.experienceYears} năm KN
                      </div>
                    </td>

                    <td class="px-6 py-4">
                      <div class="inline-flex items-center gap-1.5">
                        <span class="px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-800 text-xs font-extrabold">#${s.bookingCode}</span>
                        <span class="px-2 py-0.5 rounded-md bg-brand-50 text-brand-700 text-[11px] font-bold">${s.serviceType}</span>
                      </div>
                      <div class="text-xs font-semibold text-slate-700 mt-1"><c:out value="${s.serviceName}" /></div>
                    </td>

                    <td class="px-6 py-4">
                      <div class="font-semibold text-slate-900"><c:out value="${s.recipientName}" /></div>
                      <div class="text-xs text-slate-500 mt-0.5 max-w-xs truncate" title="${s.pickupAddress}">
                        <i class="fa-solid fa-location-dot text-rose-500 mr-1"></i>
                        <c:out value="${s.pickupAddress}" />
                      </div>
                    </td>

                    <td class="px-6 py-4 whitespace-nowrap">
                      <div class="text-xs font-semibold text-slate-800">
                        <span class="text-slate-500 font-normal">Dự kiến:</span>
                        <fmt:formatDate value="${s.startTime}" pattern="dd/MM/yyyy  HH:mm" />
                        &ndash;
                        <fmt:formatDate value="${s.endTime}" pattern="HH:mm" />
                      </div>
                      <c:if test="${not empty s.checkinTime}">
                        <div class="text-[11px] text-emerald-700 font-semibold mt-1">
                          <i class="fa-solid fa-right-to-bracket mr-1"></i>
                          In: <fmt:formatDate value="${s.checkinTime}" pattern="HH:mm dd/MM" />
                          <c:choose>
                            <c:when test="${not empty s.checkoutTime}">
                              &ndash; Out: <fmt:formatDate value="${s.checkoutTime}" pattern="HH:mm dd/MM" />
                              <c:if test="${not empty s.actualDurationDisplay}">(${s.actualDurationDisplay})</c:if>
                            </c:when>
                            <c:otherwise>
                              (đang làm)
                            </c:otherwise>
                          </c:choose>
                        </div>
                        <div class="text-[11px] text-slate-500 mt-0.5 flex flex-wrap items-center gap-1.5">
                          <c:if test="${not empty s.checkinMethodDisplay}"><span><c:out value="${s.checkinMethodDisplay}" /></span></c:if>
                          <c:if test="${s.earlyCheckedInMinutes > 30}">
                            <span class="px-1.5 py-0.5 rounded bg-sky-100 text-sky-800 font-bold">Sớm ${s.earlyCheckedInMinutes}p</span>
                          </c:if>
                        </div>
                      </c:if>
                    </td>

                    <td class="px-6 py-4 whitespace-nowrap">
                      <c:choose>
                        <c:when test="${s.bookingStatus == 'IN_PROGRESS'}">
                          <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-emerald-100 text-emerald-800 text-xs font-bold">
                            <span class="w-2 h-2 rounded-full bg-emerald-500 animate-pulse"></span>
                            Đang trong ca (Online)
                          </span>
                        </c:when>
                        <c:when test="${s.bookingStatus == 'CONFIRMED' || s.bookingStatus == 'CHECKIN_PENDING_OVERRIDE'}">
                          <span class="px-3 py-1 rounded-full bg-amber-100 text-amber-800 text-xs font-bold">Chờ Check-in</span>
                        </c:when>
                        <c:when test="${s.bookingStatus == 'WAIT_REPORT'}">
                          <span class="px-3 py-1 rounded-full bg-indigo-100 text-indigo-800 text-xs font-bold">Chờ báo cáo</span>
                        </c:when>
                        <c:when test="${s.bookingStatus == 'COMPLETED'}">
                          <span class="px-3 py-1 rounded-full bg-teal-100 text-teal-800 text-xs font-bold">Hoàn thành</span>
                        </c:when>
                        <c:otherwise>
                          <span class="px-3 py-1 rounded-full bg-slate-100 text-slate-700 text-xs font-bold">${s.bookingStatus}</span>
                        </c:otherwise>
                      </c:choose>
                      <c:if test="${not empty s.alertLabel}">
                        <div class="mt-1.5">
                          <span class="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-extrabold ${s.alertTone == 'DANGER' ? 'bg-rose-600 text-white shadow-xs' : 'bg-amber-100 text-amber-900 border border-amber-300'}">
                            <i class="fa-solid ${s.alertTone == 'DANGER' ? 'fa-triangle-exclamation' : 'fa-stopwatch'}"></i>
                            <c:out value="${s.alertLabel}" />
                          </span>
                        </div>
                      </c:if>
                    </td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
          </div>
          <c:if test="${totalPages > 1}">
            <div class="px-6 py-4 border-t border-slate-100 flex flex-wrap items-center justify-between gap-3">
              <div class="text-xs text-slate-500">
                Hiển thị <strong>${startItem}&ndash;${endItem}</strong> / <strong>${totalRows}</strong> bản ghi &bull; Trang <strong>${page}</strong>/${totalPages}
              </div>
              <div class="flex flex-wrap items-center gap-1.5">
                <c:if test="${page > 1}">
                  <button type="button" onclick="goToPage(${page - 1})"
                          class="px-3 py-1.5 rounded-xl border border-slate-300 hover:bg-slate-100 text-xs font-bold text-slate-700">&laquo; Trước</button>
                </c:if>
                <c:forEach var="p" begin="1" end="${totalPages}">
                  <c:if test="${p == 1 || p == totalPages || (p >= page - 2 && p <= page + 2)}">
                    <button type="button" onclick="goToPage(${p})"
                            class="px-3 py-1.5 rounded-xl border text-xs font-bold transition ${p == page ? 'bg-brand-600 text-white border-brand-600' : 'border-slate-200 text-slate-700 hover:bg-slate-100'}">${p}</button>
                  </c:if>
                </c:forEach>
                <c:if test="${page < totalPages}">
                  <button type="button" onclick="goToPage(${page + 1})"
                          class="px-3 py-1.5 rounded-xl border border-slate-300 hover:bg-slate-100 text-xs font-bold text-slate-700">Sau &raquo;</button>
                </c:if>
              </div>
            </div>
          </c:if>
        </c:otherwise>
      </c:choose>
    </div>
  </main>

  <script>
    function goToPage(p) {
      document.getElementById('pageInput').value = p;
      document.getElementById('liveShiftFilterForm').submit();
    }
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
