<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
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

      <c:if test="${sessionScope.currentUser.role == 'ELDERLY' or sessionScope.currentUser.role == 'FAMILY'}">
        <div class="bg-white/15 rounded-2xl px-5 py-3 text-right">
          <div class="text-xs text-teal-100">Số dư hoàn tiền (Credit)</div>
          <div class="text-xl font-extrabold">
            <fmt:formatNumber value="${sessionScope.currentUser.creditBalance}" type="number" groupingUsed="true" />đ
          </div>
        </div>
      </c:if>
    </div>

    <c:if test="${empty sessionScope.currentUser.email}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-5 py-4 flex flex-wrap items-center justify-between gap-3 text-sm text-amber-900">
        <div class="flex items-center gap-2.5">
          <i class="fa-solid fa-envelope-circle-check text-amber-600 text-lg"></i>
          <span>Tài khoản của bạn chưa có Email. Vui lòng cập nhật Email để sử dụng Đăng nhập OTP và Khôi phục mật khẩu.</span>
        </div>
        <a href="${pageContext.request.contextPath}/profile"
           class="px-4 py-2 rounded-xl bg-amber-600 hover:bg-amber-700 text-white font-semibold text-xs transition">
          Cập nhật Email ngay
        </a>
      </div>
    </c:if>

    <%-- Đặt cùng nút gọi SOS ở góc dưới bên trái trên dashboard. --%>
    <%@ include file="/WEB-INF/jspf/sos-call-button.jspf" %>

    <!-- Role Workspace Modules -->
    <div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
      <c:if test="${sessionScope.currentUser.role == 'ELDERLY' or sessionScope.currentUser.role == 'FAMILY'}">
        <a href="${pageContext.request.contextPath}/customer/booking"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-calendar-plus"></i>
          </div>
          <h3 class="font-bold text-slate-900">Đặt lịch &amp; Ghép Caregiver (UC-07)</h3>
          <p class="text-xs text-slate-600 mt-1">Tạo ca chăm sóc hoặc đồng hành đi khám với gợi ý dịch vụ tự động.</p>
        </a>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'ELDERLY'}">
        <div class="bg-white rounded-2xl p-5 border border-slate-200">
          <div class="w-11 h-11 rounded-xl bg-sky-50 text-sky-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-heart-pulse"></i>
          </div>
          <h3 class="font-bold text-slate-900">Smartwatch &amp; An toàn (UC-13/14/15)</h3>
          <p class="text-xs text-slate-600 mt-1">Kết nối đồng hồ, phản hồi yêu cầu liên kết người thân &amp; xác nhận "I'm Okay".</p>
        </div>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'FAMILY'}">
        <div class="bg-white rounded-2xl p-5 border border-slate-200">
          <div class="w-11 h-11 rounded-xl bg-indigo-50 text-indigo-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-people-roof"></i>
          </div>
          <h3 class="font-bold text-slate-900">Hồ sơ gia đình &amp; Đặt hộ (UC-05/12)</h3>
          <p class="text-xs text-slate-600 mt-1">Quản lý hồ sơ người thân phụ thuộc, theo dõi từ xa và thanh toán Family Pay.</p>
        </div>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'CAREGIVER'}">
        <a href="${pageContext.request.contextPath}/caregiver/shifts"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-clipboard-list"></i>
          </div>
          <h3 class="font-bold text-slate-900">Lịch trực, EVV &amp; SOP (UC-18..23)</h3>
          <p class="text-xs text-slate-600 mt-1">Xem ca được giao, Check-in GPS/OTP, thực hiện checklist và nộp báo cáo sau ca.</p>
        </a>
        <a href="${pageContext.request.contextPath}/caregiver/register-shifts"
           class="bg-white rounded-2xl p-5 border border-slate-200 hover:border-brand-500 hover:shadow-md transition block">
          <div class="w-11 h-11 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-calendar-plus"></i>
          </div>
          <h3 class="font-bold text-slate-900">Đăng ký ca làm &amp; Quản lý số ca</h3>
          <p class="text-xs text-slate-600 mt-1">Đăng ký ca trong ngày hoặc trước tối đa 1 tuần và theo dõi hạn mức ca mỗi ngày.</p>
        </a>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'STAFF'}">
        <div class="bg-white rounded-2xl p-5 border border-slate-200">
          <div class="w-11 h-11 rounded-xl bg-rose-50 text-rose-700 flex items-center justify-center text-lg mb-3">
            <i class="fa-solid fa-triangle-exclamation"></i>
          </div>
          <h3 class="font-bold text-slate-900">Xử lý SOS &amp; Khiếu nại (UC-16/17)</h3>
          <p class="text-xs text-slate-600 mt-1">Tiếp nhận cảnh báo SOS đã sàng lọc và xử lý Ticket đánh giá / quá hạn thanh toán.</p>
        </div>
      </c:if>

      <c:if test="${sessionScope.currentUser.role == 'MANAGER'}">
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
        <h3 class="font-bold text-slate-900">Hồ sơ cá nhân &amp; Đổi mật khẩu (UC-03)</h3>
        <p class="text-xs text-slate-600 mt-1">Cập nhật họ tên, số điện thoại, bật chế độ chữ lớn Easy Mode và đổi mật khẩu.</p>
      </a>
    </div>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
