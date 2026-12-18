package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.health.dto.HealthExaminationDTO;
import com.carenest.health.dto.HealthProfileDTO;
import com.carenest.health.service.HealthProfileService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Điều phối các yêu cầu xem, thêm, sửa và xóa hồ sơ người phụ thuộc của tài khoản FAMILY.
 * Controller chỉ nhận dữ liệu HTTP, chuyển thành DTO, gọi Service và chọn phản hồi.
 */
@WebServlet(name = "DependentProfileController", urlPatterns = "/family/recipients")
@MultipartConfig(maxFileSize = 5L * 1024 * 1024, maxRequestSize = 7L * 1024 * 1024)
public class DependentProfileController extends HttpServlet {

    // View riêng của FAMILY; trang này cho phép chọn và quản lý nhiều người phụ thuộc.
    private static final String VIEW = "/WEB-INF/views/family/recipients.jsp";
    // Giới hạn giống biểu mẫu hồ sơ người cao tuổi để hai loại hồ sơ lưu PDF thống nhất.
    private static final long MAX_PDF_BYTES = 5L * 1024 * 1024;
    // Service dùng chung với hồ sơ sức khỏe để áp dụng cùng quy tắc kiểm tra và lưu dữ liệu.
    private final HealthProfileService profileService = new HealthProfileService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Chặn truy cập chưa đăng nhập hoặc sai vai trò trước khi đọc danh sách hồ sơ.
        UserSessionDTO user = sessionFamilyUser(request, response);
        if (user == null) return;

        try {
            // Service giới hạn danh sách theo FAMILY đang đăng nhập, không lấy mã chủ sở hữu từ URL.
            List<HealthProfileDTO> profiles = profileService.findFamilyDependents(
                    user.getUserId(), user.getRole());
            request.setAttribute("recipientProfiles", profiles);

            String action = request.getParameter("action");
            if ("new".equals(action)) {
                // Chỉ tạo DTO rỗng để JSP hiển thị form; chưa có dữ liệu nào được ghi xuống database.
                request.setAttribute("recipientProfile", new HealthProfileDTO());
            } else if ("edit".equals(action)) {
                // Khi sửa, chỉ lấy mã hồ sơ từ URL; Service xác minh hồ sơ đó thuộc người thân hiện tại.
                HealthProfileDTO profile = profileService.findFamilyDependent(
                        parseId(request.getParameter("id")), user.getUserId(), user.getRole());
                if (profile == null) {
                    // Không tiết lộ hồ sơ không tồn tại hoặc không thuộc người thân đang đăng nhập.
                    response.sendRedirect(request.getContextPath() + "/family/recipients?result=notFound");
                    return;
                }
                request.setAttribute("recipientProfile", profile);
            }
            // Đưa DTO và danh sách vào request scope để JSP chỉ làm nhiệm vụ hiển thị.
            request.getRequestDispatcher(VIEW).forward(request, response);
        } catch (NumberFormatException invalidId) {
            // ID sai định dạng được xem như hồ sơ không tìm thấy, không đưa xuống truy vấn dữ liệu.
            response.sendRedirect(request.getContextPath() + "/family/recipients?result=notFound");
        } catch (SQLException databaseError) {
            // Giữ nguyên nguyên nhân SQL trong log Tomcat thay vì hiển thị chi tiết nội bộ cho người dùng.
            throw new ServletException("Unable to load dependent profiles", databaseError);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        // Mọi thao tác ghi đều phải gắn với FAMILY hiện tại; không nhận userId từ biểu mẫu.
        UserSessionDTO user = sessionFamilyUser(request, response);
        if (user == null) return;
        // Đặt bảng mã trước khi đọc trường tiếng Việt trong multipart form.
        request.setCharacterEncoding("UTF-8");

        try {
            if ("delete".equals(request.getParameter("action"))) {
                // Xóa chỉ cần ID; Service/DAO kiểm tra lại quyền sở hữu và lịch sử đang tham chiếu hồ sơ.
                int recipientId = parseId(request.getParameter("recipientId"));
                boolean deleted = profileService.deleteFamilyDependent(
                        recipientId, user.getUserId(), user.getRole());
                response.sendRedirect(request.getContextPath() + "/family/recipients?result="
                        + (deleted ? "deleted" : "inUse"));
                return;
            }

            // Chỉ action=update là chỉnh sửa; các action tạo mới sẽ đi theo nhánh tạo trong Service.
            boolean editing = "update".equals(request.getParameter("action"));
            // Chuyển các trường HTTP thành DTO trước khi gọi nghiệp vụ, không để JSP/DAO phụ thuộc lẫn nhau.
            HealthProfileDTO profile = readFamilyRecipient(request, editing);
            // PDF là tùy chọn; nếu có thì kiểm tra và gắn vào cùng DTO để lưu chung với hồ sơ.
            if (!attachPdfIfPresent(request, response, profile)) return;

            // Service xác thực trường dữ liệu, chủ sở hữu và trạng thái trước khi DAO ghi database.
            String error = profileService.saveFamilyDependent(
                    profile, user.getUserId(), user.getRole(), editing);
            // Lưu thông báo trong session để chuyển hướng sau POST mà vẫn hiển thị được kết quả trên JSP.
            if (error != null) request.getSession(true).setAttribute("dependentFormError", error);
            response.sendRedirect(request.getContextPath() + "/family/recipients?result="
                    + (error == null ? (editing ? "updated" : "created") : "invalid"));
        } catch (IllegalStateException tooLarge) {
            // Servlet container có thể chặn request vượt giới hạn trước khi mã đọc được Part.
            request.getSession(true).setAttribute("dependentFormError", "Tệp PDF không được vượt quá 5 MB.");
            response.sendRedirect(request.getContextPath() + "/family/recipients?result=invalid");
        } catch (DateTimeParseException | NumberFormatException invalidInput) {
            // Ngày hoặc ID sai định dạng được phản hồi thân thiện; không chuyển dữ liệu lỗi sang Service/DAO.
            request.getSession(true).setAttribute(
                    "dependentFormError", "Ngày sinh hoặc số điện thoại chưa hợp lệ.");
            response.sendRedirect(request.getContextPath() + "/family/recipients?result=invalid");
        } catch (SQLException | IllegalArgumentException unexpected) {
            // Lỗi ngoài dự kiến cần giữ stack trace để phân biệt lỗi dữ liệu với lỗi cơ sở dữ liệu.
            throw new ServletException("Unable to save dependent profile", unexpected);
        }
    }

    /** Đọc tệp PDF tùy chọn và gắn vào DTO để Service lưu cùng hồ sơ. */
    private boolean attachPdfIfPresent(HttpServletRequest request, HttpServletResponse response,
                                       HealthProfileDTO profile)
            throws IOException, ServletException {
        // Tên trường phải khớp thuộc tính name="healthPdf" trong JSP.
        Part pdfPart = request.getPart("healthPdf");
        // Khi sửa hồ sơ mà không chọn tệp mới, Service sẽ giữ lại PDF cũ.
        if (pdfPart == null || pdfPart.getSize() == 0) return true;

        if (pdfPart.getSize() > MAX_PDF_BYTES) {
            // Không đọc tệp quá lớn vào bộ nhớ; chuyển về giao diện cùng thông báo lỗi.
            request.getSession(true).setAttribute("dependentFormError", "Tệp PDF không được vượt quá 5 MB.");
            response.sendRedirect(request.getContextPath() + "/family/recipients?result=invalid");
            return false;
        }

        byte[] pdfBytes;
        try (var input = pdfPart.getInputStream()) {
            // Đọc thành byte để kiểm tra chữ ký PDF và gửi nguyên tệp xuống lớp Service.
            pdfBytes = input.readAllBytes();
        }
        if (!hasPdfSignature(pdfBytes)) {
            // Không tin đuôi tệp hoặc MIME do trình duyệt gửi vì các giá trị này có thể bị giả mạo.
            request.getSession(true).setAttribute("dependentFormError", "Tệp đã chọn không phải PDF hợp lệ.");
            response.sendRedirect(request.getContextPath() + "/family/recipients?result=invalid");
            return false;
        }

        profile.setHealthPdf(pdfBytes);
        // Chỉ lưu tên tệp an toàn, không dùng đường dẫn do máy người dùng gửi lên.
        String submittedName = pdfPart.getSubmittedFileName();
        String safeName = submittedName == null ? "phieu-kham.pdf" : submittedName.replace('\\', '/');
        safeName = safeName.substring(safeName.lastIndexOf('/') + 1).replaceAll("[\\r\\n\\\"/]+", "_");
        profile.setHealthPdfFileName(safeName.length() > 255
                ? safeName.substring(safeName.length() - 255) : safeName);
        return true;
    }

    private boolean hasPdfSignature(byte[] bytes) {
        // PDF hợp lệ phải bắt đầu bằng %PDF- và nằm trong giới hạn dung lượng cho phép.
        return bytes != null && bytes.length >= 5 && bytes.length <= MAX_PDF_BYTES
                && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D'
                && bytes[3] == 'F' && bytes[4] == '-';
    }

    /** Đóng gói các trường thông tin cơ bản và phần khám vào DTO dùng chung của hồ sơ. */
    private HealthProfileDTO readFamilyRecipient(HttpServletRequest request, boolean editing) {
        HealthProfileDTO profile = new HealthProfileDTO();
        // ID chỉ được gán khi sửa; quyền sửa vẫn được Service xác thực với tài khoản FAMILY.
        if (editing) profile.setRecipientId(parseId(request.getParameter("recipientId")));
        // Chuyển thông tin nhận diện và liên hệ từ form vào DTO hồ sơ chính.
        profile.setFullName(trim(request.getParameter("fullName")));
        String dob = trim(request.getParameter("dob"));
        profile.setDob(dob.isEmpty() ? null : LocalDate.parse(dob));
        // Chuỗi rỗng của trường tùy chọn đổi thành null để tránh lưu dữ liệu chỉ có khoảng trắng.
        profile.setGender(trimToNull(request.getParameter("gender")));
        profile.setHomePhone(trimToNull(request.getParameter("homePhone")));
        profile.setAddress(trim(request.getParameter("address")));
        profile.setChronicConditions(trimToNull(request.getParameter("chronicConditions")));
        profile.setAllergies(trimToNull(request.getParameter("allergies")));
        profile.setHealthNotes(trimToNull(request.getParameter("healthNotes")));
        profile.setNearestHospitalName(trimToNull(request.getParameter("nearestHospitalName")));
        profile.setNearestHospitalPhone(trimToNull(request.getParameter("nearestHospitalPhone")));
        // Dùng cùng DTO khám chi tiết với hồ sơ người cao tuổi để thống nhất cấu trúc dữ liệu.
        profile.setExamination(readExamination(request));
        return profile;
    }

    /** Ánh xạ các mục khám chi tiết từ form người phụ thuộc sang DTO con. */
    private HealthExaminationDTO readExamination(HttpServletRequest request) {
        HealthExaminationDTO exam = new HealthExaminationDTO();
        // Thông tin giấy tờ, công việc và liên hệ khẩn cấp.
        exam.setIdentityNumber(param(request, "exam.identityNumber"));
        exam.setIdentityIssueDate(param(request, "exam.identityIssueDate"));
        exam.setIdentityIssuePlace(param(request, "exam.identityIssuePlace"));
        exam.setOccupation(param(request, "exam.occupation"));
        exam.setEmergencyContactName(param(request, "exam.emergencyContactName"));
        exam.setEmergencyContactPhone(param(request, "exam.emergencyContactPhone"));
        // Tiền sử và tình trạng tiêm chủng lấy theo đúng name của các trường trong biểu mẫu.
        exam.setFamilyHistory(param(request, "exam.familyHistory"));
        exam.setPersonalHistory(param(request, "exam.personalHistory"));
        exam.setVaccineBcg(param(request, "exam.vaccineBcg"));
        exam.setVaccineDpt(param(request, "exam.vaccineDpt"));
        exam.setVaccineMeasles(param(request, "exam.vaccineMeasles"));
        exam.setVaccineJapaneseEncephalitis(param(request, "exam.vaccineJapaneseEncephalitis"));
        exam.setVaccineHepatitisB(param(request, "exam.vaccineHepatitisB"));
        exam.setVaccineOther(param(request, "exam.vaccineOther"));
        // Bệnh hiện tại và thuốc được lưu cùng bệnh án; thông tin thuốc còn được dùng để tạo nhắc uống.
        exam.setCurrentIllness(param(request, "exam.currentIllness"));
        exam.setCurrentMedications(param(request, "exam.currentMedications"));
        exam.setMedicationDosage(param(request, "exam.medicationDosage"));
        exam.setMedicationTiming(param(request, "exam.medicationTiming"));
        // Các chỉ số thể lực được giữ dạng chuỗi để Service kiểm tra định dạng trước khi lưu.
        exam.setHeightCm(param(request, "exam.heightCm"));
        exam.setWeightKg(param(request, "exam.weightKg"));
        exam.setPulse(param(request, "exam.pulse"));
        exam.setBloodPressure(param(request, "exam.bloodPressure"));
        // Kết quả khám lâm sàng theo từng chuyên khoa.
        exam.setPhysicalClassification(param(request, "exam.physicalClassification"));
        exam.setCardiovascularExam(param(request, "exam.cardiovascularExam"));
        exam.setRespiratoryExam(param(request, "exam.respiratoryExam"));
        exam.setDigestiveExam(param(request, "exam.digestiveExam"));
        exam.setRenalUrinaryExam(param(request, "exam.renalUrinaryExam"));
        exam.setNeurologicalExam(param(request, "exam.neurologicalExam"));
        exam.setMentalExam(param(request, "exam.mentalExam"));
        exam.setOtherClinicalExam(param(request, "exam.otherClinicalExam"));
        exam.setVisionExam(param(request, "exam.visionExam"));
        exam.setEyeConditions(param(request, "exam.eyeConditions"));
        exam.setEntExam(param(request, "exam.entExam"));
        exam.setEntConditions(param(request, "exam.entConditions"));
        exam.setDentalExam(param(request, "exam.dentalExam"));
        exam.setDentalConditions(param(request, "exam.dentalConditions"));
        // Kết quả cận lâm sàng, kết luận và thông tin người lập/đọc phiếu.
        exam.setLaboratoryResults(param(request, "exam.laboratoryResults"));
        exam.setOverallConclusion(param(request, "exam.overallConclusion"));
        exam.setHealthAdvice(param(request, "exam.healthAdvice"));
        exam.setExaminationDate(param(request, "exam.examinationDate"));
        exam.setRequesterName(param(request, "exam.requesterName"));
        exam.setExaminerName(param(request, "exam.examinerName"));
        return exam;
    }

    private UserSessionDTO sessionFamilyUser(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        // Không tạo session mới khi chưa đăng nhập; danh tính luôn lấy từ session đã xác thực.
        UserSessionDTO user = request.getSession(false) == null
                ? null : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        // Chỉ tài khoản FAMILY được quản lý hồ sơ người phụ thuộc qua route này.
        if (!"FAMILY".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        return user;
    }

    // Chuyển ID dạng chuỗi từ HTTP; lỗi định dạng được xử lý tại doGet/doPost.
    private int parseId(String value) { return Integer.parseInt(value); }
    // Đọc trường khám tùy chọn và quy đổi chuỗi rỗng thành null.
    private String param(HttpServletRequest request, String name) { return trimToNull(request.getParameter(name)); }
    // Giữ chuỗi rỗng cho trường bắt buộc để Service có thể trả thông báo phù hợp.
    private String trim(String value) { return value == null ? "" : value.trim(); }
    // Với trường tùy chọn, biến chuỗi rỗng sau chuẩn hóa thành null.
    private String trimToNull(String value) { String valueTrimmed = trim(value); return valueTrimmed.isEmpty() ? null : valueTrimmed; }
}
