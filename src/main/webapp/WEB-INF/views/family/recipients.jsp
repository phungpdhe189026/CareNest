<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head><%@ include file="/WEB-INF/jspf/head.jspf" %></head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-6 sm:py-8 space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Hồ sơ người phụ thuộc</h1>
        <p class="text-slate-500 mt-1">Thêm, cập nhật thông tin người thân để dùng khi đặt lịch chăm sóc.</p>
      </div>
      <c:if test="${empty recipientProfile}">
        <a href="${pageContext.request.contextPath}/family/recipients?action=new"
           class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold">
          <i class="fa-solid fa-user-plus"></i> Thêm hồ sơ
        </a>
      </c:if>
    </div>

    <c:if test="${param.result == 'created' || param.result == 'updated' || param.result == 'deleted'}">
      <div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-emerald-800">
        <c:choose><c:when test="${param.result == 'created'}">Đã thêm hồ sơ người phụ thuộc.</c:when>
          <c:when test="${param.result == 'updated'}">Đã cập nhật hồ sơ.</c:when><c:otherwise>Đã xóa hồ sơ.</c:otherwise></c:choose>
      </div>
    </c:if>
    <c:if test="${param.result == 'inUse'}"><div data-auto-dismiss="5000" class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-amber-900">Không thể xóa hồ sơ đã có lịch hẹn hoặc cảnh báo SOS.</div></c:if>
    <c:if test="${param.result == 'invalid'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-rose-800">Thông tin chưa hợp lệ. Hãy kiểm tra các trường bắt buộc, số điện thoại và tọa độ.</div></c:if>
    <c:if test="${param.result == 'notFound'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-rose-800">Không tìm thấy hồ sơ người phụ thuộc.</div></c:if>

    <c:if test="${not empty recipientProfile}">
      <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-4"><c:choose><c:when test="${recipientProfile.recipientId > 0}">Cập nhật hồ sơ</c:when><c:otherwise>Thêm người phụ thuộc</c:otherwise></c:choose></h2>
        <form method="post" action="${pageContext.request.contextPath}/family/recipients" class="space-y-4">
          <input type="hidden" name="action" value="${recipientProfile.recipientId > 0 ? 'update' : 'create'}">
          <c:if test="${recipientProfile.recipientId > 0}"><input type="hidden" name="recipientId" value="${recipientProfile.recipientId}"></c:if>
          <div class="grid sm:grid-cols-2 gap-4">
            <label class="text-sm font-semibold text-slate-700">Họ và tên *
              <input name="fullName" maxlength="100" required value="<c:out value='${recipientProfile.fullName}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5">
            </label>
            <label class="text-sm font-semibold text-slate-700">Ngày sinh
              <input type="date" name="dob" value="${recipientProfile.dob}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5">
            </label>
            <label class="text-sm font-semibold text-slate-700">Giới tính
              <select name="gender" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5">
                <option value="">Chưa cung cấp</option>
                <option value="MALE" ${recipientProfile.gender == 'MALE' ? 'selected' : ''}>Nam</option>
                <option value="FEMALE" ${recipientProfile.gender == 'FEMALE' ? 'selected' : ''}>Nữ</option>
                <option value="OTHER" ${recipientProfile.gender == 'OTHER' ? 'selected' : ''}>Khác</option>
              </select>
            </label>
            <label class="text-sm font-semibold text-slate-700">Điện thoại
              <input type="tel" name="homePhone" maxlength="20" value="<c:out value='${recipientProfile.homePhone}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5" placeholder="09xxxxxxxx">
            </label>
          </div>
          <label class="block text-sm font-semibold text-slate-700">Địa chỉ chăm sóc *
            <input name="address" maxlength="255" required value="<c:out value='${recipientProfile.address}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5" placeholder="Số nhà, đường, phường/xã, tỉnh/thành">
          </label>
          <div class="grid sm:grid-cols-2 gap-4">
            <label class="text-sm font-semibold text-slate-700">Vĩ độ (latitude) *
              <input type="number" name="lat" min="-90" max="90" step="0.0000001" required value="${recipientProfile.lat}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5">
            </label>
            <label class="text-sm font-semibold text-slate-700">Kinh độ (longitude) *
              <input type="number" name="lng" min="-180" max="180" step="0.0000001" required value="${recipientProfile.lng}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5">
            </label>
          </div>
          <p class="text-xs text-slate-500">Có thể lấy tọa độ bằng cách nhấp chuột phải vào vị trí trên Google Maps.</p>
          <div class="grid sm:grid-cols-2 gap-4">
            <label class="text-sm font-semibold text-slate-700">Bệnh nền
              <textarea name="chronicConditions" maxlength="255" rows="2" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5"><c:out value="${recipientProfile.chronicConditions}"/></textarea>
            </label>
            <label class="text-sm font-semibold text-slate-700">Dị ứng
              <textarea name="allergies" maxlength="255" rows="2" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5"><c:out value="${recipientProfile.allergies}"/></textarea>
            </label>
          </div>
          <label class="block text-sm font-semibold text-slate-700">Ghi chú sức khỏe
            <textarea name="healthNotes" maxlength="4000" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5"><c:out value="${recipientProfile.healthNotes}"/></textarea>
          </label>
          <div class="flex justify-end gap-2">
            <a href="${pageContext.request.contextPath}/family/recipients" class="px-4 py-2.5 rounded-xl border border-slate-300 text-slate-700">Hủy</a>
            <button class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold"><i class="fa-solid fa-floppy-disk mr-1"></i>Lưu hồ sơ</button>
          </div>
        </form>
      </section>
    </c:if>

    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
      <h2 class="text-lg font-bold text-slate-900 mb-4">Danh sách người phụ thuộc</h2>
      <c:choose>
        <c:when test="${empty recipientProfiles}">
          <div class="rounded-2xl bg-slate-50 border border-dashed border-slate-300 p-6 sm:p-8 text-center md:col-span-2">
            <i class="fa-solid fa-people-roof text-3xl text-slate-400"></i>
            <p class="mt-3 font-semibold text-slate-700">Bạn chưa thêm hồ sơ người phụ thuộc</p>
            <p class="text-sm text-slate-500 mt-1">Thêm hồ sơ để lưu thông tin chăm sóc và địa chỉ người thân.</p>
          </div>
        </c:when>
        <c:otherwise>
          <div class="grid gap-4 md:grid-cols-2">
            <c:forEach var="r" items="${recipientProfiles}">
              <article class="rounded-2xl border border-slate-200 bg-gradient-to-br from-white to-slate-50 p-5 flex flex-col justify-between gap-4 shadow-sm">
                <div class="space-y-1">
                  <h3 class="font-bold text-slate-900"><c:out value="${r.fullName}"/></h3>
                  <p class="text-sm text-slate-600"><c:out value="${r.address}"/> · <c:out value="${r.homePhone}" default="Chưa có số điện thoại"/></p>
                  <p class="text-xs text-slate-500">Tọa độ: <c:out value="${r.lat}"/>, <c:out value="${r.lng}"/></p>
                  <c:if test="${not empty r.chronicConditions}"><p class="text-sm text-slate-600">Bệnh nền: <c:out value="${r.chronicConditions}"/></p></c:if>
                </div>
                <div class="flex gap-2 shrink-0">
                  <a href="${pageContext.request.contextPath}/family/recipients?action=edit&amp;id=${r.recipientId}" class="px-3 py-2 rounded-lg bg-sky-50 text-sky-800 font-semibold text-sm"><i class="fa-solid fa-pen mr-1"></i>Sửa</a>
                  <form method="post" action="${pageContext.request.contextPath}/family/recipients" onsubmit="return confirm('Xóa hồ sơ này?');">
                    <input type="hidden" name="action" value="delete"><input type="hidden" name="recipientId" value="${r.recipientId}">
                    <button class="px-3 py-2 rounded-lg bg-rose-50 text-rose-700 font-semibold text-sm"><i class="fa-solid fa-trash mr-1"></i>Xóa</button>
                  </form>
                </div>
              </article>
            </c:forEach>
          </div>
        </c:otherwise>
      </c:choose>
    </section>
  </main>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
