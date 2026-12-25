<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="pagination" type="com.carenest.common.util.Pagination" required="true" %>
<%@ attribute name="filterUrl" required="true" %>
<c:if test="${pagination.totalItems > 0}">
  <c:set var="current" value="${pagination.currentPage}" />
  <c:set var="pages" value="${pagination.totalPages}" />
  <c:set var="first" value="${pages <= 7 or current <= 4 ? 1 : current >= pages - 3 ? pages - 4 : current - 1}" />
  <c:set var="last" value="${pages <= 7 or current >= pages - 3 ? pages : current <= 4 ? 5 : current + 1}" />
  <nav class="manager-pagination" aria-label="Phân trang danh sách">
    <span>Hiển thị <strong>${pagination.offset + 1}–${pagination.endItem}</strong> trên <strong>${pagination.totalItems}</strong></span>
    <div class="manager-page-links">
      <c:choose>
        <c:when test="${current > 1}">
          <a rel="prev" href="<c:out value='${filterUrl}'/>&amp;page=${current - 1}">Trước</a>
        </c:when>
        <c:otherwise><span aria-disabled="true">Trước</span></c:otherwise>
      </c:choose>
      <c:if test="${first > 1}">
        <a href="<c:out value='${filterUrl}'/>&amp;page=1" aria-label="Trang 1">1</a>
        <span aria-hidden="true">…</span>
      </c:if>
      <c:forEach var="number" begin="${first}" end="${last}">
        <c:choose>
          <c:when test="${number == current}">
            <span aria-current="page" aria-label="Trang ${number}">${number}</span>
          </c:when>
          <c:otherwise>
            <a href="<c:out value='${filterUrl}'/>&amp;page=${number}" aria-label="Trang ${number}">${number}</a>
          </c:otherwise>
        </c:choose>
      </c:forEach>
      <c:if test="${last < pages}">
        <span aria-hidden="true">…</span>
        <a href="<c:out value='${filterUrl}'/>&amp;page=${pages}" aria-label="Trang ${pages}">${pages}</a>
      </c:if>
      <span class="manager-page-position">Trang ${current} / ${pages}</span>
      <c:choose>
        <c:when test="${current < pages}">
          <a rel="next" href="<c:out value='${filterUrl}'/>&amp;page=${current + 1}">Sau</a>
        </c:when>
        <c:otherwise><span aria-disabled="true">Sau</span></c:otherwise>
      </c:choose>
    </div>
  </nav>
</c:if>
