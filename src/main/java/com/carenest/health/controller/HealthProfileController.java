package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.entity.Caregiver;
import com.carenest.health.dto.HealthExaminationDTO;
import com.carenest.health.dto.HealthProfileDTO;
import com.carenest.health.service.MedicationReminderService;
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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Nhận request UC-05, chuyển dữ liệu qua DTO và gọi Service xử lý nghiệp vụ. */
@WebServlet(name = "HealthProfileController", urlPatterns = {
    "/customer/health", "/caregiver/health-profile", "/family/recipients"
})
@MultipartConfig(maxFileSize = 5L * 1024 * 1024, maxRequestSize = 7L * 1024 * 1024)
public class HealthProfileController extends HttpServlet {

    // JSP hiển thị danh sách hồ sơ và form thêm/sửa.
    private static final String VIEW = "/WEB-INF/views/customer/health.jsp";
    private static final long MAX_PDF_BYTES = 5L * 1024 * 1024;

    // Service là tầng trung gian giữa Controller và DAO.
    private final HealthProfileService profileService = new HealthProfileService();
    private final MedicationReminderService medicationReminderService = new MedicationReminderService();

    // GET /customer/health: tải danh sách, hoặc mở form theo action=new/edit.
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/caregiver/health-profile".equals(request.getServletPath())) {
            showAssignedCaregiverProfile(request, response);
            return;
        }
        if ("/family/recipients".equals(request.getServletPath())) {
            // Trang người phụ thuộc có JSP và quyền truy cập riêng của FAMILY.
            showFamilyRecipients(request, response);
            return;
        }
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;

        if ("downloadPdf".equals(request.getParameter("action"))) {
            downloadHealthPdf(request, response, user);
            return;
        }

        try {
            // Lấy hồ sơ đúng chủ sở hữu; Service trả về DTO để JSP không dùng entity database.
            List<HealthProfileDTO> profiles = profileService.findProfiles(user.getUserId(), user.getRole());
            request.setAttribute("profiles", profiles);
            request.setAttribute("isElderly", "ELDERLY".equalsIgnoreCase(user.getRole()));
            String action = request.getParameter("action");
            if ("new".equals(action)) {
                // Người cao tuổi chỉ có một hồ sơ cá nhân; người nhà có thể thêm hồ sơ phụ thuộc.
                if (!profileService.canCreateProfile(user.getUserId(), user.getRole())) {
                    response.sendRedirect(request.getContextPath() + "/customer/health?error=alreadyExists");
                    return;
                }
                request.setAttribute("profile", new HealthProfileDTO());
                request.setAttribute("editing", false);
            } else if ("edit".equals(action)) {
                // Chỉ tải hồ sơ sửa nếu hồ sơ đó thuộc tài khoản hiện tại.
                HealthProfileDTO profile = profileService.findProfile(
                        parseId(request.getParameter("id")), user.getUserId(), user.getRole());
                if (profile == null) {
                    response.sendRedirect(request.getContextPath() + "/customer/health?error=notFound");
                    return;
                }
                request.setAttribute("profile", profile);
                request.setAttribute("editing", true);
            }
            // Chuyển dữ liệu đã chuẩn bị sang JSP để dựng giao diện.
            request.getRequestDispatcher(VIEW).forward(request, response);
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/customer/health?error=notFound");
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Unable to load health profiles", e);
        }
    }

    // POST /customer/health: nhận form rồi yêu cầu Service kiểm tra và lưu.
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
if ("/family/recipients".equals(request.getServletPath())) {
            // POST ở route này tạo/sửa/xóa hồ sơ phụ thuộc, không phải hồ sơ cá nhân ELDERLY.
            saveFamilyRecipient(request, response);
            return;
        }
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        request.setCharacterEncoding("UTF-8");
        boolean editing = false;
        HealthProfileDTO profile = null;
        try {
            // Có recipientId nghĩa là sửa; không có nghĩa là tạo hồ sơ mới.
            editing = request.getParameter("recipientId") != null
                    && !request.getParameter("recipientId").isBlank();
            // Gom các trường form vào DTO trước khi gọi Service.
            profile = readProfile(request, editing);
            Part pdfPart = request.getPart("healthPdf");
            if (pdfPart != null && pdfPart.getSize() > 0) {
                if (pdfPart.getSize() > MAX_PDF_BYTES) {
                    forwardFormError(request, response, user, profile, editing,
                            "Phiếu khám phải là tệp PDF hợp lệ, tối đa 5 MB.");
                    return;
                }
                byte[] pdfBytes;
                try (var input = pdfPart.getInputStream()) {
                    pdfBytes = input.readAllBytes();
                }
                if (pdfBytes.length < 5 || pdfBytes.length > MAX_PDF_BYTES
                        || pdfBytes[0] != '%' || pdfBytes[1] != 'P' || pdfBytes[2] != 'D'
                        || pdfBytes[3] != 'F' || pdfBytes[4] != '-') {
                    forwardFormError(request, response, user, profile, editing,
                            "Phiếu khám phải là tệp PDF hợp lệ, tối đa 5 MB.");
                    return;
                }
                profile.setHealthPdf(pdfBytes);
                String submittedName = pdfPart.getSubmittedFileName();
                String safeName = submittedName == null ? "phieu-kham.pdf" : submittedName.replace('\\', '/');
                safeName = safeName.substring(safeName.lastIndexOf('/') + 1)
                        .replaceAll("[\\r\\n\\\"/]+", "_");
                profile.setHealthPdfFileName(safeName.length() > 255
                        ? safeName.substring(safeName.length() - 255) : safeName);
            }
            String error = profileService.save(profile, user.getUserId(), user.getRole(), editing);
            if (error != null) {
                forwardFormError(request, response, user, profile, editing, error);
                return;
            }
            // Nếu hồ sơ có thuốc, tự đồng bộ thuốc và giờ ghi rõ trên phiếu sang UC nhắc thuốc.
            HealthExaminationDTO examination = profile.getExamination();
            if (examination != null && examination.getCurrentMedications() != null
                    && !examination.getCurrentMedications().isBlank()) {
                try {
                    int synced = medicationReminderService.syncFromHealthProfile(profile.getRecipientId(),
                            user.getUserId(), user.getRole(), examination.getCurrentMedications(),
                            examination.getMedicationDosage(), examination.getMedicationTiming());
                    if (synced > 0) {
                        response.sendRedirect(request.getContextPath() + "/customer/health?saved=1&medicationImport=synced");
                        return;
                    }
                    if (synced == 0) {
                        getServletContext().log("Medication import found no writable reminder for recipientId="
                                + profile.getRecipientId() + ", role=" + user.getRole());
                    }
                    String result = switch (synced) {
                        case -1 -> "noClockTime";
                        case -2 -> "missingDosage";
                        case -3 -> "medicationTooLong";
                        case -4, 0 -> "recipientUnavailable";
                        default -> "failed";
                    };
                    response.sendRedirect(request.getContextPath() + "/customer/health?saved=1&medicationImport=" + result);
                    return;
                } catch (SQLException syncError) {
                    getServletContext().log("Health profile saved, but medication reminders could not be synchronized.", syncError);
                    response.sendRedirect(request.getContextPath() + "/customer/health?saved=1&medicationImport=failed");
                    return;
                }
            }
            // Dùng redirect sau khi lưu để tránh gửi lại form khi người dùng refresh.
            response.sendRedirect(request.getContextPath() + "/customer/health?saved=1");
        } catch (IllegalStateException tooLarge) {
            response.sendRedirect(request.getContextPath() + "/customer/health?error=pdfTooLarge");
        } catch (DateTimeParseException | NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/customer/health?error=invalidData");
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Unable to save health profile", e);
        }
    }

    private void forwardFormError(HttpServletRequest request, HttpServletResponse response,
                                  UserSessionDTO user, HealthProfileDTO profile,
                                  boolean editing, String error)
            throws SQLException, ServletException, IOException {
        request.setAttribute("profiles", profileService.findProfiles(user.getUserId(), user.getRole()));
        request.setAttribute("profile", profile);
        request.setAttribute("editing", editing);
        request.setAttribute("isElderly", "ELDERLY".equalsIgnoreCase(user.getRole()));
        request.setAttribute("formError", error);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    // Luồng xem toàn bộ hồ sơ ở chế độ chỉ đọc cho điều dưỡng được phân công ca.
    private void showAssignedCaregiverProfile(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (!"CAREGIVER".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            int bookingId = parseId(request.getParameter("bookingId"));
            HealthProfileDTO profile = profileService.findForAssignedCaregiver(
                    bookingId, user.getUserId(), user.getRole());
            if (profile == null) {
                String contractType = profileService.findAssignedCaregiverContractType(
                        bookingId, user.getUserId(), user.getRole());
                if (contractType != null && !Caregiver.isLaborContract(contractType)) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    request.setAttribute("accessDenied", true);
                    request.setAttribute("bookingId", bookingId);
                    request.setAttribute("contractType", contractType);
                    request.getRequestDispatcher("/WEB-INF/views/caregiver/health-profile.jsp")
                            .forward(request, response);
                    return;
                }
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            request.setAttribute("profile", profile);
            request.setAttribute("bookingId", bookingId);
            request.getRequestDispatcher("/WEB-INF/views/caregiver/health-profile.jsp").forward(request, response);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (SQLException e) {
            throw new ServletException("Unable to load assigned care health profile", e);
        }
    }

    private void showFamilyRecipients(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Không tin role gửi từ form; đọc role từ session đăng nhập.
        UserSessionDTO user = sessionUser(request, response);
        if (user == null) return;
        if (!"FAMILY".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            request.setAttribute("recipientProfiles", profileService.findFamilyDependents(
                    user.getUserId(), user.getRole()));
            if ("new".equals(request.getParameter("action"))) {
                request.setAttribute("recipientProfile", new HealthProfileDTO());
            } else if ("edit".equals(request.getParameter("action"))) {
                HealthProfileDTO profile = profileService.findFamilyDependent(parseId(request.getParameter("id")),
                        user.getUserId(), user.getRole());
                if (profile == null) {
                    response.sendRedirect(request.getContextPath() + "/family/recipients?result=notFound");
                    return;
                }
                request.setAttribute("recipientProfile", profile);
            }
            request.getRequestDispatcher("/WEB-INF/views/family/recipients.jsp").forward(request, response);
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/family/recipients?result=notFound");
        } catch (SQLException e) {
            throw new ServletException("Unable to load dependent profiles", e);
        }
    }

    private void saveFamilyRecipient(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        // Xác minh đăng nhập và vai trò trước mọi thao tác thay đổi hồ sơ.
        UserSessionDTO user = sessionUser(request, response);
        if (user == null) return;
        if (!"FAMILY".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        request.setCharacterEncoding("UTF-8");
        try {
            if ("delete".equals(request.getParameter("action"))) {
                // Service/DAO chỉ xóa nếu hồ sơ đúng chủ sở hữu và chưa được booking/SOS sử dụng.
                int recipientId = parseId(request.getParameter("recipientId"));
                boolean deleted = profileService.deleteFamilyDependent(recipientId, user.getUserId(), user.getRole());
                response.sendRedirect(request.getContextPath() + "/family/recipients?result="
                        + (deleted ? "deleted" : "inUse"));
                return;
            }
            boolean editing = "update".equals(request.getParameter("action"));
            // Tạo DTO từ dữ liệu form rồi chuyển qua Service để kiểm tra và lưu.
            HealthProfileDTO profile = readFamilyRecipient(request, editing);
            String error = profileService.saveFamilyDependent(profile, user.getUserId(), user.getRole(), editing);
            response.sendRedirect(request.getContextPath() + "/family/recipients?result="
                    + (error == null ? (editing ? "updated" : "created") : "invalid"));
        } catch (DateTimeParseException | NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/family/recipients?result=invalid");
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Unable to save dependent profile", e);
        }
    }

    private HealthProfileDTO readFamilyRecipient(HttpServletRequest request, boolean editing) {
        // Biểu mẫu người phụ thuộc chỉ cập nhật thông tin cơ bản và vị trí chăm sóc.
        HealthProfileDTO profile = new HealthProfileDTO();
        if (editing) profile.setRecipientId(parseId(request.getParameter("recipientId")));
        profile.setFullName(trim(request.getParameter("fullName")));
        String dob = trim(request.getParameter("dob"));
        profile.setDob(dob.isEmpty() ? null : LocalDate.parse(dob));
        profile.setGender(trimToNull(request.getParameter("gender")));
        profile.setHomePhone(trimToNull(request.getParameter("homePhone")));
        profile.setAddress(trim(request.getParameter("address")));
        profile.setChronicConditions(trimToNull(request.getParameter("chronicConditions")));
        profile.setAllergies(trimToNull(request.getParameter("allergies")));
        profile.setHealthNotes(trimToNull(request.getParameter("healthNotes")));
        profile.setLat(Double.parseDouble(request.getParameter("lat")));
        profile.setLng(Double.parseDouble(request.getParameter("lng")));
        return profile;
    }

    private UserSessionDTO sessionUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Hàm dùng chung để lấy session; không tạo session mới nếu chưa đăng nhập.
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        return user;
    }

    // Lấy người dùng từ session và giới hạn quyền UC-05 cho FAMILY/ELDERLY.
    private UserSessionDTO currentUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Ngoài xác thực session, giới hạn route hồ sơ khách hàng cho hai role hợp lệ.
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        if (!"ELDERLY".equalsIgnoreCase(user.getRole()) && !"FAMILY".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        return user;
    }

    // Chuyển dữ liệu HTTP form sang DTO; Controller không tự ghi SQL/database.
    private void downloadHealthPdf(HttpServletRequest request, HttpServletResponse response, UserSessionDTO user)
            throws IOException, ServletException {
        try {
            int recipientId = parseId(request.getParameter("id"));
            HealthProfileDTO profile = profileService.findProfile(recipientId, user.getUserId(), user.getRole());
            if (profile == null || profile.getHealthPdf() == null || profile.getHealthPdf().length == 0) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            String name = profile.getHealthPdfFileName() == null ? "phieu-kham.pdf" : profile.getHealthPdfFileName();
            String encodedName = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
            response.setContentType("application/pdf");
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setHeader("Cache-Control", "private, no-store");
            response.setHeader("Content-Disposition", "inline; filename*=UTF-8''" + encodedName);
            response.setContentLength(profile.getHealthPdf().length);
            response.getOutputStream().write(profile.getHealthPdf());
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (SQLException e) {
            throw new ServletException("Unable to load saved health examination PDF", e);
        }
    }

    private HealthProfileDTO readProfile(HttpServletRequest request, boolean editing) {
        HealthProfileDTO r = new HealthProfileDTO();
        if (editing) r.setRecipientId(parseId(request.getParameter("recipientId")));
        r.setFullName(trim(request.getParameter("fullName")));
        String dob = trim(request.getParameter("dob"));
        r.setDob(dob.isEmpty() ? null : LocalDate.parse(dob));
        r.setGender(trimToNull(request.getParameter("gender")));
        r.setChronicConditions(trimToNull(request.getParameter("chronicConditions")));
        r.setAllergies(trimToNull(request.getParameter("allergies")));
        r.setHealthNotes(trimToNull(request.getParameter("healthNotes")));
        r.setAddress(trim(request.getParameter("address")));
        r.setLat(parseCoordinate(request.getParameter("lat"), 10.762622));
        r.setLng(parseCoordinate(request.getParameter("lng"), 106.660172));
        r.setHomePhone(trimToNull(request.getParameter("homePhone")));
        r.setNearestHospitalName(trimToNull(request.getParameter("nearestHospitalName")));
        r.setNearestHospitalPhone(trimToNull(request.getParameter("nearestHospitalPhone")));
        // Các mục chi tiết của mẫu khám được nhóm trong DTO con examination.
        HealthExaminationDTO exam = new HealthExaminationDTO();
        exam.setIdentityNumber(param(request, "exam.identityNumber"));
        exam.setIdentityIssueDate(param(request, "exam.identityIssueDate"));
        exam.setIdentityIssuePlace(param(request, "exam.identityIssuePlace"));
        exam.setOccupation(param(request, "exam.occupation"));
        exam.setEmergencyContactName(param(request, "exam.emergencyContactName"));
        exam.setEmergencyContactPhone(param(request, "exam.emergencyContactPhone"));
        exam.setFamilyHistory(param(request, "exam.familyHistory"));
        exam.setPersonalHistory(param(request, "exam.personalHistory"));
        exam.setVaccineBcg(param(request, "exam.vaccineBcg"));
        exam.setVaccineDpt(param(request, "exam.vaccineDpt"));
        exam.setVaccineMeasles(param(request, "exam.vaccineMeasles"));
        exam.setVaccineJapaneseEncephalitis(param(request, "exam.vaccineJapaneseEncephalitis"));
        exam.setVaccineHepatitisB(param(request, "exam.vaccineHepatitisB"));
        exam.setVaccineOther(param(request, "exam.vaccineOther"));
        exam.setCurrentIllness(param(request, "exam.currentIllness"));
        exam.setCurrentMedications(param(request, "exam.currentMedications"));
        exam.setMedicationDosage(param(request, "exam.medicationDosage"));
        exam.setMedicationTiming(param(request, "exam.medicationTiming"));
        exam.setHeightCm(param(request, "exam.heightCm"));
        exam.setWeightKg(param(request, "exam.weightKg"));
        exam.setPulse(param(request, "exam.pulse"));
        exam.setBloodPressure(param(request, "exam.bloodPressure"));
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
        exam.setLaboratoryResults(param(request, "exam.laboratoryResults"));
        exam.setOverallConclusion(param(request, "exam.overallConclusion"));
        exam.setHealthAdvice(param(request, "exam.healthAdvice"));
        exam.setExaminationDate(param(request, "exam.examinationDate"));
        exam.setRequesterName(param(request, "exam.requesterName"));
        exam.setExaminerName(param(request, "exam.examinerName"));
        r.setExamination(exam);
        return r;
    }

    // Chuẩn hóa một trường của form chi tiết; chuỗi trống được lưu thành null.
    private String param(HttpServletRequest request, String name) {
        return trimToNull(request.getParameter(name));
    }

    private int parseId(String value) { return Integer.parseInt(value); }
    private double parseCoordinate(String value, double fallback) {
        return value == null || value.isBlank() ? fallback : Double.parseDouble(value);
    }
    private String trim(String value) { return value == null ? "" : value.trim(); }
    private String trimToNull(String value) { String v = trim(value); return v.isEmpty() ? null : v; }
}
