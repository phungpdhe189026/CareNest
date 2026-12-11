<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head><%@ include file="/WEB-INF/jspf/head.jspf" %></head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div><h1 class="text-2xl font-extrabold text-slate-900">Hồ sơ bệnh án</h1>
        <p class="text-slate-500">Hồ sơ đầy đủ của người bệnh trong ca được phân công. Chỉ xem được đến khi ca chăm sóc kết thúc.</p></div>
      <a href="${pageContext.request.contextPath}/caregiver/shifts" class="px-4 py-2.5 rounded-xl bg-white border border-slate-200 text-slate-700 font-semibold">Quay lại ca làm</a>
    </div>
    <c:if test="${param.claimed == '1'}"><div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-emerald-800 font-medium">Nhận ca thành công. Đây là hồ sơ của người bệnh trong ca vừa được giao cho bạn.</div></c:if>

    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <h2 class="text-lg font-bold text-slate-900">Thông tin người bệnh</h2>
      <div class="grid sm:grid-cols-2 gap-x-6 gap-y-4">
        <div><span class="text-sm text-slate-500">Họ và tên</span><p class="font-semibold"><c:out value="${profile.fullName}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Ngày sinh</span><p><c:out value="${profile.dob}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Giới tính</span><p><c:out value="${profile.gender}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Số điện thoại</span><p><c:out value="${profile.homePhone}" default="Chưa cập nhật"/></p></div>
        <div class="sm:col-span-2"><span class="text-sm text-slate-500">Địa chỉ</span><p><c:out value="${profile.address}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Tọa độ chăm sóc</span><p><c:out value="${profile.lat}"/>, <c:out value="${profile.lng}"/></p></div>
        <div><span class="text-sm text-slate-500">Bệnh nền / tiền sử</span><p class="whitespace-pre-line"><c:out value="${profile.chronicConditions}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Dị ứng</span><p class="whitespace-pre-line"><c:out value="${profile.allergies}" default="Chưa cập nhật"/></p></div>
        <div class="sm:col-span-2"><span class="text-sm text-slate-500">Ghi chú sức khỏe</span><p class="whitespace-pre-line"><c:out value="${profile.healthNotes}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Cơ sở y tế gần nhất</span><p><c:out value="${profile.nearestHospitalName}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Điện thoại cơ sở y tế</span><p><c:out value="${profile.nearestHospitalPhone}" default="Chưa cập nhật"/></p></div>
      </div>
    </section>

    <c:set var="e" value="${profile.examination}"/>
    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
      <h2 class="text-lg font-bold text-slate-900">Biểu mẫu khám sức khỏe chi tiết</h2>
      <div><h3 class="font-bold mb-3">Thông tin hành chính và tiền sử</h3><div class="grid sm:grid-cols-2 gap-4">
        <div>Số CCCD: <c:out value="${e.identityNumber}" default="Chưa cập nhật"/></div><div>Ngày cấp: <c:out value="${e.identityIssueDate}" default="Chưa cập nhật"/></div>
        <div>Nơi cấp: <c:out value="${e.identityIssuePlace}" default="Chưa cập nhật"/></div><div>Nghề nghiệp: <c:out value="${e.occupation}" default="Chưa cập nhật"/></div>
        <div class="whitespace-pre-line">Tiền sử gia đình: <c:out value="${e.familyHistory}" default="Chưa cập nhật"/></div><div class="whitespace-pre-line">Tiền sử bản thân: <c:out value="${e.personalHistory}" default="Chưa cập nhật"/></div>
        <div class="whitespace-pre-line">Bệnh hiện tại: <c:out value="${e.currentIllness}" default="Chưa cập nhật"/></div><div class="whitespace-pre-line">Thuốc đang dùng: <c:out value="${e.currentMedications}" default="Chưa cập nhật"/></div>
      </div></div>
      <div><h3 class="font-bold mb-3">Tình trạng tiêm chủng</h3><div class="grid sm:grid-cols-2 gap-3">
        <p>BCG: <c:out value="${e.vaccineBcg}" default="Chưa cập nhật"/></p><p>Bạch hầu, ho gà, uốn ván: <c:out value="${e.vaccineDpt}" default="Chưa cập nhật"/></p>
        <p>Sởi: <c:out value="${e.vaccineMeasles}" default="Chưa cập nhật"/></p><p>Viêm não Nhật Bản: <c:out value="${e.vaccineJapaneseEncephalitis}" default="Chưa cập nhật"/></p>
        <p>Viêm gan B: <c:out value="${e.vaccineHepatitisB}" default="Chưa cập nhật"/></p><p>Loại khác: <c:out value="${e.vaccineOther}" default="Chưa cập nhật"/></p>
      </div></div>
      <div><h3 class="font-bold mb-3">Khám thể lực</h3><div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-3">
        <p>Chiều cao: <c:out value="${e.heightCm}" default="Chưa cập nhật"/> cm</p><p>Cân nặng: <c:out value="${e.weightKg}" default="Chưa cập nhật"/> kg</p>
        <p>Mạch: <c:out value="${e.pulse}" default="Chưa cập nhật"/> lần/phút</p><p>Huyết áp: <c:out value="${e.bloodPressure}" default="Chưa cập nhật"/> mmHg</p>
        <p>Phân loại thể lực: <c:out value="${e.physicalClassification}" default="Chưa cập nhật"/></p>
      </div></div>
      <div><h3 class="font-bold mb-3">Khám lâm sàng</h3><div class="grid sm:grid-cols-2 gap-3">
        <p>Tim mạch: <c:out value="${e.cardiovascularExam}" default="Chưa cập nhật"/></p><p>Hô hấp: <c:out value="${e.respiratoryExam}" default="Chưa cập nhật"/></p>
        <p>Tiêu hóa: <c:out value="${e.digestiveExam}" default="Chưa cập nhật"/></p><p>Thận – tiết niệu: <c:out value="${e.renalUrinaryExam}" default="Chưa cập nhật"/></p>
        <p>Thần kinh: <c:out value="${e.neurologicalExam}" default="Chưa cập nhật"/></p><p>Tâm thần: <c:out value="${e.mentalExam}" default="Chưa cập nhật"/></p>
        <p>Khám lâm sàng khác: <c:out value="${e.otherClinicalExam}" default="Chưa cập nhật"/></p>
        <p>Mắt / thị lực: <c:out value="${e.visionExam}" default="Chưa cập nhật"/></p><p>Bệnh về mắt: <c:out value="${e.eyeConditions}" default="Chưa cập nhật"/></p>
        <p>Tai – mũi – họng: <c:out value="${e.entExam}" default="Chưa cập nhật"/></p><p>Bệnh tai – mũi – họng: <c:out value="${e.entConditions}" default="Chưa cập nhật"/></p>
        <p>Răng – hàm – mặt: <c:out value="${e.dentalExam}" default="Chưa cập nhật"/></p><p>Bệnh răng – hàm – mặt: <c:out value="${e.dentalConditions}" default="Chưa cập nhật"/></p>
      </div></div>
      <div><h3 class="font-bold mb-3">Khám cận lâm sàng và kết luận</h3><div class="grid sm:grid-cols-2 gap-4">
        <p class="whitespace-pre-line">Kết quả xét nghiệm: <c:out value="${e.laboratoryResults}" default="Chưa cập nhật"/></p>
        <p class="whitespace-pre-line">Kết luận chung: <c:out value="${e.overallConclusion}" default="Chưa cập nhật"/></p>
        <p class="whitespace-pre-line">Lời dặn sức khỏe: <c:out value="${e.healthAdvice}" default="Chưa cập nhật"/></p>
        <p>Ngày khám: <c:out value="${e.examinationDate}" default="Chưa cập nhật"/></p>
        <p>Người đề nghị khám: <c:out value="${e.requesterName}" default="Chưa cập nhật"/></p>
        <p>Người kết luận: <c:out value="${e.examinerName}" default="Chưa cập nhật"/></p>
      </div></div>
    </section>

</main>
</body>
</html>
