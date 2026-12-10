<%@ tag pageEncoding="UTF-8" body-content="scriptless" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="roleLabel" required="true" %>
<%@ attribute name="emptyList" required="true" type="java.lang.Boolean" %>
<%@ attribute name="emptyMessage" required="true" %>
<%@ attribute name="columns" required="true" fragment="true" %>
<%@ attribute name="filters" fragment="true" %>
<%@ attribute name="filterId" %>
<%@ attribute name="filtersExpanded" type="java.lang.Boolean" %>
<div class="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
  <div class="px-6 py-4 border-b border-slate-100 flex flex-wrap items-center justify-between gap-3">
    <h2 class="text-base font-bold text-slate-900">Danh sách tài khoản <c:out value="${roleLabel}" /></h2>
    <div class="flex items-center gap-3">
      <span class="hidden sm:inline text-xs text-slate-500">Hiển thị dữ liệu từ hệ thống</span>
      <c:if test="${not empty filters}">
        <button type="button" data-employee-filter aria-controls="${filterId}" aria-expanded="${filtersExpanded == true}"
                class="text-brand-600 hover:text-brand-800 font-semibold text-xs whitespace-nowrap">
          <i class="fa-solid fa-filter mr-1" aria-hidden="true"></i>Tìm kiếm &amp; lọc
        </button>
      </c:if>
    </div>
  </div>
  <c:if test="${not empty filters}">
    <div id="${filterId}" ${filtersExpanded ? '' : 'hidden'} class="px-6 py-4 border-b border-slate-100">
      <jsp:invoke fragment="filters" />
    </div>
  </c:if>
  <c:choose>
    <c:when test="${emptyList}">
      <div class="p-12 text-center text-slate-500">
        <i class="fa-solid fa-users-slash text-3xl text-slate-300 mb-2" aria-hidden="true"></i>
        <p class="text-sm font-medium"><c:out value="${emptyMessage}" /></p>
      </div>
    </c:when>
    <c:otherwise>
      <div class="overflow-x-auto">
        <table class="w-full text-sm text-left">
          <thead class="bg-slate-50 text-slate-600 font-semibold border-b border-slate-200 text-xs uppercase tracking-wider">
            <tr><jsp:invoke fragment="columns" /></tr>
          </thead>
          <tbody class="divide-y divide-slate-100"><jsp:doBody /></tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
</div>
