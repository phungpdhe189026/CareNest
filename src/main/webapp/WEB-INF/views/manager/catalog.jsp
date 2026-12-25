<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8 space-y-6">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Quản lý Danh mục &amp; Dịch vụ</h1>
      <p class="text-sm text-slate-500">Manager tạo danh mục, tạo và chỉnh sửa dịch vụ (giá, thời gian làm, mô tả chi tiết).</p>
    </div>

    <%@ include file="/WEB-INF/views/manager/fragments/manager-toast.jspf" %>
    <script>
      document.addEventListener('DOMContentLoaded', function () {
        <c:if test="${param.catSuccess == '1'}">showManagerToast('Tạo danh mục mới thành công!', 'success');</c:if>
        <c:if test="${param.catUpdated == '1'}">showManagerToast('Cập nhật tên danh mục thành công!', 'success');</c:if>
        <c:if test="${param.catDeleted == '1'}">showManagerToast('Đã xóa danh mục!', 'success');</c:if>
        <c:if test="${param.catInUse == '1'}">showManagerToast('Không thể xóa danh mục đang có dịch vụ. Vui lòng chuyển hoặc xóa dịch vụ trước.', 'warning');</c:if>
        <c:if test="${param.catError == 'empty'}">showManagerToast('Tên danh mục không được để trống hoặc chỉ chứa khoảng trắng.', 'error');</c:if>
        <c:if test="${param.catError == 'duplicate'}">showManagerToast('Tên danh mục đã tồn tại. Vui lòng chọn tên khác.', 'error');</c:if>
        <c:if test="${param.catError == 'not_found'}">showManagerToast('Danh mục không tồn tại hoặc đã bị xóa.', 'error');</c:if>
        <c:if test="${param.success == '1'}">showManagerToast('Lưu dịch vụ thành công!', 'success');</c:if>
        <c:if test="${param.catError == 'too_long'}">showManagerToast('Tên danh mục không được vượt quá 100 ký tự.', 'error');</c:if>
<c:if test="${param.error == 'invalid_price'}">showManagerToast('Giá dịch vụ phải lớn hơn 0, tối đa 99.999.999,99 VNĐ và tối đa 2 chữ số thập phân.', 'error');</c:if>
<c:if test="${param.error == 'empty_name'}">showManagerToast('Tên dịch vụ không được để trống và tối đa 150 ký tự.', 'error');</c:if>
<c:if test="${param.error == 'empty_type'}">showManagerToast('Vui lòng chọn danh mục cho dịch vụ.', 'error');</c:if>
<c:if test="${param.error == 'invalid_type'}">showManagerToast('Danh mục dịch vụ không hợp lệ hoặc không tồn tại.', 'error');</c:if>
<c:if test="${param.error == 'invalid_duration'}">showManagerToast('Thời lượng dịch vụ phải từ 0.25 đến 24 giờ.', 'error');</c:if>
<c:if test="${param.error == 'empty_description'}">showManagerToast('Mô tả dịch vụ không được để trống và tối đa 2000 ký tự.', 'error');</c:if>
<c:if test="${param.error == 'duplicate_name'}">showManagerToast('Tên dịch vụ đã tồn tại. Vui lòng chọn tên khác.', 'error');</c:if>
<c:if test="${param.error == 'invalid_fee'}">showManagerToast('Phí hủy muộn phải từ 0% đến 100%.', 'error');</c:if>
<c:if test="${param.error == 'invalid_input'}">showManagerToast('Dữ liệu gửi lên không hợp lệ.', 'error');</c:if>
<c:if test="${param.error == 'server_error'}">showManagerToast('Có lỗi hệ thống xảy ra. Vui lòng thử lại.', 'error');</c:if>
        <c:if test="${param.deleted == '1'}">showManagerToast('Đã xóa dịch vụ thành công!', 'success');</c:if>
        <c:if test="${param.deleteError == 'in_use'}">showManagerToast('Không thể xóa dịch vụ đang có đơn đặt hoặc đã gán cho Caregiver. Bạn có thể chuyển trạng thái sang "Tạm ngưng".', 'warning');</c:if>
      });
    </script>

    <c:set var="showServicesTab" value="${param.tab == 'services' or param.success == '1' or param.deleted == '1' or param.deleteError == 'in_use' or param.error == 'invalid_price' or param.error == 'empty_name' or param.error == 'empty_type' or param.error == 'invalid_type' or param.error == 'invalid_duration' or param.error == 'empty_description' or param.error == 'duplicate_name' or param.error == 'invalid_fee' or param.error == 'invalid_input' or param.error == 'server_error'}" />

    <div class="flex flex-wrap gap-2 bg-slate-100 p-1.5 rounded-2xl w-fit">
      <button type="button" id="tabBtnCategories" onclick="switchCatalogTab('categories', this)"
              class="cat-tab px-4 py-2 rounded-xl text-sm font-bold transition ${showServicesTab ? 'text-slate-600 hover:text-slate-900' : 'bg-white text-brand-700 shadow-sm'}">
        <i class="fa-solid fa-folder-tree mr-1.5"></i> Danh mục
      </button>
      <button type="button" id="tabBtnServices" onclick="switchCatalogTab('services', this)"
              class="cat-tab px-4 py-2 rounded-xl text-sm font-bold transition ${showServicesTab ? 'bg-white text-brand-700 shadow-sm' : 'text-slate-600 hover:text-slate-900'}">
        <i class="fa-solid fa-hand-holding-medical mr-1.5"></i> Dịch vụ
      </button>
    </div>

    <!-- Tab 1: Danh mục -->
    <div id="catalog-tab-categories" class="${showServicesTab ? 'hidden' : ''} space-y-6">
      <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
        <h2 class="text-lg font-bold text-slate-900">Danh mục dịch vụ</h2>
        <%-- Gửi form tạo/sửa/xóa danh mục và dịch vụ lên ManagerServiceController qua POST /manager/services --%>
        <form action="${pageContext.request.contextPath}/manager/services" method="POST" class="flex flex-wrap gap-3 items-end">
          <input type="hidden" name="action" value="create_category" />
          <div class="flex-1 min-w-[240px]">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Tên danh mục mới</label>
            <input type="text" name="categoryName" required maxlength="100" pattern=".*\S.*" title="Tên danh mục không được chỉ chứa khoảng trắng" placeholder="VD: Phục hồi chức năng"
                 onchange="this.value = this.value.trim()"
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <button type="submit" class="px-5 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition">
            <i class="fa-solid fa-folder-plus mr-1"></i> Tạo danh mục
          </button>
        </form>

        <div class="overflow-x-auto border border-slate-200 rounded-2xl">
          <table class="w-full text-sm text-left">
            <thead class="bg-slate-50 text-slate-600 font-semibold border-b border-slate-200">
              <tr>
                <th class="px-4 py-3 whitespace-nowrap">STT</th>
                <th class="px-4 py-3">Tên danh mục</th>
                <th class="px-4 py-3 text-center whitespace-nowrap">Số lượng dịch vụ</th>
                <th class="px-4 py-3 text-right whitespace-nowrap">Thao tác</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <c:forEach var="cat" items="${categories}" varStatus="catSt">
                <c:set var="catCount" value="0" />
                <c:forEach var="srv" items="${services}">
                  <c:if test="${fn:toLowerCase(srv.serviceType) == fn:toLowerCase(cat)}">
                    <c:set var="catCount" value="${catCount + 1}" />
                  </c:if>
                </c:forEach>
                <tr class="hover:bg-slate-50/70 transition">
                  <td class="px-4 py-3 whitespace-nowrap text-slate-500 font-medium">${catSt.count}</td>
                  <td class="px-4 py-3 font-semibold text-slate-800">
                    <span id="catText_${catSt.index}"><c:out value="${cat.replace('_', ' ')}"/></span>
                    <form id="catForm_${catSt.index}" action="${pageContext.request.contextPath}/manager/services" method="POST" class="hidden flex items-center gap-2">
                      <input type="hidden" name="action" value="rename_category" />
                      <input type="hidden" name="oldCategoryName" value="<c:out value='${cat}'/>" />
                      <input type="text" name="newCategoryName" value="<c:out value='${cat}'/>" required maxlength="100" pattern=".*\S.*" title="Tên danh mục không được chỉ chứa khoảng trắng"
                             onchange="this.value = this.value.trim()"
                             class="rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-semibold text-slate-800 w-52" />
                      <button type="submit" class="px-2.5 py-1 rounded-lg bg-brand-600 text-white hover:bg-brand-700 text-xs font-semibold">
                        Lưu
                      </button>
                      <button type="button" onclick="toggleCatEdit(${catSt.index}, false)"
                              class="px-2.5 py-1 rounded-lg border border-slate-300 text-slate-600 hover:bg-slate-100 text-xs font-semibold">
                        Hủy
                      </button>
                    </form>
                  </td>
                  <td class="px-4 py-3 text-center whitespace-nowrap">
                    <span class="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold bg-slate-100 text-slate-700">
                      ${catCount} dịch vụ
                    </span>
                  </td>
                  <td class="px-4 py-3 text-right whitespace-nowrap space-x-2">
                    <button type="button" onclick="toggleCatEdit(${catSt.index}, true)"
                            class="px-2.5 py-1 rounded-lg bg-brand-50 text-brand-700 hover:bg-brand-100 text-xs font-semibold">
                      <i class="fa-solid fa-pen mr-1"></i> Sửa
                    </button>
                    <form action="${pageContext.request.contextPath}/manager/services" method="POST" class="inline"
                          data-name="<c:out value='${cat.replace("_", " ")}'/>"
                          onsubmit="return confirm('Xóa danh mục ' + (this.dataset.name || '') + '?');">
                      <input type="hidden" name="action" value="delete_category" />
                      <input type="hidden" name="categoryName" value="<c:out value='${cat}'/>" />
                      <button type="submit" class="px-2.5 py-1 rounded-lg bg-red-50 text-red-700 hover:bg-red-100 text-xs font-semibold">
                        <i class="fa-solid fa-trash mr-1"></i> Xóa
                      </button>
                    </form>
                  </td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- Tab 2: Dịch vụ -->
    <div id="catalog-tab-services" class="${showServicesTab ? '' : 'hidden'} space-y-5">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 class="text-lg font-bold text-slate-900">Danh sách dịch vụ</h2>
          <p class="text-xs text-slate-500">Tìm kiếm, lọc và quản lý các gói dịch vụ chăm sóc.</p>
        </div>
        <button type="button" onclick="openCreateServiceModal()"
                class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition">
          <i class="fa-solid fa-plus"></i> Thêm dịch vụ mới
        </button>
      </div>

      <!-- Thanh Tìm kiếm & lọc (thu gọn mặc định giống tab Nhân sự) -->
      <div class="bg-white rounded-3xl border border-slate-200 p-5 shadow-sm space-y-3">
        <div class="flex items-center justify-between">
          <button type="button" onclick="toggleServiceFilters()" class="w-full flex items-center justify-between text-left">
            <span class="text-sm font-bold text-slate-800 flex items-center gap-2">
              <i class="fa-solid fa-filter text-brand-600" aria-hidden="true"></i>
              <span>Tìm kiếm &amp; lọc</span>
            </span>
            <i id="serviceFiltersChevron" class="fa-solid fa-chevron-down text-xs text-slate-400 transition-transform"></i>
          </button>
        </div>
        <div id="serviceFiltersBody" class="hidden pt-2 border-t border-slate-100 flex flex-wrap items-end gap-3">
          <div class="flex-1 min-w-48">
            <label for="serviceSearchInput" class="block text-xs font-semibold text-slate-600 mb-1">Tìm Dịch vụ</label>
            <input id="serviceSearchInput" type="search" oninput="filterServicesTable()" placeholder="Nhập tên dịch vụ..."
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <div>
            <label for="serviceCategoryFilter" class="block text-xs font-semibold text-slate-600 mb-1">Danh mục</label>
            <select id="serviceCategoryFilter" onchange="filterServicesTable()" class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm">
              <option value="">Tất cả</option>
              <c:forEach var="cat" items="${categories}">
                <option value="${cat}">${cat.replace('_', ' ')}</option>
              </c:forEach>
            </select>
          </div>
          <div>
            <label for="serviceStatusFilter" class="block text-xs font-semibold text-slate-600 mb-1">Trạng thái</label>
            <select id="serviceStatusFilter" onchange="filterServicesTable()" class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm">
              <option value="">Tất cả</option>
              <option value="true">Hoạt động</option>
              <option value="false">Tạm ngưng</option>
            </select>
          </div>
          <button type="button" onclick="resetServiceFilters()" class="px-4 py-2 text-sm font-semibold text-slate-600 hover:text-slate-900">
            Xóa bộ lọc
          </button>
        </div>
      </div>

      <!-- Bảng Danh sách Dịch vụ -->
      <div class="bg-white rounded-3xl border border-slate-200 overflow-hidden shadow-sm">
        <div class="overflow-x-auto">
          <table class="w-full text-sm text-left">
            <thead class="bg-slate-50 text-slate-600 font-semibold border-b border-slate-200">
              <tr>
                <th class="px-4 py-3 whitespace-nowrap">STT</th>
                <th class="px-4 py-3 whitespace-nowrap">Danh mục</th>
                <th class="px-4 py-3">Tên dịch vụ</th>
                <th class="px-4 py-3">Mô tả</th>
                <th class="px-4 py-3 text-right whitespace-nowrap">Giá</th>
                <th class="px-4 py-3 whitespace-nowrap">Thời gian</th>
                <th class="px-4 py-3 whitespace-nowrap">Trạng thái</th>
                <th class="px-4 py-3 text-right whitespace-nowrap">Thao tác</th>
              </tr>
            </thead>
            <tbody id="servicesTableBody" class="divide-y divide-slate-100">
              <c:forEach var="s" items="${services}" varStatus="srvSt">
                    <tr class="service-row hover:bg-slate-50/70 transition"
                        data-name="<c:out value='${s.serviceName}'/>"
                        data-category="<c:out value='${s.serviceType}'/>"
                        data-active="${s.active}">
                      <td class="px-4 py-3 whitespace-nowrap text-slate-500 font-medium">${srvSt.count}</td>
                  <td class="px-4 py-3 whitespace-nowrap">
                    <span class="inline-flex items-center px-2.5 py-0.5 rounded-lg bg-slate-100 text-slate-700 text-xs font-semibold whitespace-nowrap">
                      ${s.serviceType.replace('_', ' ')}
                    </span>
                  </td>
                  <td class="px-4 py-3 font-semibold text-slate-900">${s.serviceName}</td>
                  <td class="px-4 py-3 text-slate-600 max-w-[180px] truncate" title="<c:out value='${s.description}'/>">${s.description}</td>
                  <td class="px-4 py-3 font-semibold text-slate-900 text-right whitespace-nowrap">
                    <fmt:formatNumber value="${s.basePrice}" type="number" maxFractionDigits="0" /> VNĐ
                  </td>
                  <td class="px-4 py-3 whitespace-nowrap">
                    <c:choose>
                      <c:when test="${s.durationHours < 1}">
                        <fmt:formatNumber value="${s.durationHours * 60}" maxFractionDigits="0" /> phút
                      </c:when>
                      <c:otherwise>
                        <fmt:formatNumber value="${s.durationHours}" maxFractionDigits="2" /> giờ
                      </c:otherwise>
                    </c:choose>
                  </td>
                  <td class="px-4 py-3 whitespace-nowrap">
                    <span class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold whitespace-nowrap ${s.active ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600'}">
                      <span class="w-1.5 h-1.5 rounded-full ${s.active ? 'bg-emerald-500' : 'bg-slate-400'}"></span>
                      ${s.active ? 'Hoạt động' : 'Tạm ngưng'}
                    </span>
                  </td>
                  <td class="px-4 py-3 text-right whitespace-nowrap space-x-2">
                    <button type="button"
                            data-id="${s.serviceId}"
                            data-type="<c:out value='${s.serviceType}'/>"
                            data-name="<c:out value='${s.serviceName}'/>"
                            data-price="${s.basePrice}"
                            data-duration="${s.durationHours}"
                            data-active="${s.active}"
                            data-desc="<c:out value='${s.description}'/>"
                            onclick="editServiceFromBtn(this)"
                            class="text-brand-600 hover:text-brand-800 font-semibold text-xs">
                      <i class="fa-solid fa-pen-to-square mr-1"></i> Sửa
                    </button>
                    <form action="${pageContext.request.contextPath}/manager/services" method="POST" class="inline"
                          onsubmit="return confirm('Bạn có chắc muốn xóa dịch vụ này?');">
                      <input type="hidden" name="action" value="delete" />
                      <input type="hidden" name="serviceId" value="${s.serviceId}" />
                      <button type="submit" class="text-red-600 hover:text-red-800 font-semibold text-xs">
                        <i class="fa-solid fa-trash mr-1"></i> Xóa
                      </button>
                    </form>
                  </td>
                  </tr>
              </c:forEach>
              <tr id="servicesEmptyRow" class="${empty services ? '' : 'hidden'}">
                <td colspan="8" class="px-4 py-8 text-center text-sm text-slate-400 italic">Không tìm thấy dịch vụ phù hợp.</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </main>

  <!-- Modal Thêm / Sửa Dịch vụ -->
  <div id="serviceModal" class="fixed inset-0 z-50 hidden bg-slate-900/50 backdrop-blur-sm flex items-center justify-center p-4"
       onclick="if (event.target === this) closeServiceModal()">
    <div class="bg-white rounded-3xl border border-slate-200 shadow-2xl w-full max-w-2xl max-h-[90vh] overflow-y-auto p-6 space-y-5">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 id="modalServiceTitle" class="text-lg font-bold text-slate-900">Thêm dịch vụ mới</h3>
        <button type="button" onclick="closeServiceModal()" class="text-slate-400 hover:text-slate-700 text-lg px-2">
          <i class="fa-solid fa-xmark"></i>
        </button>
      </div>
      <form id="serviceModalForm" action="${pageContext.request.contextPath}/manager/services" method="POST" class="space-y-4">
        <input type="hidden" id="modalFormAction" name="action" value="create" />
        <input type="hidden" id="modalServiceId" name="serviceId" value="" />
        <div class="grid grid-cols-12 gap-4">
          <div class="col-span-12 sm:col-span-5">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Danh mục</label>
            <select id="modalServiceType" name="serviceType" required class="w-full h-[38px] rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white">
              <option value="">-- Chọn danh mục --</option>
              <c:forEach var="cat" items="${categories}">
                <option value="${cat}">${cat.replace('_', ' ')}</option>
              </c:forEach>
            </select>
          </div>
          <div class="col-span-12 sm:col-span-7">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Tên dịch vụ</label>
            <input id="modalServiceName" type="text" name="serviceName" required maxlength="150" pattern=".*\S.*" title="Tên dịch vụ không được chỉ chứa khoảng trắng"
                   onchange="this.value = this.value.trim()"
                   class="w-full h-[38px] rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div class="col-span-12 sm:col-span-4">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Giá dịch vụ (VNĐ)</label>
            <input id="modalBasePrice" type="number" name="basePrice" min="1" max="100000000" step="1" required
                   class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div class="col-span-12 sm:col-span-4">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Thời gian làm (giờ)</label>
            <input id="modalDuration" type="number" name="durationHours" min="0.01" max="24" step="any" required
                   class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div class="col-span-12 sm:col-span-4">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Trạng thái</label>
            <select id="modalIsActive" name="isActive" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
              <option value="true">Đang hoạt động</option>
              <option value="false">Tạm ngưng</option>
            </select>
          </div>
          <div class="col-span-12">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Mô tả dịch vụ</label>
            <textarea id="modalDescription" name="description" rows="3" required maxlength="2000"
                      onchange="this.value = this.value.trim()"
                      placeholder="Mô tả chi tiết công việc, phạm vi chăm sóc..."
                      class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"></textarea>
          </div>
        </div>
        <div class="flex justify-end gap-2 pt-2 border-t border-slate-100">
          <button type="button" onclick="closeServiceModal()"
                  class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 hover:bg-slate-50 text-sm font-semibold">
            Hủy
          </button>
          <button type="submit" class="px-5 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold">
            <i class="fa-solid fa-floppy-disk mr-1"></i> Lưu dịch vụ
          </button>
        </div>
      </form>
    </div>
  </div>

  <script>
    function switchCatalogTab(tab, btn) {
      document.querySelectorAll('.cat-tab').forEach(function (b) {
        b.className = 'cat-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900';
      });
      btn.className = 'cat-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm';
      document.getElementById('catalog-tab-categories').classList.toggle('hidden', tab !== 'categories');
      document.getElementById('catalog-tab-services').classList.toggle('hidden', tab !== 'services');
    }

    function toggleCatEdit(idx, editing) {
      const textEl = document.getElementById('catText_' + idx);
      const formEl = document.getElementById('catForm_' + idx);
      if (!textEl || !formEl) return;
      textEl.classList.toggle('hidden', editing);
      formEl.classList.toggle('hidden', !editing);
    }

    function openCreateServiceModal() {
      const form = document.getElementById('serviceModalForm');
      form.reset();
      document.getElementById('modalFormAction').value = 'create';
      document.getElementById('modalServiceId').value = '';
      document.getElementById('modalServiceTitle').textContent = 'Thêm dịch vụ mới';
      document.getElementById('serviceModal').classList.remove('hidden');
    }

    function editServiceFromBtn(btn) {
      const d = btn.dataset;
      document.getElementById('modalFormAction').value = 'update';
      document.getElementById('modalServiceId').value = d.id || '';
      document.getElementById('modalServiceType').value = d.type || '';
      document.getElementById('modalServiceName').value = d.name || '';
      document.getElementById('modalBasePrice').value = d.price ? Math.round(Number(d.price)) : '';
      document.getElementById('modalDuration').value = d.duration || '';
      document.getElementById('modalIsActive').value = d.active || 'true';
      document.getElementById('modalDescription').value = d.desc || '';
      document.getElementById('modalServiceTitle').textContent = 'Chi tiết & Cập nhật dịch vụ #' + d.id;
      document.getElementById('serviceModal').classList.remove('hidden');
    }

    function closeServiceModal() {
      document.getElementById('serviceModal').classList.add('hidden');
    }

    document.getElementById('serviceModalForm')?.addEventListener('submit', function (e) {
      const nameInput = document.getElementById('modalServiceName');
      if (nameInput) {
        nameInput.value = nameInput.value.trim();
        if (!nameInput.value) {
          e.preventDefault();
          showManagerToast('Tên dịch vụ không được để trống hoặc chỉ chứa khoảng trắng.', 'error');
          nameInput.focus();
        }
      }
    });

    function toggleServiceFilters() {
      const body = document.getElementById('serviceFiltersBody');
      const chevron = document.getElementById('serviceFiltersChevron');
      if (!body) return;
      const isHidden = body.classList.toggle('hidden');
      if (chevron) chevron.classList.toggle('rotate-180', !isHidden);
    }

    function filterServicesTable() {
      const q = (document.getElementById('serviceSearchInput').value || '').trim().toLowerCase();
      const cat = document.getElementById('serviceCategoryFilter').value;
      const status = document.getElementById('serviceStatusFilter').value;
      let visibleCount = 0;

      document.querySelectorAll('#servicesTableBody .service-row').forEach(function (row) {
        const name = (row.dataset.name || '').toLowerCase();
        const rowCat = row.dataset.category || '';
        const rowActive = row.dataset.active || '';
        const match = (!q || name.includes(q)) && (!cat || rowCat === cat) && (!status || rowActive === status);
        row.classList.toggle('hidden', !match);
        if (match) visibleCount++;
      });

      const emptyRow = document.getElementById('servicesEmptyRow');
      if (emptyRow) emptyRow.classList.toggle('hidden', visibleCount > 0);
    }

    function resetServiceFilters() {
      document.getElementById('serviceSearchInput').value = '';
      document.getElementById('serviceCategoryFilter').value = '';
      document.getElementById('serviceStatusFilter').value = '';
      filterServicesTable();
    }

    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') closeServiceModal();
    });
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
