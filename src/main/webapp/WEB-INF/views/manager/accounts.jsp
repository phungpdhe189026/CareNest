<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="employee" tagdir="/WEB-INF/tags/manager" %>
<!DOCTYPE html>
<html lang="vi">
  <head>
    <%@ include file="/WEB-INF/jspf/head.jspf" %>
    <c:if test="${activeTab == 'staff'}">
      <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/staff-management.css?v=20261217" />
    </c:if>
    <style>html { scrollbar-gutter: stable; }</style>
  </head>
  <body class="min-h-screen flex flex-col bg-slate-50 ${activeTab == 'staff' ? 'staff-management' : ''} ${sessionScope.easyMode ? 'easy-mode' : ''}">
    <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

    <main class="flex-1 w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <c:set var="employeeRoleLabel" value="${activeTab == 'staff' ? 'Staff' : 'Caregiver'}" />
      <c:url var="employeeCreateUrl" value="/manager/accounts">
        <c:param name="tab" value="${activeTab == 'staff' ? 'staff' : 'caregiver'}" />
        <c:param name="mode" value="create" />
        <c:if test="${activeTab == 'staff'}">
          <c:param name="q" value="${staffSearch}" />
          <c:param name="status" value="${staffStatusFilter}" />
          <c:if test="${pagination.currentPage > 1}"><c:param name="page" value="${pagination.currentPage}" /></c:if>
          </c:if>
        </c:url>
        <div id="employeeHeader" class="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 class="text-2xl font-extrabold text-slate-900">Quản lý nhân sự</h1>
            <p class="text-sm text-slate-500">Quản lý tài khoản và thông tin nhân sự Caregiver, Staff.</p>
          </div>
          <div class="flex flex-wrap items-center gap-3">
            <div class="inline-flex items-center gap-2 px-4 py-2 rounded-2xl bg-white border border-slate-200 text-sm font-semibold text-slate-700 shadow-sm">
              <i class="fa-solid fa-users text-brand-600" aria-hidden="true"></i>
              <span>${activeTab == 'staff' and (not empty staffSearch or not empty staffStatusFilter) ? 'Kết quả' : 'Tổng số'} ${employeeRoleLabel}: <strong class="text-slate-900">${activeTab == 'staff' ? pagination.totalItems : caregivers.size()}</strong></span>
            </div>
            <a id="employeeAddButton" href="<c:out value='${employeeCreateUrl}'/>" aria-haspopup="dialog"
              class="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition">
              <i class="fa-solid fa-user-plus" aria-hidden="true"></i> Thêm nhân sự
            </a>
          </div>
        </div>
        <%-- Chuyển tab Caregiver / Staff qua GET /manager/accounts (ManagerViewController điều phối) --%>
        <nav aria-label="Quản lý nhân sự" class="flex gap-2 border-b border-slate-200 pb-3">
          <a href="${pageContext.request.contextPath}/manager/accounts?tab=caregiver"
          aria-current="${activeTab != 'staff' ? 'page' : 'false'}"
          class="px-5 py-2.5 rounded-xl text-sm font-semibold ${activeTab != 'staff' ? 'bg-brand-600 text-white' : 'bg-white text-slate-600 border border-slate-200 hover:bg-slate-50'}">Caregiver</a>
          <a href="${pageContext.request.contextPath}/manager/accounts?tab=staff"
          aria-current="${activeTab == 'staff' ? 'page' : 'false'}"
          class="px-5 py-2.5 rounded-xl text-sm font-semibold ${activeTab == 'staff' ? 'bg-brand-600 text-white' : 'bg-white text-slate-600 border border-slate-200 hover:bg-slate-50'}">Staff</a>
        </nav>
        <c:choose>
          <c:when test="${activeTab == 'staff'}">
            <%@ include file="/WEB-INF/views/manager/fragments/manager-staff.jspf" %>
          </c:when>
          <c:otherwise>
            <%@ include file="/WEB-INF/views/manager/fragments/manager-caregiver.jspf" %>
          </c:otherwise>
        </c:choose>
      </main>
      <%@ include file="/WEB-INF/jspf/footer.jspf" %>
      <script src="${pageContext.request.contextPath}/assets/js/employee-management.js" defer></script>
    </body>
  </html>
