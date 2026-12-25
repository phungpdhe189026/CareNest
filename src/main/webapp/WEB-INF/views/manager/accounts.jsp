<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="employee" tagdir="/WEB-INF/tags/manager" %>
<!DOCTYPE html>
<html lang="vi">
  <head>
    <%@ include file="/WEB-INF/jspf/head.jspf" %>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/staff-management.css?v=20261225-2" />
    <style>html { scrollbar-gutter: stable; }</style>
  </head>
  <body class="min-h-screen flex flex-col bg-slate-50 staff-management ${sessionScope.easyMode ? 'easy-mode' : ''}">
    <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

    <main class="flex-1 w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <c:set var="staffTab" value="${activeTab == 'staff'}" />
      <c:set var="employeeTab" value="${staffTab ? 'staff' : 'caregiver'}" />
      <c:set var="employeeRoleLabel" value="${staffTab ? 'Staff' : 'Caregiver'}" />
      <c:set var="employeeCounts" value="${staffTab ? staffCounts : caregiverCounts}" />
      <c:set var="employeeSearch" value="${staffTab ? staffSearch : caregiverSearch}" />
      <c:set var="employeeStatus" value="${staffTab ? staffStatusFilter : caregiverStatusFilter}" />
      <c:set var="hasFilters" value="${not empty employeeSearch or not empty employeeStatus or not empty caregiverContractFilter or not empty caregiverServiceFilter}" />
      <c:url var="employeeFilterUrl" value="/manager/accounts">
        <c:param name="tab" value="${employeeTab}" />
        <c:param name="q" value="${employeeSearch}" />
        <c:param name="status" value="${employeeStatus}" />
        <c:if test="${not empty caregiverContractFilter}"><c:param name="contractType" value="${caregiverContractFilter}" /></c:if>
        <c:if test="${not empty caregiverServiceFilter}"><c:param name="serviceId" value="${caregiverServiceFilter}" /></c:if>
      </c:url>
      <c:set var="employeeListUrl" value="${employeeFilterUrl}" />
      <c:if test="${pagination.currentPage > 1}">
        <c:set var="employeeListUrl" value="${employeeFilterUrl}&page=${pagination.currentPage}" />
      </c:if>
      <div id="employeeHeader" class="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 class="text-2xl font-extrabold text-slate-900">Quản lý nhân sự</h1>
          <p class="text-sm text-slate-500">Quản lý tài khoản và thông tin nhân sự Caregiver, Staff.</p>
        </div>
        <div class="flex flex-wrap items-center gap-3">
          <div class="inline-flex items-center gap-2 px-4 py-2 rounded-2xl bg-white border border-slate-200 text-sm font-semibold text-slate-700 shadow-sm">
            <i class="fa-solid fa-users text-brand-600" aria-hidden="true"></i>
            <span>${hasFilters ? 'Kết quả' : 'Tổng số'} ${employeeRoleLabel}: <strong class="text-slate-900">${empty employeeCounts ? '—' : pagination.totalItems}</strong></span>
          </div>
          <a id="employeeAddButton" href="<c:out value='${employeeListUrl}'/>&amp;mode=create" aria-haspopup="dialog"
            class="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition">
            <i class="fa-solid fa-user-plus" aria-hidden="true"></i> Thêm nhân sự
          </a>
        </div>
      </div>
      <%-- Chuyển tab Caregiver / Staff qua GET /manager/accounts (ManagerViewController điều phối) --%>
      <nav aria-label="Quản lý nhân sự" class="flex gap-2 border-b border-slate-200 pb-3">
        <a href="${pageContext.request.contextPath}/manager/accounts?tab=caregiver"
        aria-current="${not staffTab ? 'page' : 'false'}"
        class="px-5 py-2.5 rounded-xl text-sm font-semibold ${not staffTab ? 'bg-brand-600 text-white' : 'bg-white text-slate-600 border border-slate-200 hover:bg-slate-50'}">Caregiver</a>
        <a href="${pageContext.request.contextPath}/manager/accounts?tab=staff"
        aria-current="${staffTab ? 'page' : 'false'}"
        class="px-5 py-2.5 rounded-xl text-sm font-semibold ${staffTab ? 'bg-brand-600 text-white' : 'bg-white text-slate-600 border border-slate-200 hover:bg-slate-50'}">Staff</a>
      </nav>

      <section class="staff-panel staff-overview" aria-label="Tổng quan nhân viên ${employeeRoleLabel}">
          <dl class="staff-stats employee-stats" aria-label="Thống kê toàn bộ tài khoản ${employeeRoleLabel}">
              <div class="staff-stat"><dt>Tổng nhân viên</dt><dd>${empty employeeCounts ? '—' : employeeCounts.total}</dd></div>
              <div class="staff-stat staff-stat-active"><dt>Đang kích hoạt</dt><dd>${empty employeeCounts ? '—' : employeeCounts.active}</dd></div>
              <div class="staff-stat staff-stat-blocked"><dt>Đã khóa</dt><dd>${empty employeeCounts ? '—' : employeeCounts.blocked}</dd></div>
          </dl>
      </section>

      <c:if test="${not empty employeeSuccess}">
          <div role="status" class="staff-notice staff-notice-success"><c:out value="${employeeSuccess}" /></div>
      </c:if>
      <c:set var="employeeFormError" value="${not empty employeeEntered and (not staffTab or employeeEntered.action == 'create' or staffEditing)}" />
      <c:if test="${not empty employeeError and not employeeFormError}">
          <div role="alert" class="staff-notice staff-notice-error"><c:out value="${employeeError}" /></div>
      </c:if>

      <section class="staff-panel staff-toolbar" aria-label="Tìm kiếm và lọc nhân viên">
          <form id="${employeeTab}Filters" action="${pageContext.request.contextPath}/manager/accounts" method="get" class="staff-filter-form">
              <input type="hidden" name="tab" value="${employeeTab}" />
              <div class="staff-search">
                  <label for="${employeeTab}Search" class="sr-only">Tìm theo mã tài khoản, tên, số điện thoại hoặc email</label>
                  <i class="fa-solid fa-magnifying-glass" aria-hidden="true"></i>
                  <input id="${employeeTab}Search" name="q" type="search" value="<c:out value='${employeeSearch}'/>"
                         placeholder="Tìm theo mã, tên, số điện thoại hoặc email..." />
              </div>
              <label for="${employeeTab}StatusFilter" class="sr-only">Trạng thái tài khoản</label>
              <select id="${employeeTab}StatusFilter" name="status" class="staff-select">
                  <option value="">Tất cả trạng thái</option>
                  <option value="ACTIVE" ${employeeStatus == 'ACTIVE' ? 'selected' : ''}>Đang kích hoạt</option>
                  <option value="BLOCKED" ${employeeStatus == 'BLOCKED' ? 'selected' : ''}>Đã khóa</option>
              </select>
              <c:if test="${not staffTab}">
                  <label for="caregiverContractFilter" class="sr-only">Loại hợp đồng</label>
                  <select id="caregiverContractFilter" name="contractType" class="staff-select">
                      <option value="">Tất cả hợp đồng</option>
                      <option value="LABOR_CONTRACT" ${caregiverContractFilter == 'LABOR_CONTRACT' ? 'selected' : ''}>Hợp đồng lao động</option>
                      <option value="COLLABORATOR_CONTRACT" ${caregiverContractFilter == 'COLLABORATOR_CONTRACT' ? 'selected' : ''}>Hợp đồng cộng tác viên</option>
                  </select>
                  <label for="caregiverServiceFilter" class="sr-only">Dịch vụ</label>
                  <select id="caregiverServiceFilter" name="serviceId" class="staff-select">
                      <option value="">Tất cả dịch vụ</option>
                      <c:forEach var="srv" items="${services}">
                          <option value="${srv.serviceId}" ${caregiverServiceFilter == srv.serviceId ? 'selected' : ''}><c:out value="${srv.serviceName}" /></option>
                      </c:forEach>
                  </select>
              </c:if>
              <button type="submit" class="staff-filter-button">Tìm kiếm</button>
              <c:if test="${hasFilters}">
                  <a href="${pageContext.request.contextPath}/manager/accounts?tab=${employeeTab}" class="staff-clear">Xóa bộ lọc</a>
              </c:if>
          </form>
          <p class="staff-result-count" role="status">${empty employeeCounts ? '—' : pagination.totalItems} nhân viên</p>
      </section>

      <c:url var="staffPostUrl" value="/manager/staff" />
      <c:choose>
        <c:when test="${staffTab}">
          <%@ include file="/WEB-INF/views/manager/fragments/manager-staff.jspf" %>
        </c:when>
        <c:otherwise>
          <%@ include file="/WEB-INF/views/manager/fragments/manager-caregiver.jspf" %>
        </c:otherwise>
      </c:choose>
      <%-- Old Staff status links still open this same dialog on page load. --%>
      <c:set var="linkedStatus" value="${staffTab and param.mode == 'status' and not empty selectedStaff}" />
      <employee:employee-modal id="employeeStatusModal" title="Đổi trạng thái ${employeeRoleLabel}"
                               initiallyHidden="${not linkedStatus}" closeUrl="${linkedStatus ? employeeListUrl : ''}"
                               formAction="${staffTab ? staffPostUrl : caregiverPostUrl}" submitLabel="Lưu cập nhật"
                               confirmMessage="Bạn có chắc muốn thay đổi trạng thái tài khoản ${employeeRoleLabel} này?">
        <input type="hidden" name="action" value="${staffTab ? 'status' : 'toggle_status'}" />
        <input type="hidden" id="employeeStatusId" name="${employeeTab}Id" value="${linkedStatus ? selectedStaff.userId : ''}" />
        <c:if test="${staffTab}">
          <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.staffCsrfToken}'/>" />
          <input type="hidden" name="page" value="${pagination.currentPage}" />
          <input type="hidden" name="q" value="<c:out value='${employeeSearch}'/>" />
          <input type="hidden" name="status" value="${employeeStatus}" />
        </c:if>
        <p id="employeeStatusName" class="text-sm font-semibold text-slate-900"><c:if test="${linkedStatus}">#${selectedStaff.userId} · <c:out value="${selectedStaff.fullName}" /></c:if></p>
        <div>
          <employee:employee-status id="employeeAccountStatus" name="${staffTab ? 'accountStatus' : 'targetStatus'}"
                                    status="${linkedStatus ? selectedStaff.status : ''}" />
        </div>
      </employee:employee-modal>
    </main>
    <%@ include file="/WEB-INF/jspf/footer.jspf" %>
    <script src="${pageContext.request.contextPath}/assets/js/employee-management.js?v=20261225-2" defer></script>
  </body>
</html>
