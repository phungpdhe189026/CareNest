<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">

  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8 space-y-6">
    <!-- Welcome Card -->
    <div class="bg-gradient-to-r from-brand-700 to-teal-600 text-white rounded-3xl p-6 sm:p-8 shadow-md flex flex-wrap items-center justify-between gap-4">
      <div>
        <span class="inline-block text-xs font-bold uppercase tracking-wider bg-white/15 px-3 py-1 rounded-full mb-2">
          <c:out value="${sessionScope.currentUser.roleDisplayName}" />
        </span>
        <h1 class="text-2xl sm:text-3xl font-extrabold">
          Xin chào, <c:out value="${sessionScope.currentUser.fullName}" />!
        </h1>
        <p class="text-sm text-teal-50 mt-1">
          SĐT: <c:out value="${sessionScope.currentUser.phone}" />
          <c:if test="${not empty sessionScope.currentUser.email}">
            • Email: <c:out value="${sessionScope.currentUser.email}" />
          </c:if>
        </p>
      </div>
    </div>

    <c:if test="${empty sessionScope.currentUser.email}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-5 py-4 flex flex-wrap items-center justify-between gap-3 text-sm text-amber-900">
        <div class="flex items-center gap-2.5">
          <i class="fa-solid fa-envelope-circle-check text-amber-600 text-lg"></i>
          <span>Tài khoản của bạn chưa có Email. Vui lòng thêm Email để dùng tính năng Đăng nhập bằng mã 6 số và Lấy lại mật khẩu.</span>
        </div>
        <a href="${pageContext.request.contextPath}/profile"
           class="px-4 py-2 rounded-xl bg-amber-600 hover:bg-amber-700 text-white font-semibold text-xs transition">
          Cập nhật Email ngay
        </a>
      </div>
    </c:if>

    <c:if test="${sessionScope.currentUser.role == 'ELDERLY' or sessionScope.currentUser.role == 'FAMILY'}">
      <%-- Đặt cùng nút gọi SOS ở góc dưới bên trái trên dashboard. --%>
      <%@ include file="/WEB-INF/jspf/sos-call-button.jspf" %>
    </c:if>

    <!-- Role Workspace Modules -->
    <div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
      <c:if test="${sessionScope.currentUser.role == 'ELDERLY' or sessionScope.currentUser.role == 'FAMILY'}">
        <a href="${pageContext.request.contextPath}/customer/booking"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-calendar-plus"></i>
          </div>
          <h3 class="font-bold text-slate-900">Đặt lịch &amp; Tìm điều dưỡng</h3>
          <p class="text-xs text-slate-600 mt-1">Đặt ngay (tìm điều dưỡng đang sẵn sàng quanh bạn) hoặc Đặt trước cho lịch hẹn sắp tới.</p>
        </a>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'ELDERLY'}">
        <a href="${pageContext.request.contextPath}/elderly/smartwatch"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-sky-50 text-sky-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-heart-pulse"></i>
          </div>
          <h3 class="font-bold text-slate-900">Đồng hồ sức khỏe &amp; An toàn</h3>
          <p class="text-xs text-slate-600 mt-1">Kết nối đồng hồ theo dõi nhịp tim, oxy trong máu (SpO2), cài mức cảnh báo và gửi tín hiệu khẩn cấp.</p>
        </a>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'FAMILY'}">
        <a href="${pageContext.request.contextPath}/family/recipients"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-indigo-50 text-indigo-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-people-roof"></i>
          </div>
          <h3 class="font-bold text-slate-900">Hồ sơ gia đình &amp; Đặt hộ</h3>
          <p class="text-xs text-slate-600 mt-1">Quản lý hồ sơ người thân phụ thuộc, theo dõi từ xa và thanh toán Family Pay.</p>
        </a>
        <a href="${pageContext.request.contextPath}/family/sos"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-rose-400 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-heart-pulse"></i>
          </div>
          <h3 class="font-bold text-slate-900">Giám sát Smartwatch &amp; SOS Gia đình</h3>
          <p class="text-xs text-slate-600 mt-1">Xem nhịp tim, SpO2 thời gian thực và xử lý cảnh báo SOS Tầng 2 của người thân.</p>
        </a>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'CAREGIVER'}">
        <a href="${pageContext.request.contextPath}/caregiver/shifts"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-clipboard-list"></i>
          </div>
          <h3 class="font-bold text-slate-900">Bật Online, Nhận đơn &amp; Ca làm</h3>
          <p class="text-xs text-slate-600 mt-1">Bật/tắt Online, nhận đơn Đặt ngay hoặc Đặt trước, Check-in, nộp báo cáo sau ca và Check-out.</p>
        </a>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'STAFF'}">
        <a href="${pageContext.request.contextPath}/staff/dispatch"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-people-arrows"></i>
          </div>
          <h3 class="font-bold text-slate-900">Điều phối &amp; Gán ca Thủ công</h3>
          <p class="text-xs text-slate-600 mt-1">Gán điều dưỡng cho đơn chờ và xử lý thay thế khẩn cấp khi nhân viên bỏ ca hoặc gặp sự cố.</p>
        </a>
        <a href="${pageContext.request.contextPath}/staff/reviews"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-amber-50 text-amber-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-star-half-stroke"></i>
          </div>
          <h3 class="font-bold text-slate-900">Quản lý &amp; Xử lý Đánh giá</h3>
          <p class="text-xs text-slate-600 mt-1">Theo dõi đánh giá sau ca, phản hồi khách hàng và kiểm duyệt nhận xét.</p>
        </a>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'MANAGER'}">
        <a href="${pageContext.request.contextPath}/manager/accounts"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-amber-50 text-amber-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-user-nurse"></i>
          </div>
          <h3 class="font-bold text-slate-900">Quản lý Điều dưỡng &amp; Nhân sự</h3>
          <p class="text-xs text-slate-600 mt-1">Thêm mới, cập nhật chuyên môn và trạng thái hoạt động của đội ngũ Điều dưỡng / Nhân viên.</p>
        </a>
        <a href="${pageContext.request.contextPath}/manager/shifts"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-signal"></i>
          </div>
          <h3 class="font-bold text-slate-900">Nhân viên đang trong ca (Online)</h3>
          <p class="text-xs text-slate-600 mt-1">Theo dõi điều dưỡng đang làm việc, tìm kiếm và lọc theo trạng thái, dịch vụ, ngày.</p>
        </a>
      </c:if>

      <a href="${pageContext.request.contextPath}/profile"
         class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
        <div class="w-11 h-11 rounded-xl bg-slate-100 text-slate-700 flex items-center justify-center text-lg mb-3">
          <i class="fa-solid fa-user-gear"></i>
        </div>
        <h3 class="font-bold text-slate-900">Hồ sơ cá nhân &amp; Đổi mật khẩu</h3>
        <p class="text-xs text-slate-600 mt-1">
          <c:choose>
            <c:when test="${sessionScope.currentUser.easyModeAllowed}">
              Cập nhật họ tên, số điện thoại, bật chế độ Chữ lớn và đổi mật khẩu.
            </c:when>
            <c:otherwise>
              Cập nhật họ tên, số điện thoại, email và đổi mật khẩu.
            </c:otherwise>
          </c:choose>
        </p>
      </a>
    </div>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
