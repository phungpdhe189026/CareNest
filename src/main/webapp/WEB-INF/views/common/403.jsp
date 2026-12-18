<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">

  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 flex items-center justify-center p-6">
    <div class="max-w-md w-full bg-white rounded-3xl border border-slate-200 shadow-lg p-8 text-center">
      <div class="w-16 h-16 rounded-2xl bg-rose-50 text-rose-600 flex items-center justify-center text-3xl mx-auto mb-4">
        <i class="fa-solid fa-shield-halved"></i>
      </div>
      <h1 class="text-2xl font-extrabold text-slate-900 mb-2">Bạn không có quyền xem trang này</h1>
      <p class="text-sm text-slate-600 mb-6">
        Tài khoản hiện tại (<strong class="text-slate-800"><c:out value="${sessionScope.currentUser.roleDisplayName}" /></strong>)
        không được phân quyền truy cập đường dẫn này.
      </p>
      <a href="${pageContext.request.contextPath}${sessionScope.currentUser.dashboardPath}"
         class="inline-flex items-center gap-2 px-5 py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-sm transition">
        <i class="fa-solid fa-arrow-left"></i> Quay lại Bảng điều khiển của tôi
      </a>
    </div>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
