<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="prefix" required="true" %>
<%@ attribute name="creating" required="true" type="java.lang.Boolean" %>
<%@ attribute name="fullName" %>
<%@ attribute name="phone" %>
<%@ attribute name="email" %>
<%@ attribute name="staffPolicy" type="java.lang.Boolean" %>
<%@ attribute name="initialPassword" %>
<%@ attribute name="hidePassword" type="java.lang.Boolean" %>
<%-- Common account fields. Limits remain specific to each controller's validation policy.
     initialPassword is only for the existing Caregiver creation default, never a saved password. --%>
<div class="grid sm:grid-cols-2 gap-4">
  <div class="sm:col-span-2">
    <label for="${prefix}FullName" class="block text-sm font-semibold text-slate-600 mb-1">Họ và tên <span class="text-red-500">*</span></label>
    <input id="${prefix}FullName" name="fullName" type="text" required pattern=".*\S.*" title="Họ và tên không được chỉ chứa khoảng trắng" ${staffPolicy ? 'minlength="2" maxlength="100"' : ''}
           value="<c:out value='${fullName}'/>"
           class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
  </div>
  <div>
    <label for="${prefix}Phone" class="block text-sm font-semibold text-slate-600 mb-1">Số điện thoại <span class="text-red-500">*</span></label>
    <input id="${prefix}Phone" name="phone" type="tel" required pattern="^0[0-9]{9}$" maxlength="10" title="Số điện thoại gồm đúng 10 chữ số, bắt đầu bằng số 0" placeholder="090xxxxxxx"
           value="<c:out value='${phone}'/>"
           class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
  </div>
  <div>
    <label for="${prefix}Email" class="block text-sm font-semibold text-slate-600 mb-1">Email <span class="text-red-500">*</span></label>
    <input id="${prefix}Email" name="email" type="email" required ${staffPolicy ? 'maxlength="100"' : ''} autocomplete="off"
           value="<c:out value='${email}'/>"
           class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
  </div>
  <c:if test="${not hidePassword}">
  <div class="sm:col-span-2">
    <label for="${prefix}Password" class="block text-sm font-semibold text-slate-600 mb-1">${creating ? 'Mật khẩu' : 'Mật khẩu mới'} <c:if test="${creating}"><span class="text-red-500">*</span></c:if></label>
    <input id="${prefix}Password" name="password" type="password" autocomplete="new-password"
           value="<c:out value='${creating ? initialPassword : ""}'/>" minlength="${staffPolicy ? 8 : 6}"
           ${creating ? 'required' : ''} aria-describedby="${prefix}PasswordHint"
           class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
    <p id="${prefix}PasswordHint" class="mt-1 text-xs text-slate-500"><c:if test="${staffPolicy}">Tối thiểu 8 ký tự, gồm chữ cái và chữ số. </c:if><c:if test="${not creating}">Để trống nếu giữ nguyên.</c:if></p>
  </div>
  </c:if>
</div>
