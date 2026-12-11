<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head><%@ include file="/WEB-INF/jspf/head.jspf" %></head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8 space-y-6">
    <c:if test="${param.claimed == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800">
        Nhận ca thành công. Đây là hồ sơ của người bệnh trong ca vừa được giao cho bạn.
      </div>
    </c:if>
    <c:if test="${param.note == 'saved'}"><div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-emerald-800">Đã lưu ghi chú ca chăm sóc.</div></c:if>
    <c:if test="${param.note == 'invalid'}"><div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-rose-800">Ghi chú không được để trống và tối đa 2.000 ký tự.</div></c:if>
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Hồ sơ bệnh án</h1>
        <p class="text-slate-500">Thông tin chỉ đọc của người bệnh trong ca chăm sóc được phân công.</p>
      </div>
      <a href="${pageContext.request.contextPath}/caregiver/shifts" class="px-4 py-2.5 rounded-xl bg-white border border-slate-200 text-slate-700 font-semibold">Quay lại ca làm</a>
    </div>

    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <h2 class="text-lg font-bold text-slate-900">Thông tin người bệnh</h2>
      <div class="grid sm:grid-cols-2 gap-4">
        <div><span class="text-sm text-slate-500">Họ và tên</span><p class="font-semibold"><c:out value="${profile.fullName}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Ngày sinh</span><p><c:out value="${profile.dob}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Giới tính</span><p><c:out value="${profile.gender}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Số điện thoại</span><p><c:out value="${profile.homePhone}" default="Chưa cập nhật"/></p></div>
        <div class="sm:col-span-2"><span class="text-sm text-slate-500">Địa chỉ</span><p><c:out value="${profile.address}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Bệnh nền</span><p class="whitespace-pre-line"><c:out value="${profile.chronicConditions}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Dị ứng</span><p class="whitespace-pre-line"><c:out value="${profile.allergies}" default="Chưa cập nhật"/></p></div>
        <div class="sm:col-span-2"><span class="text-sm text-slate-500">Ghi chú sức khỏe</span><p class="whitespace-pre-line"><c:out value="${profile.healthNotes}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Bệnh viện gần nhất</span><p><c:out value="${profile.nearestHospitalName}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Số điện thoại bệnh viện</span><p><c:out value="${profile.nearestHospitalPhone}" default="Chưa cập nhật"/></p></div>
      </div>
    </section>

    <c:set var="e" value="${profile.examination}"/>
    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
      <h2 class="text-lg font-bold text-slate-900">Chi tiết khám sức khỏe</h2>
      <div class="grid sm:grid-cols-2 gap-4">
        <div><span class="text-sm text-slate-500">Số CCCD</span><p><c:out value="${e.identityNumber}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Ngày cấp CCCD</span><p><c:out value="${e.identityIssueDate}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Nơi cấp</span><p><c:out value="${e.identityIssuePlace}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Nghề nghiệp</span><p><c:out value="${e.occupation}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Tiền sử gia đình</span><p class="whitespace-pre-line"><c:out value="${e.familyHistory}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Tiền sử bản thân</span><p class="whitespace-pre-line"><c:out value="${e.personalHistory}" default="Chưa cập nhật"/></p></div>
      </div>
      <div><h3 class="font-bold mb-2">Tiêm chủng</h3><div class="grid sm:grid-cols-2 gap-3 text-sm">
        <p>BCG: <c:out value="${e.vaccineBcg}" default="Chưa cập nhật"/></p><p>Bạch hầu, ho gà, uốn ván: <c:out value="${e.vaccineDpt}" default="Chưa cập nhật"/></p>
        <p>Sởi: <c:out value="${e.vaccineMeasles}" default="Chưa cập nhật"/></p><p>Viêm não Nhật Bản: <c:out value="${e.vaccineJapaneseEncephalitis}" default="Chưa cập nhật"/></p>
        <p>Viêm gan B: <c:out value="${e.vaccineHepatitisB}" default="Chưa cập nhật"/></p><p>Khác: <c:out value="${e.vaccineOther}" default="Chưa cập nhật"/></p>
      </div></div>
      <div class="grid sm:grid-cols-2 gap-4">
        <div><span class="text-sm text-slate-500">Bệnh hiện tại</span><p class="whitespace-pre-line"><c:out value="${e.currentIllness}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Thuốc đang dùng</span><p class="whitespace-pre-line"><c:out value="${e.currentMedications}" default="Chưa cập nhật"/></p></div>
      </div>
      <div><h3 class="font-bold mb-2">Khám thể lực</h3><div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-3 text-sm">
        <p>Chiều cao: <c:out value="${e.heightCm}" default="Chưa cập nhật"/> cm</p><p>Cân nặng: <c:out value="${e.weightKg}" default="Chưa cập nhật"/> kg</p><p>Mạch: <c:out value="${e.pulse}" default="Chưa cập nhật"/></p>
        <p>Huyết áp: <c:out value="${e.bloodPressure}" default="Chưa cập nhật"/></p><p>Phân loại thể lực: <c:out value="${e.physicalClassification}" default="Chưa cập nhật"/></p>
      </div></div>
      <div><h3 class="font-bold mb-2">Khám lâm sàng</h3><div class="grid sm:grid-cols-2 gap-3 text-sm">
        <p>Tim mạch: <c:out value="${e.cardiovascularExam}" default="Chưa cập nhật"/></p><p>Hô hấp: <c:out value="${e.respiratoryExam}" default="Chưa cập nhật"/></p>
        <p>Tiêu hóa: <c:out value="${e.digestiveExam}" default="Chưa cập nhật"/></p><p>Thận, tiết niệu: <c:out value="${e.renalUrinaryExam}" default="Chưa cập nhật"/></p>
        <p>Thần kinh: <c:out value="${e.neurologicalExam}" default="Chưa cập nhật"/></p><p>Tâm thần: <c:out value="${e.mentalExam}" default="Chưa cập nhật"/></p>
        <p>Khám khác: <c:out value="${e.otherClinicalExam}" default="Chưa cập nhật"/></p><p>Mắt: <c:out value="${e.visionExam}" default="Chưa cập nhật"/> <c:out value="${e.eyeConditions}"/></p>
        <p>Tai mũi họng: <c:out value="${e.entExam}" default="Chưa cập nhật"/> <c:out value="${e.entConditions}"/></p><p>Răng hàm mặt: <c:out value="${e.dentalExam}" default="Chưa cập nhật"/> <c:out value="${e.dentalConditions}"/></p>
      </div></div>
      <div class="grid sm:grid-cols-2 gap-4">
        <div><span class="text-sm text-slate-500">Kết quả xét nghiệm</span><p class="whitespace-pre-line"><c:out value="${e.laboratoryResults}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Kết luận chung</span><p class="whitespace-pre-line"><c:out value="${e.overallConclusion}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Lời dặn sức khỏe</span><p class="whitespace-pre-line"><c:out value="${e.healthAdvice}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Ngày khám</span><p><c:out value="${e.examinationDate}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Người đề nghị khám</span><p><c:out value="${e.requesterName}" default="Chưa cập nhật"/></p></div>
        <div><span class="text-sm text-slate-500">Người kết luận</span><p><c:out value="${e.examinerName}" default="Chưa cập nhật"/></p></div>
      </div>
    </section>

    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
      <h2 class="text-lg font-bold text-slate-900">Ghi chú chăm sóc trong ca</h2>
      <p class="text-sm text-slate-500 mt-1">Chỉ điều dưỡng được phân công mới ghi chú được. Quyền xem và sửa ghi chú kết thúc cùng ca chăm sóc.</p>
      <form method="post" action="${pageContext.request.contextPath}/caregiver/health-profile" class="mt-4 space-y-3">
        <input type="hidden" name="bookingId" value="${bookingId}">
        <textarea name="caregiverNote" maxlength="2000" required rows="4" class="w-full rounded-xl border border-slate-300 px-3 py-2.5" placeholder="Ghi chú chăm sóc cần lưu trong ca"><c:out value="${caregiverNote}"/></textarea>
        <div class="flex justify-end"><button class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold"><i class="fa-solid fa-floppy-disk mr-1"></i>Lưu ghi chú ca</button></div>
      </form>
    </section>
  </main>
</body>
</html>
