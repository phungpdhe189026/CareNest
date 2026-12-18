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
        <h1 class="text-2xl font-extrabold text-slate-900">Điều phối &amp; Gán ca Thủ công</h1>
        <p class="text-sm text-slate-500">
          Kiểm soát tiến độ dịch vụ (trễ giờ, sắp vào ca), gán điều dưỡng cho đơn chờ và khôi phục/đổi người khi Caregiver báo sự cố.
        </p>
      </div>
      <a href="${pageContext.request.contextPath}/staff/dispatch?tab=${tab}"
         class="px-4 py-2 rounded-2xl bg-white hover:bg-slate-100 border border-slate-200 text-xs font-bold text-slate-700 shadow-sm transition inline-flex items-center gap-1.5">
        <i class="fa-solid fa-rotate-right text-brand-600"></i>
        <span>Làm mới danh sách</span>
      </a>
    </div>

    <!-- Thông báo thao tác -->
    <c:if test="${param.assigned == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800 flex items-center gap-2">
        <i class="fa-solid fa-circle-check"></i>
        <span>Đã điều phối / thay thế điều dưỡng thành công và gửi thông báo tới các bên liên quan!</span>
      </div>
    </c:if>
    <c:if test="${param.unassigned == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm font-medium text-amber-800 flex items-center gap-2">
        <i class="fa-solid fa-rotate-left"></i>
        <span>Đã thu hồi phân công ca và đưa đơn Đặt trước quay lại chợ đơn chờ nhận!</span>
      </div>
    </c:if>
    <c:if test="${param.cancelled == '1'}">
      <div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800 flex items-center gap-2">
        <i class="fa-solid fa-ban"></i>
        <span>Đã hủy đơn Đặt ngay do sự cố và gửi thông báo tới các bên liên quan!</span>
      </div>
    </c:if>
    <c:if test="${param.closed == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800 flex items-center gap-2">
        <i class="fa-solid fa-circle-check"></i>
        <span>Đã đóng ca quá hạn thành công và gửi thông báo tới khách hàng &amp; điều dưỡng!</span>
      </div>
    </c:if>
    <c:if test="${param.overdueCancelled == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800 flex items-center gap-2">
        <i class="fa-solid fa-ban"></i>
        <span>Đã hủy đơn quá hạn (chưa Check-in) thành công và cập nhật trạng thái hoàn tiền nếu đã thanh toán!</span>
      </div>
    </c:if>
    <c:if test="${param.unlocked == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-brand-50 border border-brand-200 px-4 py-3 text-sm font-medium text-brand-800 flex items-center gap-2">
        <i class="fa-solid fa-lock-open"></i>
        <span>Đã xóa bản ghi loại trừ — điều dưỡng có thể được gán lại vào đơn này.</span>
      </div>
    </c:if>
    <c:if test="${param.violationRecorded == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800 flex items-center gap-2">
        <i class="fa-solid fa-gavel"></i>
        <span>Đã ghi nhận vi phạm cho điều dưỡng (tự động áp dụng mức phạt bậc thang &amp; gửi thông báo)!</span>
      </div>
    </c:if>
    <c:if test="${not empty param.error}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800 flex items-center gap-2">
        <i class="fa-solid fa-triangle-exclamation"></i>
        <span><c:out value="${param.error}" /></span>
      </div>
    </c:if>

    <!-- 5 KPI Cards -->
    <div class="grid sm:grid-cols-2 lg:grid-cols-5 gap-4">
      <div class="bg-white rounded-2xl border ${kpis.lateServiceCount > 0 ? 'border-rose-300' : 'border-slate-200'} p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-bold text-slate-500">Dịch vụ đang trễ giờ</div>
          <span class="w-8 h-8 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-stopwatch"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-rose-600 mt-2">${not empty kpis.lateServiceCount ? kpis.lateServiceCount : 0} ca</div>
        <div class="text-xs text-slate-500 mt-1">Trễ Check-in / Quá giờ chưa có ĐD</div>
      </div>

      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-bold text-slate-500">Đơn chờ gán người</div>
          <span class="w-8 h-8 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-user-plus"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-amber-600 mt-2">${kpis.unassignedCount} đơn</div>
        <div class="text-xs text-slate-500 mt-1">Đang quét hoặc chờ nhận trên chợ</div>
      </div>

      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-bold text-slate-500">Đơn đã có điều dưỡng</div>
          <span class="w-8 h-8 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-user-check"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-brand-700 mt-2">${kpis.assignedCount} ca</div>
        <div class="text-xs text-slate-500 mt-1">Sắp vào ca &amp; Đang thực hiện</div>
      </div>

      <div class="bg-white rounded-2xl border ${kpis.cgCancelledCount > 0 ? 'border-rose-200' : 'border-slate-200'} p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-bold text-slate-500">Hủy do ĐD báo sự cố</div>
          <span class="w-8 h-8 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-triangle-exclamation"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-rose-600 mt-2">${not empty kpis.cgCancelledCount ? kpis.cgCancelledCount : 0} đơn</div>
        <div class="text-xs text-slate-500 mt-1">Có thể khôi phục &amp; gán người mới</div>
      </div>

      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-bold text-slate-500">Nhật ký bỏ ca / Loại trừ</div>
          <span class="w-8 h-8 rounded-xl bg-slate-100 text-slate-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-user-slash"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-slate-800 mt-2">${kpis.exclusionCount} lượt</div>
        <div class="text-xs text-slate-500 mt-1">Khóa tự động quét lại trên đơn</div>
      </div>
    </div>

    <!-- Thanh Tabs & Bộ lọc -->
    <form id="dispatchFilterForm" action="${pageContext.request.contextPath}/staff/dispatch" method="GET"
          class="bg-white rounded-3xl border border-slate-200 p-5 shadow-sm space-y-4">
      <input type="hidden" name="tab" value="${tab}" />
      <input type="hidden" name="page" id="pageInput" value="1" />

      <!-- Tabs chuyển chế độ -->
      <div class="flex flex-wrap items-center gap-2 border-b border-slate-100 pb-4">
        <a href="${pageContext.request.contextPath}/staff/dispatch?tab=ALL"
           class="px-4 py-2 rounded-xl text-xs font-bold border transition ${tab == 'ALL' ? 'bg-slate-900 text-white border-slate-900 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-slate-100'}">
          Tất cả đơn điều phối
        </a>
        <a href="${pageContext.request.contextPath}/staff/dispatch?tab=UNASSIGNED"
           class="px-4 py-2 rounded-xl text-xs font-bold border transition ${tab == 'UNASSIGNED' ? 'bg-amber-600 text-white border-amber-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-amber-50 hover:text-amber-700'}">
          <i class="fa-solid fa-bolt mr-1"></i> Chưa có người (${kpis.unassignedCount})
        </a>
        <a href="${pageContext.request.contextPath}/staff/dispatch?tab=ASSIGNED"
           class="px-4 py-2 rounded-xl text-xs font-bold border transition ${tab == 'ASSIGNED' ? 'bg-brand-600 text-white border-brand-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-brand-50 hover:text-brand-700'}">
          <i class="fa-solid fa-people-arrows mr-1"></i> Đã có người (${kpis.assignedCount})
        </a>
        <a href="${pageContext.request.contextPath}/staff/dispatch?tab=CG_CANCELLED"
           class="px-4 py-2 rounded-xl text-xs font-bold border transition ${tab == 'CG_CANCELLED' ? 'bg-rose-600 text-white border-rose-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-rose-50 hover:text-rose-700'}">
          <i class="fa-solid fa-triangle-exclamation mr-1"></i> Đơn hủy do ĐD báo sự cố (${not empty kpis.cgCancelledCount ? kpis.cgCancelledCount : 0})
        </a>
        <a href="${pageContext.request.contextPath}/staff/dispatch?tab=EXCLUSIONS"
           class="px-4 py-2 rounded-xl text-xs font-bold border transition ${tab == 'EXCLUSIONS' ? 'bg-indigo-600 text-white border-indigo-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-indigo-50 hover:text-indigo-700'}">
          <i class="fa-solid fa-clock-rotate-left mr-1"></i> Nhật ký loại trừ (${kpis.exclusionCount})
        </a>
      </div>

      <!-- Tìm kiếm & Bộ lọc trạng thái tiến độ dịch vụ -->
      <div class="flex flex-wrap items-center gap-3">
        <div class="flex-1 min-w-[240px] relative">
          <i class="fa-solid fa-magnifying-glass text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 text-xs"></i>
          <input type="text" name="q" value="<c:out value='${q}' />"
                 placeholder="Tìm theo mã đơn, người cao tuổi, khách hàng, SĐT, điều dưỡng, địa chỉ..."
                 class="w-full rounded-xl border border-slate-300 pl-9 pr-3.5 py-2 text-sm" />
        </div>

        <c:if test="${tab != 'EXCLUSIONS'}">
          <select name="slaFilter" class="rounded-xl border border-slate-300 px-3.5 py-2 text-sm font-medium text-slate-700">
            <option value="ALL" ${slaFilter == 'ALL' ? 'selected' : ''}>Tất cả tiến độ dịch vụ</option>
            <option value="LATE" ${slaFilter == 'LATE' ? 'selected' : ''}>Đang trễ giờ (Trễ Check-in / Chưa có ĐD)</option>
            <option value="URGENT_SOON" ${slaFilter == 'URGENT_SOON' ? 'selected' : ''}>Sắp vào ca (&le; 60 phút tới)</option>
            <option value="CG_INCIDENT" ${slaFilter == 'CG_INCIDENT' ? 'selected' : ''}>Có sự cố / ĐD bỏ ca</option>
          </select>

          <select name="mode" class="rounded-xl border border-slate-300 px-3.5 py-2 text-sm font-medium text-slate-700">
            <option value="ALL" ${mode == 'ALL' ? 'selected' : ''}>Tất cả chế độ đặt</option>
            <option value="INSTANT" ${mode == 'INSTANT' ? 'selected' : ''}>Đặt ngay</option>
            <option value="SCHEDULED" ${mode == 'SCHEDULED' ? 'selected' : ''}>Đặt trước</option>
          </select>
        </c:if>

        <input type="date" name="date" value="${date}"
               title="${tab == 'EXCLUSIONS' ? 'Lọc theo ngày ghi nhận' : 'Lọc theo ngày hẹn'}"
               class="rounded-xl border border-slate-300 px-3.5 py-2 text-sm font-medium text-slate-700" />

        <a href="${pageContext.request.contextPath}/staff/dispatch?tab=${tab}"
           class="px-4 py-2 rounded-xl border border-slate-300 hover:bg-slate-100 text-xs font-semibold text-slate-700 transition">
          Đặt lại
        </a>
        <button type="submit"
                class="px-5 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold shadow-sm transition">
          <i class="fa-solid fa-filter mr-1"></i> Tìm &amp; Lọc
        </button>
      </div>
    </form>

    <c:choose>
      <%-- ==================== TAB NHẬT KÝ BỎ CA & LOẠI TRỪ ==================== --%>
      <c:when test="${tab == 'EXCLUSIONS'}">
        <div class="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
          <div class="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
            <h2 class="text-base font-bold text-slate-900">Nhật ký nhân viên bỏ ca / bị loại trừ khỏi đơn</h2>
            <span class="text-xs text-slate-500">Bấm "Mở khóa" nếu muốn cho phép điều dưỡng nhận lại đơn đó</span>
          </div>
          <div class="overflow-x-auto">
            <table class="w-full text-sm text-left">
              <thead class="bg-slate-50 text-xs font-bold uppercase text-slate-500 border-b border-slate-200">
                <tr>
                  <th class="px-6 py-3.5">Mã đơn &amp; Dịch vụ</th>
                  <th class="px-6 py-3.5">Điều dưỡng bị loại trừ</th>
                  <th class="px-6 py-3.5">Lý do bỏ ca / Sự cố</th>
                  <th class="px-6 py-3.5">Thời điểm ghi nhận</th>
                  <th class="px-6 py-3.5 text-right">Thao tác</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <c:forEach var="ex" items="${exclusions}">
                  <tr class="hover:bg-slate-50/70">
                    <td class="px-6 py-4">
                      <span class="font-extrabold text-slate-900">#<c:out value="${ex.bookingCode}" /></span>
                      <span class="ml-1.5 px-2 py-0.5 rounded-full bg-slate-100 text-slate-600 text-[11px] font-bold">
                        <c:out value="${ex.bookingStatusLabel}" />
                      </span>
                      <div class="text-xs text-brand-700 font-semibold mt-0.5"><c:out value="${ex.serviceName}" /></div>
                    </td>
                    <td class="px-6 py-4">
                      <div class="font-bold text-slate-900"><c:out value="${ex.caregiverName}" /></div>
                      <div class="text-xs text-slate-500"><c:out value="${ex.caregiverPhone}" /></div>
                    </td>
                    <td class="px-6 py-4 text-slate-700 max-w-md">
                      <c:out value="${not empty ex.cancelReason ? ex.cancelReason : 'Không ghi lý do'}" />
                    </td>
                    <td class="px-6 py-4 text-xs text-slate-500 whitespace-nowrap">
                      <fmt:formatDate value="${ex.cancelledAt}" pattern="HH:mm dd/MM/yyyy" />
                    </td>
                    <td class="px-6 py-4 text-right whitespace-nowrap">
                      <form action="${pageContext.request.contextPath}/staff/dispatch" method="POST" class="inline"
                            onsubmit="return confirm('Xóa loại trừ để cho phép gán lại điều dưỡng này vào đơn #${ex.bookingCode}?');">
                        <input type="hidden" name="action" value="remove_exclusion" />
                        <input type="hidden" name="tab" value="EXCLUSIONS" />
                        <input type="hidden" name="bookingId" value="${ex.bookingId}" />
                        <input type="hidden" name="caregiverId" value="${ex.caregiverId}" />
                        <button type="submit"
                                class="px-3.5 py-1.5 rounded-xl bg-white hover:bg-rose-50 text-rose-600 border border-rose-300 text-xs font-bold transition">
                          <i class="fa-solid fa-lock-open mr-1"></i> Mở khóa (Xóa)
                        </button>
                      </form>
                    </td>
                  </tr>
                </c:forEach>
                <c:if test="${empty exclusions}">
                  <tr>
                    <td colspan="5" class="px-6 py-12 text-center text-slate-400 text-sm">
                      Chưa có bản ghi nhân viên bỏ ca hoặc loại trừ nào.
                    </td>
                  </tr>
                </c:if>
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
        </div>
      </c:when>

      <%-- ==================== TAB DANH SÁCH ĐƠN CẦN ĐIỀU PHỐI ==================== --%>
      <c:otherwise>
        <div class="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
          <div class="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
            <h2 class="text-base font-bold text-slate-900">Danh sách đơn đặt lịch &amp; Tiến độ dịch vụ</h2>
            <span class="text-xs font-semibold text-slate-500">
              Hiển thị <strong>${startItem}&ndash;${endItem}</strong> / <strong>${totalRows}</strong> đơn
            </span>
          </div>

          <c:choose>
            <c:when test="${empty bookings}">
              <div class="p-12 text-center text-slate-500">
                <i class="fa-regular fa-calendar-check text-4xl text-slate-300 mb-3"></i>
                <p class="font-bold text-slate-700">Không có đơn nào phù hợp với bộ lọc hiện tại</p>
                <p class="text-xs mt-1">Thử chuyển sang tab "Tất cả đơn" hoặc đặt lại bộ lọc tiến độ dịch vụ.</p>
              </div>
            </c:when>
            <c:otherwise>
              <div class="divide-y divide-slate-100">
                <c:forEach var="b" items="${bookings}">
                  <div class="p-6 transition flex flex-col lg:flex-row lg:items-center justify-between gap-5 ${b.lateService || b.cgCancelled ? 'bg-rose-50/35 hover:bg-rose-50/70' : 'hover:bg-slate-50/70'}">
                    <div class="space-y-2.5 flex-1">
                      <!-- Hàng 1: Mã đơn, Chế độ, Trạng thái đơn, VÀ TIẾN ĐỘ DỊCH VỤ (TRỄ 30P / SẮP VÀO CA / HỦY SỰ CỐ) -->
                      <div class="flex flex-wrap items-center gap-2">
                        <span class="px-3 py-1 rounded-full bg-slate-100 text-slate-900 text-xs font-extrabold">
                          #<c:out value="${b.bookingCode}" />
                        </span>
                        <span class="px-2.5 py-0.5 rounded-full text-[11px] font-bold ${b.bookingMode == 'INSTANT' ? 'bg-indigo-100 text-indigo-800' : 'bg-sky-100 text-sky-800'}">
                          ${b.bookingMode == 'INSTANT' ? 'Đặt ngay' : 'Đặt trước'}
                        </span>

                        <%-- Badge trạng thái tiến độ dịch vụ (SLA Timing) --%>
                        <c:choose>
                          <c:when test="${b.serviceTimingTone == 'DANGER'}">
                            <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-rose-600 text-white text-xs font-extrabold shadow-xs">
                              <i class="fa-solid fa-stopwatch"></i>
                              <c:out value="${b.serviceTimingLabel}" />
                            </span>
                          </c:when>
                          <c:when test="${b.serviceTimingTone == 'WARN'}">
                            <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-amber-100 text-amber-900 border border-amber-300 text-xs font-extrabold">
                              <i class="fa-regular fa-clock"></i>
                              <c:out value="${b.serviceTimingLabel}" />
                            </span>
                          </c:when>
                          <c:when test="${b.serviceTimingTone == 'OK'}">
                            <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-emerald-100 text-emerald-800 text-xs font-bold">
                              <i class="fa-solid fa-circle-check"></i>
                              <c:out value="${b.serviceTimingLabel}" />
                            </span>
                          </c:when>
                          <c:otherwise>
                            <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-slate-200 text-slate-700 text-xs font-bold">
                              <i class="fa-regular fa-calendar"></i>
                              <c:out value="${b.serviceTimingLabel}" />
                            </span>
                          </c:otherwise>
                        </c:choose>

                        <span class="px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-700 text-[11px] font-bold">
                          <c:out value="${b.bookingStatusLabel}" />
                        </span>
                        <span class="px-2.5 py-0.5 rounded-full text-[11px] font-semibold ${b.paymentStatus == 'PAID' ? 'bg-emerald-50 text-emerald-700' : (b.paymentStatus == 'REFUND_REQUIRED' ? 'bg-rose-50 text-rose-700' : (b.paymentStatus == 'REFUNDED_EXTERNAL' ? 'bg-slate-100 text-slate-600' : 'bg-amber-50 text-amber-700'))}">
                          <fmt:formatNumber value="${b.totalAmount}" type="number" groupingUsed="true" />đ (<c:out value="${b.paymentStatusLabel}" />)
                        </span>
                      </div>

                      <!-- Hàng 2: Dịch vụ & Người cao tuổi -->
                      <div class="text-base font-extrabold text-slate-900">
                        <c:out value="${b.serviceName}" />
                        <span class="text-sm font-semibold text-brand-700 ml-1">&bull; Khách hàng: <c:out value="${b.recipientName}" /></span>
                      </div>

                      <!-- Hàng 3: Thời gian, Khách hàng, Địa chỉ -->
                      <div class="flex flex-wrap gap-x-6 gap-y-1 text-xs text-slate-600">
                        <span>
                          <i class="fa-regular fa-clock text-brand-600 mr-1"></i>
                          Lịch hẹn: <strong><fmt:formatDate value="${b.startTime}" pattern="dd/MM/yyyy  HH:mm" /> - <fmt:formatDate value="${b.endTime}" pattern="HH:mm" /></strong>
                          <c:if test="${not empty b.checkinTime}">
                            <span class="text-emerald-700 font-semibold ml-1">(Check-in: <fmt:formatDate value="${b.checkinTime}" pattern="HH:mm" />)</span>
                          </c:if>
                        </span>
                        <span>
                          <i class="fa-solid fa-phone text-slate-400 mr-1"></i>
                          Khách đặt: <strong><c:out value="${b.customerName}" /> (<c:out value="${b.customerPhone}" />)</strong>
                        </span>
                        <span>
                          <i class="fa-solid fa-location-dot text-rose-500 mr-1"></i>
                          <c:out value="${b.pickupAddress}" />
                        </span>
                      </div>

                      <!-- Hàng 4: Điều dưỡng hiện tại & Thông tin sự cố / bỏ ca gần nhất -->
                      <div class="flex flex-wrap items-center gap-2 pt-0.5 text-xs">
                        <c:choose>
                          <c:when test="${b.cgCancelled}">
                            <span class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-rose-100 border border-rose-300 text-rose-900 font-bold">
                              <i class="fa-solid fa-triangle-exclamation text-rose-600"></i>
                              Đơn bị hủy do Caregiver báo sự cố
                              <c:if test="${not empty b.lastExcludedName}">
                                &mdash; <c:out value="${b.lastExcludedName}" />: "<c:out value="${b.lastExcludedReason}" />"
                              </c:if>
                              <c:if test="${empty b.lastExcludedName && not empty b.cancelReason}">
                                &mdash; "<c:out value="${b.cancelReason}" />"
                              </c:if>
                            </span>
                          </c:when>
                          <c:when test="${not empty b.caregiverId}">
                            <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-xl bg-brand-50 border border-brand-200 text-brand-900 font-semibold">
                              <i class="fa-solid fa-user-nurse text-brand-600"></i>
                              Điều dưỡng: <strong><c:out value="${b.caregiverName}" /></strong> (<c:out value="${b.caregiverPhone}" />)
                            </span>
                          </c:when>
                          <c:otherwise>
                            <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 font-bold">
                              <i class="fa-solid fa-circle-exclamation text-amber-600"></i> Chưa có điều dưỡng nhận ca
                            </span>
                          </c:otherwise>
                        </c:choose>

                        <c:if test="${!b.cgCancelled && b.excludedCount > 0}">
                          <span class="inline-flex items-center gap-1 px-2.5 py-1 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 font-semibold">
                            <i class="fa-solid fa-user-slash"></i>
                            Đã đổi/bỏ ca (${b.excludedCount}): <c:out value="${b.lastExcludedName}" /> &mdash; "<c:out value="${b.lastExcludedReason}" />"
                          </span>
                        </c:if>
                      </div>
                    </div>

                    <!-- Cột nút hành động -->
                    <div class="flex sm:flex-row lg:flex-col gap-2 lg:w-60 shrink-0">
                      <c:choose>
                        <c:when test="${b.cgCancelled && b.paymentStatus == 'REFUNDED_EXTERNAL'}">
                          <span class="px-3 py-2 rounded-xl bg-slate-100 text-slate-500 text-xs font-semibold text-center">
                            Đã hoàn tiền ngoài &bull; Không gán lại
                          </span>
                        </c:when>
                        <c:when test="${b.hasReport || b.pastEndTime || (!b.cgCancelled && (b.bookingStatus == 'WAIT_REPORT' || b.bookingStatus == 'PENDING_FINAL_PAYMENT' || b.bookingStatus == 'READY_TO_CHECKOUT' || b.bookingStatus == 'COMPLETED'))}">
                          <span class="w-full px-3 py-2.5 rounded-xl bg-slate-100 text-slate-500 border border-slate-200 text-[11px] font-semibold text-center inline-flex items-center justify-center gap-1.5"
                                title="Không thể gán/đổi điều dưỡng khi ca đã nộp Báo cáo sau ca, quá giờ thực hiện hoặc đang chờ thanh toán cuối">
                            <i class="fa-solid fa-lock"></i>
                            <span>${b.hasReport ? 'Đã nộp báo cáo' : (b.pastEndTime ? 'Quá giờ thực hiện' : b.bookingStatusLabel)} &bull; Khóa đổi ĐD</span>
                          </span>
                        </c:when>
                        <c:otherwise>
                          <button type="button"
                                  data-id="${b.bookingId}"
                                  data-code="<c:out value='${b.bookingCode}' />"
                                  data-has-cg="${not empty b.caregiverId}"
                                  data-cg-cancelled="${b.cgCancelled}"
                                  data-cg-name="<c:out value='${b.caregiverName}' />"
                                  onclick="openDispatchModal(this)"
                                  class="w-full px-4 py-2.5 rounded-xl text-xs font-bold shadow-sm transition inline-flex items-center justify-center gap-1.5 ${b.cgCancelled ? 'bg-rose-600 hover:bg-rose-700 text-white' : (not empty b.caregiverId ? 'bg-brand-600 hover:bg-brand-700 text-white' : 'bg-emerald-600 hover:bg-emerald-700 text-white')}">
                            <i class="fa-solid ${b.cgCancelled ? 'fa-rotate' : (not empty b.caregiverId ? 'fa-people-arrows' : 'fa-user-plus')}"></i>
                            <span>
                              ${b.cgCancelled ? 'Khôi phục &amp; Gán ĐD mới' : (not empty b.caregiverId ? 'Đổi điều dưỡng' : 'Gán điều dưỡng thủ công')}
                            </span>
                          </button>
                        </c:otherwise>
                      </c:choose>

                      <%-- Ca Đang thực hiện bị treo quá giờ kết thúc: cho phép Staff đóng ca quá hạn --%>
                      <c:if test="${b.bookingStatus == 'IN_PROGRESS' && b.pastEndTime && !b.cgCancelled}">
                        <button type="button"
                                data-id="${b.bookingId}"
                                data-code="<c:out value='${b.bookingCode}' />"
                                data-cg-name="<c:out value='${b.caregiverName}' />"
                                data-payment-status="${b.paymentStatus}"
                                onclick="openForceCloseModal(this)"
                                class="w-full px-4 py-2 rounded-xl bg-amber-600 hover:bg-amber-700 text-white text-xs font-bold shadow-sm transition inline-flex items-center justify-center gap-1.5">
                          <i class="fa-solid fa-circle-check"></i>
                          <span>Đóng ca quá hạn</span>
                        </button>
                      </c:if>

                      <%-- Ca chưa từng Check-in đã quá giờ kết thúc (No-show / hết hạn): cho phép Staff Hủy đơn quá hạn --%>
                      <c:if test="${b.pastEndTime && !b.cgCancelled && (b.bookingStatus == 'SEARCHING_CAREGIVER' || b.bookingStatus == 'WAIT_CAREGIVER_ACCEPT' || b.bookingStatus == 'CONFIRMED' || b.bookingStatus == 'WAIT_REPLACEMENT_CONFIRM' || b.bookingStatus == 'CHECKIN_PENDING_OVERRIDE')}">
                        <button type="button"
                                data-id="${b.bookingId}"
                                data-code="<c:out value='${b.bookingCode}' />"
                                data-has-cg="${not empty b.caregiverId}"
                                data-cg-name="<c:out value='${b.caregiverName}' />"
                                data-payment-status="${b.paymentStatus}"
                                onclick="openCancelOverdueModal(this)"
                                class="w-full px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold shadow-sm transition inline-flex items-center justify-center gap-1.5">
                          <i class="fa-solid fa-calendar-xmark"></i>
                          <span>Hủy đơn quá hạn</span>
                        </button>
                      </c:if>

                      <%-- Chỉ đơn Đặt trước (SCHEDULED) mới được Thu hồi về chợ đơn --%>
                      <c:if test="${b.bookingMode == 'SCHEDULED' && not empty b.caregiverId && !b.cgCancelled}">
                        <c:choose>
                          <c:when test="${!b.hasReport && !b.pastEndTime && b.bookingStatus != 'PENDING_FINAL_PAYMENT' && b.bookingStatus != 'READY_TO_CHECKOUT'}">
                            <button type="button"
                                    data-id="${b.bookingId}"
                                    data-code="<c:out value='${b.bookingCode}' />"
                                    data-cg-name="<c:out value='${b.caregiverName}' />"
                                    onclick="openUnassignModal(this)"
                                    class="w-full px-4 py-2 rounded-xl bg-white hover:bg-rose-50 text-rose-600 border border-rose-300 text-xs font-bold transition inline-flex items-center justify-center gap-1.5">
                              <i class="fa-solid fa-user-minus"></i>
                              <span>Thu hồi về chợ đơn</span>
                            </button>
                          </c:when>
                          <c:otherwise>
                            <span class="w-full px-3 py-2 rounded-xl bg-slate-100 text-slate-500 border border-slate-200 text-[11px] font-semibold text-center inline-flex items-center justify-center gap-1.5"
                                  title="Không thể thu hồi ca đã nộp báo cáo sau ca hoặc đã quá giờ kết thúc">
                              <i class="fa-solid fa-lock"></i>
                              <span>${b.hasReport ? 'Đã có báo cáo' : 'Quá giờ kết thúc'} &bull; Khóa thu hồi</span>
                            </span>
                          </c:otherwise>
                        </c:choose>
                      </c:if>

                      <%-- Đơn Đặt ngay (INSTANT): không thu hồi về chợ đơn, cho phép Hủy đơn khi có sự cố (trừ case chưa Check-in quá hạn đã có nút Hủy đơn quá hạn) --%>
                      <c:if test="${b.bookingMode == 'INSTANT' && !b.cgCancelled && b.bookingStatus != 'CANCELLED' && !(b.pastEndTime && b.bookingStatus != 'IN_PROGRESS')}">
                        <c:choose>
                          <c:when test="${!b.hasReport && b.bookingStatus != 'PENDING_FINAL_PAYMENT' && b.bookingStatus != 'READY_TO_CHECKOUT'}">
                            <button type="button"
                                    data-id="${b.bookingId}"
                                    data-code="<c:out value='${b.bookingCode}' />"
                                    data-has-cg="${not empty b.caregiverId}"
                                    data-cg-name="<c:out value='${b.caregiverName}' />"
                                    onclick="openCancelInstantModal(this)"
                                    class="w-full px-4 py-2 rounded-xl bg-white hover:bg-rose-50 text-rose-600 border border-rose-300 text-xs font-bold transition inline-flex items-center justify-center gap-1.5">
                              <i class="fa-solid fa-ban"></i>
                              <span>Hủy đơn</span>
                            </button>
                          </c:when>
                          <c:otherwise>
                            <span class="w-full px-3 py-2 rounded-xl bg-slate-100 text-slate-500 border border-slate-200 text-[11px] font-semibold text-center inline-flex items-center justify-center gap-1.5">
                              <i class="fa-solid fa-lock"></i>
                              <span>Đã có báo cáo &bull; Khóa hủy</span>
                            </span>
                          </c:otherwise>
                        </c:choose>
                      </c:if>
                    </div>
                  </div>
                </c:forEach>
              </div>
            </c:otherwise>
          </c:choose>
          <c:if test="${totalPages > 1}">
            <div class="px-6 py-4 border-t border-slate-100 flex flex-wrap items-center justify-between gap-3">
              <div class="text-xs text-slate-500">
                Hiển thị <strong>${startItem}&ndash;${endItem}</strong> / <strong>${totalRows}</strong> đơn &bull; Trang <strong>${page}</strong>/${totalPages}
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
        </div>
      </c:otherwise>
    </c:choose>
  </main>

  <!-- ==================== MODAL CHỌN CAREGIVER GÁN / THAY THẾ ==================== -->
  <div id="dispatchModal" class="fixed inset-0 z-50 hidden items-center justify-center bg-slate-900/50 p-4">
    <div class="bg-white rounded-3xl max-w-3xl w-full max-h-[90vh] flex flex-col shadow-2xl overflow-hidden">
      <div class="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
        <div>
          <h3 id="modalTitle" class="text-lg font-extrabold text-slate-900">Điều phối điều dưỡng</h3>
          <p id="modalSubtitle" class="text-xs text-slate-500 mt-0.5"></p>
        </div>
        <button type="button" onclick="closeModal('dispatchModal')" class="text-slate-400 hover:text-slate-600 text-2xl leading-none">&times;</button>
      </div>

      <div class="p-6 overflow-y-auto space-y-4">
        <!-- Lý do điều phối / sự cố bỏ ca -->
        <div class="rounded-2xl bg-slate-50 border border-slate-200 p-4 space-y-2">
          <label class="block text-xs font-bold text-slate-700">Lý do điều phối / Ghi nhận sự cố</label>
          <div class="flex flex-wrap gap-1.5">
            <button type="button" onclick="setDispatchReason('Điều phối thủ công do ca đã trễ giờ chưa có người')"
                    class="px-2.5 py-1 rounded-lg bg-white border border-slate-200 hover:border-brand-400 text-[11px] font-semibold text-slate-700">
              Ca trễ giờ chờ lâu
            </button>
            <button type="button" onclick="setDispatchReason('Khôi phục đơn bị hủy do điều dưỡng cũ báo sự cố')"
                    class="px-2.5 py-1 rounded-lg bg-white border border-slate-200 hover:border-brand-400 text-[11px] font-semibold text-slate-700">
              Khôi phục đơn sự cố ĐD
            </button>
            <button type="button" onclick="setDispatchReason('Điều dưỡng cũ trễ Check-in quá 30 phút — Đổi người')"
                    class="px-2.5 py-1 rounded-lg bg-white border border-slate-200 hover:border-brand-400 text-[11px] font-semibold text-slate-700">
              Trễ Check-in &gt; 30p
            </button>
            <button type="button" onclick="setDispatchReason('Điều dưỡng hỏng xe / báo ốm đột xuất')"
                    class="px-2.5 py-1 rounded-lg bg-white border border-slate-200 hover:border-brand-400 text-[11px] font-semibold text-slate-700">
              Báo ốm / hỏng xe
            </button>
          </div>
          <input type="text" id="dispatchReasonInput" maxlength="240"
                 placeholder="Nhập lý do điều phối hoặc sự cố..."
                 class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm" />

          <div id="dispatchViolationWrap" class="hidden pt-2 border-t border-slate-200 space-y-2">
            <label class="inline-flex items-center gap-2 text-xs font-bold text-rose-700 cursor-pointer">
              <input type="checkbox" id="dispatchRecordViolation" value="1"
                     onchange="document.getElementById('dispatchViolationType').classList.toggle('hidden', !this.checked)"
                     class="rounded text-rose-600" />
              <span>Ghi nhận vi phạm cho điều dưỡng cũ (áp dụng xử phạt bậc thang)</span>
            </label>
            <select id="dispatchViolationType" class="hidden w-full rounded-xl border border-rose-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700">
              <option value="NO_SHOW">Bỏ ca / Trễ quá giờ không đến (NO_SHOW)</option>
              <option value="FAKE_EVV">Gian lận Check-in / Check-out (FAKE_EVV)</option>
              <option value="LATE_CANCEL">Hủy ca sát giờ (LATE_CANCEL)</option>
              <option value="CUSTOMER_COMPLAINT">Phản ánh thái độ / quy trình</option>
            </select>
          </div>
        </div>

        <!-- Danh sách ứng viên đủ điều kiện -->
        <div>
          <div class="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">
            Điều dưỡng sẵn sàng nhận đơn
          </div>
          <div id="candidatesContainer" class="space-y-2.5"></div>
        </div>

        <!-- Danh sách người đã bị loại trừ trên đơn này -->
        <div id="excludedBox" class="hidden pt-2 border-t border-slate-100">
          <div class="text-xs font-bold uppercase tracking-wider text-rose-500 mb-2">
            Nhân viên đã bỏ ca / báo sự cố trên đơn này
          </div>
          <div id="excludedContainer" class="space-y-1.5"></div>
        </div>
      </div>
    </div>
  </div>

  <!-- ==================== MODAL THU HỒI VỀ CHỢ ĐƠN ==================== -->
  <div id="unassignModal" class="fixed inset-0 z-50 hidden items-center justify-center bg-slate-900/50 p-4">
    <div class="bg-white rounded-3xl max-w-md w-full p-6 shadow-2xl space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 class="text-lg font-extrabold text-slate-900">Thu hồi ca <span id="unassignCodeLabel" class="text-rose-600"></span></h3>
        <button type="button" onclick="closeModal('unassignModal')" class="text-slate-400 hover:text-slate-600 text-2xl leading-none">&times;</button>
      </div>
      <form action="${pageContext.request.contextPath}/staff/dispatch" method="POST" class="space-y-4">
        <input type="hidden" name="action" value="unassign" />
        <input type="hidden" name="tab" value="${tab}" />
        <input type="hidden" name="bookingId" id="unassignBookingId" />

        <p class="text-xs text-slate-600">
          Gỡ điều dưỡng <strong id="unassignCgLabel" class="text-slate-900"></strong> khỏi ca và đưa đơn quay lại trạng thái tìm người trên chợ đơn.
        </p>

        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Lý do bỏ ca / thu hồi <span class="text-rose-500">*</span></label>
          <input type="text" name="reason" required maxlength="240"
                 value="Nhân viên báo sự cố không thể tiếp tục ca"
                 class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
        </div>

        <label class="inline-flex items-center gap-2 text-xs font-semibold text-slate-700 cursor-pointer">
          <input type="checkbox" name="excludeCurrent" value="1" checked class="rounded text-rose-600" />
          <span>Khóa không cho hệ thống tự ghép lại điều dưỡng này vào đơn</span>
        </label>

        <div class="pt-1 space-y-2">
          <label class="inline-flex items-center gap-2 text-xs font-bold text-rose-700 cursor-pointer">
            <input type="checkbox" name="recordViolation" value="1"
                   onchange="document.getElementById('unassignViolationType').classList.toggle('hidden', !this.checked)"
                   class="rounded text-rose-600" />
            <span>Ghi nhận vi phạm cho điều dưỡng này</span>
          </label>
          <select id="unassignViolationType" name="violationType" class="hidden w-full rounded-xl border border-rose-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700">
            <option value="LATE_CANCEL">Hủy / bỏ ca sát giờ (LATE_CANCEL)</option>
            <option value="NO_SHOW">Không đến làm (NO_SHOW)</option>
            <option value="CUSTOMER_COMPLAINT">Phản ánh thái độ / quy trình</option>
          </select>
        </div>

        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeModal('unassignModal')"
                  class="px-4 py-2 rounded-xl border border-slate-300 text-xs font-semibold text-slate-700">
            Đóng
          </button>
          <button type="submit"
                  class="px-5 py-2 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold shadow-sm">
            Xác nhận thu hồi
          </button>
        </div>
      </form>
    </div>
  </div>

  <!-- ==================== MODAL HỦY ĐƠN ĐẶT NGAY DO SỰ CỐ ==================== -->
  <div id="cancelInstantModal" class="fixed inset-0 z-50 hidden items-center justify-center bg-slate-900/50 p-4">
    <div class="bg-white rounded-3xl max-w-md w-full p-6 shadow-2xl space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 class="text-lg font-extrabold text-slate-900">Hủy đơn Đặt ngay <span id="cancelInstantCodeLabel" class="text-rose-600"></span></h3>
        <button type="button" onclick="closeModal('cancelInstantModal')" class="text-slate-400 hover:text-slate-600 text-2xl leading-none">&times;</button>
      </div>
      <form action="${pageContext.request.contextPath}/staff/dispatch" method="POST" class="space-y-4">
        <input type="hidden" name="action" value="cancel_instant" />
        <input type="hidden" name="tab" value="${tab}" />
        <input type="hidden" name="bookingId" id="cancelInstantBookingId" />

        <p id="cancelInstantDesc" class="text-xs text-slate-600"></p>

        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Lý do hủy đơn do sự cố <span class="text-rose-500">*</span></label>
          <input type="text" name="reason" id="cancelInstantReason" required maxlength="240"
                 value="Điều dưỡng gặp sự cố không thể thực hiện đơn Đặt ngay"
                 class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
        </div>

        <label id="cancelInstantExcludeWrap" class="inline-flex items-center gap-2 text-xs font-semibold text-slate-700 cursor-pointer">
          <input type="checkbox" name="excludeCurrent" value="1" checked class="rounded text-rose-600" />
          <span>Ghi nhận điều dưỡng hiện tại vào nhật ký sự cố / loại trừ</span>
        </label>

        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeModal('cancelInstantModal')"
                  class="px-4 py-2 rounded-xl border border-slate-300 text-xs font-semibold text-slate-700">
            Đóng
          </button>
          <button type="submit"
                  class="px-5 py-2 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold shadow-sm">
            Xác nhận hủy đơn
          </button>
        </div>
      </form>
    </div>
  </div>

  <!-- ==================== MODAL ĐÓNG CA QUÁ HẠN (TREO CHECK-OUT) ==================== -->
  <div id="forceCloseModal" class="fixed inset-0 z-50 hidden items-center justify-center bg-slate-900/50 p-4">
    <div class="bg-white rounded-3xl max-w-md w-full p-6 shadow-2xl space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 class="text-lg font-extrabold text-slate-900">Đóng ca quá hạn <span id="forceCloseCodeLabel" class="text-amber-600"></span></h3>
        <button type="button" onclick="closeModal('forceCloseModal')" class="text-slate-400 hover:text-slate-600 text-2xl leading-none">&times;</button>
      </div>
      <form action="${pageContext.request.contextPath}/staff/dispatch" method="POST" class="space-y-4">
        <input type="hidden" name="action" value="force_close" />
        <input type="hidden" name="tab" value="${tab}" />
        <input type="hidden" name="bookingId" id="forceCloseBookingId" />

        <p id="forceCloseDesc" class="text-xs text-slate-600"></p>

        <div id="forceCloseUnpaidOptions" class="hidden space-y-2 rounded-2xl bg-amber-50/70 border border-amber-200 p-3.5">
          <div class="text-xs font-bold text-amber-900">Đơn hiện chưa thanh toán — Chọn cách chốt ca:</div>
          <label class="flex items-start gap-2 text-xs text-slate-700 cursor-pointer">
            <input type="radio" name="closeMode" value="MOVE_PENDING_PAYMENT" checked class="mt-0.5 text-amber-600" />
            <span><strong>Chuyển sang Chờ thanh toán cuối</strong> để khách thanh toán online trên hệ thống</span>
          </label>
          <label class="flex items-start gap-2 text-xs text-slate-700 cursor-pointer">
            <input type="radio" name="closeMode" value="MARK_PAID_AND_COMPLETE" class="mt-0.5 text-emerald-600" />
            <span><strong>Xác nhận đã thu tiền ngoài &amp; Đóng hoàn thành</strong> (chuyển sang Đã thanh toán &amp; Đã hoàn thành)</span>
          </label>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Ghi chú xác minh đóng ca <span class="text-rose-500">*</span></label>
          <input type="text" name="reason" id="forceCloseReason" required maxlength="240"
                 value="Đã xác minh hoàn thành ca với khách hàng — Đóng ca do điều dưỡng quên Check-out"
                 class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
        </div>

        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeModal('forceCloseModal')"
                  class="px-4 py-2 rounded-xl border border-slate-300 text-xs font-semibold text-slate-700">
            Đóng
          </button>
          <button type="submit"
                  class="px-5 py-2 rounded-xl bg-amber-600 hover:bg-amber-700 text-white text-xs font-bold shadow-sm">
            Xác nhận đóng ca
          </button>
        </div>
      </form>
    </div>
  </div>

  <!-- ==================== MODAL HỦY ĐƠN QUÁ HẠN (NO-SHOW / CHƯA CHECK-IN) ==================== -->
  <div id="cancelOverdueModal" class="fixed inset-0 z-50 hidden items-center justify-center bg-slate-900/50 p-4">
    <div class="bg-white rounded-3xl max-w-md w-full p-6 shadow-2xl space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 class="text-lg font-extrabold text-slate-900">Hủy đơn quá hạn <span id="cancelOverdueCodeLabel" class="text-rose-600"></span></h3>
        <button type="button" onclick="closeModal('cancelOverdueModal')" class="text-slate-400 hover:text-slate-600 text-2xl leading-none">&times;</button>
      </div>
      <form action="${pageContext.request.contextPath}/staff/dispatch" method="POST" class="space-y-4">
        <input type="hidden" name="action" value="cancel_overdue" />
        <input type="hidden" name="tab" value="${tab}" />
        <input type="hidden" name="bookingId" id="cancelOverdueBookingId" />

        <p id="cancelOverdueDesc" class="text-xs text-slate-600"></p>

        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Lý do hủy đơn quá hạn <span class="text-rose-500">*</span></label>
          <input type="text" name="reason" id="cancelOverdueReason" required maxlength="240"
                 value="Điều dưỡng không đến Check-in / quá giờ thực hiện ca (No-show)"
                 class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
        </div>

        <label id="cancelOverdueExcludeWrap" class="inline-flex items-center gap-2 text-xs font-semibold text-slate-700 cursor-pointer">
          <input type="checkbox" name="excludeCurrent" value="1" checked class="rounded text-rose-600" />
          <span>Ghi nhận điều dưỡng vào nhật ký bỏ ca / loại trừ</span>
        </label>

        <div id="cancelOverdueViolationWrap" class="space-y-2">
          <label class="inline-flex items-center gap-2 text-xs font-bold text-rose-700 cursor-pointer">
            <input type="checkbox" name="recordViolation" id="cancelOverdueRecordViolation" value="1"
                   onchange="document.getElementById('cancelOverdueViolationType').classList.toggle('hidden', !this.checked)"
                   class="rounded text-rose-600" />
            <span>Ghi nhận vi phạm No-show cho điều dưỡng này</span>
          </label>
          <select id="cancelOverdueViolationType" name="violationType" class="hidden w-full rounded-xl border border-rose-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700">
            <option value="NO_SHOW">Bỏ ca / Không đến Check-in (NO_SHOW)</option>
            <option value="FAKE_EVV">Gian lận Check-in / Check-out (FAKE_EVV)</option>
            <option value="LATE_CANCEL">Hủy ca sát giờ (LATE_CANCEL)</option>
          </select>
        </div>

        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeModal('cancelOverdueModal')"
                  class="px-4 py-2 rounded-xl border border-slate-300 text-xs font-semibold text-slate-700">
            Đóng
          </button>
          <button type="submit"
                  class="px-5 py-2 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold shadow-sm">
            Xác nhận hủy đơn quá hạn
          </button>
        </div>
      </form>
    </div>
  </div>

  <!-- Form ẩn submit gán điều dưỡng -->
  <form id="assignSubmitForm" action="${pageContext.request.contextPath}/staff/dispatch" method="POST" class="hidden">
    <input type="hidden" name="action" value="assign" />
    <input type="hidden" name="tab" value="${tab}" />
    <input type="hidden" name="bookingId" id="formBookingId" />
    <input type="hidden" name="caregiverId" id="formCaregiverId" />
    <input type="hidden" name="reason" id="formReason" />
    <input type="hidden" name="recordViolation" id="formRecordViolation" value="0" />
    <input type="hidden" name="violationType" id="formViolationType" value="NO_SHOW" />
  </form>

  <script>
    let activeBookingId = null;

    function setDispatchReason(txt) {
      document.getElementById('dispatchReasonInput').value = txt;
    }

    function openDispatchModal(btn) {
      activeBookingId = btn.dataset.id;
      const code = btn.dataset.code;
      const hasCg = btn.dataset.hasCg === 'true';
      const cgCancelled = btn.dataset.cgCancelled === 'true';
      const cgName = btn.dataset.cgName || '';

      if (cgCancelled) {
        document.getElementById('modalTitle').textContent = 'Khôi phục & Gán điều dưỡng mới — Đơn #' + code;
        document.getElementById('modalSubtitle').textContent = 'Đơn này bị hủy do điều dưỡng cũ báo sự cố. Chọn nhân sự mới để khôi phục đơn sang Đã xác nhận.';
        document.getElementById('dispatchReasonInput').value = 'Khôi phục đơn bị hủy do điều dưỡng cũ báo sự cố';
      } else if (hasCg) {
        document.getElementById('modalTitle').textContent = 'Đổi điều dưỡng thay thế — Đơn #' + code;
        document.getElementById('modalSubtitle').textContent = 'Điều dưỡng hiện tại (' + cgName + ') sẽ được lưu vào nhật ký loại trừ của đơn này.';
        document.getElementById('dispatchReasonInput').value = 'Điều dưỡng cũ trễ giờ / báo sự cố — Đổi nhân sự thay thế';
      } else {
        document.getElementById('modalTitle').textContent = 'Gán điều dưỡng thủ công — Đơn #' + code;
        document.getElementById('modalSubtitle').textContent = 'Chọn một điều dưỡng phù hợp bên dưới để xác nhận ca ngay lập tức.';
        document.getElementById('dispatchReasonInput').value = 'Điều phối viên gán thủ công đơn chờ';
      }

      const vWrap = document.getElementById('dispatchViolationWrap');
      const vChk = document.getElementById('dispatchRecordViolation');
      const vSel = document.getElementById('dispatchViolationType');
      if (vChk) vChk.checked = false;
      if (vSel) vSel.classList.add('hidden');
      if (vWrap) vWrap.classList.toggle('hidden', !(hasCg && !cgCancelled));

      const container = document.getElementById('candidatesContainer');
      container.innerHTML = '<div class="py-8 text-center text-xs text-slate-500">Đang tìm điều dưỡng phù hợp...</div>';
      document.getElementById('excludedBox').classList.add('hidden');

      const modal = document.getElementById('dispatchModal');
      modal.classList.remove('hidden');
      modal.classList.add('flex');

      fetch('${pageContext.request.contextPath}/staff/dispatch?ajax=candidates&bookingId=' + encodeURIComponent(activeBookingId))
        .then(r => r.json())
        .then(data => renderCandidates(data))
        .catch(() => {
          container.innerHTML = '<div class="py-6 text-center text-xs text-rose-600">Không thể tải danh sách điều dưỡng.</div>';
        });
    }

    function renderCandidates(data) {
      const vWrap = document.getElementById('dispatchViolationWrap');
      const vChk = document.getElementById('dispatchRecordViolation');
      const vSel = document.getElementById('dispatchViolationType');
      if (vChk) vChk.checked = false;
      if (vSel) vSel.classList.add('hidden');
      if (vWrap) vWrap.classList.toggle('hidden', !(hasCg && !cgCancelled));

      const container = document.getElementById('candidatesContainer');
      container.innerHTML = '';

      if (!data || !data.candidates || data.candidates.length === 0) {
        const empty = document.createElement('div');
        empty.className = 'rounded-2xl border border-amber-200 bg-amber-50 p-4 text-xs text-amber-800 font-medium';
        empty.textContent = 'Hiện không còn điều dưỡng nào đang rảnh, chưa Check-in ca khác và hỗ trợ đúng gói dịch vụ này.';
        container.appendChild(empty);
      } else {
        data.candidates.forEach(c => {
          const card = document.createElement('div');
          card.className = 'rounded-2xl border border-slate-200 hover:border-brand-400 p-3.5 flex flex-wrap items-center justify-between gap-3 transition';

          const left = document.createElement('div');
          left.className = 'space-y-0.5';

          const topLine = document.createElement('div');
          topLine.className = 'flex items-center gap-2';

          const nameEl = document.createElement('span');
          nameEl.className = 'text-sm font-extrabold text-slate-900';
          nameEl.textContent = c.fullName;
          topLine.appendChild(nameEl);

          const statusEl = document.createElement('span');
          statusEl.className = c.online
            ? 'px-2 py-0.5 rounded-full bg-emerald-100 text-emerald-800 text-[10px] font-bold'
            : 'px-2 py-0.5 rounded-full bg-slate-100 text-slate-600 text-[10px] font-semibold';
          statusEl.textContent = c.online ? 'Đang trực tuyến' : 'Ngoại tuyến';
          topLine.appendChild(statusEl);

          const distEl = document.createElement('span');
          distEl.className = 'px-2 py-0.5 rounded-full bg-sky-50 text-sky-700 text-[10px] font-bold';
          distEl.textContent = 'Cách ' + c.distanceKm + ' km';
          topLine.appendChild(distEl);

          if (c.violationCount && c.violationCount > 0) {
            const vEl = document.createElement('span');
            vEl.className = 'px-2 py-0.5 rounded-full bg-amber-100 text-amber-800 text-[10px] font-bold';
            vEl.textContent = 'Vi phạm: ' + c.violationCount + ' lần';
            topLine.appendChild(vEl);
          }

          const subLine = document.createElement('div');
          subLine.className = 'text-xs text-slate-500';
          subLine.textContent = c.phone + ' • ' + c.ratingAvg + '★ (' + c.totalReviews + ' đánh giá) • '
            + c.experienceYears + ' năm KN • ' + c.baseAddress;

          left.appendChild(topLine);
          left.appendChild(subLine);

          const assignBtn = document.createElement('button');
          assignBtn.type = 'button';
          assignBtn.className = 'px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold shadow-xs transition';
          assignBtn.textContent = 'Chọn gán ca';
          assignBtn.onclick = () => submitAssign(c.caregiverId);

          card.appendChild(left);
          card.appendChild(assignBtn);
          container.appendChild(card);
        });
      }

      const exBox = document.getElementById('excludedBox');
      const exContainer = document.getElementById('excludedContainer');
      exContainer.innerHTML = '';
      if (data && data.excluded && data.excluded.length > 0) {
        exBox.classList.remove('hidden');
        data.excluded.forEach(ex => {
          const item = document.createElement('div');
          item.className = 'rounded-xl bg-rose-50/70 border border-rose-200 px-3 py-2 text-xs text-rose-900 flex items-center justify-between gap-2';
          const info = document.createElement('span');
          info.textContent = ex.fullName + ' (' + ex.phone + ') — ' + (ex.reason || 'Đã loại trừ') + ' [' + ex.cancelledAt + ']';
          item.appendChild(info);
          exContainer.appendChild(item);
        });
      } else {
        exBox.classList.add('hidden');
      }
    }

    function submitAssign(caregiverId) {
      document.getElementById('formBookingId').value = activeBookingId;
      document.getElementById('formCaregiverId').value = caregiverId;
      document.getElementById('formReason').value = document.getElementById('dispatchReasonInput').value;
      const vChk = document.getElementById('dispatchRecordViolation');
      const vSel = document.getElementById('dispatchViolationType');
      document.getElementById('formRecordViolation').value = (vChk && vChk.checked) ? '1' : '0';
      document.getElementById('formViolationType').value = vSel ? vSel.value : 'NO_SHOW';
      document.getElementById('assignSubmitForm').submit();
    }

    function openUnassignModal(btn) {
      document.getElementById('unassignBookingId').value = btn.dataset.id;
      document.getElementById('unassignCodeLabel').textContent = '#' + btn.dataset.code;
      document.getElementById('unassignCgLabel').textContent = btn.dataset.cgName || '';
      const m = document.getElementById('unassignModal');
      m.classList.remove('hidden');
      m.classList.add('flex');
    }

    function openCancelInstantModal(btn) {
      document.getElementById('cancelInstantBookingId').value = btn.dataset.id;
      document.getElementById('cancelInstantCodeLabel').textContent = '#' + btn.dataset.code;
      const hasCg = btn.dataset.hasCg === 'true';
      const cgName = btn.dataset.cgName || '';
      document.getElementById('cancelInstantDesc').textContent = hasCg
        ? ('Đơn Đặt ngay đang gán cho ' + cgName + '. Nếu hủy do sự cố, đơn sẽ chuyển sang Đã hủy (và đánh dấu chờ hoàn tiền nếu đã thanh toán).')
        : 'Đơn Đặt ngay hiện chưa có điều dưỡng nhận. Nếu hủy, đơn sẽ chuyển sang Đã hủy (và đánh dấu chờ hoàn tiền nếu đã thanh toán).';
      document.getElementById('cancelInstantExcludeWrap').style.display = hasCg ? 'inline-flex' : 'none';
      const m = document.getElementById('cancelInstantModal');
      m.classList.remove('hidden');
      m.classList.add('flex');
    }

    function openForceCloseModal(btn) {
      document.getElementById('forceCloseBookingId').value = btn.dataset.id;
      document.getElementById('forceCloseCodeLabel').textContent = '#' + btn.dataset.code;
      const cgName = btn.dataset.cgName || 'điều dưỡng';
      const isPaid = btn.dataset.paymentStatus === 'PAID';
      const unpaidBox = document.getElementById('forceCloseUnpaidOptions');
      if (isPaid) {
        unpaidBox.classList.add('hidden');
        document.getElementById('forceCloseDesc').textContent =
          'Ca của ' + cgName + ' đã thanh toán nhưng bị treo quá giờ kết thúc. Xác nhận đóng ca sẽ chốt giờ kết thúc, chuyển đơn sang Đã hoàn thành và giải phóng điều dưỡng nhận ca mới.';
      } else {
        unpaidBox.classList.remove('hidden');
        document.getElementById('forceCloseDesc').textContent =
          'Ca của ' + cgName + ' bị treo quá giờ kết thúc và hiện chưa thanh toán. Vui lòng chọn phương thức chốt ca phù hợp sau khi xác minh với khách hàng.';
      }
      const m = document.getElementById('forceCloseModal');
      m.classList.remove('hidden');
      m.classList.add('flex');
    }

    function openCancelOverdueModal(btn) {
      document.getElementById('cancelOverdueBookingId').value = btn.dataset.id;
      document.getElementById('cancelOverdueCodeLabel').textContent = '#' + btn.dataset.code;
      const hasCg = btn.dataset.hasCg === 'true';
      const cgName = btn.dataset.cgName || '';
      const isPaid = btn.dataset.paymentStatus === 'PAID';
      const refundNote = isPaid
        ? ' Đơn đã thanh toán sẽ tự động chuyển sang Chờ hoàn tiền cho khách hàng.'
        : '';
      document.getElementById('cancelOverdueDesc').textContent = hasCg
        ? ('Đơn đã quá giờ kết thúc nhưng điều dưỡng ' + cgName + ' chưa từng Check-in. Hủy đơn sẽ chuyển sang Đã hủy.' + refundNote)
        : ('Đơn đã quá giờ kết thúc nhưng chưa có điều dưỡng nhận. Hủy đơn sẽ chuyển sang Đã hủy.' + refundNote);
      document.getElementById('cancelOverdueExcludeWrap').style.display = hasCg ? 'inline-flex' : 'none';
      const ovWrap = document.getElementById('cancelOverdueViolationWrap');
      const ovChk = document.getElementById('cancelOverdueRecordViolation');
      const ovSel = document.getElementById('cancelOverdueViolationType');
      if (ovWrap) ovWrap.style.display = hasCg ? 'block' : 'none';
      if (ovChk) ovChk.checked = false;
      if (ovSel) ovSel.classList.add('hidden');
      const m = document.getElementById('cancelOverdueModal');
      m.classList.remove('hidden');
      m.classList.add('flex');
    }

    function goToPage(p) {
      document.getElementById('pageInput').value = p;
      document.getElementById('dispatchFilterForm').submit();
    }

    function closeModal(id) {
      const m = document.getElementById(id);
      m.classList.add('hidden');
      m.classList.remove('flex');
    }
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
