<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head><%@ include file="/WEB-INF/jspf/head.jspf" %></head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8 space-y-6">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Cấu hình giám sát sức khỏe</h1>
      <p class="text-sm text-slate-500">Các giá trị áp dụng chung cho toàn hệ thống.</p>
    </div>
    <c:if test="${param.saved == '1'}"><div role="status" class="rounded-xl bg-emerald-50 border border-emerald-200 p-4 text-emerald-800">Đã lưu cấu hình thành công.</div></c:if>
    <c:if test="${not empty configError}"><div role="alert" class="rounded-xl bg-rose-50 border border-rose-200 p-4 text-rose-800"><c:out value="${configError}" /></div></c:if>
    <c:if test="${not empty config}">
      <form action="${pageContext.request.contextPath}/manager/rules" method="POST" class="space-y-6">
        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.uc25CsrfToken}' />" />
        <section class="bg-white rounded-3xl border border-slate-200 p-6 space-y-4">
          <h2 class="text-lg font-bold text-slate-900">Ngưỡng nhịp tim</h2>
          <div class="grid sm:grid-cols-2 gap-4">
            <div>
              <label for="minHeartRate" class="block text-sm font-semibold text-slate-700 mb-1">Nhịp tim tối thiểu (BPM)</label>
              <input id="minHeartRate" name="minHeartRate" type="number" min="1" max="2147483647" step="1" required value="<c:out value='${empty entered ? config.minHeartRate : entered.minHeartRate}' />" class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
              <c:if test="${not empty errors.minHeartRate}"><p class="text-sm text-rose-700 mt-1"><c:out value="${errors.minHeartRate}" /></p></c:if>
            </div>
            <div>
              <label for="maxHeartRate" class="block text-sm font-semibold text-slate-700 mb-1">Nhịp tim tối đa (BPM)</label>
              <input id="maxHeartRate" name="maxHeartRate" type="number" min="1" max="2147483647" step="1" required value="<c:out value='${empty entered ? config.maxHeartRate : entered.maxHeartRate}' />" class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
              <c:if test="${not empty errors.maxHeartRate}"><p class="text-sm text-rose-700 mt-1"><c:out value="${errors.maxHeartRate}" /></p></c:if>
            </div>
          </div>
        </section>
        <section class="bg-white rounded-3xl border border-slate-200 p-6 space-y-4">
          <h2 class="text-lg font-bold text-slate-900">Quy tắc xác nhận an toàn</h2>
          <div class="grid sm:grid-cols-2 gap-4">
            <div>
              <label for="elderlyTimeoutSeconds" class="block text-sm font-semibold text-slate-700 mb-1">Thời gian Elderly xác nhận (giây)</label>
              <input id="elderlyTimeoutSeconds" name="elderlyTimeoutSeconds" type="number" min="1" max="2147483647" step="1" required value="<c:out value='${empty entered ? config.elderlyTimeoutSeconds : entered.elderlyTimeoutSeconds}' />" class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
              <c:if test="${not empty errors.elderlyTimeoutSeconds}"><p class="text-sm text-rose-700 mt-1"><c:out value="${errors.elderlyTimeoutSeconds}" /></p></c:if>
            </div>
            <div>
              <label for="familyTimeoutSeconds" class="block text-sm font-semibold text-slate-700 mb-1">Thời gian Family phản hồi (giây)</label>
              <input id="familyTimeoutSeconds" name="familyTimeoutSeconds" type="number" min="1" max="2147483647" step="1" required value="<c:out value='${empty entered ? config.familyTimeoutSeconds : entered.familyTimeoutSeconds}' />" class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
              <c:if test="${not empty errors.familyTimeoutSeconds}"><p class="text-sm text-rose-700 mt-1"><c:out value="${errors.familyTimeoutSeconds}" /></p></c:if>
            </div>
          </div>
        </section>
        <section class="bg-white rounded-3xl border border-slate-200 p-6 space-y-4">
          <h2 class="text-lg font-bold text-slate-900">Quy tắc xu hướng sức khỏe</h2>
          <div>
            <label for="consecutiveAbnormalReports" class="block text-sm font-semibold text-slate-700 mb-1">Số báo cáo bất thường liên tiếp</label>
            <input id="consecutiveAbnormalReports" name="consecutiveAbnormalReports" type="number" min="1" max="2147483647" step="1" required value="<c:out value='${empty entered ? config.consecutiveAbnormalReports : entered.consecutiveAbnormalReports}' />" class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
            <c:if test="${not empty errors.consecutiveAbnormalReports}"><p class="text-sm text-rose-700 mt-1"><c:out value="${errors.consecutiveAbnormalReports}" /></p></c:if>
          </div>
        </section>
        <div class="flex flex-wrap gap-3">
          <button type="submit" class="px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold">Lưu cấu hình</button>
          <a href="${pageContext.request.contextPath}/manager/rules" class="px-5 py-2.5 rounded-xl border border-slate-300 text-slate-700 text-sm font-semibold">Hủy thay đổi</a>
        </div>
      </form>
    </c:if>
  </main>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
