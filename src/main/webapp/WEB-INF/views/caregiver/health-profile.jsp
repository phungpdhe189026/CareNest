<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <style>
    .health-info-grid > div { min-width: 0; padding: 13px 15px; border: 1px solid #e2e8f0; border-radius: 14px; background: #f8fafc; overflow-wrap: anywhere; }
    .health-info-grid > div > span { display: block; margin-bottom: 4px; font-size: .75rem; font-weight: 700; letter-spacing: .03em; text-transform: uppercase; color: #64748b; }
    .health-record-groups { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
    .health-record-group { min-width: 0; padding: 16px; border: 1px solid #e2e8f0; border-radius: 16px; background: #fff; }
    .health-record-group h3 { padding-left: 10px; border-left: 3px solid #0d9488; }
    .health-record-group .grid > div, .health-record-group .grid > p { min-width: 0; padding: 9px 11px; border-radius: 10px; background: #f8fafc; overflow-wrap: anywhere; }
    @media (max-width: 760px) { .health-record-groups { grid-template-columns: 1fr; } }
  </style>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-6 sm:py-8 space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div><h1 class="text-2xl font-extrabold text-slate-900">Hồ sơ bệnh án</h1>
        <p class="text-slate-500">Thông tin sức khỏe của người bệnh trong ca được phân công.</p></div>
      <div class="flex flex-wrap items-center gap-2">
        <c:choose>
          <c:when test="${param.from == 'checkin' && not empty bookingId}">
            <a href="${pageContext.request.contextPath}/caregiver/checkin?bookingId=${bookingId}" class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-semibold">Quay lại Check-in</a>
          </c:when>
          <c:otherwise>
            <a href="${pageContext.request.contextPath}/caregiver/shifts" class="px-4 py-2.5 rounded-xl bg-white border border-slate-200 text-slate-700 font-semibold">Quay lại ca làm</a>
          </c:otherwise>
        </c:choose>
      </div>
    </div>

    <c:choose>
      <c:when test="${accessDenied}">
        <section class="bg-white rounded-3xl border border-rose-200 p-8 shadow-sm text-center max-w-2xl mx-auto space-y-4">
          <div class="w-14 h-14 mx-auto rounded-2xl bg-rose-50 border border-rose-200 text-rose-600 flex items-center justify-center text-2xl">
            <i class="fa-solid fa-lock"></i>
          </div>
          <div class="space-y-1.5">
            <span class="inline-flex items-center px-3 py-1 rounded-full bg-amber-50 border border-amber-200 text-amber-800 text-xs font-bold">
              Hợp đồng cộng tác viên · Không đủ quyền truy cập
            </span>
            <h2 class="text-xl font-extrabold text-slate-900">Không thể xem hồ sơ bệnh án người bệnh</h2>
            <p class="text-sm text-slate-600 leading-relaxed">
              Theo quy định bảo mật thông tin y tế của AnTâmCare, chỉ điều dưỡng ký <strong>Hợp đồng lao động chính thức</strong> mới được phép xem hồ sơ bệnh án chi tiết. Tài khoản hiện tại của bạn thuộc nhóm <strong>Hợp đồng cộng tác viên</strong>.
            </p>
          </div>
          <div class="flex flex-wrap items-center justify-center gap-3 pt-2">
            <c:if test="${not empty bookingId}">
              <a href="${pageContext.request.contextPath}/caregiver/checkin?bookingId=${bookingId}"
                 class="px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold transition inline-flex items-center gap-2">
                <i class="fa-solid fa-arrow-left"></i> Quay lại màn Check-in
              </a>
            </c:if>
            <a href="${pageContext.request.contextPath}/caregiver/shifts"
               class="px-5 py-2.5 rounded-xl bg-white border border-slate-200 hover:bg-slate-50 text-slate-700 text-sm font-semibold transition">
              Về danh sách ca làm
            </a>
          </div>
        </section>
      </c:when>
      <c:otherwise>
    <c:if test="${param.claimed == '1'}"><div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-emerald-800 font-medium">Nhận ca thành công. Đây là hồ sơ của người bệnh trong ca vừa được giao cho bạn.</div></c:if>

    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <h2 class="text-lg font-bold text-slate-900">Thông tin người bệnh</h2>
      <c:if test="${not empty profile.profilePhotoBase64}">
        <img src="data:${profile.profilePhotoContentType};base64,${profile.profilePhotoBase64}" alt="Ảnh hồ sơ người bệnh" class="h-32 w-28 rounded-xl border border-slate-200 object-cover">
      </c:if>
      <div class="health-info-grid grid sm:grid-cols-2 lg:grid-cols-3 gap-3">
        <div><span class="text-sm text-slate-500">Họ và tên</span><p class="font-semibold"><c:out value="${profile.fullName}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Ngày sinh</span><p><c:out value="${profile.dob}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Giới tính</span><p><c:choose><c:when test="${profile.gender == 'MALE'}">Nam</c:when><c:when test="${profile.gender == 'FEMALE'}">Nữ</c:when><c:when test="${profile.gender == 'OTHER'}">Khác</c:when><c:otherwise>Chưa cập nhật</c:otherwise></c:choose></p></div>
        <div><span class="text-sm text-slate-500">Số điện thoại</span><p><c:out value="${profile.homePhone}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Liên hệ khẩn cấp</span><p><c:out value="${profile.examination.emergencyContactName}" default="Chưa cập nhật"/> · <c:out value="${profile.examination.emergencyContactPhone}" default="Chưa cập nhật"/></p></div>
        <div class="sm:col-span-2"><span class="text-sm text-slate-500">Địa chỉ</span><p><c:out value="${profile.address}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Bệnh nền / tiền sử</span><p class="whitespace-pre-line"><c:out value="${profile.chronicConditions}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Dị ứng</span><p class="whitespace-pre-line"><c:out value="${profile.allergies}" default="Chưa cập nhật"/></p></div>
        <div class="sm:col-span-2"><span class="text-sm text-slate-500">Ghi chú sức khỏe</span><p class="whitespace-pre-line"><c:out value="${profile.healthNotes}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Cơ sở y tế gần nhất</span><p><c:out value="${profile.nearestHospitalName}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Điện thoại cơ sở y tế</span><p><c:out value="${profile.nearestHospitalPhone}" default="Chưa cập nhật"/></p></div>
      </div>
    </section>

    <c:set var="e" value="${profile.examination}"/>
    <section class="health-record-groups bg-white rounded-3xl border border-slate-200 p-5 sm:p-6 shadow-sm">
      <h2 class="col-span-full text-lg font-bold text-slate-900">Biểu mẫu khám sức khỏe chi tiết</h2>
      <div class="health-record-group"><h3 class="font-bold mb-3">Thông tin hành chính trên phiếu khám</h3><div class="grid sm:grid-cols-2 gap-3">
        <p>Số CCCD / giấy tờ tùy thân: <c:out value="${e.identityNumber}" default="Chưa cập nhật"/></p>
        <p>Ngày cấp: <c:out value="${e.identityIssueDate}" default="Chưa cập nhật"/></p>
        <p>Nơi cấp: <c:out value="${e.identityIssuePlace}" default="Chưa cập nhật"/></p>
        <p>Nghề nghiệp: <c:out value="${e.occupation}" default="Chưa cập nhật"/></p>
        <p>Ngày lập phiếu: <c:out value="${e.examinationDate}" default="Chưa cập nhật"/></p>
      </div></div>
      <div class="health-record-group"><h3 class="font-bold mb-3">Tiền sử sức khỏe</h3><div class="grid sm:grid-cols-2 gap-3">
        <div class="whitespace-pre-line">Tiền sử gia đình: <c:out value="${e.familyHistory}" default="Chưa cập nhật"/></div><div class="whitespace-pre-line">Tiền sử bản thân: <c:out value="${e.personalHistory}" default="Chưa cập nhật"/></div>
        <div class="whitespace-pre-line">Bệnh đang mắc / tiền sử bệnh: <c:out value="${e.currentIllness}" default="Chưa cập nhật"/></div>
        <div class="whitespace-pre-line">Thuốc đang dùng: <c:out value="${e.currentMedications}" default="Chưa cập nhật"/></div>
        <div class="whitespace-pre-line">Liều dùng: <c:out value="${e.medicationDosage}" default="Chưa cập nhật"/></div>
        <div class="whitespace-pre-line">Thời điểm sử dụng: <c:out value="${e.medicationTiming}" default="Chưa cập nhật"/></div>
      </div></div>
      <div class="health-record-group"><h3 class="font-bold mb-3">Tiêm chủng</h3><div class="grid sm:grid-cols-2 gap-3">
        <p>BCG: <c:out value="${e.vaccineBcg}" default="Chưa cập nhật"/></p>
        <p>Bạch hầu, ho gà, uốn ván: <c:out value="${e.vaccineDpt}" default="Chưa cập nhật"/></p>
        <p>Sởi: <c:out value="${e.vaccineMeasles}" default="Chưa cập nhật"/></p>
        <p>Viêm não Nhật Bản: <c:out value="${e.vaccineJapaneseEncephalitis}" default="Chưa cập nhật"/></p>
        <p>Viêm gan B: <c:out value="${e.vaccineHepatitisB}" default="Chưa cập nhật"/></p>
        <p>Vắc-xin khác: <c:out value="${e.vaccineOther}" default="Chưa cập nhật"/></p>
      </div></div>
      <div class="health-record-group"><h3 class="font-bold mb-3">Khám thể lực</h3><div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-3">
        <p>Chiều cao: <c:out value="${e.heightCm}" default="Chưa cập nhật"/> cm</p><p>Cân nặng: <c:out value="${e.weightKg}" default="Chưa cập nhật"/> kg</p>
        <p>Huyết áp: <c:out value="${e.bloodPressure}" default="Chưa cập nhật"/> mmHg</p>
        <c:if test="${not empty e.pulse}"><p>Mạch: <c:out value="${e.pulse}"/> lần/phút</p></c:if>
        <c:if test="${not empty e.physicalClassification}"><p>Phân loại thể lực: <c:out value="${e.physicalClassification}"/></p></c:if>
      </div></div>
      <c:if test="${not empty e.cardiovascularExam or not empty e.respiratoryExam or not empty e.digestiveExam or not empty e.renalUrinaryExam or not empty e.neurologicalExam or not empty e.mentalExam or not empty e.otherClinicalExam or not empty e.visionExam or not empty e.eyeConditions or not empty e.entExam or not empty e.entConditions or not empty e.dentalExam or not empty e.dentalConditions}">
      <div class="health-record-group"><h3 class="font-bold mb-3">Khám lâm sàng</h3><div class="grid sm:grid-cols-2 gap-3">
        <c:if test="${not empty e.cardiovascularExam}"><p>Tim mạch: <c:out value="${e.cardiovascularExam}"/></p></c:if>
        <c:if test="${not empty e.respiratoryExam}"><p>Hô hấp: <c:out value="${e.respiratoryExam}"/></p></c:if>
        <c:if test="${not empty e.digestiveExam}"><p>Tiêu hóa: <c:out value="${e.digestiveExam}"/></p></c:if>
        <c:if test="${not empty e.renalUrinaryExam}"><p>Thận – tiết niệu: <c:out value="${e.renalUrinaryExam}"/></p></c:if>
        <c:if test="${not empty e.neurologicalExam}"><p>Thần kinh: <c:out value="${e.neurologicalExam}"/></p></c:if>
        <c:if test="${not empty e.mentalExam}"><p>Tâm thần: <c:out value="${e.mentalExam}"/></p></c:if>
        <c:if test="${not empty e.otherClinicalExam}"><p>Khám lâm sàng khác: <c:out value="${e.otherClinicalExam}"/></p></c:if>
        <c:if test="${not empty e.visionExam}"><p>Mắt / thị lực: <c:out value="${e.visionExam}"/></p></c:if>
        <c:if test="${not empty e.eyeConditions}"><p>Bệnh về mắt: <c:out value="${e.eyeConditions}"/></p></c:if>
        <c:if test="${not empty e.entExam}"><p>Tai – mũi – họng: <c:out value="${e.entExam}"/></p></c:if>
        <c:if test="${not empty e.entConditions}"><p>Bệnh tai – mũi – họng: <c:out value="${e.entConditions}"/></p></c:if>
        <c:if test="${not empty e.dentalExam}"><p>Răng – hàm – mặt: <c:out value="${e.dentalExam}"/></p></c:if>
        <c:if test="${not empty e.dentalConditions}"><p>Bệnh răng – hàm – mặt: <c:out value="${e.dentalConditions}"/></p></c:if>
      </div></div>
      </c:if>
      <c:if test="${not empty e.laboratoryResults or not empty e.overallConclusion or not empty e.healthAdvice or not empty e.examinationDate or not empty e.examinerName}">
      <div class="health-record-group"><h3 class="font-bold mb-3">Khám cận lâm sàng và kết luận</h3><div class="grid sm:grid-cols-2 gap-3">
        <c:if test="${not empty e.laboratoryResults}"><p class="whitespace-pre-line">Kết quả xét nghiệm: <c:out value="${e.laboratoryResults}"/></p></c:if>
        <c:if test="${not empty e.overallConclusion}"><p class="whitespace-pre-line">Kết luận chung: <c:out value="${e.overallConclusion}"/></p></c:if>
        <c:if test="${not empty e.healthAdvice}"><p class="whitespace-pre-line">Lời dặn sức khỏe: <c:out value="${e.healthAdvice}"/></p></c:if>
        <c:if test="${not empty e.examinationDate}"><p>Ngày khám: <c:out value="${e.examinationDate}"/></p></c:if>
        <c:if test="${not empty e.examinerName}"><p>Người kết luận: <c:out value="${e.examinerName}"/></p></c:if>
      </div></div>
      </c:if>
    </section>
      </c:otherwise>
    </c:choose>

</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
