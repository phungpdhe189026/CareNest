<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <style>
    .health-edit-panel { border-top: 5px solid #0d9488; }
    .health-form { display: grid; gap: 18px; }
    .health-form > div.grid, .health-form > label.block { padding: 18px; border: 1px solid #e2e8f0; border-radius: 18px; background: #f8fafc; }
    .health-form > section { padding: 20px; border: 1px solid #e2e8f0; border-radius: 18px; background: #fff; box-shadow: 0 2px 8px rgb(15 23 42 / 4%); }
    .health-form > section h3 { padding-left: 12px; border-left: 4px solid #0d9488; font-size: 1.05rem; }
    .health-form label { display: block; line-height: 1.5; }
    .health-form input:not([type="hidden"]), .health-form select, .health-form textarea { min-height: 44px; border-color: #cbd5e1; background-color: #fff; transition: border-color .15s, box-shadow .15s; }
    .health-form input:focus, .health-form select:focus, .health-form textarea:focus { border-color: #0d9488; outline: none; box-shadow: 0 0 0 3px rgb(13 148 136 / 14%); }
    .health-form textarea { min-height: 88px; }
    .health-form-actions { position: sticky; bottom: 0; z-index: 5; display: flex; justify-content: flex-end; gap: 10px; padding: 14px 0 2px; background: linear-gradient(180deg, rgb(255 255 255 / 0%), #fff 30%); }
  </style>
</head>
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
      <div class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-emerald-800">
        <c:choose><c:when test="${param.result == 'created'}">Đã thêm hồ sơ người phụ thuộc.</c:when>
          <c:when test="${param.result == 'updated'}">Đã cập nhật hồ sơ.</c:when><c:otherwise>Đã xóa hồ sơ.</c:otherwise></c:choose>
      </div>
    </c:if>
<<<<<<< Updated upstream
    <c:if test="${param.result == 'inUse'}"><div class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-amber-900">Không thể xóa hồ sơ đã có lịch hẹn hoặc cảnh báo SOS.</div></c:if>
    <c:if test="${param.result == 'invalid'}"><div class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-rose-800">Thông tin chưa hợp lệ. Hãy kiểm tra các trường bắt buộc, số điện thoại và tọa độ.</div></c:if>
    <c:if test="${param.result == 'notFound'}"><div class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-rose-800">Không tìm thấy hồ sơ người phụ thuộc.</div></c:if>
=======
    <c:if test="${param.result == 'inUse'}"><div data-auto-dismiss="5000" class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-amber-900">Không thể xóa hồ sơ đã có lịch hẹn hoặc cảnh báo SOS.</div></c:if>
    <c:if test="${param.result == 'invalid'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-rose-800">Thông tin chưa hợp lệ. Hãy kiểm tra các trường bắt buộc và số điện thoại.</div></c:if>
    <c:if test="${not empty sessionScope.dependentFormError}"><div data-auto-dismiss="7000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-rose-800"><c:out value="${sessionScope.dependentFormError}"/><c:remove var="dependentFormError" scope="session"/></div></c:if>
    <c:if test="${param.result == 'notFound'}"><div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-rose-800">Không tìm thấy hồ sơ người phụ thuộc.</div></c:if>
>>>>>>> Stashed changes

    <c:if test="${not empty recipientProfile}">
      <section class="health-edit-panel bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-4"><c:choose><c:when test="${recipientProfile.recipientId > 0}">Cập nhật hồ sơ</c:when><c:otherwise>Thêm người phụ thuộc</c:otherwise></c:choose></h2>
        <form id="dependentProfileForm" method="post" enctype="multipart/form-data" action="${pageContext.request.contextPath}/family/recipients" class="health-form">
          <input type="hidden" name="action" value="${recipientProfile.recipientId > 0 ? 'update' : 'create'}">
          <c:if test="${recipientProfile.recipientId > 0}"><input type="hidden" name="recipientId" value="${recipientProfile.recipientId}"></c:if>
          <section class="rounded-2xl border border-teal-200 bg-teal-50/60 p-4 space-y-3">
            <div><h3 class="font-bold text-slate-900">Quét hồ sơ từ PDF</h3><p class="text-sm text-slate-600">Chọn phiếu khám PDF rồi bấm Quét.</p></div>
            <div class="flex flex-wrap items-end gap-3">
              <label class="flex-1 min-w-[240px] text-sm font-semibold text-slate-700">Phiếu khám PDF
                <input id="dependentPdf" name="healthPdf" type="file" accept="application/pdf,.pdf" class="mt-1 w-full rounded-xl border border-slate-300 bg-white px-3 py-2.5 font-normal">
              </label>
              <button id="scanDependentPdf" type="button" class="px-4 py-2.5 rounded-xl bg-brand-600 text-white font-bold">Quét</button>
            </div>
            <p id="dependentScanStatus" class="text-sm text-slate-600" role="status" aria-live="polite"></p>
          </section>
          <input type="hidden" name="nearestHospitalName" value="<c:out value='${recipientProfile.nearestHospitalName}'/>">
          <input type="hidden" name="nearestHospitalPhone" value="<c:out value='${recipientProfile.nearestHospitalPhone}'/>">
          <input type="hidden" name="exam.identityIssuePlace" value="<c:out value='${recipientProfile.examination.identityIssuePlace}'/>">
          <input type="hidden" name="exam.requesterName" value="<c:out value='${recipientProfile.examination.requesterName}'/>">
          <input type="hidden" name="exam.vaccineBcg" value="<c:out value='${recipientProfile.examination.vaccineBcg}'/>">
          <input type="hidden" name="exam.vaccineDpt" value="<c:out value='${recipientProfile.examination.vaccineDpt}'/>">
          <input type="hidden" name="exam.vaccineMeasles" value="<c:out value='${recipientProfile.examination.vaccineMeasles}'/>">
          <input type="hidden" name="exam.vaccineJapaneseEncephalitis" value="<c:out value='${recipientProfile.examination.vaccineJapaneseEncephalitis}'/>">
          <input type="hidden" name="exam.vaccineHepatitisB" value="<c:out value='${recipientProfile.examination.vaccineHepatitisB}'/>">
          <input type="hidden" name="exam.vaccineOther" value="<c:out value='${recipientProfile.examination.vaccineOther}'/>">
          <input type="hidden" name="exam.pulse" value="<c:out value='${recipientProfile.examination.pulse}'/>">
          <input type="hidden" name="exam.physicalClassification" value="<c:out value='${recipientProfile.examination.physicalClassification}'/>">
          <input type="hidden" name="exam.cardiovascularExam" value="<c:out value='${recipientProfile.examination.cardiovascularExam}'/>">
          <input type="hidden" name="exam.respiratoryExam" value="<c:out value='${recipientProfile.examination.respiratoryExam}'/>">
          <input type="hidden" name="exam.digestiveExam" value="<c:out value='${recipientProfile.examination.digestiveExam}'/>">
          <input type="hidden" name="exam.renalUrinaryExam" value="<c:out value='${recipientProfile.examination.renalUrinaryExam}'/>">
          <input type="hidden" name="exam.neurologicalExam" value="<c:out value='${recipientProfile.examination.neurologicalExam}'/>">
          <input type="hidden" name="exam.mentalExam" value="<c:out value='${recipientProfile.examination.mentalExam}'/>">
          <input type="hidden" name="exam.otherClinicalExam" value="<c:out value='${recipientProfile.examination.otherClinicalExam}'/>">
          <input type="hidden" name="exam.visionExam" value="<c:out value='${recipientProfile.examination.visionExam}'/>">
          <input type="hidden" name="exam.eyeConditions" value="<c:out value='${recipientProfile.examination.eyeConditions}'/>">
          <input type="hidden" name="exam.entExam" value="<c:out value='${recipientProfile.examination.entExam}'/>">
          <input type="hidden" name="exam.entConditions" value="<c:out value='${recipientProfile.examination.entConditions}'/>">
          <input type="hidden" name="exam.dentalExam" value="<c:out value='${recipientProfile.examination.dentalExam}'/>">
          <input type="hidden" name="exam.dentalConditions" value="<c:out value='${recipientProfile.examination.dentalConditions}'/>">
          <input type="hidden" name="exam.laboratoryResults" value="<c:out value='${recipientProfile.examination.laboratoryResults}'/>">
          <input type="hidden" name="exam.overallConclusion" value="<c:out value='${recipientProfile.examination.overallConclusion}'/>">
          <input type="hidden" name="exam.healthAdvice" value="<c:out value='${recipientProfile.examination.healthAdvice}'/>">
          <input type="hidden" name="exam.examinerName" value="<c:out value='${recipientProfile.examination.examinerName}'/>">
          <div class="grid sm:grid-cols-2 gap-4">
            <label class="text-sm font-semibold text-slate-700">Họ và tên *
              <input name="fullName" maxlength="100" required value="<c:out value='${recipientProfile.fullName}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Nguyễn Văn A">
            </label>
            <label class="text-sm font-semibold text-slate-700">Ngày sinh
              <input type="date" name="dob" value="${recipientProfile.dob}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
            </label>
            <label class="text-sm font-semibold text-slate-700">Giới tính
              <select name="gender" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                <option value="">Chưa cung cấp</option>
                <option value="MALE" ${recipientProfile.gender == 'MALE' ? 'selected' : ''}>Nam</option>
                <option value="FEMALE" ${recipientProfile.gender == 'FEMALE' ? 'selected' : ''}>Nữ</option>
                <option value="OTHER" ${recipientProfile.gender == 'OTHER' ? 'selected' : ''}>Khác</option>
              </select>
            </label>
            <label class="text-sm font-semibold text-slate-700">Số điện thoại
              <input type="tel" name="homePhone" maxlength="11" pattern="0[0-9]{9,10}" title="Nhập số điện thoại gồm 10 hoặc 11 chữ số, bắt đầu bằng 0." value="<c:out value='${recipientProfile.homePhone}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="09xxxxxxxx">
            </label>
            <label class="text-sm font-semibold text-slate-700">Người liên hệ khẩn cấp
              <input name="exam.emergencyContactName" maxlength="100" value="<c:out value='${recipientProfile.examination.emergencyContactName}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
            </label>
            <label class="text-sm font-semibold text-slate-700">Số liên hệ khẩn cấp
              <input type="tel" name="exam.emergencyContactPhone" maxlength="11" pattern="0[0-9]{9,10}" title="Nhập số điện thoại gồm 10 hoặc 11 chữ số, bắt đầu bằng 0." value="<c:out value='${recipientProfile.examination.emergencyContactPhone}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
            </label>
          </div>
          <label class="block text-sm font-semibold text-slate-700">Địa chỉ hiện tại / địa chỉ chăm sóc *
            <input name="address" maxlength="255" required value="<c:out value='${recipientProfile.address}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Địa chỉ hiện tại">
          </label>
          <div class="grid sm:grid-cols-2 gap-4">
            <label class="text-sm font-semibold text-slate-700">Bệnh nền
              <textarea name="chronicConditions" maxlength="255" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Ví dụ: cao huyết áp"><c:out value="${recipientProfile.chronicConditions}" /></textarea>
            </label>
            <label class="text-sm font-semibold text-slate-700">Bệnh đang mắc / tiền sử bệnh
              <textarea name="exam.currentIllness" maxlength="4000" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Tình trạng bệnh hiện tại hoặc bệnh đã mắc"><c:out value="${recipientProfile.examination.currentIllness}" /></textarea>
            </label>
            <label class="text-sm font-semibold text-slate-700">Dị ứng
              <textarea name="allergies" maxlength="255" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Thuốc hoặc thực phẩm gây dị ứng"><c:out value="${recipientProfile.allergies}" /></textarea>
            </label>
          </div>
          <label class="block text-sm font-semibold text-slate-700">Ghi chú sức khỏe
            <textarea name="healthNotes" maxlength="4000" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Lưu ý khi chăm sóc, thuốc đang sử dụng..."><c:out value="${recipientProfile.healthNotes}" /></textarea>
          </label>
          <%-- Phần hành chính và tiền sử theo mẫu giấy khám sức khỏe. --%>
          <section class="border-t border-slate-200 pt-5 space-y-4">
            <h3 class="text-base font-bold text-slate-900">1. Thông tin cá nhân và tiền sử sức khỏe</h3>
            <div class="grid sm:grid-cols-2 gap-4">
                <label class="text-sm font-semibold text-slate-700">Số CCCD / giấy tờ tùy thân
                  <input name="exam.identityNumber" maxlength="30" value="<c:out value='${recipientProfile.examination.identityNumber}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Ngày cấp
                  <input type="date" name="exam.identityIssueDate" value="${recipientProfile.examination.identityIssueDate}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Nghề nghiệp
                  <input name="exam.occupation" maxlength="100" value="<c:out value='${recipientProfile.examination.occupation}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Ngày lập phiếu
                  <input type="date" name="exam.examinationDate" value="${recipientProfile.examination.examinationDate}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
            </div>
            <div class="grid sm:grid-cols-2 gap-4">
              <label class="text-sm font-semibold text-slate-700">Tiền sử bệnh gia đình
                <textarea name="exam.familyHistory" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${recipientProfile.examination.familyHistory}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Tiền sử bệnh bản thân / phẫu thuật
                <textarea name="exam.personalHistory" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${recipientProfile.examination.personalHistory}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Thuốc đang sử dụng
                <textarea name="exam.currentMedications" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${recipientProfile.examination.currentMedications}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Liều dùng
                <textarea name="exam.medicationDosage" rows="3" maxlength="500" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Liều lượng và cách dùng"><c:out value="${recipientProfile.examination.medicationDosage}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Thời điểm sử dụng thuốc
                <textarea name="exam.medicationTiming" rows="3" maxlength="255" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Ví dụ: trước bữa ăn 1 giờ, lúc 5 giờ"><c:out value="${recipientProfile.examination.medicationTiming}" /></textarea>
              </label>
            </div>
          </section>

          <section class="border-t border-slate-200 pt-5 space-y-4">
            <h3 class="text-base font-bold text-slate-900">2. Chỉ số sức khỏe</h3>
            <div class="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
              <label class="text-sm font-semibold text-slate-700">Chiều cao (cm)
                <input type="number" min="1" max="250" step="0.1" name="exam.heightCm" value="<c:out value='${recipientProfile.examination.heightCm}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
              <label class="text-sm font-semibold text-slate-700">Cân nặng (kg)
                <input type="number" min="1" max="400" step="0.1" name="exam.weightKg" value="<c:out value='${recipientProfile.examination.weightKg}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
              <label class="text-sm font-semibold text-slate-700">Huyết áp (mmHg)
                <input name="exam.bloodPressure" maxlength="7" pattern="[0-9]{2,3}/[0-9]{2,3}" title="Nhập theo dạng 120/80." value="<c:out value='${recipientProfile.examination.bloodPressure}'/>" placeholder="Ví dụ: 120/80" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
            </div>
          </section>

          <div class="health-form-actions">
            <a href="${pageContext.request.contextPath}/family/recipients" class="px-5 py-3 rounded-xl border border-slate-300 bg-white text-slate-700 font-semibold hover:bg-slate-50">Hủy</a>
            <button type="submit" class="px-5 py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold shadow-sm"><i class="fa-solid fa-floppy-disk mr-2"></i>Lưu hồ sơ</button>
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
                  <c:if test="${not empty r.chronicConditions}"><p class="text-sm text-slate-600">Bệnh nền: <c:out value="${r.chronicConditions}"/></p></c:if>
                </div>
                <div class="flex gap-2 shrink-0">
                  <c:if test="${not empty r.healthPdfFileName}"><a href="${pageContext.request.contextPath}/customer/health?action=downloadPdf&amp;id=${r.recipientId}" target="_blank" rel="noopener" class="px-3 py-2 rounded-lg bg-rose-50 text-rose-700 font-semibold text-sm"><i class="fa-solid fa-file-pdf mr-1"></i>Mở PDF</a></c:if>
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
<<<<<<< Updated upstream
=======
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
  <script>
    (() => {
      const form = document.getElementById('dependentProfileForm');
      const input = document.getElementById('dependentPdf');
      const button = document.getElementById('scanDependentPdf');
      const status = document.getElementById('dependentScanStatus');
      if (!form || !input || !button) return;
      let lastScannedFingerprint = null;
      button.addEventListener('click', async () => {
        const file = input.files && input.files[0];
        if (!file) { status.textContent = 'Vui lòng chọn tệp PDF.'; return; }
        if (file.size > 5 * 1024 * 1024 || (!file.type.includes('pdf') && !file.name.toLowerCase().endsWith('.pdf'))) {
          status.textContent = 'Tệp phải là PDF và không vượt quá 5 MB.'; return;
        }
        const digest = await crypto.subtle.digest('SHA-256', await file.arrayBuffer());
        const fingerprint = Array.from(new Uint8Array(digest), byte => byte.toString(16).padStart(2, '0')).join('');
        if (fingerprint === lastScannedFingerprint) { status.textContent = 'Phiếu PDF này vừa được quét rồi; không thể quét trùng lần nữa.'; return; }
        button.disabled = true;
        try {
          const data = new FormData(); data.append('file', file, file.name);
          const response = await fetch('${pageContext.request.contextPath}/customer/health/scan-pdf', {
            method: 'POST', credentials: 'same-origin', headers: { Accept: 'application/json' }, body: data
          });
          const result = await response.json();
          if (!response.ok) throw new Error(result.error || 'Không quét được PDF.');
          lastScannedFingerprint = fingerprint;
          const fields = result.fields || {};
          const assign = (name, value) => { const el = form.elements.namedItem(name); if (el && value) el.value = value; };
          ['fullName','dob','gender','homePhone','address','chronicConditions','allergies','healthNotes',
           'nearestHospitalName','nearestHospitalPhone','exam.identityNumber','exam.identityIssueDate',
           'exam.identityIssuePlace','exam.occupation','exam.emergencyContactName','exam.emergencyContactPhone',
           'exam.examinationDate','exam.familyHistory','exam.personalHistory','exam.currentIllness',
           'exam.currentMedications','exam.medicationDosage','exam.medicationTiming','exam.heightCm',
           'exam.weightKg','exam.pulse','exam.bloodPressure','exam.physicalClassification',
           'exam.cardiovascularExam','exam.respiratoryExam','exam.digestiveExam','exam.renalUrinaryExam',
           'exam.neurologicalExam','exam.mentalExam','exam.otherClinicalExam','exam.visionExam',
           'exam.eyeConditions','exam.entExam','exam.entConditions','exam.dentalExam','exam.dentalConditions',
           'exam.laboratoryResults','exam.overallConclusion','exam.healthAdvice','exam.examinerName',
           'exam.vaccineBcg','exam.vaccineDpt','exam.vaccineMeasles','exam.vaccineJapaneseEncephalitis',
           'exam.vaccineHepatitisB','exam.vaccineOther'].forEach(name => assign(name, fields[name]));
          status.textContent = Object.keys(fields).length ? 'Đã quét và điền các trường đọc được. Kiểm tra lại rồi lưu hồ sơ.' : 'Đã đọc PDF nhưng không tìm thấy trường phù hợp.';
        } catch (error) { status.textContent = error.message || 'Không quét được PDF.'; }
        finally { button.disabled = false; }
      });
      form.addEventListener('submit', event => {
        const file = input.files && input.files[0];
        if (file && (file.size > 5 * 1024 * 1024 || (!file.type.includes('pdf') && !file.name.toLowerCase().endsWith('.pdf')))) {
          event.preventDefault(); status.textContent = 'Tệp phải là PDF và không vượt quá 5 MB.'; input.focus();
        }
      });
    })();
  </script>
>>>>>>> Stashed changes
</body>
</html>
