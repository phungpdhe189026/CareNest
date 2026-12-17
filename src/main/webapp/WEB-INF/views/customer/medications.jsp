<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <style>
    .med-card { border-left: 4px solid #0d9488; background: linear-gradient(135deg, #fff, #f7fffd); }
    .med-field input, .med-field select, .med-field textarea { width: 100%; margin-top: .35rem; border: 1px solid #cbd5e1; border-radius: .8rem; padding: .7rem .85rem; background: #fff; }
    .med-field input:focus, .med-field textarea:focus { outline: none; border-color: #0d9488; box-shadow: 0 0 0 3px rgb(13 148 136 / 14%); }
  </style>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-6 sm:py-8 space-y-5">
    <div class="flex flex-wrap items-start justify-between gap-4">
      <div>
        <div class="mb-2 inline-flex items-center gap-2 rounded-full bg-teal-50 px-3 py-1 text-xs font-bold text-teal-700"><i class="fa-solid fa-bell"></i> SỨC KHỎE CÁ NHÂN</div>
        <h1 class="text-2xl sm:text-3xl font-extrabold text-slate-900">Lịch nhắc uống thuốc</h1>
        <p class="mt-1 text-sm text-slate-500">Lưu giờ dùng thuốc theo đơn đang có và ghi nhận từng lần uống.</p>
      </div>
      <button id="enableNotifications" type="button" class="inline-flex items-center gap-2 rounded-xl border border-teal-200 bg-white px-4 py-2.5 text-sm font-semibold text-teal-800 hover:bg-teal-50">
        <i class="fa-regular fa-bell"></i> Bật thông báo
      </button>
    </div>

    <c:if test="${param.result == 'saved'}"><div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Đã lưu lịch nhắc thuốc.</div></c:if>
    <c:if test="${param.fromHealthProfile == '1'}"><div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Thuốc, liều dùng và giờ trên hồ sơ sức khỏe đã được chuyển sang lịch nhắc uống thuốc. Kiểm tra lịch bên dưới.</div></c:if>
    <c:if test="${param.result == 'deactivated'}"><div data-auto-dismiss="5000" class="rounded-xl border border-slate-200 bg-slate-100 px-4 py-3 text-sm text-slate-700">Đã tắt lời nhắc thuốc.</div></c:if>
    <c:if test="${param.result == 'recorded'}"><div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Đã ghi nhận trạng thái thuốc hôm nay.</div></c:if>
    <c:if test="${param.result == 'notAllowed'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Bạn không có quyền thực hiện thao tác này với hồ sơ đã chọn.</div></c:if>
    <c:if test="${param.result == 'notFound'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Không tìm thấy lời nhắc trong hồ sơ đã chọn.</div></c:if>
    <c:if test="${param.error == 'invalid'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Thông tin chưa hợp lệ. Vui lòng kiểm tra lại.</div></c:if>

    <c:choose>
      <c:when test="${empty recipients}">
        <section class="rounded-3xl border border-dashed border-slate-300 bg-white p-10 text-center shadow-sm">
          <div class="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-teal-50 text-teal-700"><i class="fa-solid fa-capsules text-2xl"></i></div>
          <h2 class="text-lg font-bold text-slate-900">Chưa có hồ sơ để lập lịch thuốc</h2>
          <p class="mt-1 text-sm text-slate-500">Tạo hồ sơ sức khỏe trước để lưu lời nhắc đúng người.</p>
          <a href="${pageContext.request.contextPath}/customer/health" class="mt-5 inline-flex rounded-xl bg-brand-600 px-5 py-3 font-semibold text-white hover:bg-brand-700">Mở hồ sơ sức khỏe</a>
        </section>
      </c:when>
      <c:otherwise>
        <section class="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
          <form method="get" action="${pageContext.request.contextPath}/customer/medications" class="flex flex-wrap items-center gap-3">
            <label for="recipientId" class="text-sm font-bold text-slate-700">Hồ sơ</label>
            <select id="recipientId" name="recipientId" onchange="this.form.submit()" class="min-w-64 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-slate-800">
              <c:forEach var="recipient" items="${recipients}">
                <option value="${recipient.recipientId}" ${recipient.recipientId == selectedRecipientId ? 'selected' : ''}><c:out value="${recipient.fullName}" /></option>
              </c:forEach>
            </select>
            <c:if test="${not canManage}"><span class="text-sm text-slate-500"><i class="fa-solid fa-eye mr-1"></i>Bạn đang xem lịch thuốc được chia sẻ.</span></c:if>
          </form>
        </section>

        <section class="space-y-4">
          <div class="flex flex-wrap items-end justify-between gap-3">
            <div><h2 class="text-xl font-extrabold text-slate-900">Lịch thuốc đang áp dụng</h2><p class="mt-1 text-sm text-slate-500">Trạng thái uống thuốc được ghi nhận theo từng ngày.</p></div>
            <span id="notificationHint" class="text-xs text-slate-500">Thông báo trình duyệt chỉ hoạt động khi trang đang mở.</span>
          </div>
          <c:choose>
            <c:when test="${not empty reminders}">
              <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
                <c:forEach var="reminder" items="${reminders}">
                  <article class="med-card medication-card rounded-2xl border border-slate-200 p-5 shadow-sm"
                           data-reminder-id="${reminder.reminderId}" data-reminder-time="${reminder.reminderTime}" data-start-date="${reminder.startDate}" data-status="${reminder.todayStatus}">
                    <div class="flex items-start justify-between gap-3">
                      <div class="flex items-start gap-3">
                        <div class="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-teal-50 text-teal-700"><i class="fa-solid fa-pills"></i></div>
                        <div><h3 class="text-lg font-extrabold text-slate-900"><c:out value="${reminder.medicationName}" /></h3>
                          <p class="mt-1 text-sm text-slate-600"><c:out value="${reminder.dosageInstruction}" /></p></div>
                      </div>
                      <span class="rounded-full bg-white px-3 py-1.5 text-sm font-extrabold text-teal-800"><i class="fa-regular fa-clock mr-1"></i>${reminder.reminderTime}</span>
                    </div>
                    <div class="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-4">
                      <div>
                        <c:choose>
                          <c:when test="${reminder.startsLater}"><span class="text-sm font-semibold text-blue-700">Bắt đầu <c:out value="${reminder.startDate}" /></span></c:when>
                          <c:when test="${reminder.todayStatus == 'TAKEN'}"><span class="text-sm font-bold text-emerald-700"><i class="fa-solid fa-circle-check mr-1"></i>Đã uống hôm nay</span></c:when>
                          <c:when test="${reminder.todayStatus == 'SKIPPED'}"><span class="text-sm font-bold text-amber-700"><i class="fa-solid fa-circle-minus mr-1"></i>Đã bỏ qua hôm nay</span></c:when>
                          <c:otherwise><span class="text-sm font-semibold text-slate-600">Chưa ghi nhận hôm nay</span></c:otherwise>
                        </c:choose>
                        <c:if test="${not empty reminder.endDate}"><p class="mt-1 text-xs text-slate-500">Đến ngày <c:out value="${reminder.endDate}" /></p></c:if>
                        <c:if test="${not empty reminder.note}"><p class="mt-1 text-xs text-slate-500"><c:out value="${reminder.note}" /></p></c:if>
                      </div>
                      <c:if test="${canManage and not reminder.startsLater}">
                        <div class="flex flex-wrap gap-2">
                          <c:if test="${reminder.todayStatus != 'TAKEN'}">
                            <form method="post" action="${pageContext.request.contextPath}/customer/medications"><input type="hidden" name="action" value="intake"><input type="hidden" name="status" value="TAKEN"><input type="hidden" name="reminderId" value="${reminder.reminderId}"><input type="hidden" name="recipientId" value="${selectedRecipientId}"><button class="rounded-lg bg-emerald-600 px-3 py-2 text-xs font-bold text-white hover:bg-emerald-700" type="submit">Đã uống</button></form>
                          </c:if>
                          <c:if test="${reminder.todayStatus != 'SKIPPED'}">
                            <form method="post" action="${pageContext.request.contextPath}/customer/medications"><input type="hidden" name="action" value="intake"><input type="hidden" name="status" value="SKIPPED"><input type="hidden" name="reminderId" value="${reminder.reminderId}"><input type="hidden" name="recipientId" value="${selectedRecipientId}"><button class="rounded-lg border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50" type="submit">Bỏ qua</button></form>
                          </c:if>
                        </div>
                      </c:if>
                    </div>
                    <c:if test="${canManage}">
                      <div class="mt-4 flex gap-4 border-t border-slate-100 pt-3 text-xs font-semibold">
                        <a class="text-teal-700 hover:text-teal-900" href="${pageContext.request.contextPath}/customer/medications?action=edit&amp;id=${reminder.reminderId}&amp;recipientId=${selectedRecipientId}#medicationFormSection"><i class="fa-solid fa-pen mr-1"></i>Sửa</a>
                        <form method="post" action="${pageContext.request.contextPath}/customer/medications" onsubmit="return confirm('Tắt lời nhắc này? Lịch sử đã ghi sẽ được giữ lại.');"><input type="hidden" name="action" value="deactivate"><input type="hidden" name="reminderId" value="${reminder.reminderId}"><input type="hidden" name="recipientId" value="${selectedRecipientId}"><button class="text-rose-700 hover:text-rose-900" type="submit"><i class="fa-solid fa-bell-slash mr-1"></i>Tắt nhắc</button></form>
                      </div>
                    </c:if>
                  </article>
                </c:forEach>
              </div>
            </c:when>
            <c:otherwise>
              <div class="rounded-2xl border border-dashed border-slate-300 bg-white p-9 text-center text-slate-500">
                <i class="fa-solid fa-prescription-bottle-medical mb-3 text-3xl text-teal-600"></i>
                <p class="font-bold text-slate-800">Chưa có lịch nhắc thuốc</p>
                <p class="mt-1 text-sm"><c:choose><c:when test="${canManage}">Thêm thuốc và giờ nhắc theo đơn đang sử dụng bên dưới.</c:when><c:otherwise>Hồ sơ này chưa có lời nhắc thuốc được chia sẻ.</c:otherwise></c:choose></p>
              </div>
            </c:otherwise>
          </c:choose>
        </section>

        <c:if test="${canManage}">
          <section id="medicationFormSection" class="rounded-3xl border border-slate-200 border-t-4 border-t-teal-600 bg-white p-5 sm:p-7 shadow-sm">
            <div class="mb-5">
              <h2 class="text-xl font-extrabold text-slate-900"><c:choose><c:when test="${not empty editingReminder}">Sửa lịch nhắc thuốc</c:when><c:otherwise>Thêm thuốc cần nhắc</c:otherwise></c:choose></h2>
              <p class="mt-1 text-sm text-slate-500">Nhập theo hướng dẫn đã được kê. Mỗi giờ uống tạo thành một lời nhắc riêng.</p>
            </div>
            <form method="post" action="${pageContext.request.contextPath}/customer/medications" class="grid gap-4 sm:grid-cols-2">
              <input type="hidden" name="action" value="${not empty editingReminder ? 'update' : 'save'}">
              <input type="hidden" name="recipientId" value="${selectedRecipientId}">
              <c:if test="${not empty editingReminder}"><input type="hidden" name="reminderId" value="${editingReminder.reminderId}"></c:if>
              <label class="med-field text-sm font-semibold text-slate-700">Tên thuốc *
                <input name="medicationName" maxlength="150" required value="<c:out value='${editingReminder.medicationName}'/>" placeholder="Tên ghi trên đơn thuốc">
              </label>
              <label class="med-field text-sm font-semibold text-slate-700">Liều dùng / hướng dẫn *
                <input name="dosageInstruction" maxlength="255" required value="<c:out value='${editingReminder.dosageInstruction}'/>" placeholder="Ví dụ: theo hướng dẫn trên đơn">
              </label>
              <label class="med-field text-sm font-semibold text-slate-700">Giờ nhắc mỗi ngày *
                <input type="time" name="reminderTime" required value="${editingReminder.reminderTime}" >
              </label>
              <label class="med-field text-sm font-semibold text-slate-700">Bắt đầu từ ngày *
                <input type="date" name="startDate" required value="${not empty editingReminder ? editingReminder.startDate : today}">
              </label>
              <label class="med-field text-sm font-semibold text-slate-700">Ngày kết thúc
                <input type="date" name="endDate" value="${editingReminder.endDate}">
              </label>
              <label class="med-field text-sm font-semibold text-slate-700">Ghi chú tùy chọn
                <input name="note" maxlength="500" value="<c:out value='${editingReminder.note}'/>" placeholder="Ví dụ: sau bữa ăn, nếu có ghi trên đơn">
              </label>
              <div class="sm:col-span-2 flex flex-wrap justify-end gap-3 pt-2">
                <c:if test="${not empty editingReminder}"><a href="${pageContext.request.contextPath}/customer/medications?recipientId=${selectedRecipientId}" class="rounded-xl border border-slate-300 px-5 py-3 font-semibold text-slate-700 hover:bg-slate-50">Hủy sửa</a></c:if>
                <button type="submit" class="rounded-xl bg-brand-600 px-5 py-3 font-bold text-white shadow-sm hover:bg-brand-700"><i class="fa-solid fa-floppy-disk mr-2"></i>Lưu lịch nhắc</button>
              </div>
            </form>
          </section>
        </c:if>
      </c:otherwise>
    </c:choose>
  </main>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
  <script>
    (function () {
      const button = document.getElementById('enableNotifications');
      const hint = document.getElementById('notificationHint');
      if (!button || !('Notification' in window)) {
        if (button) button.hidden = true;
        return;
      }
      button.addEventListener('click', async function () {
        const permission = await Notification.requestPermission();
        if (hint) hint.textContent = permission === 'granted'
          ? 'Đã bật thông báo khi trang đang mở.' : 'Trình duyệt chưa cấp quyền thông báo.';
      });
      function notifyDueReminders() {
        if (Notification.permission !== 'granted') return;
        const now = new Date();
        const current = String(now.getHours()).padStart(2, '0') + ':' + String(now.getMinutes()).padStart(2, '0');
      const today = now.getFullYear() + '-' + String(now.getMonth() + 1).padStart(2, '0') + '-' + String(now.getDate()).padStart(2, '0');
        document.querySelectorAll('.medication-card').forEach(function (card) {
          if (card.dataset.status || card.dataset.startDate > today || card.dataset.reminderTime !== current) return;
          const key = 'carenest-med-' + today + '-' + card.dataset.reminderId;
          if (localStorage.getItem(key)) return;
          const title = card.querySelector('h3')?.textContent?.trim() || 'Thuốc theo lịch';
          new Notification('Đến giờ nhắc thuốc', { body: title + ' — ' + current });
          localStorage.setItem(key, '1');
        });
      }
      notifyDueReminders();
      window.setInterval(notifyDueReminders, 30000);
    })();
  </script>
</body>
</html>
