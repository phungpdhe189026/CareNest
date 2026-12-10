<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Quản lý Tài khoản Caregiver</h1>
        <p class="text-sm text-slate-500">Tạo tài khoản điều dưỡng, cấu hình chứng chỉ hành nghề và chọn các dịch vụ điều dưỡng có thể thực hiện.</p>
      </div>
      <div class="inline-flex items-center gap-2 px-4 py-2 rounded-2xl bg-white border border-slate-200 text-sm font-semibold text-slate-700 shadow-sm">
        <i class="fa-solid fa-user-nurse text-brand-600"></i>
        <span>Tổng số Caregiver: <strong class="text-slate-900">${caregivers.size()}</strong></span>
      </div>
    </div>

    <c:if test="${param.created == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium flex items-center gap-2">
        <i class="fa-solid fa-circle-check"></i>
        <span>Tạo tài khoản Caregiver thành công!</span>
      </div>
    </c:if>
    <c:if test="${param.updated == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium flex items-center gap-2">
        <i class="fa-solid fa-circle-check"></i>
        <span>Cập nhật tài khoản Caregiver thành công!</span>
      </div>
    </c:if>
    <c:if test="${param.deleted == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium flex items-center gap-2">
        <i class="fa-solid fa-circle-check"></i>
        <span>Đã xóa tài khoản Caregiver thành công!</span>
      </div>
    </c:if>
    <c:if test="${param.deleteError == 'in_use'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium flex items-center gap-2">
        <i class="fa-solid fa-triangle-exclamation"></i>
        <span>Không thể xóa tài khoản Caregiver đã có lịch sử đặt lịch hoặc đánh giá.</span>
      </div>
    </c:if>

    <div class="space-y-6">
      <!-- Trên: Form tạo / sửa tài khoản Caregiver -->
      <form id="caregiverForm" action="${pageContext.request.contextPath}/manager/caregivers" method="POST" enctype="multipart/form-data" autocomplete="off"
            class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
        <input type="hidden" id="cgFormAction" name="action" value="create" />
        <input type="hidden" id="caregiverIdInput" name="caregiverId" value="" />
        <div class="flex items-center justify-between border-b border-slate-100 pb-3">
          <div class="flex items-center gap-2.5">
            <div class="w-9 h-9 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center">
              <i class="fa-solid fa-user-plus"></i>
            </div>
            <div>
              <h2 id="cgFormTitle" class="text-base font-bold text-slate-900">Tạo tài khoản Caregiver mới</h2>
              <p class="text-xs text-slate-500">Điền đầy đủ thông tin cá nhân và chuyên môn</p>
            </div>
          </div>
          <button type="button" onclick="resetCaregiverForm()" id="cgCancelEditBtn" style="display:none;"
                  class="text-xs font-semibold text-slate-500 hover:text-slate-800">
            Hủy chỉnh sửa
          </button>
        </div>

        <div class="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <div class="sm:col-span-2 lg:col-span-2">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Họ và tên <span class="text-red-500">*</span></label>
            <input id="cgFullName" type="text" name="fullName" required placeholder="VD: Nguyễn Thị Mai"
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Giới tính <span class="text-red-500">*</span></label>
            <select id="cgGender" name="gender" required
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500">
              <option value="FEMALE">Nữ</option>
              <option value="MALE">Nam</option>
              <option value="OTHER">Khác</option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Tuổi <span class="text-red-500">*</span></label>
            <input id="cgAge" type="number" name="age" min="18" max="75" value="28" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Số điện thoại <span class="text-red-500">*</span></label>
            <input id="cgPhone" type="text" name="phone" required placeholder="090xxxxxxx"
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Email <span class="text-red-500">*</span></label>
            <input id="cgEmail" type="email" name="email" autocomplete="off" required placeholder="caregiver@antamcare.vn"
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Mật khẩu <span id="cgPasswordReqMark" class="text-red-500">*</span></label>
            <input id="cgPassword" type="password" name="password" value="AnTam2026" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Số năm kinh nghiệm <span class="text-red-500">*</span></label>
            <input id="cgExperience" type="number" name="experienceYears" min="0" value="1" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Upload chứng chỉ hành nghề (PDF/Ảnh)</label>
            <input id="cgLicenseFile" type="file" name="licenseFile" accept=".pdf,.jpg,.jpeg,.png"
                   class="w-full rounded-xl border border-slate-300 px-3 py-1.5 text-sm bg-white file:mr-3 file:py-1 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-brand-50 file:text-brand-700 hover:file:bg-brand-100" />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Ngày hết hạn chứng chỉ <span class="text-red-500">*</span></label>
            <input id="cgLicenseExpiry" type="date" name="licenseExpiryDate" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>

          <div class="sm:col-span-2">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Địa chỉ làm việc <span class="text-red-500">*</span></label>
            <input id="cgBaseAddress" type="text" name="baseAddress" required placeholder="VD: Quận 1, TP. Hồ Chí Minh"
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
          </div>
        </div>

        <div class="pt-1">
          <label class="block text-xs font-semibold text-slate-600 mb-2">Dịch vụ Caregiver có thể làm</label>
          <div class="max-h-48 overflow-y-auto rounded-2xl border border-slate-200 bg-slate-50/70 p-3 grid sm:grid-cols-2 lg:grid-cols-3 gap-2">
            <c:forEach var="s" items="${services}">
              <label class="flex items-center gap-2.5 px-3 py-2 rounded-xl bg-white border border-slate-200 hover:border-brand-400 text-xs font-medium text-slate-700 cursor-pointer transition">
                <input type="checkbox" name="serviceIds" value="${s.serviceId}"
                       class="rounded text-brand-600 focus:ring-brand-500" />
                <span class="flex-1">${s.serviceName}</span>
                <span class="text-[11px] font-semibold px-2 py-0.5 rounded-md bg-slate-100 text-slate-500">${s.serviceType}</span>
              </label>
            </c:forEach>
          </div>
        </div>

        <div class="pt-2 flex justify-end">
          <button type="submit" id="cgSubmitBtn"
                  class="px-6 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition inline-flex items-center gap-2">
            <i class="fa-solid fa-user-plus"></i>
            <span id="cgSubmitLabel">Tạo tài khoản Caregiver</span>
          </button>
        </div>
      </form>

      <!-- Dưới: Danh sách Caregiver -->
      <div class="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
        <div class="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
          <h2 class="text-base font-bold text-slate-900">Danh sách tài khoản Caregiver</h2>
          <span class="text-xs text-slate-500">Hiển thị dữ liệu từ hệ thống</span>
        </div>

        <c:choose>
          <c:when test="${empty caregivers}">
            <div class="p-12 text-center text-slate-500">
              <i class="fa-solid fa-users-slash text-3xl text-slate-300 mb-2"></i>
              <p class="text-sm font-medium">Chưa có tài khoản Caregiver nào.</p>
            </div>
          </c:when>
          <c:otherwise>
            <div class="overflow-x-auto">
              <table class="w-full text-sm text-left">
                <thead class="bg-slate-50 text-slate-600 font-semibold border-b border-slate-200 text-xs uppercase tracking-wider">
                  <tr>
                    <th class="px-5 py-3.5">Caregiver</th>
                    <th class="px-5 py-3.5">Kinh nghiệm &amp; CCHN</th>
                    <th class="px-5 py-3.5">Dịch vụ đảm nhận</th>
                    <th class="px-5 py-3.5 text-right">Đánh giá</th>
                    <th class="px-5 py-3.5 text-right">Thao tác</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <c:forEach var="cg" items="${caregivers}">
                    <tr class="hover:bg-slate-50/70 transition">
                      <td class="px-5 py-4 align-top">
                        <div class="font-bold text-slate-900">${cg.fullName}</div>
                        <div class="text-xs text-slate-500 mt-0.5">${cg.phone}</div>
                        <div class="text-xs text-slate-500">${cg.email}</div>
                      </td>
                      <td class="px-5 py-4 align-top">
                        <span class="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold bg-brand-50 text-brand-700">
                          ${cg.experienceYears} năm KN
                        </span>
                        <c:if test="${not empty cg.licenseFileUrl}">
                          <a href="${pageContext.request.contextPath}${cg.licenseFileUrl}" target="_blank"
                             class="inline-flex items-center gap-1 text-xs font-semibold text-brand-700 hover:underline mt-1">
                            <i class="fa-solid fa-file-arrow-down"></i> Xem chứng chỉ
                          </a>
                        </c:if>
                        <c:if test="${empty cg.licenseFileUrl && not empty cg.licenseNumber}">
                          <div class="text-xs text-slate-500 mt-1 font-mono">${cg.licenseNumber}</div>
                        </c:if>
                      </td>
                      <td class="px-5 py-4 align-top">
                        <c:choose>
                          <c:when test="${not empty cg.services}">
                            <div class="text-xs text-slate-700 leading-relaxed">${cg.services}</div>
                          </c:when>
                          <c:otherwise>
                            <span class="text-xs italic text-slate-400">Chưa gán dịch vụ</span>
                          </c:otherwise>
                        </c:choose>
                      </td>
                      <td class="px-5 py-4 align-top text-right whitespace-nowrap">
                        <div class="inline-flex items-center gap-1 font-bold text-amber-600">
                          <i class="fa-solid fa-star text-xs"></i>
                          <span>${cg.ratingAvg}</span>
                        </div>
                        <div class="text-xs text-slate-400">(${cg.totalReviews} lượt)</div>
                      </td>
                      <td class="px-5 py-4 align-top text-right whitespace-nowrap space-x-2">
                        <button type="button"
                                data-id="${cg.caregiverId}"
                                data-fullname="<c:out value='${cg.fullName}'/>"
                                data-gender="<c:out value='${cg.gender}'/>"
                                data-age="${cg.age}"
                                data-phone="<c:out value='${cg.phone}'/>"
                                data-email="<c:out value='${cg.email}'/>"
                                data-experience="${cg.experienceYears}"
                                data-license="<c:out value='${cg.licenseNumber}'/>"
                                data-expiry="${cg.licenseExpiryDate}"
                                data-address="<c:out value='${cg.baseAddress}'/>"
                                data-service-ids="${cg.serviceIds}"
                                onclick="editCaregiverFromBtn(this)"
                                class="text-brand-600 hover:text-brand-800 font-semibold text-xs">
                          <i class="fa-solid fa-pen-to-square mr-1"></i> Sửa
                        </button>
                        <form action="${pageContext.request.contextPath}/manager/caregivers" method="POST" class="inline"
                              onsubmit="return confirm('Bạn có chắc muốn xóa tài khoản Caregiver này?');">
                          <input type="hidden" name="action" value="delete" />
                          <input type="hidden" name="caregiverId" value="${cg.caregiverId}" />
                          <button type="submit" class="text-red-600 hover:text-red-800 font-semibold text-xs">
                            <i class="fa-solid fa-trash mr-1"></i> Xóa
                          </button>
                        </form>
                      </td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
          </c:otherwise>
        </c:choose>
      </div>
    </div>
  </main>

  <!-- Modal Sửa Tài khoản Caregiver -->
  <div id="editCaregiverModal" class="fixed inset-0 z-50 hidden bg-slate-900/50 backdrop-blur-sm flex items-center justify-center p-4"
       onclick="if (event.target === this) closeEditCaregiverModal()">
    <div class="bg-white rounded-3xl border border-slate-200 shadow-2xl w-full max-w-3xl max-h-[90vh] overflow-y-auto p-6 space-y-5">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 id="modalCgTitle" class="text-lg font-bold text-slate-900">Chi tiết &amp; Cập nhật Caregiver</h3>
        <button type="button" onclick="closeEditCaregiverModal()" class="text-slate-400 hover:text-slate-700 text-lg px-2">
          <i class="fa-solid fa-xmark"></i>
        </button>
      </div>

      <form id="editCaregiverModalForm" action="${pageContext.request.contextPath}/manager/caregivers" method="POST" autocomplete="off" class="space-y-4">
        <input type="hidden" name="action" value="update" />
        <input type="hidden" id="modalCgId" name="caregiverId" value="" />

        <div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
          <div class="sm:col-span-2">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Họ và tên <span class="text-red-500">*</span></label>
            <input id="modalCgFullName" type="text" name="fullName" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Giới tính <span class="text-red-500">*</span></label>
            <select id="modalCgGender" name="gender" required
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm">
              <option value="FEMALE">Nữ</option>
              <option value="MALE">Nam</option>
              <option value="OTHER">Khác</option>
            </select>
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Tuổi <span class="text-red-500">*</span></label>
            <input id="modalCgAge" type="number" name="age" min="18" max="75" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Số điện thoại <span class="text-red-500">*</span></label>
            <input id="modalCgPhone" type="text" name="phone" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Email <span class="text-red-500">*</span></label>
            <input id="modalCgEmail" type="email" name="email" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Mật khẩu mới</label>
            <input id="modalCgPassword" type="password" name="password" placeholder="Để trống nếu giữ nguyên"
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Số năm kinh nghiệm <span class="text-red-500">*</span></label>
            <input id="modalCgExperience" type="number" name="experienceYears" min="0" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Mã số CCHN <span class="text-red-500">*</span></label>
            <input id="modalCgLicenseNumber" type="text" name="licenseNumber" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Ngày hết hạn CCHN <span class="text-red-500">*</span></label>
            <input id="modalCgLicenseExpiry" type="date" name="licenseExpiryDate" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
          <div class="sm:col-span-2">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Địa chỉ làm việc <span class="text-red-500">*</span></label>
            <input id="modalCgBaseAddress" type="text" name="baseAddress" required
                   class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
          </div>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-2">Dịch vụ Caregiver có thể làm</label>
          <div class="max-h-44 overflow-y-auto rounded-2xl border border-slate-200 bg-slate-50/70 p-3 grid sm:grid-cols-2 gap-2">
            <c:forEach var="s" items="${services}">
              <label class="flex items-center gap-2.5 px-3 py-2 rounded-xl bg-white border border-slate-200 hover:border-brand-400 text-xs font-medium text-slate-700 cursor-pointer transition">
                <input type="checkbox" name="serviceIds" value="${s.serviceId}"
                       class="rounded text-brand-600 focus:ring-brand-500" />
                <span class="flex-1">${s.serviceName}</span>
                <span class="text-[11px] font-semibold px-2 py-0.5 rounded-md bg-slate-100 text-slate-500">${s.serviceType}</span>
              </label>
            </c:forEach>
          </div>
        </div>

        <div class="flex justify-end gap-2 pt-2 border-t border-slate-100">
          <button type="button" onclick="closeEditCaregiverModal()"
                  class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 hover:bg-slate-50 text-sm font-semibold">
            Hủy
          </button>
          <button type="submit" class="px-5 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold">
            <i class="fa-solid fa-floppy-disk mr-1"></i> Lưu cập nhật
          </button>
        </div>
      </form>
    </div>
  </div>

  <script>
    function editCaregiverFromBtn(btn) {
      const d = btn.dataset;
      document.getElementById('modalCgId').value = d.id || '';
      document.getElementById('modalCgFullName').value = d.fullname || '';
      document.getElementById('modalCgGender').value = d.gender || 'FEMALE';
      document.getElementById('modalCgAge').value = d.age || '';
      document.getElementById('modalCgPhone').value = d.phone || '';
      document.getElementById('modalCgEmail').value = d.email || '';
      document.getElementById('modalCgPassword').value = '';
      document.getElementById('modalCgExperience').value = d.experience || '0';
      document.getElementById('modalCgLicenseNumber').value = d.license || '';
      document.getElementById('modalCgLicenseExpiry').value = d.expiry || '';
      document.getElementById('modalCgBaseAddress').value = d.address || '';

      const selectedIds = (d.serviceIds || '').split(',').map(s => s.trim()).filter(Boolean);
      document.querySelectorAll('#editCaregiverModalForm input[name="serviceIds"]').forEach(cb => {
        cb.checked = selectedIds.includes(cb.value);
      });

      document.getElementById('modalCgTitle').innerText = 'Chi tiết & Cập nhật Caregiver #' + d.id;
      document.getElementById('editCaregiverModal').classList.remove('hidden');
    }

    function closeEditCaregiverModal() {
      document.getElementById('editCaregiverModal').classList.add('hidden');
    }

    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') closeEditCaregiverModal();
    });

    function resetCaregiverForm() {
      document.getElementById('caregiverForm').reset();
      document.getElementById('cgFormAction').value = 'create';
      document.getElementById('caregiverIdInput').value = '';
      const pwdInput = document.getElementById('cgPassword');
      pwdInput.value = 'AnTam2026';
      pwdInput.required = true;
      pwdInput.placeholder = '';
      document.getElementById('cgPasswordReqMark').style.display = 'inline';
      document.getElementById('cgFormTitle').innerText = 'Tạo tài khoản Caregiver mới';
      document.getElementById('cgSubmitLabel').innerText = 'Tạo tài khoản Caregiver';
      document.getElementById('cgCancelEditBtn').style.display = 'none';
    }
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
