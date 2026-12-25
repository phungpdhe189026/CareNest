<%@ tag pageEncoding="UTF-8" body-content="scriptless" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="id" required="true" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="closeUrl" %>
<%@ attribute name="initiallyHidden" type="java.lang.Boolean" %>
<%@ attribute name="formAction" %>
<%@ attribute name="formId" %>
<%@ attribute name="multipart" type="java.lang.Boolean" %>
<%@ attribute name="submitLabel" %>
<%@ attribute name="confirmMessage" %>
<%@ attribute name="errorMessage" %>
<div id="${id}" data-employee-modal role="dialog" aria-modal="true" aria-labelledby="${id}Title"
     aria-hidden="${initiallyHidden == true}" tabindex="-1"
     class="fixed inset-0 z-50 ${initiallyHidden ? 'hidden' : ''} bg-slate-900/50 backdrop-blur-sm flex items-center justify-center p-4">
  <div class="bg-white rounded-3xl border border-slate-200 shadow-2xl w-full max-w-3xl max-h-[90vh] overflow-y-auto p-6 space-y-5">
    <div class="flex items-center justify-between border-b border-slate-100 pb-3">
      <h3 id="${id}Title" class="text-lg font-bold text-slate-900"><c:out value="${title}" /></h3>
      <c:choose>
        <c:when test="${not empty closeUrl}">
          <a data-modal-close href="<c:out value='${closeUrl}'/>" aria-label="Đóng" class="text-slate-400 hover:text-slate-700 text-lg px-2"><i class="fa-solid fa-xmark" aria-hidden="true"></i></a>
        </c:when>
        <c:otherwise>
          <button type="button" data-modal-close aria-label="Đóng" class="text-slate-400 hover:text-slate-700 text-lg px-2"><i class="fa-solid fa-xmark" aria-hidden="true"></i></button>
        </c:otherwise>
      </c:choose>
    </div>
    <c:choose>
      <c:when test="${not empty formAction}">
        <form id="${empty formId ? id.concat('Form') : formId}" action="<c:out value='${formAction}'/>" method="post" autocomplete="off"
              enctype="${multipart ? 'multipart/form-data' : 'application/x-www-form-urlencoded'}"
              data-confirm-message="<c:out value='${confirmMessage}'/>" class="space-y-4">
          <c:if test="${not empty errorMessage}">
            <p role="alert" data-employee-error class="staff-notice staff-notice-error"><c:out value="${errorMessage}" /></p>
          </c:if>
          <jsp:doBody />
          <div class="flex justify-end gap-2 pt-2 border-t border-slate-100">
            <c:choose>
              <c:when test="${not empty closeUrl}">
                <a href="<c:out value='${closeUrl}'/>" class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 hover:bg-slate-50 text-sm font-semibold">Hủy</a>
              </c:when>
              <c:otherwise>
                <button type="button" data-modal-close class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 hover:bg-slate-50 text-sm font-semibold">Hủy</button>
              </c:otherwise>
            </c:choose>
            <button type="submit" class="px-5 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold"><c:out value="${submitLabel}" /></button>
          </div>
        </form>
      </c:when>
      <c:otherwise><jsp:doBody /></c:otherwise>
    </c:choose>
  </div>
</div>
