<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-6 sm:py-8 space-y-5">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Lời mời chia sẻ hồ sơ</h1>
      <p class="text-sm text-slate-500 mt-1">Bạn tự quyết định có chia sẻ hồ sơ chăm sóc với người thân hay không.</p>
    </div>

    <c:if test="${param.result == 'accepted'}"><div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Đã chấp nhận lời mời. Người thân hiện có thể xem hồ sơ chăm sóc của bạn.</div></c:if>
    <c:if test="${param.result == 'declined'}"><div data-auto-dismiss="5000" class="rounded-xl border border-slate-200 bg-slate-100 px-4 py-3 text-sm text-slate-700">Đã từ chối lời mời.</div></c:if>
    <c:if test="${param.result == 'revoked'}"><div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Đã thu hồi quyền chia sẻ. Người thân không thể tiếp tục xem hồ sơ qua liên kết này.</div></c:if>
    <c:if test="${param.result == 'notLinked'}"><div data-auto-dismiss="5000" class="rounded-xl border border-slate-200 bg-slate-100 px-4 py-3 text-sm text-slate-700">Hiện không có quyền chia sẻ nào đang hoạt động.</div></c:if>
    <c:if test="${param.result == 'alreadyLinked'}"><div data-auto-dismiss="5000" class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">Hồ sơ của bạn đã được chia sẻ với một tài khoản người thân.</div></c:if>
    <c:if test="${param.result == 'notFound'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Lời mời không còn tồn tại hoặc không thuộc tài khoản của bạn.</div></c:if>

    <c:if test="${not empty activeShare}">
      <section class="bg-white rounded-3xl border border-emerald-200 p-5 sm:p-6 shadow-sm">
        <div class="flex flex-wrap items-center justify-between gap-4">
          <div class="flex items-center gap-4">
            <div class="flex h-12 w-12 items-center justify-center rounded-2xl bg-emerald-50 text-emerald-700"><i class="fa-solid fa-user-check text-xl"></i></div>
            <div>
              <p class="text-xs font-bold uppercase tracking-wide text-emerald-700">Đang chia sẻ hồ sơ với</p>
              <h2 class="mt-1 text-lg font-bold text-slate-900"><c:out value="${activeShare.familyName}" /></h2>
              <p class="text-sm text-slate-500"><c:out value="${activeShare.familyPhone}" /></p>
            </div>
          </div>
          <form method="post" action="${pageContext.request.contextPath}/elderly/links" onsubmit="return confirm('Thu hồi quyền chia sẻ? Người thân sẽ không còn xem được hồ sơ qua liên kết này.');">
            <input type="hidden" name="action" value="revoke">
            <button class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-2.5 text-sm font-semibold text-rose-700 hover:bg-rose-100" type="submit"><i class="fa-solid fa-link-slash mr-2"></i>Thu hồi quyền chia sẻ</button>
          </form>
        </div>
        <p class="mt-4 border-t border-slate-100 pt-3 text-sm text-slate-500">Bạn có thể thu hồi quyền bất cứ lúc nào. Việc này không xóa hồ sơ sức khỏe hoặc lịch sử chăm sóc của bạn.</p>
      </section>
    </c:if>

    <c:choose>
      <c:when test="${not empty invitations}">
        <div class="grid gap-4 md:grid-cols-2">
          <c:forEach var="invitation" items="${invitations}">
            <section class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-6 shadow-sm">
              <div class="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <h2 class="text-lg font-bold text-slate-900"><c:out value="${invitation.familyName}" /></h2>
                  <p class="text-sm text-slate-600 mt-1">Số điện thoại: <c:out value="${invitation.familyPhone}" /></p>
                  <p class="text-sm text-slate-600">Email: <c:out value="${invitation.familyEmail}" /></p>
                  <p class="text-xs text-slate-400 mt-2">Gửi lúc: <c:out value="${invitation.createdAt}" /></p>
                </div>
                <div class="flex gap-2">
                  <form method="post" action="${pageContext.request.contextPath}/elderly/links">
                    <input type="hidden" name="invitationId" value="${invitation.invitationId}">
                    <input type="hidden" name="action" value="accept">
                    <button class="rounded-xl bg-brand-600 hover:bg-brand-700 px-4 py-2.5 text-sm font-semibold text-white" type="submit">Chấp nhận</button>
                  </form>
                  <form method="post" action="${pageContext.request.contextPath}/elderly/links">
                    <input type="hidden" name="invitationId" value="${invitation.invitationId}">
                    <input type="hidden" name="action" value="decline">
                    <button class="rounded-xl border border-slate-300 bg-white hover:bg-slate-50 px-4 py-2.5 text-sm font-semibold text-slate-700" type="submit">Từ chối</button>
                  </form>
                </div>
              </div>
            </section>
          </c:forEach>
        </div>
      </c:when>
      <c:otherwise>
        <div class="bg-white rounded-3xl border border-slate-200 p-6 sm:p-8 shadow-sm text-center">
          <div class="w-16 h-16 rounded-2xl bg-brand-50 text-brand-600 flex items-center justify-center mx-auto mb-4"><i class="fa-solid fa-user-group text-2xl"></i></div>
          <p class="font-semibold text-slate-700">Không có lời mời nào đang chờ</p>
          <p class="text-sm text-slate-500 mt-1">Khi có lời mời chia sẻ hồ sơ, lời mời sẽ hiển thị tại đây để bạn lựa chọn.</p>
        </div>
      </c:otherwise>
    </c:choose>
  </main>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
