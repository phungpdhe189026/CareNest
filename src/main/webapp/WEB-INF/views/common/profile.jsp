<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">

  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-6xl w-full mx-auto px-4 py-8 space-y-6">
    <!-- Top Header + Optional Compact Loyalty Card -->
    <div class="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
      <div>
        <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-brand-50 text-brand-700 text-xs font-bold mb-2">
          <i class="fa-solid fa-user-check"></i>
          <span><c:out value="${sessionScope.currentUser.roleDisplayName}" /></span>
        </div>
        <h1 class="text-2xl sm:text-3xl font-extrabold text-slate-900">Quản lý hồ sơ cá nhân &amp; mật khẩu</h1>
        <p class="text-sm text-slate-500 mt-1">Cập nhật thông tin tài khoản, cỡ chữ hiển thị và bảo mật đăng nhập của bạn.</p>
      </div>

      <c:if test="${not empty loyalty}">
        <section class="rounded-2xl px-5 py-4 bg-gradient-to-br from-teal-50 to-emerald-50 border border-teal-200 text-teal-950 shadow-xs lg:min-w-[340px]">
          <div class="flex items-center justify-between gap-4">
            <div>
              <h2 class="font-bold text-xs uppercase tracking-wide text-teal-700 flex items-center gap-1.5">
                <i class="fa-solid fa-gift" aria-hidden="true"></i>Điểm thưởng CareNest
              </h2>
              <p class="text-2xl font-extrabold text-teal-900 mt-0.5"><fmt:formatNumber value="${loyalty.balance}"/> điểm</p>
            </div>
            <c:if test="${loyalty.enabled}">
              <div class="text-right">
                <span class="block text-xs text-teal-700">Giá trị quy đổi</span>
                <strong class="text-base font-extrabold text-brand-700"><fmt:formatNumber value="${loyalty.equivalent}"/>đ</strong>
              </div>
            </c:if>
          </div>
          <p class="text-xs text-teal-800 mt-2 pt-2 border-t border-teal-200/70">
            <c:choose>
              <c:when test="${loyalty.enabled}">
                Mỗi ${loyalty.step} điểm giảm <fmt:formatNumber value="${loyalty.value}"/>đ, tối đa ${loyalty.cap}% mỗi lần đặt lịch.
              </c:when>
              <c:otherwise>Chương trình tạm dừng — số điểm của bạn vẫn được giữ nguyên.</c:otherwise>
            </c:choose>
          </p>
        </section>
      </c:if>
    </div>

    <!-- Primary Account & Password Grid (Always Balanced 2 Columns) -->
    <div class="grid md:grid-cols-2 gap-6 items-stretch">
      <!-- Personal Info -->
      <section class="bg-white rounded-3xl p-6 border border-slate-200 shadow-xs flex flex-col">
        <div class="mb-5">
          <h2 class="text-lg font-extrabold text-slate-900 flex items-center gap-2">
            <span class="w-9 h-9 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center">
              <i class="fa-solid fa-id-card"></i>
            </span>
            <span>Thông tin cá nhân</span>
          </h2>
          <p class="text-xs text-slate-500 mt-1">Dùng để đăng nhập và nhận thông báo chăm sóc.</p>
        </div>

        <c:if test="${empty sessionScope.currentUser.email and empty requestScope.profileError}">
          <div class="mb-4 p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-amber-800 text-sm">
            Tài khoản của bạn chưa có Email. Vui lòng thêm Email để dùng tính năng Đăng nhập bằng mã 6 số và Lấy lại mật khẩu.
          </div>
        </c:if>

        <c:if test="${not empty requestScope.profileError}">
          <div data-auto-dismiss="5000" class="mb-4 p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
            <c:out value="${requestScope.profileError}" />
          </div>
        </c:if>

        <form action="${pageContext.request.contextPath}/profile" method="POST" class="flex-1 flex flex-col space-y-4">
          <input type="hidden" name="action" value="updateProfile" />
          <div>
            <label for="profName" class="block text-sm font-semibold text-slate-700 mb-1">Họ và tên</label>
            <input id="profName" name="fullName" type="text" required minlength="2" maxlength="100"
                   value="<c:out value='${requestScope.prefillFullName != null ? requestScope.prefillFullName : sessionScope.currentUser.fullName}' />"
                   class="w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
          </div>
          <div>
            <label for="profPhone" class="block text-sm font-semibold text-slate-700 mb-1">Số điện thoại</label>
            <input id="profPhone" name="phone" type="tel" required maxlength="20"
                   value="<c:out value='${requestScope.prefillPhone != null ? requestScope.prefillPhone : sessionScope.currentUser.phone}' />"
                   class="w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
          </div>
          <div>
            <label for="profEmail" class="block text-sm font-semibold text-slate-700 mb-1">Email (Bắt buộc - để nhận mã xác nhận 6 số)</label>
            <input id="profEmail" name="email" type="email" required maxlength="100"
                   value="<c:out value='${requestScope.prefillEmail != null ? requestScope.prefillEmail : sessionScope.currentUser.email}' />"
                   placeholder="email@gmail.com"
                   class="w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
          </div>
          <c:if test="${sessionScope.currentUser.easyModeAllowed}">
            <label class="flex items-center gap-2.5 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer">
              <input type="checkbox" name="easyMode" ${(requestScope.prefillEasyMode != null ? requestScope.prefillEasyMode : sessionScope.currentUser.easyMode) ? 'checked' : ''}
                     class="w-5 h-5 accent-brand-600 rounded" />
              <span class="text-sm font-medium text-slate-700">Bật giao diện Chữ lớn dễ đọc</span>
            </label>
          </c:if>
          <div class="pt-2 mt-auto">
            <button type="submit" class="w-full sm:w-auto px-6 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold transition shadow-xs">
              Lưu thay đổi
            </button>
          </div>
        </form>
      </section>

      <!-- Change Password -->
      <section class="bg-white rounded-3xl p-6 border border-slate-200 shadow-xs flex flex-col">
        <div class="mb-5">
          <h2 class="text-lg font-extrabold text-slate-900 flex items-center gap-2">
            <span class="w-9 h-9 rounded-xl bg-slate-100 text-slate-700 flex items-center justify-center">
              <i class="fa-solid fa-key"></i>
            </span>
            <span>Đổi mật khẩu</span>
          </h2>
          <p class="text-xs text-slate-500 mt-1">Nên chọn mật khẩu từ 6 ký tự trở lên, riêng tư và dễ nhớ.</p>
        </div>

        <c:if test="${not empty requestScope.passwordError}">
          <div data-auto-dismiss="5000" class="mb-4 p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
            <c:out value="${requestScope.passwordError}" />
          </div>
        </c:if>

        <form action="${pageContext.request.contextPath}/profile" method="POST" class="flex-1 flex flex-col space-y-4">
          <input type="hidden" name="action" value="changePassword" />
          <div>
            <label for="curPass" class="block text-sm font-semibold text-slate-700 mb-1">Mật khẩu hiện tại</label>
            <div class="relative">
              <input id="curPass" name="currentPassword" type="password" required
                     placeholder="Nhập mật khẩu đang dùng"
                     class="w-full px-4 py-2.5 pr-24 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
              <button type="button" id="toggleCurPass" onclick="togglePassword('curPass', 'toggleCurPass')"
                      class="absolute right-2 top-1/2 -translate-y-1/2 px-2 py-1 rounded-lg text-xs font-semibold text-slate-600 bg-slate-100 hover:bg-slate-200">
                <i class="fa-solid fa-eye"></i> <span>Hiện</span>
              </button>
            </div>
          </div>
          <div>
            <label for="profNewPass" class="block text-sm font-semibold text-slate-700 mb-1">Mật khẩu mới</label>
            <div class="relative">
              <input id="profNewPass" name="newPassword" type="password" required minlength="6"
                     placeholder="Từ 6 ký tự trở lên"
                     class="w-full px-4 py-2.5 pr-24 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
              <button type="button" id="toggleProfNewPass" onclick="togglePassword('profNewPass', 'toggleProfNewPass')"
                      class="absolute right-2 top-1/2 -translate-y-1/2 px-2 py-1 rounded-lg text-xs font-semibold text-slate-600 bg-slate-100 hover:bg-slate-200">
                <i class="fa-solid fa-eye"></i> <span>Hiện</span>
              </button>
            </div>
          </div>
          <div>
            <label for="profConfPass" class="block text-sm font-semibold text-slate-700 mb-1">Xác nhận mật khẩu mới</label>
            <div class="relative">
              <input id="profConfPass" name="confirmPassword" type="password" required minlength="6"
                     placeholder="Nhập lại mật khẩu mới ở trên"
                     class="w-full px-4 py-2.5 pr-24 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
              <button type="button" id="toggleProfConfPass" onclick="togglePassword('profConfPass', 'toggleProfConfPass')"
                      class="absolute right-2 top-1/2 -translate-y-1/2 px-2 py-1 rounded-lg text-xs font-semibold text-slate-600 bg-slate-100 hover:bg-slate-200">
                <i class="fa-solid fa-eye"></i> <span>Hiện</span>
              </button>
            </div>
          </div>
          <div class="pt-2 mt-auto">
            <button type="submit" class="w-full sm:w-auto px-6 py-2.5 rounded-xl bg-slate-800 hover:bg-slate-900 text-white text-sm font-bold transition shadow-xs">
              Cập nhật mật khẩu
            </button>
          </div>
        </form>
      </section>
    </div>

    <!-- Separate Bottom Section for ELDERLY: Administrative Info + Link to Dedicated Health Profile -->
    <c:if test="${isElderlyProfile}">
      <section class="bg-white rounded-3xl p-6 border border-slate-200 shadow-xs space-y-5">
        <div class="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-4">
          <div>
            <h2 class="text-lg font-extrabold text-slate-900 flex items-center gap-2">
              <span class="w-9 h-9 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center">
                <i class="fa-solid fa-address-card"></i>
              </span>
              <span>Giấy tờ cá nhân</span>
            </h2>
            <p class="text-xs text-slate-500 mt-1">Thông tin CCCD/nghề nghiệp của bạn. Bệnh nền, thuốc và chỉ số khám được quản lý riêng tại Hồ sơ sức khỏe.</p>
          </div>
          <c:if test="${not empty personalHealthProfile}">
            <a href="${pageContext.request.contextPath}/customer/health"
               class="inline-flex items-center gap-2 rounded-xl bg-brand-600 hover:bg-brand-700 px-4 py-2.5 text-sm font-bold text-white transition shadow-xs">
              <i class="fa-solid fa-notes-medical"></i> Mở trang Hồ sơ sức khỏe
            </a>
          </c:if>
        </div>

        <c:choose>
          <c:when test="${empty personalHealthProfile}">
            <div class="rounded-2xl bg-slate-50 border border-slate-200 p-5 flex flex-wrap items-center justify-between gap-4">
              <p class="text-sm text-slate-600">Bạn chưa tạo Hồ sơ sức khỏe cá nhân. Tạo hồ sơ để lưu giấy tờ và giúp điều dưỡng nắm rõ tình trạng khi chăm sóc.</p>
              <a href="${pageContext.request.contextPath}/customer/health?action=new"
                 class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold transition">
                <i class="fa-solid fa-plus"></i> Tạo hồ sơ sức khỏe
              </a>
            </div>
          </c:when>
          <c:otherwise>
            <c:set var="health" value="${personalHealthProfile}" />
            <c:if test="${param.healthIdentitySaved == '1'}">
              <div data-auto-dismiss="5000" class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-sm">
                <i class="fa-solid fa-circle-check mr-1.5"></i>Đã lưu thông tin giấy tờ cá nhân.
              </div>
            </c:if>
            <c:if test="${not empty healthIdentityError}">
              <div data-auto-dismiss="5000" class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
                <c:out value="${healthIdentityError}" />
              </div>
            </c:if>

            <!-- Compact 4-column Administrative Form -->
            <form action="${pageContext.request.contextPath}/profile" method="post" class="space-y-4">
              <input type="hidden" name="action" value="updateHealthIdentity">
              <div class="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
                <label class="block text-sm font-semibold text-slate-700">Số CCCD / giấy tờ tùy thân
                  <input name="identityNumber" maxlength="30" value="<c:out value='${health.examination.identityNumber}'/>"
                         placeholder="VD: 001055012345"
                         class="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600">
                </label>
                <label class="block text-sm font-semibold text-slate-700">Ngày cấp
                  <input type="date" name="identityIssueDate" value="${health.examination.identityIssueDate}"
                         class="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600">
                </label>
                <label class="block text-sm font-semibold text-slate-700">Nơi cấp
                  <input name="identityIssuePlace" maxlength="150" value="<c:out value='${health.examination.identityIssuePlace}'/>"
                         placeholder="Cục Cảnh sát QLHC..."
                         class="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600">
                </label>
                <label class="block text-sm font-semibold text-slate-700">Nghề nghiệp
                  <input name="occupation" maxlength="100" value="<c:out value='${health.examination.occupation}'/>"
                         placeholder="VD: Đã nghỉ hưu"
                         class="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600">
                </label>
              </div>
              <div>
                <button type="submit" class="px-5 py-2.5 rounded-xl border border-slate-300 bg-slate-900 hover:bg-slate-800 text-white text-sm font-bold transition">
                  Lưu thông tin giấy tờ
                </button>
              </div>
            </form>
          </c:otherwise>
        </c:choose>
      </section>
    </c:if>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
