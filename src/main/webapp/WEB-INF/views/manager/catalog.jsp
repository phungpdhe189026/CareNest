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
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Quản lý Danh mục &amp; Dịch vụ</h1>
      <p class="text-sm text-slate-500">Manager tạo danh mục, tạo và chỉnh sửa dịch vụ (giá, thời gian làm, mô tả chi tiết).</p>
    </div>

    <c:if test="${param.catSuccess == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Tạo danh mục mới thành công!
      </div>
    </c:if>
    <c:if test="${param.catUpdated == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Cập nhật tên danh mục thành công!
      </div>
    </c:if>
    <c:if test="${param.catDeleted == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã xóa danh mục!
      </div>
    </c:if>
    <c:if test="${param.catInUse == '1'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium">
        <i class="fa-solid fa-triangle-exclamation mr-1.5"></i> Không thể xóa danh mục đang có dịch vụ. Vui lòng chuyển hoặc xóa dịch vụ trước.
      </div>
    </c:if>
    <c:if test="${param.success == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Lưu dịch vụ thành công!
      </div>
    </c:if>
    <c:if test="${param.deleted == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã xóa dịch vụ thành công!
      </div>
    </c:if>
    <c:if test="${param.deleteError == 'in_use'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium">
        <i class="fa-solid fa-triangle-exclamation mr-1.5"></i> Không thể xóa dịch vụ đang có đơn đặt hoặc đã gán cho Caregiver. Bạn có thể chuyển trạng thái sang "Tạm ngưng".
      </div>
    </c:if>

    <div class="flex flex-wrap gap-2 bg-slate-100 p-1.5 rounded-2xl w-fit">
      <button type="button" onclick="switchCatalogTab('categories', this)" class="cat-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm">
        <i class="fa-solid fa-folder-tree mr-1.5"></i> Danh mục
      </button>
      <button type="button" onclick="switchCatalogTab('services', this)" class="cat-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900">
        <i class="fa-solid fa-hand-holding-medical mr-1.5"></i> Dịch vụ
      </button>
    </div>

    <div id="catalog-tab-categories" class="space-y-6">
    <!-- 1. Quản lý Danh mục -->
    <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <h2 class="text-lg font-bold text-slate-900">1. Danh mục dịch vụ</h2>
      <div class="overflow-x-auto border border-slate-200 rounded-2xl">
        <table class="w-full text-sm text-left">
          <thead class="bg-slate-50 text-slate-600 font-semibold border-b border-slate-200">
            <tr>
              <th class="px-4 py-2.5">Tên danh mục</th>
              <th class="px-4 py-2.5 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <c:forEach var="cat" items="${categories}">
              <tr>
                <td class="px-4 py-2.5 font-semibold text-slate-800">
                  <form action="${pageContext.request.contextPath}/manager/services" method="POST" class="flex items-center gap-2">
                    <input type="hidden" name="action" value="rename_category" />
                    <input type="hidden" name="oldCategoryName" value="${cat}" />
                    <input type="text" name="newCategoryName" value="${cat}" required
                           class="rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-semibold text-slate-800 w-56" />
                    <button type="submit" class="px-2.5 py-1 rounded-lg bg-brand-50 text-brand-700 hover:bg-brand-100 text-xs font-semibold">
                      <i class="fa-solid fa-pen mr-1"></i> Lưu
                    </button>
                  </form>
                </td>
                <td class="px-4 py-2.5 text-right">
                  <form action="${pageContext.request.contextPath}/manager/services" method="POST" class="inline"
                        onsubmit="return confirm('Xóa danh mục ${cat}?');">
                    <input type="hidden" name="action" value="delete_category" />
                    <input type="hidden" name="categoryName" value="${cat}" />
                    <button type="submit" class="px-2.5 py-1 rounded-lg bg-red-50 text-red-700 hover:bg-red-100 text-xs font-semibold">
                      <i class="fa-solid fa-trash mr-1"></i> Xóa
                    </button>
                  </form>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
      <form action="${pageContext.request.contextPath}/manager/services" method="POST" class="flex flex-wrap gap-3 items-end">
        <input type="hidden" name="action" value="create_category" />
        <div class="flex-1 min-w-[240px]">
          <label class="block text-xs font-semibold text-slate-600 mb-1">Tên danh mục mới</label>
          <input type="text" name="categoryName" required placeholder="VD: REHABILITATION"
                 class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
        </div>
        <button type="submit" class="px-5 py-2 rounded-xl bg-slate-800 hover:bg-slate-900 text-white text-sm font-semibold">
          <i class="fa-solid fa-folder-plus mr-1"></i> Tạo danh mục
        </button>
      </form>
    </div>

    </div>

    <div id="catalog-tab-services" class="hidden space-y-6">
    <!-- 2. Tạo / Sửa Dịch vụ -->
    <form id="serviceForm" action="${pageContext.request.contextPath}/manager/services" method="POST"
          class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <input type="hidden" id="formAction" name="action" value="create" />
      <input type="hidden" id="serviceIdInput" name="serviceId" value="" />
      <div class="flex items-center justify-between">
        <h2 id="formTitle" class="text-lg font-bold text-slate-900">2. Tạo dịch vụ mới</h2>
        <button type="button" onclick="resetServiceForm()" id="cancelEditBtn" style="display:none;"
                class="text-xs font-semibold text-slate-500 hover:text-slate-800">
          Hủy chỉnh sửa
        </button>
      </div>

      <div class="grid sm:grid-cols-3 gap-4">
        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Danh mục</label>
          <select id="serviceTypeInput" name="serviceType" required class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
            <c:forEach var="cat" items="${categories}">
              <option value="${cat}">${cat}</option>
            </c:forEach>
          </select>
        </div>
        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Tên dịch vụ</label>
          <input id="serviceNameInput" type="text" name="serviceName" required
                 class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
        </div>
        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Giá dịch vụ (VNĐ)</label>
          <input id="basePriceInput" type="number" name="basePrice" min="0" step="1000" required
                 class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
        </div>
        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Thời gian làm (giờ)</label>
          <input id="durationInput" type="number" name="durationHours" min="1" required
                 class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
        </div>
        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Trạng thái</label>
          <select id="isActiveInput" name="isActive" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
            <option value="true">Đang hoạt động</option>
            <option value="false">Tạm ngưng</option>
          </select>
        </div>
        <div class="sm:col-span-3">
          <label class="block text-xs font-semibold text-slate-600 mb-1">Mô tả dịch vụ</label>
          <textarea id="descriptionInput" name="description" rows="2" required
                    placeholder="Mô tả chi tiết công việc, phạm vi chăm sóc..."
                    class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"></textarea>
        </div>
      </div>

      <div class="flex justify-end">
        <button type="submit" id="submitBtn" class="px-5 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold">
          <i class="fa-solid fa-plus mr-1"></i> Lưu dịch vụ
        </button>
      </div>
    </form>

    <!-- 3. Danh sách Dịch vụ -->
    <div class="bg-white rounded-3xl border border-slate-200 overflow-hidden shadow-sm">
      <table class="w-full text-sm text-left">
        <thead class="bg-slate-50 text-slate-600 font-semibold border-b border-slate-200">
          <tr>
            <th class="px-4 py-3">ID</th>
            <th class="px-4 py-3">Danh mục</th>
            <th class="px-4 py-3">Tên dịch vụ</th>
            <th class="px-4 py-3">Mô tả</th>
            <th class="px-4 py-3">Giá</th>
            <th class="px-4 py-3">Thời gian</th>
            <th class="px-4 py-3">Trạng thái</th>
            <th class="px-4 py-3 text-right">Thao tác</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <c:forEach var="s" items="${services}">
            <tr>
              <td class="px-4 py-3">${s.serviceId}</td>
              <td class="px-4 py-3"><span class="px-2 py-0.5 rounded bg-slate-100 text-xs font-semibold">${s.serviceType}</span></td>
              <td class="px-4 py-3 font-semibold text-slate-900">${s.serviceName}</td>
              <td class="px-4 py-3 text-slate-600 max-w-xs truncate">${s.description}</td>
              <td class="px-4 py-3 font-medium">${s.basePrice} VNĐ</td>
              <td class="px-4 py-3">${s.durationHours} giờ</td>
              <td class="px-4 py-3">${s.active ? 'Hoạt động' : 'Tạm ngưng'}</td>
              <td class="px-4 py-3 text-right whitespace-nowrap space-x-2">
                <button type="button"
                        data-id="${s.serviceId}"
                        data-type="<c:out value='${s.serviceType}'/>"
                        data-name="<c:out value='${s.serviceName}'/>"
                        data-price="${s.basePrice}"
                        data-duration="${s.durationHours}"
                        data-active="${s.active}"
                        data-desc="<c:out value='${s.description}'/>"
                        onclick="editServiceFromBtn(this)"
                        class="text-brand-600 hover:text-brand-800 font-semibold text-xs">
                  <i class="fa-solid fa-pen-to-square mr-1"></i> Sửa
                </button>
                <form action="${pageContext.request.contextPath}/manager/services" method="POST" class="inline"
                      onsubmit="return confirm('Bạn có chắc muốn xóa dịch vụ này?');">
                  <input type="hidden" name="action" value="delete" />
                  <input type="hidden" name="serviceId" value="${s.serviceId}" />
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
  </div>
  </main>
  <script>
    function switchCatalogTab(tab, btn) {
      document.querySelectorAll('.cat-tab').forEach(b => {
        b.className = 'cat-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900';
      });
      btn.className = 'cat-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm';
      document.getElementById('catalog-tab-categories').classList.toggle('hidden', tab !== 'categories');
      document.getElementById('catalog-tab-services').classList.toggle('hidden', tab !== 'services');
    }
  </script>

  <!-- Modal Sửa Dịch vụ -->
  <div id="editServiceModal" class="fixed inset-0 z-50 hidden bg-slate-900/50 backdrop-blur-sm flex items-center justify-center p-4"
       onclick="if (event.target === this) closeEditServiceModal()">
    <div class="bg-white rounded-3xl border border-slate-200 shadow-2xl w-full max-w-2xl max-h-[90vh] overflow-y-auto p-6 space-y-5">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 id="modalServiceTitle" class="text-lg font-bold text-slate-900">Chi tiết &amp; Cập nhật dịch vụ</h3>
        <button type="button" onclick="closeEditServiceModal()" class="text-slate-400 hover:text-slate-700 text-lg px-2">
          <i class="fa-solid fa-xmark"></i>
        </button>
      </div>
      <form id="editServiceModalForm" action="${pageContext.request.contextPath}/manager/services" method="POST" class="space-y-4">
        <input type="hidden" name="action" value="update" />
        <input type="hidden" id="modalServiceId" name="serviceId" value="" />
        <div class="grid sm:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Danh mục</label>
            <select id="modalServiceType" name="serviceType" required class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
              <c:forEach var="cat" items="${categories}">
                <option value="${cat}">${cat}</option>
              </c:forEach>
            </select>
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Tên dịch vụ</label>
            <input id="modalServiceName" type="text" name="serviceName" required
                   class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Giá dịch vụ (VNĐ)</label>
            <input id="modalBasePrice" type="number" name="basePrice" min="0" step="1000" required
                   class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-slate-600 mb-1">Thời gian làm (giờ)</label>
            <input id="modalDuration" type="number" name="durationHours" min="1" required
                   class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div class="sm:col-span-2">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Trạng thái</label>
            <select id="modalIsActive" name="isActive" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
              <option value="true">Đang hoạt động</option>
              <option value="false">Tạm ngưng</option>
            </select>
          </div>
          <div class="sm:col-span-2">
            <label class="block text-xs font-semibold text-slate-600 mb-1">Mô tả dịch vụ</label>
            <textarea id="modalDescription" name="description" rows="3" required
                      class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"></textarea>
          </div>
        </div>
        <div class="flex justify-end gap-2 pt-2 border-t border-slate-100">
          <button type="button" onclick="closeEditServiceModal()"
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
    function editServiceFromBtn(btn) {
      const d = btn.dataset;
      document.getElementById('modalServiceId').value = d.id || '';
      document.getElementById('modalServiceType').value = d.type || '';
      document.getElementById('modalServiceName').value = d.name || '';
      document.getElementById('modalBasePrice').value = d.price || '';
      document.getElementById('modalDuration').value = d.duration || '';
      document.getElementById('modalIsActive').value = d.active || 'true';
      document.getElementById('modalDescription').value = d.desc || '';
      document.getElementById('modalServiceTitle').innerText = 'Chi tiết & Cập nhật dịch vụ #' + d.id;
      document.getElementById('editServiceModal').classList.remove('hidden');
    }

    function closeEditServiceModal() {
      document.getElementById('editServiceModal').classList.add('hidden');
    }

    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') closeEditServiceModal();
    });

    function resetServiceForm() {
      document.getElementById('serviceForm').reset();
      document.getElementById('formAction').value = 'create';
      document.getElementById('serviceIdInput').value = '';
      document.getElementById('formTitle').innerText = '2. Tạo dịch vụ mới';
      document.getElementById('cancelEditBtn').style.display = 'none';
    }
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
