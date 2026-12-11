<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50">

  <!-- Top Minimal Bar -->
  <header class="bg-white border-b border-slate-200 px-4 sm:px-6 py-3.5">
    <div class="max-w-6xl mx-auto flex items-center justify-between">
      <a href="${pageContext.request.contextPath}/home" class="flex items-center gap-2.5 group">
        <div class="w-9 h-9 rounded-xl bg-brand-600 text-white flex items-center justify-center shadow-sm group-hover:bg-brand-700 transition">
          <i class="fa-solid fa-heart-pulse text-lg"></i>
        </div>
        <div>
          <span class="font-extrabold text-lg text-slate-900 tracking-tight">AnTâm<span class="text-brand-600">Care</span></span>
          <span class="hidden sm:inline-block text-xs text-slate-400 ml-2 border-l border-slate-200 pl-2">Chăm sóc tận tâm, An tâm mỗi ngày</span>
        </div>
      </a>
      <a href="${pageContext.request.contextPath}/home" class="text-sm font-medium text-slate-600 hover:text-brand-700 flex items-center gap-1.5 transition">
        <i class="fa-solid fa-arrow-left"></i> Quay lại trang chủ
      </a>
    </div>
  </header>

  <!-- Full-Screen Auth Container -->
  <main class="flex-1 flex items-center justify-center p-4 sm:p-6">
    <div class="w-full max-w-4xl bg-white rounded-3xl shadow-xl border border-slate-200 overflow-hidden grid grid-cols-1 md:grid-cols-12">

      <!-- Left Brand Panel -->
      <div class="md:col-span-5 bg-gradient-to-br from-brand-700 via-brand-600 to-teal-500 text-white p-8 flex flex-col justify-between">
        <div>
          <div class="inline-flex items-center gap-2 bg-white/15 px-3 py-1 rounded-full text-xs font-semibold mb-6">
            <i class="fa-solid fa-shield-heart"></i> Nền tảng chăm sóc người cao tuổi
          </div>
          <h1 class="text-2xl sm:text-3xl font-extrabold leading-tight mb-3">An tâm kết nối, chăm sóc trọn vẹn</h1>
          <p class="text-sm text-teal-50/90 leading-relaxed">
            Đặt lịch điều dưỡng tại nhà hoặc đồng hành đi khám, theo dõi sinh tồn qua Smartwatch và cảnh báo SOS đa tầng 24/7.
          </p>
        </div>
        <div class="mt-8 space-y-3 text-xs text-teal-50">
          <div class="flex items-center gap-2.5">
            <i class="fa-solid fa-circle-check text-teal-200"></i>
            <span>Giao diện chữ lớn thân thiện cho người 50–75 tuổi</span>
          </div>
          <div class="flex items-center gap-2.5">
            <i class="fa-solid fa-circle-check text-teal-200"></i>
            <span>Đăng nhập nhanh bằng SĐT / Email &amp; mã OTP không cần nhớ mật khẩu</span>
          </div>
          <div class="flex items-center gap-2.5">
            <i class="fa-solid fa-circle-check text-teal-200"></i>
            <span>Tự động ghép điều dưỡng quen &amp; kiểm tra hiện diện EVV</span>
          </div>
          <div class="flex items-center gap-2.5">
            <i class="fa-solid fa-circle-check text-teal-200"></i>
            <span>Thanh toán linh hoạt Pay Now / Family Pay / Pay Later</span>
          </div>
        </div>
      </div>

      <!-- Right Auth Form Panel -->
      <div class="md:col-span-7 p-6 sm:p-8 flex flex-col justify-center">
        <!-- Mode Tabs -->
        <div class="flex flex-wrap items-center gap-2 border-b border-slate-200 pb-3 mb-6">
          <a href="${pageContext.request.contextPath}/login"
             class="px-4 py-2 rounded-xl text-sm font-semibold transition ${(authMode == 'login' or authMode == 'login-otp' or authMode == 'login-otp-verify') ? 'bg-brand-600 text-white shadow-xs' : 'text-slate-600 hover:bg-slate-100'}">
            Đăng nhập
          </a>
          <a href="${pageContext.request.contextPath}/register"
             class="px-4 py-2 rounded-xl text-sm font-semibold transition ${authMode == 'register' ? 'bg-brand-600 text-white shadow-xs' : 'text-slate-600 hover:bg-slate-100'}">
            Đăng ký
          </a>
          <a href="${pageContext.request.contextPath}/forgot-password"
             class="px-4 py-2 rounded-xl text-sm font-semibold transition ${(authMode == 'forgot' or authMode == 'verify-otp' or authMode == 'reset') ? 'bg-brand-600 text-white shadow-xs' : 'text-slate-600 hover:bg-slate-100'}">
            Quên mật khẩu
          </a>
        </div>

        <!-- Feedback Banners -->
        <c:if test="${not empty requestScope.errorMessage}">
          <div class="mb-4 p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm flex items-start gap-2.5">
            <i class="fa-solid fa-triangle-exclamation mt-0.5"></i>
            <span><c:out value="${requestScope.errorMessage}" /></span>
          </div>
        </c:if>

        <c:if test="${not empty requestScope.successMessage}">
          <div class="mb-4 p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-700 text-sm flex items-start gap-2.5">
            <i class="fa-solid fa-circle-check mt-0.5"></i>
            <span><c:out value="${requestScope.successMessage}" /></span>
          </div>
        </c:if>

        <c:if test="${not empty sessionScope.flashInfo}">
          <div class="mb-4 p-3.5 rounded-xl bg-sky-50 border border-sky-200 text-sky-800 text-sm flex items-start gap-2.5">
            <i class="fa-solid fa-circle-info mt-0.5"></i>
            <span><c:out value="${sessionScope.flashInfo}" /></span>
          </div>
          <c:remove var="flashInfo" scope="session" />
        </c:if>

        <!-- ==================== MODE: LOGIN (PASSWORD) ==================== -->
        <c:if test="${authMode == 'login'}">
          <div>
            <div class="flex flex-wrap items-center justify-between gap-2 mb-4">
              <div>
                <h2 class="text-xl font-bold text-slate-900">Đăng nhập tài khoản</h2>
                <p class="text-xs text-slate-500">Hỗ trợ SĐT hoặc Email. Nếu khó nhớ mật khẩu, hãy chọn đăng nhập OTP.</p>
              </div>
            </div>

            <!-- Login Sub-mode Switcher: Password vs OTP -->
            <div class="grid grid-cols-2 gap-2 p-1 bg-slate-100 rounded-xl mb-5">
              <a href="${pageContext.request.contextPath}/login"
                 class="text-center py-2 px-3 rounded-lg text-xs sm:text-sm font-semibold bg-white text-brand-700 shadow-xs">
                <i class="fa-solid fa-lock mr-1"></i> Bằng Mật khẩu
              </a>
              <a href="${pageContext.request.contextPath}/login-otp"
                 class="text-center py-2 px-3 rounded-lg text-xs sm:text-sm font-semibold text-slate-600 hover:text-slate-900">
                <i class="fa-solid fa-mobile-screen mr-1"></i> Mã OTP (Không cần MK)
              </a>
            </div>

            <form action="${pageContext.request.contextPath}/login" method="POST" class="space-y-4">
              <div>
                <label for="loginIdentifier" class="block text-sm font-semibold text-slate-700 mb-1.5">Số điện thoại hoặc Email</label>
                <input id="loginIdentifier" name="identifier" type="text" required autofocus
                       value="<c:out value='${requestScope.prefillIdentifier}' />"
                       placeholder="VD: 0904112233 hoặc minhanh@gmail.com"
                       class="w-full px-4 py-3 rounded-xl border border-slate-300 text-base focus:outline-none focus:border-brand-600" />
              </div>
              <div>
                <label for="loginPass" class="block text-sm font-semibold text-slate-700 mb-1.5">Mật khẩu</label>
                <div class="relative">
                  <input id="loginPass" name="password" type="password" required
                         placeholder="Nhập mật khẩu của bạn"
                         class="w-full px-4 py-3 pr-24 rounded-xl border border-slate-300 text-base focus:outline-none focus:border-brand-600" />
                  <button type="button" id="toggleLoginPass" onclick="togglePassword('loginPass', 'toggleLoginPass')"
                          class="absolute right-2.5 top-1/2 -translate-y-1/2 px-2.5 py-1.5 rounded-lg text-xs font-semibold text-slate-600 bg-slate-100 hover:bg-slate-200 flex items-center gap-1">
                    <i class="fa-solid fa-eye"></i> <span>Hiện</span>
                  </button>
                </div>
              </div>
              <div class="flex flex-wrap items-center justify-between gap-2 text-xs sm:text-sm">
                <label class="inline-flex items-center gap-2 cursor-pointer text-slate-700 select-none">
                  <input type="checkbox" name="rememberMe" value="true"
                         ${requestScope.prefillRememberMe == null || requestScope.prefillRememberMe ? 'checked' : ''}
                         class="w-4 h-4 accent-brand-600 rounded" />
                  <span>Ghi nhớ đăng nhập (7 ngày)</span>
                </label>
                <a href="${pageContext.request.contextPath}/forgot-password" class="text-brand-700 font-semibold hover:underline">Quên mật khẩu?</a>
              </div>
              <button type="submit" class="w-full py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-base transition shadow-sm">
                Đăng nhập
              </button>
              <p class="text-center text-xs text-slate-500">Chưa có tài khoản? <a href="${pageContext.request.contextPath}/register" class="text-brand-700 font-semibold hover:underline">Đăng ký</a></p>
            </form>
          </div>
        </c:if>

        <!-- ==================== MODE: LOGIN OTP (SEND) ==================== -->
        <c:if test="${authMode == 'login-otp'}">
          <div>
            <h2 class="text-xl font-bold text-slate-900 mb-1">Đăng nhập nhanh không cần mật khẩu</h2>
            <p class="text-xs text-slate-500 mb-4">Dành cho Người cao tuổi &amp; Người thân: nhập <strong>Số điện thoại</strong> để nhận tin nhắn SMS hoặc nhập <strong>Email</strong> để nhận mã 6 số qua Gmail.</p>

            <div class="grid grid-cols-2 gap-2 p-1 bg-slate-100 rounded-xl mb-5">
              <a href="${pageContext.request.contextPath}/login"
                 class="text-center py-2 px-3 rounded-lg text-xs sm:text-sm font-semibold text-slate-600 hover:text-slate-900">
                <i class="fa-solid fa-lock mr-1"></i> Bằng Mật khẩu
              </a>
              <a href="${pageContext.request.contextPath}/login-otp"
                 class="text-center py-2 px-3 rounded-lg text-xs sm:text-sm font-semibold bg-white text-brand-700 shadow-xs">
                <i class="fa-solid fa-mobile-screen mr-1"></i> Mã OTP (Không cần MK)
              </a>
            </div>

            <form action="${pageContext.request.contextPath}/login-otp" method="POST" class="space-y-4">
              <input type="hidden" name="action" value="send" />
              <div>
                <label for="otpIdentifier" class="block text-sm font-semibold text-slate-700 mb-1.5">Số điện thoại (SMS) hoặc Email (Gmail)</label>
                <input id="otpIdentifier" name="identifier" type="text" required autofocus
                       value="<c:out value='${requestScope.prefillIdentifier}' />"
                       placeholder="VD: 0901000005 hoặc elderly@antamcare.vn"
                       class="w-full px-4 py-3 rounded-xl border border-slate-300 text-base focus:outline-none focus:border-brand-600" />
              </div>
              <button type="submit" class="w-full py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-base transition shadow-sm">
                Gửi mã xác nhận 6 số
              </button>
            </form>
          </div>
        </c:if>

        <!-- ==================== MODE: LOGIN OTP (VERIFY) ==================== -->
        <c:if test="${authMode == 'login-otp-verify'}">
          <div>
            <h2 class="text-xl font-bold text-slate-900 mb-1">Nhập mã xác nhận 6 số</h2>
            <p class="text-xs text-slate-500 mb-4">
              <c:choose>
                <c:when test="${sessionScope.otpLoginChannel == 'EMAIL'}">
                  Mã OTP đã được gửi qua <strong>Gmail</strong> tới <strong><c:out value="${sessionScope.otpLoginTarget}" /></strong> (hiệu lực 5 phút). Vui lòng kiểm tra Hộp thư đến hoặc mục Thư rác (Spam).
                </c:when>
                <c:otherwise>
                  Tin nhắn <strong>SMS</strong> chứa mã OTP đã được gửi tới số <strong><c:out value="${sessionScope.otpLoginTarget}" /></strong> (hiệu lực 5 phút).
                </c:otherwise>
              </c:choose>
            </p>

            <form action="${pageContext.request.contextPath}/login-otp" method="POST" class="space-y-4">
              <input type="hidden" name="action" value="verify" />
              <div>
                <label for="loginOtpCode" class="block text-sm font-semibold text-slate-700 mb-1.5">Mã OTP (6 chữ số)</label>
                <input id="loginOtpCode" name="otpCode" type="text" inputmode="numeric" maxlength="6" required autofocus
                       placeholder="Nhập 6 chữ số"
                       class="w-full px-4 py-3 rounded-xl border border-slate-300 text-center text-xl font-bold tracking-widest focus:outline-none focus:border-brand-600" />
              </div>
              <label class="inline-flex items-center gap-2 text-xs sm:text-sm text-slate-700 cursor-pointer select-none">
                <input type="checkbox" name="rememberMe" value="true"
                       ${requestScope.prefillRememberMe == null || requestScope.prefillRememberMe ? 'checked' : ''}
                       class="w-4 h-4 accent-brand-600 rounded" />
                <span>Ghi nhớ đăng nhập (7 ngày)</span>
              </label>
              <button type="submit" class="w-full py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-base transition shadow-sm">
                Xác nhận &amp; Đăng nhập
              </button>
            </form>

            <div class="mt-4 flex flex-wrap items-center justify-between gap-2 text-xs">
              <form action="${pageContext.request.contextPath}/login-otp" method="POST" class="inline">
                <input type="hidden" name="action" value="send" />
                <input type="hidden" name="identifier" value="<c:out value='${sessionScope.otpLoginTarget}' />" />
                <button type="submit" class="text-brand-700 font-semibold hover:underline">Gửi lại mã mới (sau 60 giây)</button>
              </form>
              <a href="${pageContext.request.contextPath}/login-otp" class="text-slate-500 hover:underline">Đổi SĐT / Email khác</a>
            </div>
          </div>
        </c:if>

        <!-- ==================== MODE: REGISTER ==================== -->
        <c:if test="${authMode == 'register'}">
          <div>
            <h2 class="text-xl font-bold text-slate-900 mb-1">Đăng ký tài khoản Khách hàng</h2>
            <p class="text-xs text-slate-500 mb-4">Dành cho Người cao tuổi (tự chủ 50–75 tuổi) hoặc Người thân giám hộ.</p>

            <form action="${pageContext.request.contextPath}/register" method="POST" class="space-y-3.5">
              <div>
                <label for="regRole" class="block text-sm font-semibold text-slate-700 mb-1">Loại tài khoản</label>
                <select id="regRole" name="role" class="w-full px-4 py-3 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600">
                  <option value="ELDERLY" ${requestScope.prefillRole == 'ELDERLY' ? 'selected' : ''}>Người cao tuổi (Tự đặt lịch &amp; quản lý)</option>
                  <option value="FAMILY" ${requestScope.prefillRole == 'FAMILY' ? 'selected' : ''}>Người thân / Giám hộ (Theo dõi &amp; đặt hộ)</option>
                </select>
              </div>
              <div>
                <label for="regName" class="block text-sm font-semibold text-slate-700 mb-1">Họ và tên</label>
                <input id="regName" name="fullName" type="text" required
                       value="<c:out value='${requestScope.prefillFullName}' />"
                       placeholder="VD: Nguyễn Văn Hùng"
                       class="w-full px-4 py-3 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
              </div>
              <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label for="regPhone" class="block text-sm font-semibold text-slate-700 mb-1">Số điện thoại (Bắt buộc)</label>
                  <input id="regPhone" name="phone" type="tel" required
                         value="<c:out value='${requestScope.prefillPhone}' />"
                         placeholder="09xxxxxxxx"
                         class="w-full px-4 py-3 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
                </div>
                <div>
                  <label for="regEmail" class="block text-sm font-semibold text-slate-700 mb-1">Email (Bắt buộc)</label>
                  <input id="regEmail" name="email" type="email" required
                         value="<c:out value='${requestScope.prefillEmail}' />"
                         placeholder="email@gmail.com"
                         class="w-full px-4 py-3 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
                </div>
              </div>
              <div>
                <label for="regPass" class="block text-sm font-semibold text-slate-700 mb-1">Mật khẩu</label>
                <div class="relative">
                  <input id="regPass" name="password" type="password" required minlength="6"
                         placeholder="Tối thiểu 6 ký tự dễ nhớ (tránh 123456)"
                         class="w-full px-4 py-3 pr-24 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
                  <button type="button" id="toggleRegPass" onclick="togglePassword('regPass', 'toggleRegPass')"
                          class="absolute right-2.5 top-1/2 -translate-y-1/2 px-2.5 py-1.5 rounded-lg text-xs font-semibold text-slate-600 bg-slate-100 hover:bg-slate-200 flex items-center gap-1">
                    <i class="fa-solid fa-eye"></i> <span>Hiện</span>
                  </button>
                </div>
              </div>
              <div>
                <label for="regConfirmPass" class="block text-sm font-semibold text-slate-700 mb-1">Nhập lại mật khẩu</label>
                <div class="relative">
                  <input id="regConfirmPass" name="confirmPassword" type="password" required minlength="6"
                         placeholder="Nhập giống mật khẩu ở trên"
                         class="w-full px-4 py-3 pr-24 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
                  <button type="button" id="toggleRegConfirmPass" onclick="togglePassword('regConfirmPass', 'toggleRegConfirmPass')"
                          class="absolute right-2.5 top-1/2 -translate-y-1/2 px-2.5 py-1.5 rounded-lg text-xs font-semibold text-slate-600 bg-slate-100 hover:bg-slate-200 flex items-center gap-1">
                    <i class="fa-solid fa-eye"></i> <span>Hiện</span>
                  </button>
                </div>
              </div>
              <button type="submit" class="w-full py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-base transition shadow-sm">
                Tạo tài khoản ngay
              </button>
              <p class="text-center text-xs text-slate-500">Đã có tài khoản? <a href="${pageContext.request.contextPath}/login" class="text-brand-700 font-semibold hover:underline">Đăng nhập</a></p>
            </form>
          </div>
        </c:if>

        <!-- ==================== MODE: FORGOT PASSWORD ==================== -->
        <c:if test="${authMode == 'forgot'}">
          <div>
            <h2 class="text-xl font-bold text-slate-900 mb-1">Khôi phục mật khẩu (Bước 1/3)</h2>
            <p class="text-xs text-slate-500 mb-4">Nhập <strong>Số điện thoại</strong> để nhận tin nhắn SMS hoặc nhập <strong>Email</strong> đã đăng ký để nhận mã OTP qua Gmail.</p>
            <form action="${pageContext.request.contextPath}/forgot-password" method="POST" class="space-y-4">
              <div>
                <label for="forgotIdentifier" class="block text-sm font-semibold text-slate-700 mb-1.5">Số điện thoại (SMS) hoặc Email (Gmail)</label>
                <input id="forgotIdentifier" name="identifier" type="text" required autofocus
                       value="<c:out value='${requestScope.prefillIdentifier}' />"
                       placeholder="VD: 0901000005 hoặc elderly@antamcare.vn"
                       class="w-full px-4 py-3 rounded-xl border border-slate-300 text-base focus:outline-none focus:border-brand-600" />
              </div>
              <button type="submit" class="w-full py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-base transition shadow-sm">
                Gửi mã OTP xác thực
              </button>
              <p class="text-center text-xs text-slate-500">
                <a href="${pageContext.request.contextPath}/login" class="text-brand-700 font-semibold hover:underline">Quay lại đăng nhập</a>
              </p>
            </form>
          </div>
        </c:if>

        <!-- ==================== MODE: VERIFY OTP (RESET) ==================== -->
        <c:if test="${authMode == 'verify-otp'}">
          <div>
            <h2 class="text-xl font-bold text-slate-900 mb-1">Xác thực mã OTP (Bước 2/3)</h2>
            <p class="text-xs text-slate-500 mb-4">
              <c:choose>
                <c:when test="${sessionScope.resetTargetChannel == 'EMAIL'}">
                  Nhập mã 6 chữ số đã gửi qua <strong>Gmail</strong> tới <strong><c:out value="${sessionScope.resetTargetIdentifier}" /></strong> (hiệu lực 5 phút, tối đa 5 lần nhập).
                </c:when>
                <c:otherwise>
                  Nhập mã 6 chữ số đã gửi qua tin nhắn <strong>SMS</strong> tới <strong><c:out value="${sessionScope.resetTargetIdentifier}" /></strong> (hiệu lực 5 phút, tối đa 5 lần nhập).
                </c:otherwise>
              </c:choose>
            </p>

            <form action="${pageContext.request.contextPath}/verify-otp" method="POST" class="space-y-4">
              <div>
                <label for="resetOtpCode" class="block text-sm font-semibold text-slate-700 mb-1.5">Mã OTP (6 chữ số)</label>
                <input id="resetOtpCode" name="otpCode" type="text" inputmode="numeric" maxlength="6" required autofocus
                       placeholder="Nhập 6 chữ số"
                       class="w-full px-4 py-3 rounded-xl border border-slate-300 text-center text-xl font-bold tracking-widest focus:outline-none focus:border-brand-600" />
              </div>
              <button type="submit" class="w-full py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-base transition shadow-sm">
                Xác nhận mã OTP
              </button>
            </form>

            <div class="mt-4 flex flex-wrap items-center justify-between gap-2 text-xs">
              <form action="${pageContext.request.contextPath}/forgot-password" method="POST" class="inline">
                <input type="hidden" name="fromStep" value="verify-otp" />
                <input type="hidden" name="identifier" value="<c:out value='${sessionScope.resetTargetIdentifier}' />" />
                <button type="submit" class="text-brand-700 font-semibold hover:underline">Gửi lại mã mới (sau 60 giây)</button>
              </form>
              <a href="${pageContext.request.contextPath}/forgot-password" class="text-slate-500 hover:underline">Nhập SĐT / Email khác</a>
            </div>
          </div>
        </c:if>

        <!-- ==================== MODE: RESET PASSWORD ==================== -->
        <c:if test="${authMode == 'reset'}">
          <div>
            <h2 class="text-xl font-bold text-slate-900 mb-1">Đặt mật khẩu mới (Bước 3/3)</h2>
            <p class="text-xs text-slate-500 mb-4">Tạo mật khẩu mới cho tài khoản của bạn. Sau khi lưu, mã OTP cũ sẽ tự động hết hiệu lực.</p>
            <form action="${pageContext.request.contextPath}/reset-password" method="POST" class="space-y-4">
              <div>
                <label for="newPass" class="block text-sm font-semibold text-slate-700 mb-1.5">Mật khẩu mới</label>
                <div class="relative">
                  <input id="newPass" name="newPassword" type="password" required minlength="6" autofocus
                         placeholder="Tối thiểu 6 ký tự (8 ký tự chữ+số nếu là nhân sự)"
                         class="w-full px-4 py-3 pr-24 rounded-xl border border-slate-300 text-base focus:outline-none focus:border-brand-600" />
                  <button type="button" id="toggleNewPass" onclick="togglePassword('newPass', 'toggleNewPass')"
                          class="absolute right-2.5 top-1/2 -translate-y-1/2 px-2.5 py-1.5 rounded-lg text-xs font-semibold text-slate-600 bg-slate-100 hover:bg-slate-200 flex items-center gap-1">
                    <i class="fa-solid fa-eye"></i> <span>Hiện</span>
                  </button>
                </div>
              </div>
              <div>
                <label for="confirmNewPass" class="block text-sm font-semibold text-slate-700 mb-1.5">Xác nhận mật khẩu mới</label>
                <div class="relative">
                  <input id="confirmNewPass" name="confirmPassword" type="password" required minlength="6"
                         placeholder="Nhập lại mật khẩu mới"
                         class="w-full px-4 py-3 pr-24 rounded-xl border border-slate-300 text-base focus:outline-none focus:border-brand-600" />
                  <button type="button" id="toggleConfirmNewPass" onclick="togglePassword('confirmNewPass', 'toggleConfirmNewPass')"
                          class="absolute right-2.5 top-1/2 -translate-y-1/2 px-2.5 py-1.5 rounded-lg text-xs font-semibold text-slate-600 bg-slate-100 hover:bg-slate-200 flex items-center gap-1">
                    <i class="fa-solid fa-eye"></i> <span>Hiện</span>
                  </button>
                </div>
              </div>
              <button type="submit" class="w-full py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-base transition shadow-sm">
                Lưu mật khẩu mới
              </button>
            </form>
          </div>
        </c:if>
      </div>
    </div>
  </main>

  <script charset="UTF-8" src="${pageContext.request.contextPath}/assets/js/app.js"></script>
</body>
</html>
