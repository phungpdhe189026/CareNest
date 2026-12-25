<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.1/dist/chart.umd.min.js"></script>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <%-- Helper URL giữ nguyên bộ lọc hiện tại cho Xuất CSV --%>
  <c:url var="csvExportUrl" value="/manager/reports">
    <c:param name="fromDate" value="${fromDate}" />
    <c:param name="toDate" value="${toDate}" />
    <c:param name="district" value="${district}" />
    <c:param name="serviceType" value="${serviceType}" />
    <c:param name="shiftFilter" value="${shiftFilter}" />
    <c:param name="caregiverId" value="${caregiverId}" />
    <c:param name="q" value="${q}" />
    <c:param name="sortBy" value="${sortBy}" />
    <c:param name="export" value="csv" />
  </c:url>

  <main class="flex-1 w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
    <!-- ==================== HEADER & EXPORT ACTIONS ==================== -->
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Báo cáo &amp; Thống kê Vận hành</h1>
        <p class="text-sm text-slate-500">
          Kỳ báo cáo: <strong class="text-slate-800">${fromDate}</strong> &rarr; <strong class="text-slate-800">${toDate}</strong>
          &bull; Theo dõi tổng doanh thu dịch vụ &amp; bán thiết bị, hiệu suất ca chăm sóc và chất lượng điều dưỡng.
        </p>
      </div>

      <div class="no-print flex flex-wrap items-center gap-2">
        <a href="${csvExportUrl}"
           class="px-4 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold shadow-sm transition inline-flex items-center gap-1.5">
          <i class="fa-solid fa-file-csv"></i>
          <span>Xuất CSV / Excel</span>
        </a>
        <button type="button" onclick="window.print()"
                class="px-4 py-2.5 rounded-xl bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-bold shadow-sm transition inline-flex items-center gap-1.5">
          <i class="fa-solid fa-file-pdf text-rose-600"></i>
          <span>In / Xuất PDF</span>
        </button>
      </div>
    </div>

    <!-- ==================== 1. FILTER & ACTION BAR ==================== -->
    <form id="reportFilterForm" action="${pageContext.request.contextPath}/manager/reports" method="GET"
          class="no-print bg-white rounded-3xl border border-slate-200 p-5 shadow-sm space-y-4">
      <input type="hidden" name="preset" id="presetInput" value="${preset}" />
      <input type="hidden" name="page" id="pageInput" value="1" />

      <!-- Hàng 1: Mốc thời gian nhanh + Khoảng ngày -->
      <div class="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-4">
        <div class="flex flex-wrap items-center gap-1.5">
          <span class="text-xs font-bold uppercase tracking-wider text-slate-400 mr-1">Kỳ nhanh:</span>
          <button type="button" onclick="applyPreset('TODAY')"
                  class="px-3.5 py-1.5 rounded-xl text-xs font-bold border transition ${preset == 'TODAY' ? 'bg-brand-600 text-white border-brand-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-brand-50 hover:text-brand-700'}">
            Hôm nay
          </button>
          <button type="button" onclick="applyPreset('LAST_7_DAYS')"
                  class="px-3.5 py-1.5 rounded-xl text-xs font-bold border transition ${preset == 'LAST_7_DAYS' ? 'bg-brand-600 text-white border-brand-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-brand-50 hover:text-brand-700'}">
            7 ngày qua
          </button>
          <button type="button" onclick="applyPreset('THIS_MONTH')"
                  class="px-3.5 py-1.5 rounded-xl text-xs font-bold border transition ${preset == 'THIS_MONTH' ? 'bg-brand-600 text-white border-brand-600 shadow-sm' : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-brand-50 hover:text-brand-700'}">
            Tháng này
          </button>
        </div>

        <div class="flex flex-wrap items-center gap-2">
          <label class="text-xs font-semibold text-slate-600">Từ ngày</label>
          <input type="date" name="fromDate" id="fromDateInput" value="${fromDate}"
                 onchange="document.getElementById('presetInput').value='CUSTOM'"
                 class="rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700" />
          <span class="text-xs font-bold text-slate-400">&rarr;</span>
          <label class="text-xs font-semibold text-slate-600">Đến ngày</label>
          <input type="date" name="toDate" id="toDateInput" value="${toDate}"
                 onchange="document.getElementById('presetInput').value='CUSTOM'"
                 class="rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700" />
        </div>
      </div>

      <!-- Hàng 2: Bộ lọc đặc thù chăm sóc tại nhà -->
      <div class="grid sm:grid-cols-2 lg:grid-cols-5 gap-3 items-end">
        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Khu vực / Quận</label>
          <select name="district" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
            <option value="ALL" ${district == 'ALL' ? 'selected' : ''}>Tất cả khu vực</option>
            <c:forEach var="d" items="${districts}">
              <option value="${d}" ${district == d ? 'selected' : ''}>Quận ${d}</option>
            </c:forEach>
          </select>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Gói dịch vụ chăm sóc</label>
          <select name="serviceType" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
            <option value="ALL" ${serviceType == 'ALL' ? 'selected' : ''}>Tất cả gói dịch vụ</option>
            <c:forEach var="st" items="${serviceTypes}">
              <option value="${st}" ${serviceType == st ? 'selected' : ''}><c:out value="${st}" /></option>
            </c:forEach>
          </select>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Trạng thái ca</label>
          <select name="shiftFilter" id="shiftFilterSelect" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
            <option value="ALL" ${shiftFilter == 'ALL' ? 'selected' : ''}>Tất cả ca chăm sóc</option>
            <option value="COMPLETED" ${shiftFilter == 'COMPLETED' ? 'selected' : ''}>Đã hoàn thành</option>
            <option value="IN_PROGRESS" ${shiftFilter == 'IN_PROGRESS' ? 'selected' : ''}>Đang thực hiện / Chờ xử lý</option>
            <option value="CANCELLED" ${shiftFilter == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option>

            <option value="LOW_RATING" ${shiftFilter == 'LOW_RATING' ? 'selected' : ''}>Phản ánh / Đánh giá thấp (&le; 3&#9733;)</option>
          </select>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Caregiver phụ trách</label>
          <select name="caregiverId" id="caregiverSelect" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
            <option value="">Tất cả Caregiver</option>
            <c:forEach var="cg" items="${caregiverOptions}">
              <c:set var="cgIdStr" value="${cg.caregiverId}" />
              <option value="${cg.caregiverId}" ${caregiverId == cgIdStr ? 'selected' : ''}>
                <c:out value="${cg.fullName}" /> (${cg.phone})
              </option>
            </c:forEach>
          </select>
        </div>

        <div class="flex items-center gap-2">
          <a href="${pageContext.request.contextPath}/manager/reports"
             class="px-4 py-2 rounded-xl border border-slate-300 hover:bg-slate-100 text-xs font-semibold text-slate-700 transition">
            Đặt lại
          </a>
          <button type="submit"
                  class="flex-1 px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold shadow-sm transition inline-flex items-center justify-center gap-1.5">
            <i class="fa-solid fa-filter"></i>
            <span>Áp dụng lọc</span>
          </button>
        </div>
      </div>

      <%-- Giữ tham số tìm kiếm/sắp xếp/kích thước trang khi bấm lọc trên --%>
      <input type="hidden" name="q" id="hiddenQ" value="<c:out value='${q}' />" />
      <input type="hidden" name="sortBy" id="hiddenSortBy" value="${sortBy}" />
      <input type="hidden" name="pageSize" id="hiddenPageSize" value="${pageSize}" />
    </form>

    <!-- ==================== 2. KPI SUMMARY CARDS (5 THẺ) ==================== -->
    <div class="grid sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5 gap-4">
      <!-- KPI 1: Tổng doanh thu (Dịch vụ + Thiết bị) -->
      <div class="bg-gradient-to-br from-brand-600 to-teal-700 text-white rounded-2xl p-5 shadow-sm flex flex-col justify-between">
        <div class="flex items-start justify-between gap-2">
          <div class="text-xs font-bold text-teal-100">Tổng doanh thu (DV + Thiết bị)</div>
          <span class="px-2 py-0.5 rounded-full text-[11px] font-bold bg-white/20 text-white">
            ${summary.popCombinedRevenuePct >= 0 ? '+' : ''}${summary.popCombinedRevenuePct}% kỳ trước
          </span>
        </div>
        <div class="text-2xl font-extrabold text-white mt-2">
          <fmt:formatNumber value="${summary.totalCombinedRevenue}" type="number" groupingUsed="true" />đ
        </div>
        <div class="text-[11px] text-teal-100 mt-1.5">
          Dịch vụ: <strong class="text-white"><fmt:formatNumber value="${summary.grossRevenue}" type="number" groupingUsed="true" />đ</strong> &bull;
          Thiết bị: <strong class="text-white"><fmt:formatNumber value="${summary.deviceRevenue}" type="number" groupingUsed="true" />đ</strong>
        </div>
      </div>

      <!-- KPI 2: Doanh thu dịch vụ thực thu -->
      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm flex flex-col justify-between">
        <div class="flex items-start justify-between gap-2">
          <div class="text-xs font-bold text-slate-500">Doanh thu dịch vụ</div>
          <span class="px-2 py-0.5 rounded-full text-[11px] font-bold ${summary.popRevenuePct >= 0 ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'}">
            ${summary.popRevenuePct >= 0 ? '+' : ''}${summary.popRevenuePct}% kỳ trước
          </span>
        </div>
        <div class="text-2xl font-extrabold text-brand-700 mt-2">
          <fmt:formatNumber value="${summary.grossRevenue}" type="number" groupingUsed="true" />đ
        </div>
        <div class="text-xs text-slate-500 mt-1.5">
          Hoa hồng: <strong class="text-brand-700"><fmt:formatNumber value="${summary.platformCommission}" type="number" groupingUsed="true" />đ</strong>
        </div>
      </div>

      <!-- KPI 3: Doanh thu bán thiết bị -->
      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm flex flex-col justify-between">
        <div class="flex items-start justify-between gap-2">
          <div class="text-xs font-bold text-slate-500">Doanh thu bán thiết bị</div>
          <span class="px-2 py-0.5 rounded-full text-[11px] font-bold ${summary.popDeviceRevenuePct >= 0 ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'}">
            ${summary.popDeviceRevenuePct >= 0 ? '+' : ''}${summary.popDeviceRevenuePct}% kỳ trước
          </span>
        </div>
        <div class="text-2xl font-extrabold text-indigo-700 mt-2">
          <fmt:formatNumber value="${summary.deviceRevenue}" type="number" groupingUsed="true" />đ
        </div>
        <div class="text-xs text-slate-500 mt-1.5">
          Đã bán: <strong class="text-indigo-700">${summary.soldDeviceQty} thiết bị</strong> (${summary.paidDeviceOrders} đơn)
        </div>
      </div>

      <!-- KPI 4: Tổng ca & Tỷ lệ hoàn thành -->
      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm flex flex-col justify-between">
        <div class="flex items-start justify-between gap-2">
          <div class="text-xs font-bold text-slate-500">Tổng ca &amp; Hoàn thành</div>
          <span class="px-2 py-0.5 rounded-full text-[11px] font-bold ${summary.popTotalPct >= 0 ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'}">
            ${summary.popTotalPct >= 0 ? '+' : ''}${summary.popTotalPct}% kỳ trước
          </span>
        </div>
        <div class="text-2xl font-extrabold text-slate-900 mt-2">
          ${summary.totalBookings} ca
          <span class="text-xs font-bold ${summary.completionRate >= 85 ? 'text-emerald-600' : (summary.completionRate >= 65 ? 'text-amber-600' : 'text-rose-600')}">
            (${summary.completionRate}%)
          </span>
        </div>
        <div class="text-xs text-slate-500 mt-1.5">
          Đúng giờ: <strong class="text-slate-800">${summary.onTimeRate}%</strong> &bull;
          Hủy: <strong class="text-rose-600">${summary.cancelledBookings}</strong>
        </div>
      </div>

      <!-- KPI 5: Điểm đánh giá & Phản ánh -->
      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm flex flex-col justify-between">
        <div class="flex items-start justify-between gap-2">
          <div class="text-xs font-bold text-slate-500">Chất lượng &amp; Đánh giá</div>
          <span class="px-2 py-0.5 rounded-full text-[11px] font-bold ${summary.popRatingDiff >= 0 ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'}">
            ${summary.popRatingDiff >= 0 ? '+' : ''}${summary.popRatingDiff} &#9733;
          </span>
        </div>
        <div class="flex items-baseline justify-between mt-2">
          <div class="text-2xl font-extrabold text-amber-500">
            ${summary.avgRating} <i class="fa-solid fa-star text-base"></i>
            <span class="text-xs font-semibold text-slate-400">(${summary.totalReviews} lượt)</span>
          </div>
          <c:if test="${summary.lowRatingCount > 0}">
            <button type="button" onclick="quickShiftFilter('LOW_RATING')"
                    class="no-print text-[11px] font-bold text-amber-700 hover:underline">
              Xem &le;3&#9733;
            </button>
          </c:if>
        </div>
        <div class="text-xs text-slate-500 mt-1.5">
          Tỷ lệ phản ánh (&le;3&#9733;): <strong class="${summary.lowRatingRate > 5 ? 'text-rose-600' : 'text-slate-700'}">${summary.lowRatingRate}% (${summary.lowRatingCount} ca)</strong>
        </div>
      </div>
    </div>

    <!-- ==================== 3. DATA VISUALIZATION (CHART.JS) ==================== -->
    <div class="grid grid-cols-1 xl:grid-cols-12 gap-6">
      <!-- Biểu đồ 1: Xu hướng Số ca & Doanh thu -->
      <div class="xl:col-span-8 bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 class="text-base font-bold text-slate-900">Xu hướng Số ca chăm sóc &amp; Doanh thu theo thời gian</h2>
            <p class="text-xs text-slate-500">Đối chiếu số lượng ca hoàn thành/hủy (cột trái) và doanh thu thực thu (đường phải)</p>
          </div>
          <span class="px-3 py-1 rounded-full bg-slate-100 text-slate-600 text-xs font-semibold">
            Tự động gom nhóm theo kỳ lọc
          </span>
        </div>
        <div class="h-72 w-full">
          <canvas id="trendComboChart"></canvas>
        </div>
      </div>

      <!-- Biểu đồ 2: Cơ cấu Trạng thái / Gói dịch vụ -->
      <div class="xl:col-span-4 bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4 flex flex-col justify-between">
        <div class="flex items-center justify-between gap-2">
          <h2 class="text-base font-bold text-slate-900">Cơ cấu Vận hành</h2>
          <div class="no-print inline-flex rounded-xl bg-slate-100 p-1 text-xs font-bold">
            <button type="button" id="tabStatusBtn" onclick="switchDoughnut('status')"
                    class="px-2.5 py-1 rounded-lg bg-white text-slate-900 shadow-xs transition">
              Trạng thái
            </button>
            <button type="button" id="tabServiceBtn" onclick="switchDoughnut('service')"
                    class="px-2.5 py-1 rounded-lg text-slate-600 hover:text-slate-900 transition">
              Gói dịch vụ
            </button>
          </div>
        </div>
        <div class="h-64 w-full flex items-center justify-center">
          <canvas id="distributionDoughnutChart"></canvas>
        </div>
        <p class="text-[11px] text-slate-400 text-center">Bấm chuyển tab để xem tỷ trọng theo Trạng thái ca hoặc Gói dịch vụ.</p>
      </div>
    </div>

    <!-- ==================== 3B. BÁO CÁO DOANH THU BÁN THIẾT BỊ ==================== -->
    <div class="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
      <div class="px-6 py-4 border-b border-slate-100 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 class="text-base font-bold text-slate-900">
            <i class="fa-solid fa-watch-smart text-indigo-600 mr-1.5"></i> Báo cáo Doanh thu Bán thiết bị
          </h2>
          <p class="text-xs text-slate-500">
            Kỳ ${fromDate} &rarr; ${toDate} &bull; Đã bán <strong>${summary.soldDeviceQty}</strong> thiết bị (${summary.paidDeviceOrders} đơn thành công)
          </p>
        </div>
        <div class="px-4 py-2 rounded-2xl bg-indigo-50 border border-indigo-200 text-xs font-bold text-indigo-800">
          Tổng doanh thu thiết bị: <span class="text-sm font-extrabold"><fmt:formatNumber value="${summary.deviceRevenue}" type="number" groupingUsed="true" />đ</span>
        </div>
      </div>
      <div class="overflow-x-auto">
        <table class="w-full text-sm text-left">
          <thead class="bg-slate-50 text-xs font-bold uppercase text-slate-500 border-b border-slate-200">
            <tr>
              <th class="px-5 py-3">Mã đơn</th>
              <th class="px-5 py-3">Thiết bị &amp; Model</th>
              <th class="px-5 py-3 text-center">Số lượng</th>
              <th class="px-5 py-3">Người nhận</th>
              <th class="px-5 py-3">Trạng thái</th>
              <th class="px-5 py-3">Ngày đặt</th>
              <th class="px-5 py-3 text-right">Doanh thu</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <c:forEach var="d" items="${deviceOrders}">
              <tr class="hover:bg-slate-50/70 transition">
                <td class="px-5 py-3 font-mono text-xs font-bold text-slate-800">#<c:out value="${d.orderCode}" /></td>
                <td class="px-5 py-3">
                  <div class="font-bold text-slate-900"><c:out value="${d.deviceName}" /></div>
                  <div class="text-xs text-slate-500"><c:out value="${d.model}" /></div>
                </td>
                <td class="px-5 py-3 text-center font-bold text-slate-800">${d.quantity}</td>
                <td class="px-5 py-3">
                  <div class="text-xs font-semibold text-slate-800"><c:out value="${d.receiverName}" /> (<c:out value="${d.receiverPhone}" />)</div>
                  <div class="text-[11px] text-slate-500 max-w-xs truncate" title="${d.deliveryAddress}"><c:out value="${d.deliveryAddress}" /></div>
                </td>
                <td class="px-5 py-3 whitespace-nowrap">
                  <span class="px-2.5 py-0.5 rounded-full text-[11px] font-bold ${d.orderStatus == 'DELIVERED' ? 'bg-emerald-100 text-emerald-800' : 'bg-indigo-100 text-indigo-800'}">
                    <c:choose>
                      <c:when test="${d.orderStatus == 'DELIVERED'}">Đã giao hàng</c:when>
                      <c:when test="${d.orderStatus == 'SHIPPING'}">Đang giao</c:when>
                      <c:when test="${d.orderStatus == 'CONFIRMED'}">Đã xác nhận</c:when>
                      <c:otherwise>${d.orderStatus}</c:otherwise>
                    </c:choose>
                  </span>
                  <div class="text-[11px] text-emerald-700 font-semibold mt-0.5">
                    ${d.paymentStatus == 'PAID' ? 'Đã thanh toán' : 'Thu khi giao (COD)'}
                  </div>
                </td>
                <td class="px-5 py-3 text-xs text-slate-500 whitespace-nowrap">
                  <fmt:formatDate value="${d.createdAt}" pattern="HH:mm dd/MM/yyyy" />
                </td>
                <td class="px-5 py-3 text-right font-extrabold text-indigo-700 whitespace-nowrap">
                  <fmt:formatNumber value="${d.totalAmount}" type="number" groupingUsed="true" />đ
                </td>
              </tr>
            </c:forEach>
            <c:if test="${empty deviceOrders}">
              <tr>
                <td colspan="7" class="px-6 py-8 text-center text-slate-400 text-xs font-semibold">
                  Chưa có đơn bán thiết bị thành công nào trong kỳ báo cáo này.
                </td>
              </tr>
            </c:if>
          </tbody>
        </table>
      </div>
    </div>

    <!-- ==================== 4. DETAILED DATA TABLE ==================== -->
    <div class="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
      <!-- Thanh công cụ trên bảng: Tìm kiếm, Sắp xếp, Số dòng/trang -->
      <div class="px-6 py-4 border-b border-slate-100 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 class="text-base font-bold text-slate-900">Bảng dữ liệu đối soát ca chăm sóc chi tiết</h2>
          <p class="text-xs text-slate-500">
            Hiển thị <strong>${startItem}&ndash;${endItem}</strong> trên tổng <strong>${totalRows}</strong> ca phù hợp bộ lọc
          </p>
        </div>

        <div class="no-print flex flex-wrap items-center gap-2">
          <div class="relative">
            <i class="fa-solid fa-magnifying-glass text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 text-xs"></i>
            <input type="text" id="tableSearchInput" maxlength="100" value="<c:out value='${q}' />"
                   onkeydown="if(event.key==='Enter'){applyTableControls();}"
                   placeholder="Mã ca, Elderly, Giám hộ, ĐD..."
                   class="rounded-xl border border-slate-300 pl-8 pr-3 py-1.5 text-xs w-56" />
          </div>

          <select id="tableSortSelect" onchange="applyTableControls()"
                  class="rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700">
            <option value="start_desc" ${sortBy == 'start_desc' ? 'selected' : ''}>Thời gian: Mới nhất</option>
            <option value="start_asc" ${sortBy == 'start_asc' ? 'selected' : ''}>Thời gian: Cũ nhất</option>
            <option value="amount_desc" ${sortBy == 'amount_desc' ? 'selected' : ''}>Giá trị ca: Cao &rarr; Thấp</option>
            <option value="amount_asc" ${sortBy == 'amount_asc' ? 'selected' : ''}>Giá trị ca: Thấp &rarr; Cao</option>
            <option value="rating_asc" ${sortBy == 'rating_asc' ? 'selected' : ''}>Đánh giá: Thấp &rarr; Cao</option>
            <option value="rating_desc" ${sortBy == 'rating_desc' ? 'selected' : ''}>Đánh giá: Cao &rarr; Thấp</option>
          </select>

          <select id="tablePageSizeSelect" onchange="applyTableControls()"
                  class="rounded-xl border border-slate-300 px-2.5 py-1.5 text-xs font-semibold text-slate-700">
            <option value="10" ${pageSize == 10 ? 'selected' : ''}>10 dòng</option>
            <option value="25" ${pageSize == 25 ? 'selected' : ''}>25 dòng</option>
            <option value="50" ${pageSize == 50 ? 'selected' : ''}>50 dòng</option>
          </select>

          <button type="button" onclick="applyTableControls()"
                  class="px-3.5 py-1.5 rounded-xl bg-slate-800 hover:bg-slate-900 text-white text-xs font-bold transition">
            Tìm
          </button>
        </div>
      </div>

      <!-- Bảng dữ liệu -->
      <div class="overflow-x-auto">
        <table class="w-full text-sm text-left">
          <thead class="bg-slate-50 text-xs font-bold uppercase text-slate-500 border-b border-slate-200">
            <tr>
              <th class="px-5 py-3.5">Mã ca &amp; Gói</th>
              <th class="px-5 py-3.5">Thời gian ca</th>
              <th class="px-5 py-3.5">Người cao tuổi</th>
              <th class="px-5 py-3.5">Người giám hộ</th>
              <th class="px-5 py-3.5">Caregiver phụ trách</th>
              <th class="px-5 py-3.5">Trạng thái ca</th>
              <th class="px-5 py-3.5 text-right">Giá trị ca</th>
              <th class="px-5 py-3.5 text-center">Đánh giá</th>
              <th class="no-print px-5 py-3.5 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <c:forEach var="r" items="${rows}">
              <c:set var="isLowRev" value="${not empty r.reviewRating && r.reviewRating <= 3}" />
              <tr class="transition ${isLowRev ? 'bg-amber-50/40 hover:bg-amber-50/80' : 'hover:bg-slate-50/70'}">
                <!-- 1. Mã ca & Gói -->
                <td class="px-5 py-3.5">
                  <div class="font-extrabold text-slate-900">#<c:out value="${r.bookingCode}" /></div>
                  <div class="text-[11px] font-semibold text-brand-700 mt-0.5"><c:out value="${r.serviceName}" /></div>
                </td>

                <!-- 2. Thời gian ca -->
                <td class="px-5 py-3.5 whitespace-nowrap">
                  <div class="text-xs font-bold text-slate-800">
                    <span class="font-normal text-slate-500">Dự kiến:</span>
                    <fmt:formatDate value="${r.startTime}" pattern="HH:mm" /> &ndash; <fmt:formatDate value="${r.endTime}" pattern="HH:mm" />
                    <span class="font-normal text-slate-500">(<fmt:formatDate value="${r.startTime}" pattern="dd/MM/yyyy" />)</span>
                  </div>
                  <c:choose>
                    <c:when test="${not empty r.checkinTime}">
                      <div class="text-[11px] text-emerald-700 font-semibold mt-0.5">
                        In: <fmt:formatDate value="${r.checkinTime}" pattern="HH:mm" />
                        <c:if test="${not empty r.checkoutTime}">
                          &bull; Out: <fmt:formatDate value="${r.checkoutTime}" pattern="HH:mm" />
                          <c:if test="${not empty r.actualDurationDisplay}">(${r.actualDurationDisplay})</c:if>
                        </c:if>
                        <c:choose>
                          <c:when test="${not empty r.lateMinutes && r.lateMinutes > 10}">
                            <span class="ml-1 px-1.5 py-0.5 rounded bg-rose-100 text-rose-700 font-bold">Trễ ${r.lateMinutes}p</span>
                          </c:when>
                          <c:when test="${r.earlyCheckedInMinutes > 30}">
                            <span class="ml-1 px-1.5 py-0.5 rounded bg-sky-100 text-sky-800 font-bold">Sớm ${r.earlyCheckedInMinutes}p</span>
                          </c:when>
                        </c:choose>
                      </div>
                    </c:when>
                    <c:otherwise>
                      <div class="text-[11px] text-slate-400 mt-0.5">Chưa Check-in</div>
                    </c:otherwise>
                  </c:choose>
                </td>

                <!-- 3. Người cao tuổi -->
                <td class="px-5 py-3.5">
                  <div class="font-semibold text-slate-900">
                    <c:out value="${r.recipientName}" />
                    <c:if test="${not empty r.recipientAge}">
                      <span class="text-xs font-normal text-slate-500">(${r.recipientAge}t)</span>
                    </c:if>
                  </div>
                  <div class="text-xs text-slate-500 max-w-[180px] truncate" title="${r.pickupAddress}">
                    <c:out value="${r.pickupAddress}" />
                  </div>
                </td>

                <!-- 4. Người giám hộ -->
                <td class="px-5 py-3.5 whitespace-nowrap">
                  <div class="font-medium text-slate-800"><c:out value="${r.guardianName}" /></div>
                  <div class="text-xs text-slate-500"><c:out value="${r.guardianPhone}" /></div>
                </td>

                <!-- 5. Caregiver -->
                <td class="px-5 py-3.5 whitespace-nowrap">
                  <c:choose>
                    <c:when test="${not empty r.caregiverId}">
                      <button type="button" onclick="filterByCaregiver('${r.caregiverId}')"
                              class="text-left font-semibold text-slate-900 hover:text-brand-700 hover:underline">
                        <c:out value="${r.caregiverName}" />
                      </button>
                      <div class="text-xs text-slate-500">
                        <c:out value="${r.caregiverPhone}" />
                        <c:if test="${not empty r.caregiverRating}">
                          &bull; <span class="text-amber-500 font-bold">${r.caregiverRating}&#9733;</span>
                        </c:if>
                      </div>
                    </c:when>
                    <c:otherwise>
                      <span class="text-xs italic text-slate-400">Chưa phân công</span>
                    </c:otherwise>
                  </c:choose>
                </td>

                <!-- 6. Trạng thái ca -->
                <td class="px-5 py-3.5 whitespace-nowrap">
                  <div>
                    <c:choose>
                      <c:when test="${r.bookingStatus == 'COMPLETED'}">
                        <span class="px-2.5 py-0.5 rounded-full bg-emerald-100 text-emerald-800 text-[11px] font-bold">Hoàn thành</span>
                      </c:when>
                      <c:when test="${r.bookingStatus == 'CANCELLED'}">
                        <span class="px-2.5 py-0.5 rounded-full bg-rose-100 text-rose-800 text-[11px] font-bold">Đã hủy</span>
                      </c:when>
                      <c:when test="${r.bookingStatus == 'IN_PROGRESS'}">
                        <span class="px-2.5 py-0.5 rounded-full bg-sky-100 text-sky-800 text-[11px] font-bold">Đang thực hiện</span>
                      </c:when>
                      <c:otherwise>
                        <span class="px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-700 text-[11px] font-bold">${r.bookingStatus}</span>
                      </c:otherwise>
                    </c:choose>
                  </div>
                </td>

                <!-- 7. Giá trị ca -->
                <td class="px-5 py-3.5 text-right whitespace-nowrap">
                  <div class="font-extrabold text-slate-900">
                    <fmt:formatNumber value="${r.totalAmount}" type="number" groupingUsed="true" />đ
                  </div>
                  <div class="text-[11px] text-slate-500">
                    ĐD: <fmt:formatNumber value="${r.caregiverPayout}" type="number" groupingUsed="true" />đ
                    &bull; <span class="${r.paymentStatus == 'PAID' ? 'text-emerald-600 font-bold' : 'text-amber-600 font-semibold'}">${r.paymentStatus}</span>
                  </div>
                </td>

                <!-- 8. Đánh giá -->
                <td class="px-5 py-3.5 text-center whitespace-nowrap">
                  <c:choose>
                    <c:when test="${not empty r.reviewRating}">
                      <span class="px-2.5 py-1 rounded-full text-xs font-extrabold ${r.reviewRating <= 3 ? 'bg-amber-100 text-amber-800 border border-amber-300' : 'bg-slate-100 text-slate-800'}">
                        ${r.reviewRating} <i class="fa-solid fa-star text-amber-500"></i>
                      </span>
                    </c:when>
                    <c:otherwise>
                      <span class="text-xs text-slate-300">&mdash;</span>
                    </c:otherwise>
                  </c:choose>
                </td>

                <!-- 9. Thao tác (Drill-down Drawer & Điều phối) -->
                <td class="no-print px-5 py-3.5 text-right whitespace-nowrap">
                  <fmt:formatDate value="${r.startTime}" pattern="HH:mm" var="fmtStartHm"/>
                  <fmt:formatDate value="${r.endTime}" pattern="HH:mm" var="fmtEndHm"/>
                  <fmt:formatDate value="${r.startTime}" pattern="dd/MM/yyyy" var="fmtStartDate"/>
                  <c:set var="drwScheduledStr" value="${fmtStartHm} - ${fmtEndHm} (${fmtStartDate})"/>
                  <c:choose>
                    <c:when test="${not empty r.checkinTime}">
                      <fmt:formatDate value="${r.checkinTime}" pattern="HH:mm dd/MM" var="fmtInHm"/>
                      <c:set var="drwActualStr" value="In ${fmtInHm}"/>
                      <c:if test="${not empty r.checkoutTime}">
                        <fmt:formatDate value="${r.checkoutTime}" pattern="HH:mm dd/MM" var="fmtOutHm"/>
                        <c:set var="drwActualStr" value="${drwActualStr} - Out ${fmtOutHm}"/>
                        <c:if test="${not empty r.actualDurationDisplay}">
                          <c:set var="drwActualStr" value="${drwActualStr} (${r.actualDurationDisplay})"/>
                        </c:if>
                      </c:if>
                      <c:if test="${not empty r.checkinMethodDisplay}">
                        <c:set var="drwActualStr" value="${drwActualStr} • ${r.checkinMethodDisplay}"/>
                      </c:if>
                    </c:when>
                    <c:otherwise>
                      <c:set var="drwActualStr" value="Chưa Check-in"/>
                    </c:otherwise>
                  </c:choose>
                  <button type="button"
                          onclick="openDetailDrawer(this)"
                          data-code="<c:out value='${r.bookingCode}' />"
                          data-service="<c:out value='${r.serviceName}' />"
                          data-scheduled="<c:out value='${drwScheduledStr}' />"
                          data-actual="<c:out value='${drwActualStr}' />"
                          data-status="<c:out value='${r.bookingStatus}' />"
                          data-elderly="<c:out value='${r.recipientName}' />"
                          data-chronic="<c:out value='${not empty r.chronicConditions ? r.chronicConditions : "Không ghi nhận"}' />"
                          data-guardian="<c:out value='${r.guardianName}' /> (<c:out value='${r.guardianPhone}' />)"
                          data-caregiver="<c:out value='${r.caregiverName}' />"
                          data-incidents="<c:out value='${not empty r.minorIncidents ? r.minorIncidents : "Không có"}' />"
                          data-summary="<c:out value='${not empty r.healthSummary ? r.healthSummary : "Chưa có báo cáo sau ca"}' />"
                          data-rating="${not empty r.reviewRating ? r.reviewRating : ''}"
                          data-comment="<c:out value='${not empty r.reviewComment ? r.reviewComment : ""}' />"
                          data-reply="<c:out value='${not empty r.staffReply ? r.staffReply : ""}' />"
                          class="px-3 py-1.5 rounded-xl bg-brand-50 hover:bg-brand-100 text-brand-700 border border-brand-200 text-xs font-bold transition">
                    <i class="fa-solid fa-eye mr-1"></i> Chi tiết
                  </button>
                </td>
              </tr>
            </c:forEach>

            <c:if test="${empty rows}">
              <tr>
                <td colspan="9" class="px-6 py-12 text-center text-slate-400">
                  <i class="fa-regular fa-folder-open text-3xl mb-2 block"></i>
                  <span class="text-sm font-semibold">Không tìm thấy ca chăm sóc nào khớp với bộ lọc hiện tại.</span>
                </td>
              </tr>
            </c:if>
          </tbody>
        </table>
      </div>

      <!-- Phân trang Server-side giữ nguyên Filter -->
      <c:if test="${totalPages > 1}">
        <div class="no-print px-6 py-4 border-t border-slate-100 flex flex-wrap items-center justify-between gap-3">
          <div class="text-xs text-slate-500">Trang <strong>${page}</strong> / <strong>${totalPages}</strong></div>
          <div class="flex flex-wrap items-center gap-1.5">
            <c:if test="${page > 1}">
              <button type="button" onclick="goToPage(${page - 1})"
                      class="px-3 py-1.5 rounded-xl border border-slate-300 hover:bg-slate-100 text-xs font-bold text-slate-700">
                &laquo; Trước
              </button>
            </c:if>
            <c:forEach var="p" begin="1" end="${totalPages}">
              <c:if test="${p == 1 || p == totalPages || (p >= page - 2 && p <= page + 2)}">
                <button type="button" onclick="goToPage(${p})"
                        class="px-3 py-1.5 rounded-xl border text-xs font-bold transition ${p == page ? 'bg-brand-600 text-white border-brand-600' : 'border-slate-200 text-slate-700 hover:bg-slate-100'}">
                  ${p}
                </button>
              </c:if>
            </c:forEach>
            <c:if test="${page < totalPages}">
              <button type="button" onclick="goToPage(${page + 1})"
                      class="px-3 py-1.5 rounded-xl border border-slate-300 hover:bg-slate-100 text-xs font-bold text-slate-700">
                Sau &raquo;
              </button>
            </c:if>
          </div>
        </div>
      </c:if>
    </div>
  </main>

  <!-- ==================== 5. SLIDE-OVER DRAWER (DRILL-DOWN CHI TIẾT CA & SỨC KHỎE) ==================== -->
  <div id="detailDrawerOverlay" class="no-print fixed inset-0 z-50 hidden bg-slate-900/40 backdrop-blur-xs justify-end">
    <div class="bg-white w-full max-w-lg h-full shadow-2xl flex flex-col justify-between overflow-y-auto p-6 space-y-6">
      <div class="space-y-5">
        <div class="flex items-center justify-between border-b border-slate-100 pb-4">
          <div>
            <span class="text-xs font-bold uppercase tracking-wider text-brand-600">Chi tiết ca chăm sóc</span>
            <h3 id="drwCode" class="text-xl font-extrabold text-slate-900 mt-0.5">#BK</h3>
          </div>
          <button type="button" onclick="closeDetailDrawer()"
                  class="w-9 h-9 rounded-xl bg-slate-100 hover:bg-slate-200 text-slate-600 flex items-center justify-center text-lg">
            &times;
          </button>
        </div>

        <!-- Thông tin hành chính -->
        <div class="rounded-2xl bg-slate-50 border border-slate-200/80 p-4 space-y-2 text-sm">
          <div class="flex justify-between"><span class="text-slate-500">Gói dịch vụ:</span><strong id="drwService" class="text-slate-900 text-right"></strong></div>
          <div class="flex justify-between"><span class="text-slate-500">Lịch đặt (dự kiến):</span><span id="drwScheduled" class="text-slate-800 font-semibold text-right"></span></div>
          <div class="flex justify-between"><span class="text-slate-500">Thực tế EVV:</span><span id="drwActual" class="text-emerald-700 font-bold text-right"></span></div>
          <div class="flex justify-between"><span class="text-slate-500">Người cao tuổi:</span><strong id="drwElderly" class="text-slate-900"></strong></div>
          <div class="flex justify-between"><span class="text-slate-500">Bệnh nền:</span><span id="drwChronic" class="text-slate-700 text-right"></span></div>
          <div class="flex justify-between"><span class="text-slate-500">Người giám hộ:</span><span id="drwGuardian" class="text-slate-800 font-semibold"></span></div>
          <div class="flex justify-between"><span class="text-slate-500">Caregiver:</span><span id="drwCaregiver" class="text-brand-700 font-bold"></span></div>
        </div>

        <div class="rounded-2xl bg-amber-50/60 border border-amber-200/80 p-3.5 text-xs space-y-1.5">
          <div><strong class="text-slate-700">S&#7921; c&#7889; nh&#7887;:</strong> <span id="drwIncidents" class="text-slate-700"></span></div>
          <div><strong class="text-slate-700">T&#243;m t&#7855;t sau ca:</strong> <span id="drwSummary" class="text-slate-800"></span></div>
        </div>

        <div id="drwReviewBox" class="space-y-2 hidden">
          <h4 class="text-sm font-extrabold text-slate-900">
            <i class="fa-solid fa-star text-amber-500 mr-1.5"></i> Đánh giá từ gia đình (<span id="drwRating"></span>&#9733;)
          </h4>
          <div id="drwComment" class="rounded-2xl bg-slate-50 border border-slate-200 p-3.5 text-xs text-slate-800"></div>
          <div id="drwReplyBox" class="rounded-2xl bg-brand-50 border border-brand-200 p-3 text-xs text-brand-900 hidden">
            <strong>Phản hồi CSKH:</strong> <span id="drwReply"></span>
          </div>
        </div>
      </div>

      <!-- Luồng điều phối nhanh (Actionable Drill-through) -->
      <div class="border-t border-slate-100 pt-4 flex flex-wrap items-center justify-between gap-2">
        <a id="drwLiveLink" href="${pageContext.request.contextPath}/manager/shifts"
           class="px-4 py-2 rounded-xl bg-slate-100 hover:bg-slate-200 text-xs font-bold text-slate-700 transition inline-flex items-center gap-1.5">
          <i class="fa-solid fa-signal text-emerald-600"></i> Giám sát Live Shifts
        </a>
        <a href="${pageContext.request.contextPath}/manager/accounts"
           class="px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-xs font-bold text-white transition inline-flex items-center gap-1.5">
          <i class="fa-solid fa-users-gear"></i> Điều phối Nhân sự
        </a>
      </div>
    </div>
  </div>

  <script>
    // ===== Filter & Pagination Helpers =====
    function applyPreset(preset) {
      document.getElementById('presetInput').value = preset;
      document.getElementById('fromDateInput').value = '';
      document.getElementById('toDateInput').value = '';
      document.getElementById('pageInput').value = '1';
      document.getElementById('reportFilterForm').submit();
    }

    function quickShiftFilter(val) {
      document.getElementById('shiftFilterSelect').value = val;
      document.getElementById('pageInput').value = '1';
      document.getElementById('reportFilterForm').submit();
    }

    function filterByCaregiver(cgId) {
      document.getElementById('caregiverSelect').value = cgId;
      document.getElementById('pageInput').value = '1';
      document.getElementById('reportFilterForm').submit();
    }

    function applyTableControls() {
      document.getElementById('hiddenQ').value = document.getElementById('tableSearchInput').value;
      document.getElementById('hiddenSortBy').value = document.getElementById('tableSortSelect').value;
      document.getElementById('hiddenPageSize').value = document.getElementById('tablePageSizeSelect').value;
      document.getElementById('pageInput').value = '1';
      document.getElementById('reportFilterForm').submit();
    }

    function goToPage(p) {
      document.getElementById('pageInput').value = p;
      document.getElementById('reportFilterForm').submit();
    }

    // ===== Slide-over Detail Drawer =====
    function openDetailDrawer(btn) {
      const d = btn.dataset;
      document.getElementById('drwCode').textContent = '#' + d.code + ' (' + d.status + ')';
      document.getElementById('drwService').textContent = d.service;
      document.getElementById('drwScheduled').textContent = d.scheduled || '--';
      document.getElementById('drwActual').textContent = d.actual || '--';
      document.getElementById('drwElderly').textContent = d.elderly;
      document.getElementById('drwChronic').textContent = d.chronic;
      document.getElementById('drwGuardian').textContent = d.guardian;
      document.getElementById('drwCaregiver').textContent = d.caregiver;
      document.getElementById('drwIncidents').textContent = d.incidents;
      document.getElementById('drwSummary').textContent = d.summary;

      const revBox = document.getElementById('drwReviewBox');
      if (d.rating) {
        revBox.classList.remove('hidden');
        document.getElementById('drwRating').textContent = d.rating;
        document.getElementById('drwComment').textContent = d.comment || '(Không có nhận xét văn bản)';
        const repBox = document.getElementById('drwReplyBox');
        if (d.reply) {
          repBox.classList.remove('hidden');
          document.getElementById('drwReply').textContent = d.reply;
        } else {
          repBox.classList.add('hidden');
        }
      } else {
        revBox.classList.add('hidden');
      }

      document.getElementById('drwLiveLink').href =
        '${pageContext.request.contextPath}/manager/shifts?status=ALL&q=' + encodeURIComponent(d.code);

      const overlay = document.getElementById('detailDrawerOverlay');
      overlay.classList.remove('hidden');
      overlay.classList.add('flex');
    }

    function closeDetailDrawer() {
      const overlay = document.getElementById('detailDrawerOverlay');
      overlay.classList.add('hidden');
      overlay.classList.remove('flex');
    }

    document.getElementById('detailDrawerOverlay').addEventListener('click', function (e) {
      if (e.target === this) closeDetailDrawer();
    });

    // ===== Chart.js Initialization =====
    const trendLabels = ${not empty trendLabelsJson ? trendLabelsJson : '[]'};
    const trendCompleted = ${not empty trendCompletedJson ? trendCompletedJson : '[]'};
    const trendCancelled = ${not empty trendCancelledJson ? trendCancelledJson : '[]'};
    const trendRevenue = ${not empty trendRevenueJson ? trendRevenueJson : '[]'};

    const trendCtx = document.getElementById('trendComboChart').getContext('2d');
    new Chart(trendCtx, {
      data: {
        labels: trendLabels,
        datasets: [
          {
            type: 'bar',
            label: 'Ca hoàn thành',
            data: trendCompleted,
            backgroundColor: 'rgba(16, 185, 129, 0.8)',
            borderRadius: 6,
            yAxisID: 'yCount'
          },
          {
            type: 'bar',
            label: 'Ca đã hủy',
            data: trendCancelled,
            backgroundColor: 'rgba(244, 63, 94, 0.75)',
            borderRadius: 6,
            yAxisID: 'yCount'
          },
          {
            type: 'line',
            label: 'Doanh thu (VNĐ)',
            data: trendRevenue,
            borderColor: '#0D9488',
            backgroundColor: 'rgba(13, 148, 136, 0.12)',
            borderWidth: 2.5,
            tension: 0.3,
            fill: true,
            yAxisID: 'yRevenue'
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        interaction: { mode: 'index', intersect: false },
        scales: {
          yCount: {
            type: 'linear',
            position: 'left',
            beginAtZero: true,
            ticks: { precision: 0 },
            title: { display: true, text: 'Số ca' }
          },
          yRevenue: {
            type: 'linear',
            position: 'right',
            beginAtZero: true,
            grid: { drawOnChartArea: false },
            title: { display: true, text: 'Doanh thu (đ)' }
          }
        }
      }
    });

    const statusData = {
      labels: ${not empty statusLabelsJson ? statusLabelsJson : '[]'},
      values: ${not empty statusValuesJson ? statusValuesJson : '[]'},
      colors: ['#10B981', '#6366F1', '#F43F5E', '#F59E0B']
    };
    const serviceData = {
      labels: ${not empty serviceLabelsJson ? serviceLabelsJson : '[]'},
      values: ${not empty serviceCountsJson ? serviceCountsJson : '[]'},
      colors: ['#0D9488', '#3B82F6', '#8B5CF6', '#F59E0B', '#EC4899', '#64748B']
    };

    const doughCtx = document.getElementById('distributionDoughnutChart').getContext('2d');
    const doughnutChart = new Chart(doughCtx, {
      type: 'doughnut',
      data: {
        labels: statusData.labels,
        datasets: [{
          data: statusData.values,
          backgroundColor: statusData.colors,
          borderWidth: 2,
          borderColor: '#ffffff'
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        cutout: '64%',
        plugins: {
          legend: { position: 'bottom', labels: { boxWidth: 12, font: { size: 11 } } }
        }
      }
    });

    function switchDoughnut(mode) {
      const src = mode === 'service' ? serviceData : statusData;
      doughnutChart.data.labels = src.labels;
      doughnutChart.data.datasets[0].data = src.values;
      doughnutChart.data.datasets[0].backgroundColor = src.colors;
      doughnutChart.update();

      const btnStatus = document.getElementById('tabStatusBtn');
      const btnService = document.getElementById('tabServiceBtn');
      if (mode === 'service') {
        btnService.className = 'px-2.5 py-1 rounded-lg bg-white text-slate-900 shadow-xs transition';
        btnStatus.className = 'px-2.5 py-1 rounded-lg text-slate-600 hover:text-slate-900 transition';
      } else {
        btnStatus.className = 'px-2.5 py-1 rounded-lg bg-white text-slate-900 shadow-xs transition';
        btnService.className = 'px-2.5 py-1 rounded-lg text-slate-600 hover:text-slate-900 transition';
      }
    }
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
