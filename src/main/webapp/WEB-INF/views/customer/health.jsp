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
    <%-- Người nhà thêm hồ sơ phụ thuộc; người cao tuổi cập nhật hồ sơ cá nhân đã có. --%>
    <c:if test="${empty profile}">
        <c:choose>
          <c:when test="${isElderly and not empty profiles}">
            <a href="${pageContext.request.contextPath}/customer/health?action=edit&amp;id=${profiles[0].recipientId}"
               class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold">
              <i class="fa-solid fa-pen"></i> Cập nhật hồ sơ
            </a>
          </c:when>
          <c:otherwise>
            <a href="${pageContext.request.contextPath}/customer/health?action=new"
               class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold">
              <i class="fa-solid fa-plus"></i> Thêm hồ sơ
            </a>
          </c:otherwise>
        </c:choose>
      </c:if>
    </div>

    <c:if test="${param.saved == '1'}">
      <div class="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">Hồ sơ sức khỏe đã được lưu.</div>
    </c:if>
    <c:if test="${param.error == 'alreadyExists'}">
      <div class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">Tài khoản người cao tuổi đã có hồ sơ cá nhân. Hãy chọn Sửa hồ sơ để cập nhật.</div>
    </c:if>
    <c:if test="${param.error == 'notFound' or param.error == 'invalidData'}">
      <div class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">Không tìm thấy hồ sơ hoặc dữ liệu gửi lên không hợp lệ.</div>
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
          <div class="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700"><c:out value="${formError}" /></div>
        </c:if>
        <%-- Form gửi dữ liệu về Controller; Controller tạo HealthProfileDTO rồi gọi Service. --%>
        <form method="post" action="${pageContext.request.contextPath}/customer/health" class="health-form">
          <c:if test="${editing}"><input type="hidden" name="recipientId" value="${profile.recipientId}"></c:if>
          <input type="hidden" name="lat" value="${profile.lat}">
          <input type="hidden" name="lng" value="${profile.lng}">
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
              <input type="tel" name="homePhone" maxlength="20" value="<c:out value='${profile.homePhone}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="09xxxxxxxx">
            </label>
          </div>
          <label class="block text-sm font-semibold text-slate-700">Địa chỉ chăm sóc *
            <input name="address" maxlength="255" required value="<c:out value='${profile.address}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Địa chỉ hiện tại">
          </label>
          <div class="grid sm:grid-cols-2 gap-4">
            <label class="text-sm font-semibold text-slate-700">Bệnh nền / tiền sử bệnh
              <textarea name="chronicConditions" maxlength="255" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Ví dụ: cao huyết áp"><c:out value="${profile.chronicConditions}" /></textarea>
            </label>
            <label class="text-sm font-semibold text-slate-700">Dị ứng
              <textarea name="allergies" maxlength="255" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Thuốc hoặc thực phẩm gây dị ứng"><c:out value="${profile.allergies}" /></textarea>
            </label>
          </div>
          <label class="block text-sm font-semibold text-slate-700">Ghi chú sức khỏe
            <textarea name="healthNotes" maxlength="4000" rows="3" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Lưu ý khi chăm sóc, thuốc đang sử dụng..."><c:out value="${profile.healthNotes}" /></textarea>
          </label>
          <div class="grid sm:grid-cols-2 gap-4">
            <label class="text-sm font-semibold text-slate-700">Cơ sở y tế gần nhất
              <input name="nearestHospitalName" maxlength="150" value="<c:out value='${profile.nearestHospitalName}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Tên bệnh viện / phòng khám">
            </label>
            <label class="text-sm font-semibold text-slate-700">Số điện thoại cơ sở y tế
              <input type="tel" name="nearestHospitalPhone" maxlength="20" value="<c:out value='${profile.nearestHospitalPhone}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal" placeholder="Số liên hệ">
            </label>
          </div>

          <%-- Phần hành chính và tiền sử theo mẫu giấy khám sức khỏe. --%>
          <section class="border-t border-slate-200 pt-5 space-y-4">
            <h3 class="text-base font-bold text-slate-900"><c:choose><c:when test="${isElderly}">1. Tiền sử sức khỏe</c:when><c:otherwise>1. Thông tin hành chính &amp; tiền sử</c:otherwise></c:choose></h3>
            <c:if test="${not isElderly}">
              <div class="grid sm:grid-cols-2 gap-4">
                <label class="text-sm font-semibold text-slate-700">Số CCCD / giấy tờ tùy thân
                  <input name="exam.identityNumber" maxlength="30" value="<c:out value='${profile.examination.identityNumber}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Ngày cấp
                  <input type="date" name="exam.identityIssueDate" value="${profile.examination.identityIssueDate}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Nơi cấp
                  <input name="exam.identityIssuePlace" maxlength="150" value="<c:out value='${profile.examination.identityIssuePlace}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
                <label class="text-sm font-semibold text-slate-700">Nghề nghiệp
                  <input name="exam.occupation" maxlength="100" value="<c:out value='${profile.examination.occupation}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
                </label>
              </div>
            </c:if>
            <div class="grid sm:grid-cols-2 gap-4">
              <label class="text-sm font-semibold text-slate-700">Tiền sử bệnh gia đình
                <textarea name="exam.familyHistory" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.familyHistory}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Tiền sử bệnh bản thân / phẫu thuật
                <textarea name="exam.personalHistory" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.personalHistory}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Bệnh đang điều trị
                <textarea name="exam.currentIllness" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.currentIllness}" /></textarea>
              </label>
              <label class="text-sm font-semibold text-slate-700">Thuốc đang sử dụng
                <textarea name="exam.currentMedications" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.currentMedications}" /></textarea>
              </label>
            </div>
          </section>

          <%-- Tình trạng tiêm chủng được lưu riêng theo từng loại vắc-xin. --%>
          <section class="border-t border-slate-200 pt-5 space-y-3">
            <h3 class="text-base font-bold text-slate-900">2. Tiêm chủng</h3>
            <div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-3">
              <c:set var="vaccineStatuses" value="Có,Không,Không nhớ rõ" />
              <label class="text-sm text-slate-700">BCG
                <select name="exam.vaccineBcg" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5"><option value="">Chưa ghi nhận</option><option ${profile.examination.vaccineBcg == 'Có' ? 'selected' : ''}>Có</option><option ${profile.examination.vaccineBcg == 'Không' ? 'selected' : ''}>Không</option><option ${profile.examination.vaccineBcg == 'Không nhớ rõ' ? 'selected' : ''}>Không nhớ rõ</option></select>
              </label>
              <label class="text-sm text-slate-700">Bạch hầu, ho gà, uốn ván
                <select name="exam.vaccineDpt" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5"><option value="">Chưa ghi nhận</option><option ${profile.examination.vaccineDpt == 'Có' ? 'selected' : ''}>Có</option><option ${profile.examination.vaccineDpt == 'Không' ? 'selected' : ''}>Không</option><option ${profile.examination.vaccineDpt == 'Không nhớ rõ' ? 'selected' : ''}>Không nhớ rõ</option></select>
              </label>
              <label class="text-sm text-slate-700">Sởi
                <select name="exam.vaccineMeasles" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5"><option value="">Chưa ghi nhận</option><option ${profile.examination.vaccineMeasles == 'Có' ? 'selected' : ''}>Có</option><option ${profile.examination.vaccineMeasles == 'Không' ? 'selected' : ''}>Không</option><option ${profile.examination.vaccineMeasles == 'Không nhớ rõ' ? 'selected' : ''}>Không nhớ rõ</option></select>
              </label>
              <label class="text-sm text-slate-700">Viêm não Nhật Bản
                <select name="exam.vaccineJapaneseEncephalitis" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5"><option value="">Chưa ghi nhận</option><option ${profile.examination.vaccineJapaneseEncephalitis == 'Có' ? 'selected' : ''}>Có</option><option ${profile.examination.vaccineJapaneseEncephalitis == 'Không' ? 'selected' : ''}>Không</option><option ${profile.examination.vaccineJapaneseEncephalitis == 'Không nhớ rõ' ? 'selected' : ''}>Không nhớ rõ</option></select>
              </label>
              <label class="text-sm text-slate-700">Viêm gan B
                <select name="exam.vaccineHepatitisB" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5"><option value="">Chưa ghi nhận</option><option ${profile.examination.vaccineHepatitisB == 'Có' ? 'selected' : ''}>Có</option><option ${profile.examination.vaccineHepatitisB == 'Không' ? 'selected' : ''}>Không</option><option ${profile.examination.vaccineHepatitisB == 'Không nhớ rõ' ? 'selected' : ''}>Không nhớ rõ</option></select>
              </label>
              <label class="text-sm text-slate-700">Vắc-xin khác
                <input name="exam.vaccineOther" maxlength="100" value="<c:out value='${profile.examination.vaccineOther}'/>" placeholder="Tên vắc-xin / tình trạng" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5">
              </label>
            </div>
          </section>

          <%-- Thể lực và khám lâm sàng theo nhóm cơ quan trên mẫu. --%>
          <section class="border-t border-slate-200 pt-5 space-y-4">
            <h3 class="text-base font-bold text-slate-900">3. Khám thể lực & lâm sàng</h3>
            <div class="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
              <label class="text-sm font-semibold text-slate-700">Chiều cao (cm)
                <input type="number" min="1" max="250" step="0.1" name="exam.heightCm" value="<c:out value='${profile.examination.heightCm}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
              <label class="text-sm font-semibold text-slate-700">Cân nặng (kg)
                <input type="number" min="1" max="400" step="0.1" name="exam.weightKg" value="<c:out value='${profile.examination.weightKg}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
              <label class="text-sm font-semibold text-slate-700">Mạch (lần/phút)
                <input type="number" min="1" max="300" name="exam.pulse" value="<c:out value='${profile.examination.pulse}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
              <label class="text-sm font-semibold text-slate-700">Huyết áp (mmHg)
                <input name="exam.bloodPressure" maxlength="30" value="<c:out value='${profile.examination.bloodPressure}'/>" placeholder="Ví dụ: 120/80" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
              </label>
            </div>
            <label class="block text-sm font-semibold text-slate-700">Phân loại thể lực
              <input name="exam.physicalClassification" maxlength="4000" value="<c:out value='${profile.examination.physicalClassification}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal">
            </label>
            <div class="grid sm:grid-cols-2 gap-4">
              <label class="text-sm font-semibold text-slate-700">Tim mạch<textarea name="exam.cardiovascularExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.cardiovascularExam}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Hô hấp<textarea name="exam.respiratoryExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.respiratoryExam}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Tiêu hóa<textarea name="exam.digestiveExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.digestiveExam}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Thận – tiết niệu<textarea name="exam.renalUrinaryExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.renalUrinaryExam}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Thần kinh<textarea name="exam.neurologicalExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.neurologicalExam}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Tâm thần<textarea name="exam.mentalExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.mentalExam}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700 sm:col-span-2">Khám lâm sàng khác<textarea name="exam.otherClinicalExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.otherClinicalExam}" /></textarea></label>
            </div>
            <div class="grid sm:grid-cols-3 gap-4">
              <label class="text-sm font-semibold text-slate-700">Mắt / thị lực<textarea name="exam.visionExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.visionExam}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Bệnh về mắt<textarea name="exam.eyeConditions" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.eyeConditions}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Tai – mũi – họng<textarea name="exam.entExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.entExam}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Bệnh tai – mũi – họng<textarea name="exam.entConditions" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.entConditions}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Răng – hàm – mặt<textarea name="exam.dentalExam" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.dentalExam}" /></textarea></label>
              <label class="text-sm font-semibold text-slate-700">Bệnh răng – hàm – mặt<textarea name="exam.dentalConditions" rows="2" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.dentalConditions}" /></textarea></label>
            </div>
          </section>

          <%-- Kết quả cận lâm sàng, kết luận và thông tin người khám. --%>
          <section class="border-t border-slate-200 pt-5 space-y-4">
            <h3 class="text-base font-bold text-slate-900">4. Cận lâm sàng & kết luận</h3>
            <label class="block text-sm font-semibold text-slate-700">Xét nghiệm / X-quang và kết quả
              <textarea name="exam.laboratoryResults" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.laboratoryResults}" /></textarea>
            </label>
            <label class="block text-sm font-semibold text-slate-700">Kết luận sức khỏe
              <textarea name="exam.overallConclusion" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.overallConclusion}" /></textarea>
            </label>
            <label class="block text-sm font-semibold text-slate-700">Vấn đề cần lưu ý / hướng dẫn chăm sóc
              <textarea name="exam.healthAdvice" rows="3" maxlength="4000" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"><c:out value="${profile.examination.healthAdvice}" /></textarea>
            </label>
            <div class="grid sm:grid-cols-3 gap-4">
              <label class="text-sm font-semibold text-slate-700">Ngày khám<input type="date" name="exam.examinationDate" value="${profile.examination.examinationDate}" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"></label>
              <label class="text-sm font-semibold text-slate-700">Người đề nghị khám<input name="exam.requesterName" maxlength="100" value="<c:out value='${profile.examination.requesterName}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"></label>
              <label class="text-sm font-semibold text-slate-700">Người kết luận<input name="exam.examinerName" maxlength="100" value="<c:out value='${profile.examination.examinerName}'/>" class="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2.5 font-normal"></label>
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
                    <div class="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-teal-50 text-teal-700"><i class="fa-solid fa-user text-xl"></i></div>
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
                  <c:if test="${not empty item.nearestHospitalName}">
                    <p><strong>Cơ sở y tế gần nhất</strong><c:out value="${item.nearestHospitalName}" />
                      <c:if test="${not empty item.nearestHospitalPhone}"> · <c:out value="${item.nearestHospitalPhone}" /></c:if>
                    </p>
                  </c:if>
                </div>
                <%-- Cho phép xem các thông tin khám chi tiết đã lưu mà không làm thẻ hồ sơ quá dài. --%>
                <details class="health-details">
                  <summary class="cursor-pointer text-sm font-semibold text-brand-700">Xem chi tiết khám sức khỏe</summary>
                  <div class="health-detail-grid text-sm text-slate-600">
                    <c:if test="${not isElderly}">
                      <c:if test="${not empty item.examination.identityNumber}"><p><strong>CCCD:</strong> <c:out value="${item.examination.identityNumber}" /></p></c:if>
                      <c:if test="${not empty item.examination.identityIssueDate or not empty item.examination.identityIssuePlace or not empty item.examination.occupation}">
                        <p><strong>Hành chính:</strong> Ngày cấp <c:out value="${item.examination.identityIssueDate}" /> · Nơi cấp <c:out value="${item.examination.identityIssuePlace}" /> · Nghề nghiệp <c:out value="${item.examination.occupation}" /></p>
                      </c:if>
                    </c:if>
                    <c:if test="${not empty item.examination.familyHistory}"><p><strong>Tiền sử gia đình:</strong> <c:out value="${item.examination.familyHistory}" /></p></c:if>
                    <c:if test="${not empty item.examination.personalHistory}"><p><strong>Tiền sử bản thân:</strong> <c:out value="${item.examination.personalHistory}" /></p></c:if>
                    <c:if test="${not empty item.examination.currentIllness}"><p><strong>Bệnh đang điều trị:</strong> <c:out value="${item.examination.currentIllness}" /></p></c:if>
                    <c:if test="${not empty item.examination.currentMedications}"><p><strong>Thuốc đang dùng:</strong> <c:out value="${item.examination.currentMedications}" /></p></c:if>
                    <c:if test="${not empty item.examination.vaccineBcg or not empty item.examination.vaccineDpt or not empty item.examination.vaccineMeasles or not empty item.examination.vaccineJapaneseEncephalitis or not empty item.examination.vaccineHepatitisB or not empty item.examination.vaccineOther}">
                      <p><strong>Tiêm chủng:</strong> BCG <c:out value="${item.examination.vaccineBcg}" /> · Bạch hầu/ho gà/uốn ván <c:out value="${item.examination.vaccineDpt}" /> · Sởi <c:out value="${item.examination.vaccineMeasles}" /> · Viêm não Nhật Bản <c:out value="${item.examination.vaccineJapaneseEncephalitis}" /> · Viêm gan B <c:out value="${item.examination.vaccineHepatitisB}" /> · Khác <c:out value="${item.examination.vaccineOther}" /></p>
                    </c:if>
                    <c:if test="${not empty item.examination.heightCm or not empty item.examination.weightKg or not empty item.examination.bloodPressure}">
                      <p><strong>Thể lực:</strong> Cao <c:out value="${item.examination.heightCm}" /> cm · Nặng <c:out value="${item.examination.weightKg}" /> kg · Mạch <c:out value="${item.examination.pulse}" /> · Huyết áp <c:out value="${item.examination.bloodPressure}" /></p>
                    </c:if>
                    <c:if test="${not empty item.examination.physicalClassification}"><p><strong>Phân loại thể lực:</strong> <c:out value="${item.examination.physicalClassification}" /></p></c:if>
                    <c:if test="${not empty item.examination.cardiovascularExam}"><p><strong>Tim mạch:</strong> <c:out value="${item.examination.cardiovascularExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.respiratoryExam}"><p><strong>Hô hấp:</strong> <c:out value="${item.examination.respiratoryExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.digestiveExam}"><p><strong>Tiêu hóa:</strong> <c:out value="${item.examination.digestiveExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.renalUrinaryExam}"><p><strong>Thận – tiết niệu:</strong> <c:out value="${item.examination.renalUrinaryExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.neurologicalExam}"><p><strong>Thần kinh:</strong> <c:out value="${item.examination.neurologicalExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.mentalExam}"><p><strong>Tâm thần:</strong> <c:out value="${item.examination.mentalExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.visionExam}"><p><strong>Mắt / thị lực:</strong> <c:out value="${item.examination.visionExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.entExam}"><p><strong>Tai – mũi – họng:</strong> <c:out value="${item.examination.entExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.dentalExam}"><p><strong>Răng – hàm – mặt:</strong> <c:out value="${item.examination.dentalExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.eyeConditions}"><p><strong>Bệnh về mắt:</strong> <c:out value="${item.examination.eyeConditions}" /></p></c:if>
                    <c:if test="${not empty item.examination.entConditions}"><p><strong>Bệnh tai – mũi – họng:</strong> <c:out value="${item.examination.entConditions}" /></p></c:if>
                    <c:if test="${not empty item.examination.dentalConditions}"><p><strong>Bệnh răng – hàm – mặt:</strong> <c:out value="${item.examination.dentalConditions}" /></p></c:if>
                    <c:if test="${not empty item.examination.otherClinicalExam}"><p><strong>Khám khác:</strong> <c:out value="${item.examination.otherClinicalExam}" /></p></c:if>
                    <c:if test="${not empty item.examination.laboratoryResults}"><p><strong>Cận lâm sàng:</strong> <c:out value="${item.examination.laboratoryResults}" /></p></c:if>
                    <c:if test="${not empty item.examination.overallConclusion}"><p><strong>Kết luận:</strong> <c:out value="${item.examination.overallConclusion}" /></p></c:if>
                    <c:if test="${not empty item.examination.healthAdvice}"><p><strong>Lưu ý chăm sóc:</strong> <c:out value="${item.examination.healthAdvice}" /></p></c:if>
                    <c:if test="${not empty item.examination.examinationDate or not empty item.examination.requesterName or not empty item.examination.examinerName}">
                      <p><strong>Thông tin buổi khám:</strong> Ngày <c:out value="${item.examination.examinationDate}" /> · Người đề nghị <c:out value="${item.examination.requesterName}" /> · Người kết luận <c:out value="${item.examination.examinerName}" /></p>
                    </c:if>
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
</body>
</html>
