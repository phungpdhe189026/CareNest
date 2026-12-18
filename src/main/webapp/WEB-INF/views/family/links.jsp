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
      <h1 class="text-2xl font-extrabold text-slate-900">Mời chia sẻ hồ sơ</h1>
      <p class="text-sm text-slate-500 mt-1">Gửi lời mời đến người cao tuổi. Họ chủ động chấp nhận hoặc từ chối việc chia sẻ hồ sơ chăm sóc.</p>
    </div>

    <c:if test="${param.result == 'sent'}"><div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Đã gửi lời mời. Người thân cần đăng nhập để chấp nhận.</div></c:if>
    <c:if test="${param.result == 'cancelled'}"><div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Đã hủy lời mời chia sẻ hồ sơ.</div></c:if>
    <c:if test="${param.result == 'cancelNotFound'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Lời mời không còn ở trạng thái đang chờ hoặc không thuộc tài khoản của bạn.</div></c:if>
    <c:if test="${param.result == 'invalidPhone'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Số điện thoại chưa đúng định dạng.</div></c:if>
    <c:if test="${param.result == 'notFound'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Không tìm thấy tài khoản người cao tuổi đang hoạt động với số này.</div></c:if>
    <c:if test="${param.result == 'alreadyLinked'}"><div data-auto-dismiss="5000" class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">Hồ sơ người cao tuổi đã được chia sẻ với một tài khoản người thân.</div></c:if>
    <c:if test="${param.result == 'duplicate'}"><div data-auto-dismiss="5000" class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">Bạn đã có lời mời đang chờ đến số điện thoại này.</div></c:if>

    <div class="grid gap-5 lg:grid-cols-2 lg:items-start">
    <section class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-7 shadow-sm">
      <h2 class="text-lg font-bold text-slate-900">Mời người cao tuổi chia sẻ hồ sơ</h2>
      <form method="post" action="${pageContext.request.contextPath}/family/links" class="mt-4 flex flex-wrap items-end gap-3">
        <input type="hidden" name="action" value="invite">
        <label class="flex-1 min-w-60 text-sm font-semibold text-slate-700">Số điện thoại tài khoản người cao tuổi
          <input type="tel" name="phone" required pattern="0[0-9]{9,10}" maxlength="11" placeholder="09xxxxxxxx" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
        </label>
        <button type="submit" class="inline-flex items-center gap-2 rounded-xl bg-brand-600 hover:bg-brand-700 px-5 py-2.5 text-sm font-semibold text-white"><i class="fa-solid fa-paper-plane"></i> Gửi lời mời</button>
      </form>
    </section>

    <section class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-7 shadow-sm">
      <h2 class="text-lg font-bold text-slate-900 mb-4">Lời mời đã gửi</h2>
      <c:choose>
        <c:when test="${not empty invitations}">
          <div class="divide-y divide-slate-100">
            <c:forEach var="invitation" items="${invitations}">
              <div class="py-4 flex flex-wrap items-center justify-between gap-3">
                <div>
                  <p class="font-semibold text-slate-800"><c:out value="${invitation.elderlyName}" /></p>
                  <p class="text-sm text-slate-500"><c:out value="${invitation.elderlyPhone}" /> · <c:out value="${invitation.createdAt}" /></p>
                </div>
                <c:choose>
                  <c:when test="${invitation.status == 'PENDING'}">
                    <div class="flex items-center gap-2">
                      <span class="rounded-full bg-amber-50 px-3 py-1 text-xs font-semibold text-amber-700">Đang chờ</span>
                      <form method="post" action="${pageContext.request.contextPath}/family/links"
                            onsubmit="return confirm('Bạn có chắc muốn hủy lời mời đã gửi này?');">
                        <input type="hidden" name="action" value="cancel">
                        <input type="hidden" name="invitationId" value="${invitation.invitationId}">
                        <button type="submit"
                                class="inline-flex items-center gap-1 rounded-xl border border-rose-200 bg-rose-50 hover:bg-rose-100 px-3 py-1.5 text-xs font-semibold text-rose-700 transition">
                          <i class="fa-solid fa-xmark"></i> Hủy lời mời
                        </button>
                      </form>
                    </div>
                  </c:when>
                  <c:when test="${invitation.status == 'ACCEPTED'}"><span class="rounded-full bg-emerald-50 px-3 py-1 text-xs font-semibold text-emerald-700">Đã chấp nhận</span></c:when>
                  <c:otherwise><span class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-600">Đã từ chối</span></c:otherwise>
                </c:choose>
              </div>
            </c:forEach>
          </div>
        </c:when>
        <c:otherwise><p class="text-sm text-slate-500">Bạn chưa gửi lời mời nào.</p></c:otherwise>
      </c:choose>
    </section>
    </div>
  </main>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
