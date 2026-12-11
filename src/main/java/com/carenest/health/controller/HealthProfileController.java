package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.health.dto.HealthExaminationDTO;
import com.carenest.health.dto.HealthProfileDTO;
import com.carenest.health.service.HealthProfileService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Nhận request UC-05, chuyển dữ liệu qua DTO và gọi Service xử lý nghiệp vụ. */
@WebServlet(name = "HealthProfileController", urlPatterns = {
    "/customer/health", "/caregiver/health-profile", "/family/recipients"
})
public class HealthProfileController extends HttpServlet {

    // JSP hiển thị danh sách hồ sơ và form thêm/sửa.
    private static final String VIEW = "/WEB-INF/views/customer/health.jsp";

    // Service là tầng trung gian giữa Controller và DAO.
    private final HealthProfileService profileService = new HealthProfileService();

    // GET /customer/health: tải danh sách, hoặc mở form theo action=new/edit.
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/caregiver/health-profile".equals(request.getServletPath())) {
            showAssignedCaregiverProfile(request, response);
            return;
        }
        if ("/family/recipients".equals(request.getServletPath())) {
            showFamilyRecipients(request, response);
            return;
        }
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;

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
        if ("/caregiver/health-profile".equals(request.getServletPath())) {
            saveCaregiverNote(request, response);
            return;
        }
        if ("/family/recipients".equals(request.getServletPath())) {
            saveFamilyRecipient(request, response);
            return;
        }
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        request.setCharacterEncoding("UTF-8");
        // Có recipientId nghĩa là sửa; không có nghĩa là tạo hồ sơ mới.
        boolean editing = request.getParameter("recipientId") != null
                && !request.getParameter("recipientId").isBlank();
        try {
            // Gom các trường form vào DTO trước khi gọi Service.
            HealthProfileDTO profile = readProfile(request, editing);
            String error = profileService.save(profile, user.getUserId(), user.getRole(), editing);
            if (error != null) {
                // Có lỗi nghiệp vụ thì giữ nguyên dữ liệu đã nhập và mở lại form.
                request.setAttribute("profiles", profileService.findProfiles(user.getUserId(), user.getRole()));
                request.setAttribute("profile", profile);
                request.setAttribute("editing", editing);
                request.setAttribute("isElderly", "ELDERLY".equalsIgnoreCase(user.getRole()));
                request.setAttribute("formError", error);
                request.getRequestDispatcher(VIEW).forward(request, response);
                return;
            }
            // Dùng redirect sau khi lưu để tránh gửi lại form khi người dùng refresh.
            response.sendRedirect(request.getContextPath() + "/customer/health?saved=1");
        } catch (DateTimeParseException | NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/customer/health?error=invalidData");
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Unable to save health profile", e);
        }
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
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            request.setAttribute("profile", profile);
            request.setAttribute("bookingId", bookingId);
            request.setAttribute("caregiverNote", profileService.findCaregiverNote(
                    bookingId, user.getUserId(), user.getRole()));
            request.getRequestDispatcher("/WEB-INF/views/caregiver/health-profile.jsp").forward(request, response);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (SQLException e) {
            throw new ServletException("Unable to load assigned care health profile", e);
        }
    }

    private void saveCaregiverNote(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        UserSessionDTO user = sessionUser(request, response);
        if (user == null) return;
        if (!"CAREGIVER".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        request.setCharacterEncoding("UTF-8");
        try {
            int bookingId = parseId(request.getParameter("bookingId"));
            boolean saved = profileService.saveCaregiverNote(bookingId, user.getUserId(),
                    request.getParameter("caregiverNote"), user.getRole());
            response.sendRedirect(request.getContextPath() + "/caregiver/health-profile?bookingId="
                    + bookingId + "&note=" + (saved ? "saved" : "invalid"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Unable to save caregiver shift note", e);
        }
    }

    private void showFamilyRecipients(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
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
        UserSessionDTO user = sessionUser(request, response);
        if (user == null) return;
        if (!"FAMILY".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        request.setCharacterEncoding("UTF-8");
        try {
            if ("delete".equals(request.getParameter("action"))) {
                int recipientId = parseId(request.getParameter("recipientId"));
                boolean deleted = profileService.deleteFamilyDependent(recipientId, user.getUserId(), user.getRole());
                response.sendRedirect(request.getContextPath() + "/family/recipients?result="
                        + (deleted ? "deleted" : "inUse"));
                return;
            }
            boolean editing = "update".equals(request.getParameter("action"));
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
