<%@ tag pageEncoding="UTF-8" body-content="scriptless" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="employee" tagdir="/WEB-INF/tags/manager" %>
<%@ attribute name="roleLabel" required="true" %>
<%@ attribute name="emptyList" required="true" type="java.lang.Boolean" %>
<%@ attribute name="emptyMessage" required="true" %>
<%@ attribute name="columns" required="true" fragment="true" %>
<%@ attribute name="columnCount" required="true" type="java.lang.Integer" %>
<%@ attribute name="pagination" required="true" type="com.carenest.common.util.Pagination" %>
<%@ attribute name="filterUrl" required="true" %>
<section class="staff-panel staff-table-panel" aria-label="Danh sách tài khoản ${roleLabel}">
  <div class="staff-table-scroll" role="region" aria-label="Bảng nhân viên, có thể cuộn ngang trên màn hình nhỏ" tabindex="0">
    <table class="staff-table">
      <caption class="sr-only">Danh sách tài khoản ${roleLabel}</caption>
      <thead><tr><jsp:invoke fragment="columns" /></tr></thead>
      <tbody>
        <c:choose>
          <c:when test="${emptyList}">
            <tr><td colspan="${columnCount}" class="staff-empty"><c:out value="${emptyMessage}" /></td></tr>
          </c:when>
          <c:otherwise><jsp:doBody /></c:otherwise>
        </c:choose>
      </tbody>
    </table>
  </div>
  <employee:pagination pagination="${pagination}" filterUrl="${filterUrl}" />
</section>
