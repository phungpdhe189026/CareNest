package com.carenest.auth.controller;

import com.carenest.loyalty.controller.LoyaltyView;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.auth.service.AuthService;
import com.carenest.auth.service.AuthService.ProfileUpdateResult;
import com.carenest.auth.service.AuthService.ServiceResult;
import com.carenest.common.util.RememberMeUtil;
import com.carenest.health.dto.HealthExaminationDTO;
import com.carenest.health.dto.HealthProfileDTO;
import com.carenest.health.service.HealthProfileService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Manages authenticated user personal profile &amp; password changes (UC-03).
 */
@WebServlet(name = "ProfileController", urlPatterns = {"/profile"})
public class ProfileController extends HttpServlet {

    private final AuthService authService = new AuthService();
    // Service hồ sơ sức khỏe được dùng tại phần thông tin hành chính của ELDERLY.
    private final HealthProfileService healthProfileService = new HealthProfileService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Trang tài khoản luôn hiển thị thông tin account; riêng ELDERLY
        // được tải thêm CCCD/ngày cấp/nơi cấp/nghề nghiệp từ hồ sơ sức khỏe.
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session == null ? null : (UserSessionDTO) session.getAttribute("currentUser");
        try {
            populateProfileViewModel(request, user);
        } catch (SQLException e) {
            throw new ServletException("Unable to load profile view context", e);
        }
        request.getRequestDispatcher("/WEB-INF/views/common/profile.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        UserSessionDTO sessionUser = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (sessionUser == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String action = request.getParameter("action");
        // Chỉ action updateHealthIdentity thuộc phần hồ sơ sức khỏe của TruongND;
        // các action cập nhật account và mật khẩu giữ nguyên luồng Auth hiện tại.
        if ("updateHealthIdentity".equals(action)) {
            handleUpdateHealthIdentity(request, response, sessionUser);
        } else if ("changePassword".equals(action)) {
            handleChangePassword(request, response, session, sessionUser);
        } else {
            handleUpdateProfile(request, response, session, sessionUser);
        }
    }

    private void populateProfileViewModel(HttpServletRequest request, UserSessionDTO user) throws SQLException {
        boolean elderly = user != null && "ELDERLY".equalsIgnoreCase(user.getRole());
        request.setAttribute("isElderlyProfile", elderly);
        if (elderly || (user != null && "FAMILY".equals(user.getRole()))) {
            LoyaltyView.load(request, user.getUserId(), null);
        }
        if (elderly) {
            List<HealthProfileDTO> profiles = healthProfileService.findProfiles(user.getUserId(), user.getRole());
            request.setAttribute("personalHealthProfile", profiles.isEmpty() ? null : profiles.get(0));
        }
    }

    private void populateProfileViewModelSafely(HttpServletRequest request, UserSessionDTO user) {
        try {
            populateProfileViewModel(request, user);
        } catch (SQLException ignored) {
            request.setAttribute("isElderlyProfile", user != null && "ELDERLY".equalsIgnoreCase(user.getRole()));
        }
    }

    private void handleUpdateHealthIdentity(HttpServletRequest request, HttpServletResponse response,
                                            UserSessionDTO sessionUser)
            throws ServletException, IOException {
        // Chặn FAMILY/các vai trò khác tự sửa thông tin hành chính của hồ sơ ELDERLY.
        if (!"ELDERLY".equalsIgnoreCase(sessionUser.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            List<HealthProfileDTO> profiles = healthProfileService.findProfiles(
                    sessionUser.getUserId(), sessionUser.getRole());
            if (profiles.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/customer/health?action=new");
                return;
            }
            HealthProfileDTO profile = profiles.get(0);
            // Cập nhật riêng các trường hành chính, giữ nguyên những dữ liệu sức khỏe khác.
            HealthExaminationDTO examination = profile.getExamination();
            examination.setIdentityNumber(trimToNull(request.getParameter("identityNumber")));
            examination.setIdentityIssueDate(trimToNull(request.getParameter("identityIssueDate")));
            examination.setIdentityIssuePlace(trimToNull(request.getParameter("identityIssuePlace")));
            examination.setOccupation(trimToNull(request.getParameter("occupation")));

            // Dùng lại Service hồ sơ để kiểm tra dữ liệu/quyền và lưu entity qua DAO.
            String error = healthProfileService.save(profile, sessionUser.getUserId(), sessionUser.getRole(), true);
            if (error != null) {
                populateProfileViewModelSafely(request, sessionUser);
                request.setAttribute("isElderlyProfile", true);
                request.setAttribute("personalHealthProfile", profile);
                request.setAttribute("healthIdentityError", error);
                request.getRequestDispatcher("/WEB-INF/views/common/profile.jsp").forward(request, response);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/profile?healthIdentitySaved=1");
        } catch (SQLException e) {
            throw new ServletException("Unable to update personal administrative information", e);
        }
    }

    private String trimToNull(String value) {
        // Chuỗi trống lưu thành null để dữ liệu không chứa giá trị chỉ có khoảng trắng.
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private void handleUpdateProfile(HttpServletRequest request, HttpServletResponse response,
                                     HttpSession session, UserSessionDTO sessionUser)
            throws ServletException, IOException {
        String fullName = request.getParameter("fullName");
        String rawPhone = request.getParameter("phone");
        String phone = authService.normalizePhone(rawPhone);
        String rawEmail = request.getParameter("email");
        String email = rawEmail != null ? rawEmail.trim() : "";
        boolean easyMode = sessionUser.isEasyModeAllowed()
                && ("on".equals(request.getParameter("easyMode")) || "true".equals(request.getParameter("easyMode")));

        request.setAttribute("prefillFullName", fullName != null ? fullName.trim() : "");
        request.setAttribute("prefillPhone", phone);
        request.setAttribute("prefillEmail", email);
        request.setAttribute("prefillEasyMode", easyMode);

        try {
            ProfileUpdateResult result = authService.updateProfile(
                    sessionUser.getUserId(), fullName, rawPhone, rawEmail, easyMode);
            if (!result.ok()) {
                forwardProfileError(request, response, sessionUser, result.errorMessage());
                return;
            }

            UserSessionDTO refreshedSessionUser = UserSessionDTO.fromEntity(result.refreshedUser());
            session.setAttribute("currentUser", refreshedSessionUser);
            session.setAttribute("easyMode", refreshedSessionUser.isEasyMode());
            session.setAttribute("flashSuccess", "Đã cập nhật hồ sơ cá nhân thành công.");
            response.sendRedirect(request.getContextPath() + "/profile");
        } catch (SQLException e) {
            throw new ServletException("Database error updating profile", e);
        }
    }

    private void forwardProfileError(HttpServletRequest request, HttpServletResponse response,
                                     UserSessionDTO sessionUser, String message)
            throws ServletException, IOException {
        populateProfileViewModelSafely(request, sessionUser);
        request.setAttribute("profileError", message);
        request.getRequestDispatcher("/WEB-INF/views/common/profile.jsp").forward(request, response);
    }

    private void handleChangePassword(HttpServletRequest request, HttpServletResponse response,
                                      HttpSession session, UserSessionDTO sessionUser)
            throws ServletException, IOException {
        String currentPassword = request.getParameter("currentPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        try {
            ServiceResult result = authService.changePassword(
                    sessionUser.getUserId(), currentPassword, newPassword, confirmPassword);
            if (!result.ok()) {
                populateProfileViewModelSafely(request, sessionUser);
                request.setAttribute("passwordError", result.message());
                request.getRequestDispatcher("/WEB-INF/views/common/profile.jsp").forward(request, response);
                return;
            }

            RememberMeUtil.clearCookie(request, response);
            session.setAttribute("flashSuccess", "Đổi mật khẩu thành công.");
            response.sendRedirect(request.getContextPath() + "/profile");
        } catch (SQLException e) {
            throw new ServletException("Database error changing password", e);
        }
    }
}
