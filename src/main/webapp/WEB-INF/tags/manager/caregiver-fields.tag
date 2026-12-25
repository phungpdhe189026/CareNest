<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="prefix" required="true" %>
<%@ attribute name="creating" required="true" type="java.lang.Boolean" %>
<%@ attribute name="services" required="true" type="java.util.List" %>
<%-- Caregiver-specific fields shared by create and edit. Edit values are filled from the selected row. --%>
<div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
  <div>
    <label for="${prefix}Gender" class="block text-sm font-semibold text-slate-600 mb-1">Giới tính <span class="text-red-500">*</span></label>
    <select id="${prefix}Gender" name="gender" required class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm">
      <option value="FEMALE">Nữ</option><option value="MALE">Nam</option><option value="OTHER">Khác</option>
    </select>
  </div>
  <div>
    <label for="${prefix}Age" class="block text-sm font-semibold text-slate-600 mb-1">Tuổi <span class="text-red-500">*</span></label>
    <input id="${prefix}Age" type="number" name="age" min="18" max="75" value="${creating ? '28' : ''}" required class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
  </div>
  <div>
    <label for="${prefix}Experience" class="block text-sm font-semibold text-slate-600 mb-1">Số năm kinh nghiệm <span class="text-red-500">*</span></label>
    <input id="${prefix}Experience" type="number" name="experienceYears" min="0" value="${creating ? '1' : ''}" required class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
  </div>
  <div>
    <label for="${prefix}ContractType" class="block text-sm font-semibold text-slate-600 mb-1">Loại hợp đồng <span class="text-red-500">*</span></label>
    <select id="${prefix}ContractType" name="contractType" required class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm">
      <option value="LABOR_CONTRACT">Hợp đồng lao động</option>
      <option value="COLLABORATOR_CONTRACT">Hợp đồng cộng tác viên</option>
    </select>
  </div>
  <div class="sm:col-span-2 lg:col-span-3 space-y-2">
    <c:if test="${not creating}">
      <div class="space-y-1.5">
        <span class="block text-sm font-semibold text-slate-600">Chứng chỉ hiện tại</span>
        <div id="${prefix}ExistingCertsWrap" class="flex flex-wrap gap-2"></div>
      </div>
    </c:if>
    <div class="flex items-center justify-between">
      <label for="${prefix}LicenseFile" class="block text-sm font-semibold text-slate-600">Upload chứng chỉ hành nghề (PDF/Ảnh) &amp; Ngày hết hạn <span class="text-red-500">*</span></label>
      <button type="button" onclick="addCertificateInput('${prefix}LicenseFilesWrap')"
              class="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-brand-50 text-brand-700 hover:bg-brand-100 text-xs font-semibold">
        <i class="fa-solid fa-plus"></i> Thêm chứng chỉ
      </button>
    </div>
    <div id="${prefix}LicenseFilesWrap" class="space-y-2">
      <div class="flex flex-wrap sm:flex-nowrap items-center gap-2">
        <input id="${prefix}LicenseFile" type="file" name="licenseFiles" accept=".pdf,.jpg,.jpeg,.png" ${creating ? 'required' : ''} aria-describedby="${prefix}LicenseFileHint"
               class="w-full sm:flex-1 rounded-xl border border-slate-300 px-3 py-1.5 text-sm bg-white file:mr-3 file:py-1 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-brand-50 file:text-brand-700 hover:file:bg-brand-100" />
        <input type="date" name="licenseExpiryDates" ${creating ? 'required' : ''} min="<%= java.time.LocalDate.now().toString() %>" title="Ngày hết hạn chứng chỉ"
               class="w-full sm:w-44 rounded-xl border border-slate-300 px-3 py-1.5 text-sm bg-white" />
      </div>
    </div>
    <p id="${prefix}LicenseFileHint" class="text-xs text-slate-500">Tối đa 10 MB/file. Mỗi chứng chỉ chọn kèm ngày hết hạn riêng.${creating ? '' : ' Bấm "Thêm chứng chỉ" để bổ sung thêm file mới.'}</p>
    <script>
      if (typeof window.addCertificateInput !== 'function') {
        window.addCertificateInput = function (wrapId) {
          const wrap = document.getElementById(wrapId);
          if (!wrap) return;
          const row = document.createElement('div');
          row.className = 'flex flex-wrap sm:flex-nowrap items-center gap-2';
          const todayStr = '<%= java.time.LocalDate.now().toString() %>';
          row.innerHTML = '<input type="file" name="licenseFiles" accept=".pdf,.jpg,.jpeg,.png" onchange="const d=this.nextElementSibling; if(d){d.required = this.files.length > 0;}" class="w-full sm:flex-1 rounded-xl border border-slate-300 px-3 py-1.5 text-sm bg-white file:mr-3 file:py-1 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-brand-50 file:text-brand-700 hover:file:bg-brand-100" />'
            + '<input type="date" name="licenseExpiryDates" min="' + todayStr + '" title="Ngày hết hạn chứng chỉ" class="w-full sm:w-44 rounded-xl border border-slate-300 px-3 py-1.5 text-sm bg-white" />'
            + '<button type="button" onclick="this.parentElement.remove()" class="px-2.5 py-2 rounded-xl bg-red-50 text-red-600 hover:bg-red-100 text-xs font-semibold shrink-0" title="Xóa"><i class="fa-solid fa-trash"></i></button>';
          wrap.appendChild(row);
        };
      }
    </script>
  </div>
  <div class="sm:col-span-2 lg:col-span-3">
    <label for="${prefix}BaseAddress" class="block text-sm font-semibold text-slate-600 mb-1">Địa chỉ làm việc <span class="text-red-500">*</span></label>
    <input id="${prefix}BaseAddress" type="text" name="baseAddress" required maxlength="255" pattern=".*\S.*" title="Địa chỉ làm việc không được để trống" placeholder="VD: Hà Nội" class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
  </div>
  <div>
    <label for="${prefix}LicenseNumber" class="block text-sm font-semibold text-slate-600 mb-1">Số chứng chỉ / Giấy phép</label>
    <input id="${prefix}LicenseNumber" type="text" name="licenseNumber" maxlength="50" placeholder="VD: CCHN-2024-001" class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
  </div>
  <div class="sm:col-span-2">
    <label for="${prefix}Bio" class="block text-sm font-semibold text-slate-600 mb-1">Giới thiệu / Tiểu sử</label>
    <textarea id="${prefix}Bio" name="bio" rows="2" maxlength="1000" placeholder="Kinh nghiệm chăm sóc, chuyên môn..." class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"></textarea>
  </div>
</div>
<div>
  <p class="block text-sm font-semibold text-slate-600 mb-2">Dịch vụ Caregiver có thể làm</p>
  <div class="max-h-48 overflow-y-auto rounded-2xl border border-slate-200 bg-slate-50/70 p-3 grid sm:grid-cols-2 gap-2">
    <c:forEach var="service" items="${services}">
      <label class="flex items-center gap-2.5 px-3 py-2 rounded-xl bg-white border border-slate-200 hover:border-brand-400 text-xs font-medium text-slate-700 cursor-pointer transition">
        <input type="checkbox" name="serviceIds" value="${service.serviceId}" class="rounded text-brand-600 focus:ring-brand-500" />
        <span class="flex-1"><c:out value="${service.serviceName}" /></span>
        <span class="text-[11px] font-semibold px-2 py-0.5 rounded-md bg-slate-100 text-slate-500"><c:out value="${service.serviceType}" /></span>
      </label>
    </c:forEach>
  </div>
</div>
