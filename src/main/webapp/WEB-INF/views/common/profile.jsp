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

  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8">
    <div class="mb-6">
      <h1 class="text-2xl font-extrabold text-slate-900">Quản lý hồ sơ cá nhân &amp; mật khẩu</h1>
      <p class="text-sm text-slate-500">Cập nhật thông tin tài khoản và bảo mật đăng nhập của bạn.</p>
    </div>

    <c:if test="${not empty loyalty}">
      <section class="mb-6 rounded-2xl p-6 bg-teal-50 border border-teal-200 text-teal-950">
        <h2 class="font-bold text-lg"><i class="fa-solid fa-gift mr-2" aria-hidden="true"></i>Điểm thưởng CareNest</h2>
        <p class="text-3xl font-extrabold my-2"><fmt:formatNumber value="${loyalty.balance}"/> điểm</p>
        <c:choose>
          <c:when test="${loyalty.enabled}">
            <p>Tương đương <strong><fmt:formatNumber value="${loyalty.equivalent}"/>đ</strong> giảm giá.</p>
            <p class="mt-1">Mỗi ${loyalty.step} điểm giảm <fmt:formatNumber value="${loyalty.value}"/>đ, tối đa ${loyalty.cap}% mỗi đơn.</p>
          </c:when>
          <c:otherwise>Chương trình đang tạm dừng. Số điểm của bạn được bảo lưu.</c:otherwise>
        </c:choose>
      </section>
    </c:if>
    <div class="grid md:grid-cols-2 gap-6">
      <!-- Personal Info -->
      <div class="bg-white rounded-2xl p-6 border border-slate-200 shadow-xs">
        <h2 class="text-lg font-extrabold text-slate-900 mb-4 flex items-center gap-2">
          <i class="fa-solid fa-id-card text-brand-600"></i> Thông tin cá nhân
        </h2>

        <c:if test="${empty sessionScope.currentUser.email and empty requestScope.profileError}">
          <div class="mb-4 p-3 rounded-xl bg-amber-50 border border-amber-200 text-amber-800 text-sm">
            Tài khoản của bạn chưa có Email. Vui lòng cập nhật Email để dùng tính năng Đăng nhập OTP và Quên mật khẩu.
          </div>
        </c:if>

        <c:if test="${not empty requestScope.profileError}">
          <div data-auto-dismiss="5000" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
            <c:out value="${requestScope.profileError}" />
          </div>
        </c:if>

        <form action="${pageContext.request.contextPath}/profile" method="POST" class="space-y-4">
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
            <label for="profEmail" class="block text-sm font-semibold text-slate-700 mb-1">Email (Bắt buộc - nhận mã OTP)</label>
            <input id="profEmail" name="email" type="email" required maxlength="100"
                   value="<c:out value='${requestScope.prefillEmail != null ? requestScope.prefillEmail : sessionScope.currentUser.email}' />"
                   placeholder="email@gmail.com"
                   class="w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
          </div>
          <label class="flex items-center gap-2.5 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer">
            <input type="checkbox" name="easyMode" ${(requestScope.prefillEasyMode != null ? requestScope.prefillEasyMode : sessionScope.currentUser.easyMode) ? 'checked' : ''}
                   class="w-5 h-5 accent-brand-600 rounded" />
            <span class="text-sm font-medium text-slate-700">Bật giao diện chữ lớn (Easy Mode)</span>
          </label>
          <button type="submit" class="px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold transition">
            Lưu thay đổi
          </button>
        </form>
      </div>

      <c:if test="${isElderlyProfile}">
        <section class="md:col-span-2 bg-white rounded-2xl p-6 border border-slate-200 shadow-xs">
          <div class="mb-4">
            <h2 class="text-lg font-extrabold text-slate-900 flex items-center gap-2">
              <i class="fa-solid fa-address-card text-brand-600"></i> Thông tin hành chính
            </h2>
            <p class="text-sm text-slate-500 mt-1">CCCD và thông tin cá nhân dùng trong hồ sơ của bạn.</p>
          </div>
          <c:choose>
            <c:when test="${empty personalHealthProfile}">
              <p class="text-sm text-slate-600">Bạn cần tạo Hồ sơ sức khỏe trước khi nhập thông tin hành chính.</p>
              <a href="${pageContext.request.contextPath}/customer/health?action=new" class="inline-flex mt-3 px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold">Tạo hồ sơ sức khỏe</a>
            </c:when>
            <c:otherwise>
              <c:set var="health" value="${personalHealthProfile}" />
              <c:if test="${param.healthIdentitySaved == '1'}">
                <div data-auto-dismiss="5000" class="mb-4 p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-sm">Đã lưu thông tin hành chính.</div>
              </c:if>
              <c:if test="${not empty healthIdentityError}">
                <div data-auto-dismiss="5000" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm"><c:out value="${healthIdentityError}" /></div>
              </c:if>
              <form action="${pageContext.request.contextPath}/profile" method="post" class="space-y-4">
                <input type="hidden" name="action" value="updateHealthIdentity">
                <div class="grid sm:grid-cols-2 gap-4">
                  <label class="block text-sm font-semibold text-slate-700">Số CCCD / giấy tờ tùy thân
                    <input name="identityNumber" maxlength="30" value="<c:out value='${personalHealthProfile.examination.identityNumber}'/>" class="mt-1 w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm">
                  </label>
                  <label class="block text-sm font-semibold text-slate-700">Ngày cấp
                    <input type="date" name="identityIssueDate" value="${personalHealthProfile.examination.identityIssueDate}" class="mt-1 w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm">
                  </label>
                  <label class="block text-sm font-semibold text-slate-700">Nơi cấp
                    <input name="identityIssuePlace" maxlength="150" value="<c:out value='${personalHealthProfile.examination.identityIssuePlace}'/>" class="mt-1 w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm">
                  </label>
                  <label class="block text-sm font-semibold text-slate-700">Nghề nghiệp
                    <input name="occupation" maxlength="100" value="<c:out value='${personalHealthProfile.examination.occupation}'/>" class="mt-1 w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm">
                  </label>
                </div>
                <button type="submit" class="px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold">Lưu thông tin hành chính</button>
              </form>

              <section class="mt-7 border-t border-slate-200 pt-6">
                <div class="mb-4 flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <h3 class="text-lg font-extrabold text-slate-900">Toàn bộ hồ sơ sức khỏe đã lưu</h3>
                    <p class="mt-1 text-sm text-slate-500">Thông tin được tải trực tiếp từ hồ sơ sức khỏe đang gắn với tài khoản này.</p>
                  </div>
                  <a href="${pageContext.request.contextPath}/customer/health?action=edit&amp;id=${health.recipientId}" class="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-bold text-white hover:bg-brand-700"><i class="fa-solid fa-pen"></i>Sửa hồ sơ sức khỏe</a>
                </div>
                <div class="mb-4 flex flex-wrap items-center gap-4 rounded-2xl bg-slate-50 p-4">
                  <c:choose>
                    <c:when test="${not empty health.profilePhotoBase64}"><img src="data:${health.profilePhotoContentType};base64,${health.profilePhotoBase64}" alt="Ảnh hồ sơ sức khỏe" class="h-24 w-20 rounded-xl border border-slate-200 object-cover"></c:when>
                    <c:otherwise><div class="flex h-24 w-20 items-center justify-center rounded-xl border border-dashed border-slate-300 bg-white text-slate-400"><i class="fa-solid fa-user text-2xl"></i></div></c:otherwise>
                  </c:choose>
                  <div>
                    <p class="text-lg font-extrabold text-slate-900"><c:out value="${health.fullName}" default="Chưa cập nhật"/></p>
                    <p class="text-sm text-slate-600"><c:out value="${health.dob}" default="Chưa có ngày sinh"/> · <c:choose><c:when test="${health.gender == 'MALE'}">Nam</c:when><c:when test="${health.gender == 'FEMALE'}">Nữ</c:when><c:otherwise>Chưa cập nhật giới tính</c:otherwise></c:choose></p>
                  </div>
                </div>
                <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3 text-sm">
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Địa chỉ</span><c:out value="${health.address}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Số điện thoại</span><c:out value="${health.homePhone}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Liên hệ khẩn cấp</span><c:out value="${health.examination.emergencyContactName}" default="Chưa cập nhật"/> · <c:out value="${health.examination.emergencyContactPhone}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Bệnh nền</span><c:out value="${health.chronicConditions}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Bệnh đang mắc / tiền sử bệnh</span><c:out value="${health.examination.currentIllness}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Dị ứng</span><c:out value="${health.allergies}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">CCCD / giấy tờ</span><c:out value="${health.examination.identityNumber}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Ngày cấp · Nơi cấp</span><c:out value="${health.examination.identityIssueDate}" default="Chưa cập nhật"/> · <c:out value="${health.examination.identityIssuePlace}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Nghề nghiệp</span><c:out value="${health.examination.occupation}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Tiền sử gia đình</span><c:out value="${health.examination.familyHistory}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Tiền sử bản thân / phẫu thuật</span><c:out value="${health.examination.personalHistory}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Thuốc đang sử dụng</span><c:out value="${health.examination.currentMedications}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Liều dùng</span><c:out value="${health.examination.medicationDosage}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Thời điểm sử dụng</span><c:out value="${health.examination.medicationTiming}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Chiều cao · Cân nặng</span><c:out value="${health.examination.heightCm}" default="Chưa cập nhật"/> cm · <c:out value="${health.examination.weightKg}" default="Chưa cập nhật"/> kg</div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Huyết áp</span><c:out value="${health.examination.bloodPressure}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3"><span class="block text-xs font-bold uppercase text-slate-500">Ngày lập phiếu</span><c:out value="${health.examination.examinationDate}" default="Chưa cập nhật"/></div>
                  <div class="rounded-xl border border-slate-200 p-3 sm:col-span-2 lg:col-span-3"><span class="block text-xs font-bold uppercase text-slate-500">Ghi chú sức khỏe</span><p class="whitespace-pre-line"><c:out value="${health.healthNotes}" default="Chưa cập nhật"/></p></div>
                </div>
              </section>
            </c:otherwise>
          </c:choose>
        </section>
      </c:if>

      <!-- Change Password -->
      <div class="bg-white rounded-2xl p-6 border border-slate-200 shadow-xs">
        <h2 class="text-lg font-extrabold text-slate-900 mb-4 flex items-center gap-2">
          <i class="fa-solid fa-key text-brand-600"></i> Đổi mật khẩu
        </h2>

        <c:if test="${not empty requestScope.passwordError}">
          <div data-auto-dismiss="5000" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
            <c:out value="${requestScope.passwordError}" />
          </div>
        </c:if>

        <form action="${pageContext.request.contextPath}/profile" method="POST" class="space-y-4">
          <input type="hidden" name="action" value="changePassword" />
          <div>
            <label for="curPass" class="block text-sm font-semibold text-slate-700 mb-1">Mật khẩu hiện tại</label>
            <div class="relative">
              <input id="curPass" name="currentPassword" type="password" required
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
                     class="w-full px-4 py-2.5 pr-24 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-brand-600" />
              <button type="button" id="toggleProfConfPass" onclick="togglePassword('profConfPass', 'toggleProfConfPass')"
                      class="absolute right-2 top-1/2 -translate-y-1/2 px-2 py-1 rounded-lg text-xs font-semibold text-slate-600 bg-slate-100 hover:bg-slate-200">
                <i class="fa-solid fa-eye"></i> <span>Hiện</span>
              </button>
            </div>
          </div>
          <button type="submit" class="px-5 py-2.5 rounded-xl bg-slate-800 hover:bg-slate-900 text-white text-sm font-bold transition">
            Cập nhật mật khẩu
          </button>
        </form>
      </div>
    </div>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
