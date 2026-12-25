<%@ tag pageEncoding="UTF-8" body-content="scriptless" %>
<%@ attribute name="id" required="true" %>
<%@ attribute name="name" required="true" %>
<%@ attribute name="status" %>
<%@ attribute name="creating" type="java.lang.Boolean" %>
<label for="${id}" class="block text-sm font-semibold text-slate-600 mb-1">Trạng thái tài khoản</label>
<select id="${id}" name="${name}" class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm">
  <option value="ACTIVE" ${status == 'ACTIVE' ? 'selected' : ''}>${creating ? 'Hoạt động' : 'Hoạt động / Mở khóa'}</option>
  <option value="BLOCKED" ${status == 'BLOCKED' ? 'selected' : ''}>${creating ? 'Đã khóa' : 'Khóa'}</option>
</select>
