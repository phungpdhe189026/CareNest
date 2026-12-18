<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- UC-05: nhận HealthProfileDTO từ HealthProfileController để hiện danh sách hoặc form. --%>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <style>
    .health-profile-card { border-left: 4px solid #0d9488; background: linear-gradient(135deg, #fff 0%, #f8fffe 100%); }
    .health-profile-overview { display: grid; grid-template-columns: repeat(auto-fit, minmax(230px, 1fr)); gap: 10px; }
    .health-profile-overview p { min-width: 0; padding: 12px 14px; border: 1px solid #e2e8f0; border-radius: 14px; background: #fff; line-height: 1.55; overflow-wrap: anywhere; }
    .health-profile-overview strong { display: block; margin-bottom: 3px; color: #64748b; font-size: .78rem; font-weight: 700; text-transform: uppercase; letter-spacing: .035em; }
    .health-details { border: 1px solid #dbeafe; border-radius: 16px; background: #f8fafc; overflow: hidden; }
    .health-details summary { padding: 14px 16px; cursor: pointer; font-weight: 700; color: #0f766e; }
    .health-details summary:hover { background: #f0fdfa; }
    .health-detail-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 8px; padding: 0 14px 14px; }
    .health-detail-grid p { padding: 10px 12px; border-radius: 10px; background: #fff; line-height: 1.55; overflow-wrap: anywhere; }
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
    @media (max-width: 640px) { .health-profile-overview { grid-template-columns: 1fr; } .health-detail-grid { grid-template-columns: 1fr; } }
  </style>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-start justify-between gap-4">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Hồ sơ sức khỏe</h1>
        <p class="text-sm text-slate-500 mt-1">Lưu thông tin sức khỏe và cơ sở y tế để điều dưỡng tham khảo khi chăm sóc.</p>
      </div>
    <%-- Chỉ hiển thị nút Thêm hồ sơ khi chưa có hồ sơ cá nhân (ELDERLY) hoặc cho FAMILY; nút Sửa hồ sơ nằm trên từng thẻ. --%>
    <c:if test="${empty profile and not (isElderly and not empty profiles)}">
        <a href="${pageContext.request.contextPath}/customer/health?action=new"
           class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold">
          <i class="fa-solid fa-plus"></i> Thêm hồ sơ
        </a>
      </c:if>
    </div>

    <c:if test="${param.saved == '1'}">
      <div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Hồ sơ sức khỏe đã được lưu.</div>
    </c:if>
    <c:if test="${param.medicationImport == 'synced'}">
      <div data-auto-dismiss="5000" class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Thuốc, liều dùng và giờ uống từ hồ sơ đã được đồng bộ sang Lịch nhắc uống thuốc.</div>
    </c:if>
    <c:if test="${param.medicationImport == 'noClockTime'}">
      <div class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">Đã lưu thuốc vào hồ sơ sức khỏe. Phiếu không có giờ đồng hồ cụ thể nên chưa tạo lời nhắc; hệ thống không tự đoán giờ uống.</div>
    </c:if>
    <c:if test="${param.medicationImport == 'missingDosage'}">
      <div class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">Đã lưu hồ sơ nhưng phiếu không có liều dùng nên chưa tạo lời nhắc thuốc.</div>
    </c:if>
    <c:if test="${param.medicationImport == 'medicationTooLong'}">
      <div class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">Đã lưu hồ sơ nhưng thông tin thuốc vượt giới hạn lưu của lịch nhắc.</div>
    </c:if>
    <c:if test="${param.medicationImport == 'recipientUnavailable'}">
      <div class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Hồ sơ đã lưu nhưng lịch nhắc không được tạo vì tài khoản hiện tại không quản lý được hồ sơ này. Hãy kiểm tra tài khoản và hồ sơ đang chọn.</div>
    </c:if>
    <c:if test="${param.medicationImport == 'failed'}">
      <div class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Hồ sơ đã lưu nhưng chưa đồng bộ được lịch thuốc. Hãy mở Lịch nhắc uống thuốc để kiểm tra.</div>
    </c:if>
    <c:if test="${param.error == 'alreadyExists'}">
      <div data-auto-dismiss="5000" class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">Tài khoản người cao tuổi đã có hồ sơ cá nhân. Hãy chọn Sửa hồ sơ để cập nhật.</div>
    </c:if>
    <c:if test="${param.error == 'notFound' or param.error == 'invalidData'}">
      <div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Không tìm thấy hồ sơ hoặc dữ liệu gửi lên không hợp lệ.</div>
    </c:if>
    <c:if test="${param.error == 'pdfTooLarge'}">
      <div data-auto-dismiss="5000" class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Tệp PDF vượt quá giới hạn tối đa 5 MB. Vui lòng chọn tệp nhỏ hơn.</div>
    </c:if>

    <c:if test="${not empty profile}">
      <section class="health-edit-panel bg-white rounded-3xl border border-slate-200 p-5 sm:p-7 shadow-sm">
        <div class="flex items-start justify-between gap-3 mb-5">
          <div>
            <h2 class="text-xl font-extrabold text-slate-900"><c:choose><c:when test="${editing}">Cập nhật hồ sơ</c:when><c:otherwise>Tạo hồ sơ sức khỏe</c:otherwise></c:choose></h2>
            <p class="text-sm text-slate-500 mt-1">Điền thông tin theo từng nhóm. Các trường có dấu * là bắt buộc.</p>
          </div>
          <a href="${pageContext.request.contextPath}/customer/health" class="text-sm font-semibold text-slate-500 hover:text-slate-800">Đóng</a>
        </div>
        <c:if test="${not empty formError}">
          <div data-auto-dismiss="5000" class="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700"><c:out value="${formError}" /></div>
        </c:if>
        <%-- Form gửi dữ liệu về Controller; Controller tạo HealthProfileDTO rồi gọi Service. --%>
        <form method="post" action="${pageContext.request.contextPath}/customer/health" class="health-form" enctype="multipart/form-data">

          <section class="border border-teal-200 bg-teal-50/60 rounded-2xl p-5 space-y-3">
            <div>
              <h3 class="text-base font-bold text-slate-900">Điền hồ sơ từ giấy khám PDF</h3>
              <p class="text-sm text-slate-600 mt-1">Chọn phiếu khám PDF (tối đa 5 MB) rồi bấm Quét.</p>
            </div>
            <div class="flex flex-wrap items-end gap-3">
              <label class="flex-1 min-w-[240px] text-sm font-semibold text-slate-700">Tệp giấy khám sức khỏe (PDF)
                <input id="healthPdfFile" name="healthPdf" type="file" accept="application/pdf,.pdf" class="mt-1 w-full rounded-xl border border-slate-300 bg-white px-3 py-2.5 font-normal">
              </label>
              <button id="scanHealthPdf" type="button" class="px-4 py-2.5 rounded-xl bg-brand-600 text-white font-bold hover:bg-brand-700">Quét</button>
            </div>
            <p id="healthPdfStatus" class="text-sm text-slate-600" role="status" aria-live="polite"></p>
            <details id="healthPdfTextPreview" class="hidden rounded-xl border border-slate-200 bg-white p-3">
              <summary class="cursor-pointer text-sm font-semibold text-slate-700">Xem nội dung máy quét nhận được</summary>
              <pre id="healthPdfText" class="mt-2 max-h-52 overflow-auto whitespace-pre-wrap text-xs text-slate-600"></pre>
            </details>
          </section>
          <c:if test="${editing}"><input type="hidden" name="recipientId" value="${profile.recipientId}"></c:if>
          <input type="hidden" name="nearestHospitalName" value="<c:out value='${profile.nearestHospitalName}'/>">
          <input type="hidden" name="nearestHospitalPhone" value="<c:out value='${profile.nearestHospitalPhone}'/>">
          <input type="hidden" name="exam.identityIssuePlace" value="<c:out value='${profile.examination.identityIssuePlace}'/>">
          <input type="hidden" name="exam.requesterName" value="<c:out value='${profile.examination.requesterName}'/>">
          <input type="hidden" name="exam.vaccineBcg" value="<c:out value='${profile.examination.vaccineBcg}'/>">
          <input type="hidden" name="exam.vaccineDpt" value="<c:out value='${profile.examination.vaccineDpt}'/>">
          <input type="hidden" name="exam.vaccineMeasles" value="<c:out value='${profile.examination.vaccineMeasles}'/>">
          <input type="hidden" name="exam.vaccineJapaneseEncephalitis" value="<c:out value='${profile.examination.vaccineJapaneseEncephalitis}'/>">
          <input type="hidden" name="exam.vaccineHepatitisB" value="<c:out value='${profile.examination.vaccineHepatitisB}'/>">
          <input type="hidden" name="exam.vaccineOther" value="<c:out value='${profile.examination.vaccineOther}'/>">
          <input type="hidden" name="exam.pulse" value="<c:out value='${profile.examination.pulse}'/>">
          <input type="hidden" name="exam.physicalClassification" value="<c:out value='${profile.examination.physicalClassification}'/>">
          <input type="hidden" name="exam.cardiovascularExam" value="<c:out value='${profile.examination.cardiovascularExam}'/>">
          <input type="hidden" name="exam.respiratoryExam" value="<c:out value='${profile.examination.respiratoryExam}'/>">
          <input type="hidden" name="exam.digestiveExam" value="<c:out value='${profile.examination.digestiveExam}'/>">
          <input type="hidden" name="exam.renalUrinaryExam" value="<c:out value='${profile.examination.renalUrinaryExam}'/>">
          <input type="hidden" name="exam.neurologicalExam" value="<c:out value='${profile.examination.neurologicalExam}'/>">
          <input type="hidden" name="exam.mentalExam" value="<c:out value='${profile.examination.mentalExam}'/>">
          <input type="hidden" name="exam.otherClinicalExam" value="<c:out value='${profile.examination.otherClinicalExam}'/>">
          <input type="hidden" name="exam.visionExam" value="<c:out value='${profile.examination.visionExam}'/>">
          <input type="hidden" name="exam.eyeConditions" value="<c:out value='${profile.examination.eyeConditions}'/>">
          <input type="hidden" name="exam.entExam" value="<c:out value='${profile.examination.entExam}'/>">
          <input type="hidden" name="exam.entConditions" value="<c:out value='${profile.examination.entConditions}'/>">
          <input type="hidden" name="exam.dentalExam" value="<c:out value='${profile.examination.dentalExam}'/>">
          <input type="hidden" name="exam.dentalConditions" value="<c:out value='${profile.examination.dentalConditions}'/>">
          <input type="hidden" name="exam.laboratoryResults" value="<c:out value='${profile.examination.laboratoryResults}'/>">
          <input type="hidden" name="exam.overallConclusion" value="<c:out value='${profile.examination.overallConclusion}'/>">
          <input type="hidden" name="exam.healthAdvice" value="<c:out value='${profile.examination.healthAdvice}'/>">
          <input type="hidden" name="exam.examinerName" value="<c:out value='${profile.examination.examinerName}'/>">
          <div class="grid sm:grid-cols-2 gap-4">
            <label class="text-sm font-semibold text-slate-700">Họ và tên *
              <input name="fullName" maxlength="100" required value="<c:out value='${profile.fullName}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Nguyễn Văn A">
            </label>
            <label class="text-sm font-semibold text-slate-700">Ngày sinh
              <input type="date" name="dob" value="${profile.dob}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
            </label>
            <label class="text-sm font-semibold text-slate-700">Giới tính
              <select name="gender" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                <option value="">Chưa cung cấp</option>
                <option value="MALE" ${profile.gender == 'MALE' ? 'selected' : ''}>Nam</option>
                <option value="FEMALE" ${profile.gender == 'FEMALE' ? 'selected' : ''}>Nữ</option>
                <option value="OTHER" ${profile.gender == 'OTHER' ? 'selected' : ''}>Khác</option>
              </select>
            </label>
            <label class="text-sm font-semibold text-slate-700">Số điện thoại
              <input type="tel" name="homePhone" maxlength="11" pattern="0[0-9]{9,10}" title="Nhập số điện thoại gồm 10 hoặc 11 chữ số, bắt đầu bằng 0." value="<c:out value='${profile.homePhone}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="09xxxxxxxx">
            </label>
            <label class="text-sm font-semibold text-slate-700">Người liên hệ khẩn cấp
              <input name="exam.emergencyContactName" maxlength="100" value="<c:out value='${profile.examination.emergencyContactName}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
            </label>
            <label class="text-sm font-semibold text-slate-700">Số liên hệ khẩn cấp
              <input type="tel" name="exam.emergencyContactPhone" maxlength="11" pattern="0[0-9]{9,10}" title="Nhập số điện thoại gồm 10 hoặc 11 chữ số, bắt đầu bằng 0." value="<c:out value='${profile.examination.emergencyContactPhone}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
            </label>
          </div>
          <label class="block text-sm font-semibold text-slate-700">Địa chỉ hiện tại / địa chỉ chăm sóc *
            <input name="address" maxlength="255" required value="<c:out value='${profile.address}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Địa chỉ hiện tại">
          </label>
          <div class="grid sm:grid-cols-2 gap-4">
            <label class="text-sm font-semibold text-slate-700">Bệnh nền
              <textarea name="chronicConditions" maxlength="255" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Ví dụ: cao huyết áp"><c:out value="${profile.chronicConditions}" /></textarea>
            </label>
            <label class="text-sm font-semibold text-slate-700">Bệnh đang mắc / tiền sử bệnh
              <textarea name="exam.currentIllness" maxlength="4000" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Tình trạng bệnh hiện tại hoặc bệnh đã mắc"><c:out value="${profile.examination.currentIllness}" /></textarea>
            </label>
            <label class="text-sm font-semibold text-slate-700">Dị ứng
              <textarea name="allergies" maxlength="255" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Thuốc hoặc thực phẩm gây dị ứng"><c:out value="${profile.allergies}" /></textarea>
            </label>
          </div>
          <label class="block text-sm font-semibold text-slate-700">Ghi chú sức khỏe
            <textarea name="healthNotes" maxlength="4000" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Lưu ý khi chăm sóc, thuốc đang sử dụng..."><c:out value="${profile.healthNotes}" /></textarea>
          </label>
          <%-- Phần hành chính và tiền sử theo mẫu giấy khám sức khỏe. --%>
          <section class="border-t border-slate-200 pt-5 space-y-4">
            <h3 class="text-base font-bold text-slate-900">1. Thông tin cá nhân và tiền sử sức khỏe</h3>
            <div class="grid sm:grid-cols-2 gap-4">
                <label class="text-sm font-semibold text-slate-700">Số CCCD / giấy tờ tùy thân
                  <input name="exam.identityNumber" maxlength="30" value="<c:out value='${profile.examination.identityNumber}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Ngày cấp
                  <input type="date" name="exam.identityIssueDate" value="${profile.examination.identityIssueDate}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Nghề nghiệp
                  <input name="exam.occupation" maxlength="100" value="<c:out value='${profile.examination.occupation}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Ngày lập phiếu
                  <input type="date" name="exam.examinationDate" value="${profile.examination.examinationDate}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
            </div>
            <div class="grid sm:grid-cols-2 gap-4">
              <label class="text-sm font-semibold text-slate-700">Tiền sử bệnh gia đình
                <textarea name="exam.familyHistory" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.familyHistory}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Tiền sử bệnh bản thân / phẫu thuật
                <textarea name="exam.personalHistory" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.personalHistory}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Thuốc đang sử dụng
                <textarea name="exam.currentMedications" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.currentMedications}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Liều dùng
                <textarea name="exam.medicationDosage" rows="3" maxlength="500" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Liều lượng và cách dùng"><c:out value="${profile.examination.medicationDosage}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Thời điểm sử dụng thuốc
                <textarea name="exam.medicationTiming" rows="3" maxlength="255" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Ví dụ: trước bữa ăn 1 giờ, lúc 5 giờ"><c:out value="${profile.examination.medicationTiming}" /></textarea>
              </label>
            </div>
          </section>

          <section class="border-t border-slate-200 pt-5 space-y-4">
            <h3 class="text-base font-bold text-slate-900">2. Chỉ số sức khỏe</h3>
            <div class="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
              <label class="text-sm font-semibold text-slate-700">Chiều cao (cm)
                <input type="number" min="1" max="250" step="0.1" name="exam.heightCm" value="<c:out value='${profile.examination.heightCm}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
              <label class="text-sm font-semibold text-slate-700">Cân nặng (kg)
                <input type="number" min="1" max="400" step="0.1" name="exam.weightKg" value="<c:out value='${profile.examination.weightKg}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
              <label class="text-sm font-semibold text-slate-700">Huyết áp (mmHg)
                <input name="exam.bloodPressure" maxlength="7" pattern="[0-9]{2,3}/[0-9]{2,3}" title="Nhập theo dạng 120/80." value="<c:out value='${profile.examination.bloodPressure}'/>" placeholder="Ví dụ: 120/80" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
            </div>
          </section>

          <div class="health-form-actions">
            <a href="${pageContext.request.contextPath}/customer/health" class="px-5 py-3 rounded-xl border border-slate-300 bg-white text-slate-700 font-semibold hover:bg-slate-50">Hủy</a>
            <button type="submit" class="px-5 py-3 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold shadow-sm"><i class="fa-solid fa-floppy-disk mr-2"></i>Lưu hồ sơ</button>
          </div>
        </form>
      </section>
    </c:if>

    <%-- Danh sách profiles được Controller nạp qua Service từ bảng CareRecipients. --%>
    <section class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-7 shadow-sm">
      <div class="flex items-center justify-between gap-3 mb-4">
        <div>
          <h2 class="text-lg font-bold text-slate-900">Danh sách hồ sơ</h2>
          <p class="text-sm text-slate-500 mt-1"><c:choose><c:when test="${isElderly}">Hồ sơ cá nhân của bạn.</c:when><c:otherwise>Hồ sơ người được bạn chăm sóc.</c:otherwise></c:choose></p>
        </div>
      </div>
      <c:choose>
        <c:when test="${empty profiles}">
          <div class="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-8 text-center text-slate-500">
            <i class="fa-solid fa-notes-medical text-3xl text-brand-600 mb-3"></i>
            <p class="font-semibold text-slate-700">Chưa có hồ sơ sức khỏe</p>
            <p class="text-sm mt-1">Thêm thông tin để người chăm sóc biết các lưu ý cần thiết.</p>
          </div>
        </c:when>
        <c:otherwise>
          <div class="grid grid-cols-1 gap-5">
            <c:forEach var="item" items="${profiles}">
              <article class="health-profile-card rounded-2xl border border-slate-200 p-5 sm:p-6 space-y-5 shadow-sm">
                <div class="flex flex-wrap items-center justify-between gap-4">
                  <div class="flex items-center gap-4">
                    <c:choose>
                      <c:when test="${not empty item.profilePhotoBase64}"><img src="data:${item.profilePhotoContentType};base64,${item.profilePhotoBase64}" alt="Ảnh hồ sơ <c:out value='${item.fullName}'/>" class="h-14 w-14 shrink-0 rounded-2xl border border-slate-200 object-cover"></c:when>
                      <c:otherwise><div class="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-teal-50 text-teal-700"><i class="fa-solid fa-user text-xl"></i></div></c:otherwise>
                    </c:choose>
                    <div>
                    <h3 class="text-xl font-extrabold text-slate-900"><c:out value="${item.fullName}" /></h3>
                    <p class="text-sm text-slate-500 mt-1">
                      <c:if test="${not empty item.dob}">Sinh ngày <c:out value="${item.dob}" /> · </c:if>
                      <c:choose><c:when test="${item.gender == 'MALE'}">Nam</c:when><c:when test="${item.gender == 'FEMALE'}">Nữ</c:when><c:when test="${item.gender == 'OTHER'}">Khác</c:when><c:otherwise>Chưa cập nhật</c:otherwise></c:choose>
                    </p>
                    </div>
                  </div>
                  <a href="${pageContext.request.contextPath}/customer/health?action=edit&amp;id=${item.recipientId}" class="shrink-0 inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 text-white hover:bg-brand-700 text-sm font-bold shadow-sm"><i class="fa-solid fa-pen"></i>Sửa hồ sơ</a>
                </div>
                <div class="health-profile-overview text-sm text-slate-700">
                  <p><strong>Địa chỉ</strong><c:out value="${not empty item.address ? item.address : 'Chưa cung cấp'}" /></p>
                  <c:if test="${not empty item.homePhone}"><p><strong>Điện thoại</strong><c:out value="${item.homePhone}" /></p></c:if>
                  <p><strong>Bệnh nền</strong><c:out value="${not empty item.chronicConditions ? item.chronicConditions : 'Chưa cung cấp'}" /></p>
                  <p><strong>Dị ứng</strong><c:out value="${not empty item.allergies ? item.allergies : 'Chưa cung cấp'}" /></p>
                  <c:if test="${not empty item.healthNotes}"><p><strong>Lưu ý sức khỏe</strong><c:out value="${item.healthNotes}" /></p></c:if>
                </div>
                <%-- Cho phép xem các thông tin khám chi tiết đã lưu mà không làm thẻ hồ sơ quá dài. --%>
                <c:if test="${not empty item.healthPdfFileName}"><a href="${pageContext.request.contextPath}/customer/health?action=downloadPdf&amp;id=${item.recipientId}" class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl border border-slate-300 text-slate-700 hover:bg-slate-50 text-sm font-bold"><i class="fa-solid fa-file-pdf text-rose-600"></i>Mở PDF</a></c:if>
                <details class="health-details">
                  <summary class="cursor-pointer text-sm font-semibold text-brand-700">Xem chi tiết khám sức khỏe</summary>
                  <div class="health-detail-grid text-sm text-slate-600">
                    <c:if test="${not isElderly}">
                      <c:if test="${not empty item.examination.identityNumber}"><p><strong>CCCD:</strong> <c:out value="${item.examination.identityNumber}" /></p></c:if>
                    <c:if test="${not empty item.examination.emergencyContactName or not empty item.examination.emergencyContactPhone}"><p><strong>Liên hệ khẩn cấp:</strong> <c:out value="${item.examination.emergencyContactName}" /> · <c:out value="${item.examination.emergencyContactPhone}" /></p></c:if>
                      <c:if test="${not empty item.examination.identityIssueDate or not empty item.examination.occupation}">
                        <p><strong>Thông tin giấy khám:</strong> Ngày cấp <c:out value="${item.examination.identityIssueDate}" /> · Nghề nghiệp <c:out value="${item.examination.occupation}" /></p>
                      </c:if>
                    </c:if>
                    <c:if test="${not empty item.examination.familyHistory}"><p><strong>Tiền sử gia đình:</strong> <c:out value="${item.examination.familyHistory}" /></p></c:if>
                    <c:if test="${not empty item.examination.personalHistory}"><p><strong>Tiền sử bản thân:</strong> <c:out value="${item.examination.personalHistory}" /></p></c:if>
                    <c:if test="${not empty item.examination.currentIllness}"><p><strong>Bệnh đang mắc / tiền sử bệnh:</strong> <c:out value="${item.examination.currentIllness}" /></p></c:if>
                    <c:if test="${not empty item.examination.currentMedications or not empty item.examination.medicationDosage or not empty item.examination.medicationTiming}">
                      <p><strong>Thuốc và cách dùng:</strong> <c:out value="${item.examination.currentMedications}" /> <c:if test="${not empty item.examination.medicationDosage}">· Liều dùng: <c:out value="${item.examination.medicationDosage}" /></c:if> <c:if test="${not empty item.examination.medicationTiming}">· Thời điểm: <c:out value="${item.examination.medicationTiming}" /></c:if></p>
                    </c:if>
                    <c:if test="${not empty item.examination.heightCm or not empty item.examination.weightKg or not empty item.examination.bloodPressure}">
                      <p><strong>Chỉ số sức khỏe:</strong> Cao <c:out value="${item.examination.heightCm}" /> cm · Nặng <c:out value="${item.examination.weightKg}" /> kg · Huyết áp <c:out value="${item.examination.bloodPressure}" /></p>
                    </c:if>
                    <c:if test="${not empty item.examination.examinationDate}"><p><strong>Ngày lập phiếu:</strong> <c:out value="${item.examination.examinationDate}" /></p></c:if>
                  </div>
                </details>
              </article>
            </c:forEach>
          </div>
        </c:otherwise>
      </c:choose>
    </section>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
  <c:if test="${not empty profile}">
    <%-- PDF.js and OCR run in the browser; the selected PDF is submitted with the form for database storage. --%>
    <script src="https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/tesseract.js@5/dist/tesseract.min.js"></script>
    <script>
      (() => {
        const fileInput = document.getElementById('healthPdfFile');
        const scanButton = document.getElementById('scanHealthPdf');
        const status = document.getElementById('healthPdfStatus');
        const preview = document.getElementById('healthPdfTextPreview');
        const previewText = document.getElementById('healthPdfText');
        const healthForm = scanButton.closest('form');
        const scanPdfUrl = '${pageContext.request.contextPath}/customer/health/scan-pdf';
        const MAX_PDF_BYTES = 5 * 1024 * 1024;
        const MAX_PDF_PAGES = 10;
        let lastScannedPdfFingerprint = null;

        async function pdfFingerprint(file) {
          const digest = await crypto.subtle.digest('SHA-256', await file.arrayBuffer());
          return Array.from(new Uint8Array(digest), byte => byte.toString(16).padStart(2, '0')).join('');
        }

        async function readPdfTextOnServer(file) {
          const formData = new FormData();
          formData.append('file', file, file.name);
          const recipientId = healthForm.querySelector('[name="recipientId"]');
          if (recipientId) formData.append('recipientId', recipientId.value);
          const response = await fetch(scanPdfUrl, {
            method: 'POST',
            credentials: 'same-origin',
            headers: { Accept: 'application/json' },
            body: formData
          });
          const result = await response.json();
          if (!response.ok) throw new Error(result.error || 'Không đọc được PDF (HTTP ' + response.status + ').');
          return { text: result.text || '', fields: result.fields || {} };
        }

        // Bỏ dấu để nhận diện nhãn tiếng Việt kể cả khi OCR nhầm dấu.
        const normalize = value => (value || '')
          .normalize('NFD')
          .replace(/[\u0300-\u036f]/g, '')
          .replace(/đ/g, 'd').replace(/Đ/g, 'D')
          .toLowerCase();

        // Chuẩn hóa văn bản đồng thời lưu vị trí tương ứng trong chuỗi gốc để xử lý nhiều nhãn trên một dòng.
        function normalizedWithOffsets(value) {
          let normalized = '';
          const endOffsets = [];
          for (let i = 0; i < value.length;) {
            const codePoint = value.codePointAt(i);
            const character = String.fromCodePoint(codePoint);
            const translated = normalize(character);
            for (const outputCharacter of translated) {
              normalized += outputCharacter;
              endOffsets.push(i + character.length);
            }
            i += character.length;
          }
          return { normalized, endOffsets };
        }

        // Lấy câu trả lời ngay sau đúng nhãn, cắt trước nhãn tiếp theo và bỏ dấu chấm dẫn.
        function valueAfterLabel(text, label) {
          const wanted = normalize(label);
          const stopLabels = [
            'giới tính', 'số cccd', 'ngày cấp', 'địa chỉ hiện tại', 'nghề nghiệp', 'số điện thoại',
            'người liên hệ khẩn cấp', 'sđt', 'chiều cao', 'cân nặng', 'huyết áp',
            'bệnh đang mắc / tiền sử bệnh', 'bệnh nền', 'tiền sử phẫu thuật / nằm viện', 'dị ứng',
            'thuốc đang sử dụng', 'liều dùng', 'sử dụng vào lúc', 'tiền sử bệnh gia đình', 'ghi chú / kết quả khám gần đây'
          ].map(normalize).filter(stop => stop !== wanted);
          for (const line of text.split(/\r?\n/)) {
            const { normalized, endOffsets } = normalizedWithOffsets(line);
            const labelIndex = normalized.indexOf(wanted);
            if (labelIndex < 0) continue;
            let originalEnd = endOffsets[labelIndex + wanted.length - 1];
            let tail = line.slice(originalEnd);
            const colon = tail.search(/[:：]/);
            if (colon >= 0 && colon < 100) {
              originalEnd += colon + 1;
              tail = line.slice(originalEnd);
            }
            const normalizedTail = normalize(tail);
            const stopIndex = stopLabels
              .map(stop => normalizedTail.indexOf(stop))
              .filter(index => index >= 0)
              .reduce((earliest, index) => Math.min(earliest, index), Number.POSITIVE_INFINITY);
            if (Number.isFinite(stopIndex)) {
              const originalTail = normalizedWithOffsets(tail).endOffsets;
              tail = tail.slice(0, stopIndex === 0 ? 0 : originalTail[stopIndex - 1]);
            }
            let value = tail;
            value = value
              .replace(/^[\s:：.·…_•|]+/, '')
              .replace(/[.·…_•|]{2,}/g, ' ')
              .trim();
            if (value.length >= 2 && !/^\d+$/.test(value)) return value;
            if (/^\d{6,}$/.test(value)) return value;
          }
          return '';
        }

        // Chuyển ngày dạng dd/mm/yyyy, dd-mm-yyyy hoặc yyyy-mm-dd sang input type=date.
        function toIsoDate(value) {
          const iso = value.match(/\b(\d{4})[-/.](\d{1,2})[-/.](\d{1,2})\b/);
          if (iso) return iso[1] + '-' + iso[2].padStart(2, '0') + '-' + iso[3].padStart(2, '0');
          const local = value.match(/\b(\d{1,2})[-/.](\d{1,2})[-/.](\d{4})\b/);
          if (local) return local[3] + '-' + local[2].padStart(2, '0') + '-' + local[1].padStart(2, '0');
          return '';
        }

        // Chỉ ghi đè input khi OCR đọc được câu trả lời; giữ nguyên trường OCR không nhận ra.
        function setRecognized(name, value, found) {
          if (!value) return;
          const inputs = document.querySelectorAll('[name="' + name + '"]');
          if (!inputs.length) return;
          inputs.forEach(input => {
            input.value = value;
            input.dispatchEvent(new Event('input', { bubbles: true }));
            input.dispatchEvent(new Event('change', { bubbles: true }));
          });
          if (!found.includes(name)) found.push(name);
        }

        // Ghép các mảnh text PDF cùng hàng; giữ thứ tự trái sang phải để các nhãn và giá trị liền nhau.
        function linesFromPdfTextItems(items) {
          const lines = [];
          for (const item of items) {
            if (!item.str || !item.str.trim()) continue;
            const y = item.transform ? item.transform[5] : 0;
            let line = lines.find(candidate => Math.abs(candidate.y - y) < 2.5);
            if (!line) {
              line = { y, pieces: [] };
              lines.push(line);
            }
            line.pieces.push({ x: item.transform ? item.transform[4] : 0, text: item.str });
          }
          return lines
            .sort((a, b) => b.y - a.y)
            .map(line => line.pieces.sort((a, b) => a.x - b.x).map(piece => piece.text).join(' '))
            .join('\n');
        }

        // Chuyển nội dung phiếu của Trường và các phiếu có nhãn tương tự sang DTO form.
        function fillFromRecognizedText(text) {
          const found = [];
          setRecognized('fullName', valueAfterLabel(text, 'họ và tên'), found);

          const dobText = valueAfterLabel(text, 'ngày sinh')
            || valueAfterLabel(text, 'ngày tháng năm sinh')
            || valueAfterLabel(text, 'sinh ngày tháng năm');
          const normalizedFormText = normalize(text).replace(/\s+/g, ' ');
          const formDob = normalizedFormText.match(/sinh ngay[^\d]{0,30}(\d{1,2})[^\d]{0,15}thang[^\d]{0,15}(\d{1,2})[^\d]{0,15}nam[^\d]{0,15}(\d{4})/);
          const dob = formDob
            ? formDob[3] + '-' + formDob[2].padStart(2, '0') + '-' + formDob[1].padStart(2, '0')
            : toIsoDate(dobText);
          setRecognized('dob', dob, found);

          const gender = normalize(valueAfterLabel(text, 'giới tính'));
          if (/^nu\b/.test(gender)) setRecognized('gender', 'FEMALE', found);
          else if (/^nam\b/.test(gender)) setRecognized('gender', 'MALE', found);

          const identity = valueAfterLabel(text, 'số cccd/hộ chiếu/mã định danh')
            || valueAfterLabel(text, 'số cccd');
          setRecognized('exam.identityNumber', identity, found);
          setRecognized('exam.identityIssueDate', toIsoDate(valueAfterLabel(text, 'ngày cấp')), found);
          setRecognized('exam.occupation', valueAfterLabel(text, 'nghề nghiệp'), found);
          setRecognized('homePhone', valueAfterLabel(text, 'số điện thoại'), found);
          setRecognized('exam.emergencyContactName', valueAfterLabel(text, 'người liên hệ khẩn cấp'), found);
          setRecognized('exam.emergencyContactPhone', valueAfterLabel(text, 'sđt'), found);

          // Các chỉ số thường nằm cùng dòng trên phần khám thể lực của mẫu PDF.
          const flatText = normalize(text).replace(/\s+/g, ' ');
          const height = flatText.match(/chieu cao\s*[:.\s]*(\d{2,3}(?:[.,]\d)?)[.\s·…]*cm/);
          const weight = flatText.match(/can nang\s*[:.\s]*(\d{2,3}(?:[.,]\d)?)[.\s·…]*kg/);
          const bloodPressure = flatText.match(/huyet ap\s*[:.\s]*(\d{2,3})[.\s·…]*\/[.\s·…]*(\d{2,3})/);
          if (height) setRecognized('exam.heightCm', height[1].replace(',', '.'), found);
          if (weight) setRecognized('exam.weightKg', weight[1].replace(',', '.'), found);
          if (bloodPressure) setRecognized('exam.bloodPressure', bloodPressure[1] + '/' + bloodPressure[2], found);

          const address = valueAfterLabel(text, 'địa chỉ hiện tại')
            || valueAfterLabel(text, 'nơi ở hiện tại')
            || valueAfterLabel(text, 'chỗ ở hiện tại');
          if (address && !/tinhthanh|phuongxa|sonhathonxom/i.test(normalize(address))) {
            setRecognized('address', address, found);
          }

          const illness = valueAfterLabel(text, 'bệnh đang mắc / tiền sử bệnh')
            || valueAfterLabel(text, 'bệnh đang điều trị');
          const chronic = valueAfterLabel(text, 'bệnh nền') || illness;
          setRecognized('exam.currentIllness', illness, found);
          setRecognized('chronicConditions', chronic, found);
          setRecognized('allergies', valueAfterLabel(text, 'dị ứng'), found);
          const medications = valueAfterLabel(text, 'thuốc kê đơn')
            || valueAfterLabel(text, 'thuốc đang sử dụng');
          setRecognized('exam.currentMedications', medications, found);
          setRecognized('exam.medicationDosage', valueAfterLabel(text, 'liều dùng'), found);
          setRecognized('exam.medicationTiming', valueAfterLabel(text, 'sử dụng vào lúc'), found);
          setRecognized('exam.personalHistory', valueAfterLabel(text, 'tiền sử phẫu thuật / nằm viện'), found);
          setRecognized('exam.familyHistory', valueAfterLabel(text, 'tiền sử bệnh gia đình'), found);
          setRecognized('healthNotes', valueAfterLabel(text, 'ghi chú / kết quả khám gần đây'), found);
          const examDateLine = text.split(/\r?\n/).map(normalize)
            .find(line => line.includes('ngay') && line.includes('thang') && line.includes('nam')) || '';
          const examDate = examDateLine.match(/ngay\s*[^\d]{0,40}(\d{1,2})[^\d]{0,30}thang\s*[^\d]{0,30}(\d{1,2})[^\d]{0,30}nam\s*[^\d]{0,30}(\d{4})/);
          if (examDate) {
            setRecognized('exam.examinationDate', examDate[3] + '-' + examDate[2].padStart(2, '0') + '-' + examDate[1].padStart(2, '0'), found);
          }
          return found;
        }

        function finishScan(fullText, mappedFields = null) {
          previewText.textContent = fullText.trim() || 'Không đọc được chữ trong PDF.';
          preview.classList.remove('hidden');
          const fields = mappedFields && Object.keys(mappedFields).length
            ? fillFromFieldMap(mappedFields)
            : fillFromRecognizedText(fullText);
          if (!fullText.trim()) {
            status.textContent = 'Không đọc được chữ trong PDF. Hãy chọn tệp khác hoặc kiểm tra nội dung của tệp.';
            return;
          }
          if (!fields.length) {
            status.textContent = 'Đã đọc được PDF nhưng chưa khớp trường nào trong biểu mẫu. Nội dung đọc được hiển thị bên dưới.';
            return;
          }
          status.textContent = 'Đã điền ' + fields.length + ' trường vào biểu mẫu bên dưới. Hãy kiểm tra rồi bấm Lưu hồ sơ.';
          document.querySelector('[name="fullName"]').scrollIntoView({ behavior: 'smooth', block: 'center' });
        }

        function fillFromFieldMap(fieldMap) {
          const found = [];
          Object.entries(fieldMap).forEach(([name, value]) => setRecognized(name, String(value), found));
          return found;
        }

        // Bỏ qua trang trắng để không chạy OCR vô ích trên các trang chừa trống của PDF.
        function canvasHasVisibleInk(canvas) {
          const pixels = canvas.getContext('2d', { willReadFrequently: true })
            .getImageData(0, 0, canvas.width, canvas.height).data;
          // Sample more densely: a sparse sample can miss the thin printed lines and text
          // on scanned medical forms, making a non-empty page look blank to the OCR flow.
          for (let index = 0; index < pixels.length; index += 16) {
            if (pixels[index + 3] > 0 && pixels[index] < 235
                && pixels[index + 1] < 235 && pixels[index + 2] < 235) return true;
          }
          return false;
        }

        // Scanned forms often have faint gray printing. Increase contrast on a copy
        // so OCR can distinguish the small labels and handwritten entries.
        function prepareOcrCanvas(source) {
          const output = document.createElement('canvas');
          output.width = source.width;
          output.height = source.height;
          const context = output.getContext('2d', { willReadFrequently: true });
          context.drawImage(source, 0, 0);
          const image = context.getImageData(0, 0, output.width, output.height);
          for (let i = 0; i < image.data.length; i += 4) {
            const gray = Math.round(image.data[i] * 0.299 + image.data[i + 1] * 0.587 + image.data[i + 2] * 0.114);
            const contrast = Math.max(0, Math.min(255, Math.round((gray - 170) * 1.55 + 170)));
            image.data[i] = contrast;
            image.data[i + 1] = contrast;
            image.data[i + 2] = contrast;
          }
          context.putImageData(image, 0, 0);
          return output;
        }

        function validatePdfSize(file) {
          if (!file) return true;
          if (file.size > MAX_PDF_BYTES) {
            status.textContent = 'PDF vượt quá 5 MB. Vui lòng chọn tệp nhỏ hơn.';
            status.classList.add('text-rose-600');
            return false;
          }
          status.classList.remove('text-rose-600');
          return true;
        }

        fileInput.addEventListener('change', () => {
          const file = fileInput.files && fileInput.files[0];
          if (file && !validatePdfSize(file)) {
            fileInput.value = '';
          } else if (file) {
            status.textContent = '';
          }
        });

        if (healthForm) {
          healthForm.addEventListener('submit', event => {
            const file = fileInput.files && fileInput.files[0];
            if (!validatePdfSize(file)) {
              event.preventDefault();
              fileInput.focus();
            }
          });
        }

        scanButton.addEventListener('click', async () => {
          const file = fileInput.files && fileInput.files[0];
          if (!file) {
            status.textContent = 'Vui lòng chọn một tệp PDF trước.';
            return;
          }
          if (!validatePdfSize(file)) {
            return;
          }
          const fingerprint = await pdfFingerprint(file);
          if (fingerprint === lastScannedPdfFingerprint) {
            status.textContent = 'Phiếu PDF này vừa được quét rồi; không thể quét trùng lần nữa.';
            return;
          }
          scanButton.disabled = true;
          scanButton.textContent = 'Đang quét…';
          preview.classList.add('hidden');
          try {
            status.textContent = 'Đang đọc nội dung PDF…';
            const extraction = await readPdfTextOnServer(file);
            lastScannedPdfFingerprint = fingerprint;
            let fullText = extraction.text;
            if (fullText.replace(/\s/g, '').length >= 20) {
              finishScan(fullText, extraction.fields);
              return;
            }
            if (!window.pdfjsLib) {
              throw new Error('Không đọc được lớp chữ trong PDF và thư viện OCR chưa tải được.');
            }
            // PDF.js đọc trực tiếp lớp chữ khi PDF có text; chỉ dùng OCR cho PDF dạng ảnh.
            pdfjsLib.GlobalWorkerOptions.workerSrc =
              'https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js';
            const pdf = await pdfjsLib.getDocument({ data: new Uint8Array(await file.arrayBuffer()) }).promise;
            if (pdf.numPages > MAX_PDF_PAGES) {
              throw new Error('PDF có ' + pdf.numPages + ' trang; hệ thống chỉ quét tối đa ' + MAX_PDF_PAGES + ' trang.');
            }

            let pageNumber = 0;
            let worker = null;
            try {
              for (pageNumber = 1; pageNumber <= pdf.numPages; pageNumber++) {
                status.textContent = 'Đang đọc trang ' + pageNumber + '/' + pdf.numPages + '…';
                const page = await pdf.getPage(pageNumber);
                const textContent = await page.getTextContent();
                const embeddedText = linesFromPdfTextItems(textContent.items);
                if (embeddedText.replace(/\s/g, '').length >= 20) {
                  fullText += '\n' + embeddedText;
                  continue;
                }
                if (!window.Tesseract) {
                  throw new Error('PDF này là ảnh quét nhưng thư viện OCR chưa tải được. Kiểm tra Internet rồi thử lại.');
                }
                if (!worker) {
                  worker = await Tesseract.createWorker('vie+eng', 1, {
                    logger: message => {
                      if (message.status === 'recognizing text' && Number.isFinite(message.progress)) {
                        const percent = Math.round(((pageNumber - 1 + message.progress) / pdf.numPages) * 100);
                        status.textContent = 'Đang nhận dạng trang ' + pageNumber + '/' + pdf.numPages + ' (' + percent + '%)…';
                      }
                    }
                  });
                }
                // Higher resolution matters for the small text on standard health forms.
                const viewport = page.getViewport({ scale: 2.5 });
                const canvas = document.createElement('canvas');
                canvas.width = Math.ceil(viewport.width);
                canvas.height = Math.ceil(viewport.height);
                const context = canvas.getContext('2d', { willReadFrequently: true });
                context.fillStyle = '#ffffff';
                context.fillRect(0, 0, canvas.width, canvas.height);
                await page.render({ canvasContext: context, viewport }).promise;
                if (!canvasHasVisibleInk(canvas)) {
                  canvas.width = 0;
                  canvas.height = 0;
                  continue;
                }
                const ocrCanvas = prepareOcrCanvas(canvas);
                let result = await worker.recognize(ocrCanvas);
                let recognizedText = (result.data.text || '').trim();
                // Some browser-trained Vietnamese models return no text for faint scans.
                // Retry that page with English recognition; the form labels are still
                // sufficiently similar for the field mapper to use what it can read.
                if (recognizedText.length < 8) {
                  await worker.reinitialize('eng', 1);
                  result = await worker.recognize(ocrCanvas);
                  recognizedText = (result.data.text || '').trim();
                  await worker.reinitialize('vie+eng', 1);
                }
                fullText += '\n' + recognizedText;
                ocrCanvas.width = 0;
                ocrCanvas.height = 0;
                canvas.width = 0;
                canvas.height = 0;
              }
            } finally {
              if (worker) await worker.terminate();
            }

            finishScan(fullText);
          } catch (error) {
            status.textContent = error.message || 'Không thể quét PDF. Hãy thử tệp PDF khác.';
          } finally {
            scanButton.disabled = false;
            scanButton.textContent = 'Quét';
          }
        });
      })();
    </script>
  </c:if>
</body>
</html>
