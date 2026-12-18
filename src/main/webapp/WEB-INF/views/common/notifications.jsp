<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Trung tâm Thông báo</h1>
        <p class="text-sm text-slate-500 mt-1">Theo dõi cảnh báo SOS, trạng thái ca chăm sóc và quản lý thông báo chưa đọc (${unreadCount} chưa đọc).</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <form method="POST" action="${pageContext.request.contextPath}/notifications">
          <input type="hidden" name="action" value="mark_all_read" />
          <button type="submit" class="px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold transition">
            <i class="fa-solid fa-check-double mr-1"></i> Đánh dấu tất cả đã đọc
          </button>
        </form>
        <form method="POST" action="${pageContext.request.contextPath}/notifications">
          <input type="hidden" name="action" value="clear_read" />
          <button type="submit" class="px-4 py-2 rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold transition">
            <i class="fa-solid fa-trash-can mr-1"></i> Xóa tin đã đọc
          </button>
        </form>
      </div>
    </div>

    <c:if test="${not empty param.msg}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã cập nhật danh sách thông báo.
      </div>
    </c:if>

    <section class="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
      <c:choose>
        <c:when test="${empty notifications}">
          <div class="p-10 text-center text-slate-400 text-sm">
            <i class="fa-regular fa-bell-slash text-2xl mb-2 block"></i>
            Hiện không có thông báo nào trong hộp thư.
          </div>
        </c:when>
        <c:otherwise>
          <div class="divide-y divide-slate-100">
            <c:forEach var="n" items="${notifications}">
              <div class="p-4 sm:p-5 flex flex-wrap items-start justify-between gap-4 ${n.read ? 'bg-white' : 'bg-brand-50/40'}">
                <div class="space-y-1 flex-1 min-w-60">
                  <div class="flex flex-wrap items-center gap-2">
                    <c:if test="${!n.read}">
                      <span class="w-2.5 h-2.5 rounded-full bg-brand-600 inline-block"></span>
                    </c:if>
                    <span class="px-2 py-0.5 rounded-full text-[11px] font-bold ${n.notiType.startsWith('SOS') ? 'bg-rose-100 text-rose-700' : 'bg-slate-100 text-slate-700'}">
                      <c:out value="${n.notiTypeDisplay}" />
                    </span>
                    <h3 class="text-sm font-bold text-slate-900"><c:out value="${n.title}" /></h3>
                  </div>
                  <p class="text-sm text-slate-600"><c:out value="${n.message}" /></p>
                  <div class="text-xs text-slate-400"><c:out value="${n.createdAtDisplay}" /></div>
                </div>
                <div class="flex flex-wrap items-center gap-2">
                  <c:if test="${not empty n.actionUrl}">
                    <a href="${pageContext.request.contextPath}${n.actionUrl}"
                       class="px-3 py-1.5 rounded-xl bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold transition">
                      Xem chi tiết
                    </a>
                  </c:if>
                  <c:if test="${!n.read}">
                    <form method="POST" action="${pageContext.request.contextPath}/notifications">
                      <input type="hidden" name="action" value="mark_read" />
                      <input type="hidden" name="notificationId" value="${n.notificationId}" />
                      <button type="submit" class="px-3 py-1.5 rounded-xl border border-brand-200 text-brand-700 hover:bg-brand-50 text-xs font-semibold transition">
                        Đã đọc
                      </button>
                    </form>
                  </c:if>
                  <form method="POST" action="${pageContext.request.contextPath}/notifications">
                    <input type="hidden" name="action" value="delete" />
                    <input type="hidden" name="notificationId" value="${n.notificationId}" />
                    <button type="submit" class="px-3 py-1.5 rounded-xl border border-rose-200 text-rose-600 hover:bg-rose-50 text-xs font-semibold transition">
                      Xóa
                    </button>
                  </form>
                </div>
              </div>
            </c:forEach>
          </div>
        </c:otherwise>
      </c:choose>
    </section>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
