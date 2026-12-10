<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
  <main class="flex-1 max-w-6xl w-full mx-auto px-4 py-8 space-y-6">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Nhật ký sinh hoạt</h1>
      <c:choose>
        <c:when test="${isElderly}"><p class="text-sm text-slate-500 mt-1">Ghi lại giấc ngủ, ăn uống, vận động và tâm trạng; người thân đã liên kết có thể theo dõi.</p></c:when>
        <c:otherwise><p class="text-sm text-slate-500 mt-1">Xem nhật ký của người cao tuổi và gửi ghi chú riêng; bạn không thể sửa các chỉ số sinh hoạt.</p></c:otherwise>
      </c:choose>
    </div>

    <c:if test="${param.result == 'saved'}">
      <div class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Nhật ký trong ngày đã được lưu hoặc cập nhật.</div>
    </c:if>
    <c:if test="${param.result == 'noteSaved'}">
      <div class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Ghi chú đã được lưu.</div>
    </c:if>
    <c:if test="${param.result == 'visibilityChanged'}">
      <div class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Đã cập nhật quyền xem ghi chú của người cao tuổi.</div>
    </c:if>
    <c:if test="${param.error == 'invalid'}">
      <div class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Thông tin chưa hợp lệ. Ngày ghi không được ở tương lai; vui lòng kiểm tra các lựa chọn và độ dài ghi chú.</div>
    </c:if>
    <c:if test="${param.result == 'profile'}">
      <div class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Không tìm thấy hồ sơ được phép cập nhật.</div>
    </c:if>

    <c:choose>
      <c:when test="${empty recipients}">
        <section class="bg-white rounded-3xl border border-slate-200 p-8 text-center shadow-sm">
          <i class="fa-solid fa-book-medical text-3xl text-brand-600"></i>
          <p class="mt-3 font-semibold text-slate-800">Chưa có hồ sơ sức khỏe để ghi nhật ký</p>
          <p class="mt-1 text-sm text-slate-500">Hãy tạo hồ sơ sức khỏe hoặc chờ người cao tuổi chấp nhận lời mời kết nối.</p>
        </section>
      </c:when>
      <c:otherwise>
        <form method="get" action="${pageContext.request.contextPath}/customer/health-diary"
              class="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm flex flex-wrap items-center gap-3">
          <label for="recipientId" class="text-sm font-semibold text-slate-700">Hồ sơ:</label>
          <select id="recipientId" name="recipientId" onchange="this.form.submit()"
                  class="min-w-64 rounded-xl border border-slate-300 px-3 py-2 text-sm">
            <c:forEach var="recipient" items="${recipients}">
              <option value="${recipient.recipientId}" ${recipient.recipientId == selectedRecipientId ? 'selected' : ''}>
                <c:out value="${recipient.fullName}" />
              </option>
            </c:forEach>
          </select>
          <c:choose>
            <c:when test="${isElderly}"><span class="text-xs text-slate-500">Người thân đã liên kết chỉ xem được ghi chú bạn cho phép chia sẻ.</span></c:when>
            <c:otherwise><span class="text-xs text-slate-500">Chọn hồ sơ người cao tuổi đã liên kết để xem nhật ký.</span></c:otherwise>
          </c:choose>
        </form>

        <c:if test="${isElderly}">
        <section class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-7 shadow-sm">
          <h2 class="text-lg font-bold text-slate-900">Ghi nhật ký trong ngày</h2>
          <p class="text-xs text-slate-500 mt-1">Mỗi hồ sơ có một bản ghi mỗi ngày; lưu lại ngày đã ghi sẽ cập nhật bản đó.</p>
          <form method="post" action="${pageContext.request.contextPath}/customer/health-diary" class="mt-5 space-y-4">
            <input type="hidden" name="recipientId" value="${selectedRecipientId}">
            <input type="hidden" name="action" value="saveDiary">
            <div class="grid sm:grid-cols-2 lg:grid-cols-5 gap-4">
              <label class="text-sm font-semibold text-slate-700">Ngày ghi
                <input type="date" name="logDate" max="${today}" value="${today}" required class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
              <label class="text-sm font-semibold text-slate-700">Giấc ngủ
                <select name="sleepQuality" required class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                  <option value="GOOD">Tốt</option><option value="FAIR">Bình thường</option><option value="POOR">Không tốt</option>
                </select>
              </label>
              <label class="text-sm font-semibold text-slate-700">Ăn uống
                <select name="appetite" required class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                  <option value="GOOD">Tốt</option><option value="FAIR">Bình thường</option><option value="POOR">Kém</option>
                </select>
              </label>
              <label class="text-sm font-semibold text-slate-700">Vận động
                <select name="activityLevel" required class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                  <option value="ACTIVE">Tích cực</option><option value="LIGHT">Nhẹ nhàng</option><option value="LIMITED">Hạn chế</option>
                </select>
              </label>
              <label class="text-sm font-semibold text-slate-700">Tâm trạng
                <select name="mood" required class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                  <option value="HAPPY">Vui vẻ</option><option value="CALM">Bình thường</option><option value="LOW">Buồn</option><option value="ANXIOUS">Lo lắng</option>
                </select>
              </label>
            </div>
            <div class="grid sm:grid-cols-2 gap-4">
              <label class="text-sm font-semibold text-slate-700">Triệu chứng hoặc điều cần lưu ý
                <textarea name="symptoms" rows="3" maxlength="1000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Ví dụ: đau đầu nhẹ, ho, mệt hơn thường ngày"></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Ghi chú thêm
                <textarea name="note" rows="3" maxlength="2000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Thông tin muốn người thân hoặc điều dưỡng biết"></textarea>
              </label>
            </div>
            <div class="flex justify-end">
              <button type="submit" class="inline-flex items-center gap-2 rounded-xl bg-brand-600 hover:bg-brand-700 px-5 py-2.5 text-sm font-semibold text-white">
                <i class="fa-solid fa-floppy-disk"></i> Lưu nhật ký
              </button>
            </div>
          </form>
        </section>
        </c:if>

        <c:if test="${not isElderly}">
          <section class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-7 shadow-sm">
            <h2 class="text-lg font-bold text-slate-900">Ghi chú cho người cao tuổi</h2>
            <p class="text-sm text-slate-500 mt-1">Người thân chỉ có thể viết ghi chú. Bạn có thể bật hoặc tắt quyền hiển thị cho người cao tuổi.</p>
            <form method="post" action="${pageContext.request.contextPath}/customer/health-diary" class="mt-5 space-y-4">
              <input type="hidden" name="action" value="saveNote">
              <input type="hidden" name="recipientId" value="${selectedRecipientId}">
              <div class="grid sm:grid-cols-[220px_1fr] gap-4 items-start">
                <label class="text-sm font-semibold text-slate-700">Ngày ghi chú
                  <input type="date" name="noteDate" max="${today}" value="${today}" required class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Nội dung
                  <textarea name="noteText" rows="3" maxlength="2000" required class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Ghi lời nhắn cho người cao tuổi"></textarea>
                </label>
              </div>
              <div class="flex flex-wrap items-center justify-between gap-3">
                <label class="inline-flex items-center gap-2 text-sm text-slate-700">
                  <input type="checkbox" name="visibleToElderly" class="h-4 w-4 rounded border-slate-300 text-brand-600">
                  Cho người cao tuổi xem ghi chú ngay
                </label>
                <button type="submit" class="inline-flex items-center gap-2 rounded-xl bg-brand-600 hover:bg-brand-700 px-5 py-2.5 text-sm font-semibold text-white">
                  <i class="fa-solid fa-floppy-disk"></i> Lưu ghi chú
                </button>
              </div>
            </form>
          </section>

          <section class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-7 shadow-sm">
            <h2 class="text-lg font-bold text-slate-900">Ghi chú đã tạo</h2>
            <c:choose>
              <c:when test="${not empty familyNotes}">
                <div class="mt-4 space-y-3">
                  <c:forEach var="familyNote" items="${familyNotes}">
                    <article class="rounded-2xl border border-slate-200 p-4 flex flex-wrap items-start justify-between gap-4">
                      <div class="flex-1 min-w-60">
                        <div class="flex items-center gap-2">
                          <h3 class="font-bold text-slate-900"><c:out value="${familyNote.noteDate}" /></h3>
                          <c:choose>
                            <c:when test="${familyNote.visibleToElderly}"><span class="rounded-full bg-emerald-50 px-2.5 py-1 text-xs font-semibold text-emerald-700">Đang hiển thị</span></c:when>
                            <c:otherwise><span class="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-semibold text-slate-600">Đang ẩn</span></c:otherwise>
                          </c:choose>
                        </div>
                        <p class="mt-2 whitespace-pre-line text-sm text-slate-700"><c:out value="${familyNote.noteText}" /></p>
                      </div>
                      <form method="post" action="${pageContext.request.contextPath}/customer/health-diary">
                        <input type="hidden" name="action" value="toggleNote">
                        <input type="hidden" name="recipientId" value="${selectedRecipientId}">
                        <input type="hidden" name="noteId" value="${familyNote.noteId}">
                        <input type="hidden" name="visibleToElderly" value="${not familyNote.visibleToElderly}">
                        <button type="submit" class="rounded-xl border border-slate-300 bg-white hover:bg-slate-50 px-4 py-2 text-sm font-semibold text-slate-700">
                          <c:choose><c:when test="${familyNote.visibleToElderly}">Ẩn với người cao tuổi</c:when><c:otherwise>Cho người cao tuổi xem</c:otherwise></c:choose>
                        </button>
                      </form>
                    </article>
                  </c:forEach>
                </div>
              </c:when>
              <c:otherwise><p class="mt-3 text-sm text-slate-500">Bạn chưa tạo ghi chú nào cho hồ sơ này.</p></c:otherwise>
            </c:choose>
          </section>
        </c:if>

        <c:if test="${isElderly}">
          <section class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-7 shadow-sm">
            <h2 class="text-lg font-bold text-slate-900">Ghi chú được người thân chia sẻ</h2>
            <c:choose>
              <c:when test="${not empty sharedNotes}">
                <div class="mt-4 space-y-3">
                  <c:forEach var="sharedNote" items="${sharedNotes}">
                    <article class="rounded-2xl border border-brand-100 bg-brand-50/50 p-4">
                      <div class="flex flex-wrap items-center justify-between gap-2">
                        <h3 class="font-bold text-slate-900"><c:out value="${sharedNote.noteDate}" /></h3>
                        <span class="text-xs text-slate-500">Từ <c:out value="${sharedNote.familyName}" /></span>
                      </div>
                      <p class="mt-2 whitespace-pre-line text-sm text-slate-700"><c:out value="${sharedNote.noteText}" /></p>
                    </article>
                  </c:forEach>
                </div>
              </c:when>
              <c:otherwise><p class="mt-3 text-sm text-slate-500">Chưa có ghi chú nào được người thân chia sẻ với bạn.</p></c:otherwise>
            </c:choose>
          </section>
        </c:if>

        <section class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-7 shadow-sm">
          <h2 class="text-lg font-bold text-slate-900">Nhật ký đã ghi</h2>
          <c:choose>
            <c:when test="${not empty logs}">
              <div class="mt-4 space-y-3">
                <c:forEach var="log" items="${logs}">
                  <article class="rounded-2xl border border-slate-200 p-4">
                    <div class="flex flex-wrap items-center justify-between gap-2">
                      <h3 class="font-bold text-slate-900"><c:out value="${log.logDate}" /></h3>
                      <p class="text-xs text-slate-500">Ghi bởi <c:out value="${log.loggedByName}" /> · cập nhật <c:out value="${log.updatedAt}" /></p>
                    </div>
                    <div class="mt-3 flex flex-wrap gap-2 text-xs">
                      <span class="rounded-full bg-blue-50 px-3 py-1 text-blue-800">Giấc ngủ: <c:choose><c:when test="${log.sleepQuality == 'GOOD'}">Tốt</c:when><c:when test="${log.sleepQuality == 'FAIR'}">Bình thường</c:when><c:otherwise>Không tốt</c:otherwise></c:choose></span>
                      <span class="rounded-full bg-amber-50 px-3 py-1 text-amber-800">Ăn uống: <c:choose><c:when test="${log.appetite == 'GOOD'}">Tốt</c:when><c:when test="${log.appetite == 'FAIR'}">Bình thường</c:when><c:otherwise>Kém</c:otherwise></c:choose></span>
                      <span class="rounded-full bg-emerald-50 px-3 py-1 text-emerald-800">Vận động: <c:choose><c:when test="${log.activityLevel == 'ACTIVE'}">Tích cực</c:when><c:when test="${log.activityLevel == 'LIGHT'}">Nhẹ nhàng</c:when><c:otherwise>Hạn chế</c:otherwise></c:choose></span>
                      <span class="rounded-full bg-violet-50 px-3 py-1 text-violet-800">Tâm trạng: <c:choose><c:when test="${log.mood == 'HAPPY'}">Vui vẻ</c:when><c:when test="${log.mood == 'CALM'}">Bình thường</c:when><c:when test="${log.mood == 'LOW'}">Buồn</c:when><c:otherwise>Lo lắng</c:otherwise></c:choose></span>
                    </div>
                    <c:if test="${not empty log.symptoms}"><p class="mt-3 text-sm text-slate-700"><strong>Triệu chứng:</strong> <c:out value="${log.symptoms}" /></p></c:if>
                    <c:if test="${not empty log.note}"><p class="mt-1 text-sm text-slate-700"><strong>Ghi chú:</strong> <c:out value="${log.note}" /></p></c:if>
                  </article>
                </c:forEach>
              </div>
            </c:when>
            <c:otherwise><p class="mt-3 text-sm text-slate-500">Chưa có nhật ký cho hồ sơ này.</p></c:otherwise>
          </c:choose>
        </section>
      </c:otherwise>
    </c:choose>
  </main>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
