package com.carenest.auth.controller;

import com.carenest.auth.dao.AuthDAO;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.auth.service.OtpDeliveryService;
import com.carenest.common.entity.User;
import com.carenest.common.util.PasswordUtil;
import com.carenest.common.util.RememberMeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Manages authenticated user personal profile &amp; password changes (UC-03).
 */
@WebServlet(name = "ProfileController", urlPatterns = {"/profile"})
public class ProfileController extends HttpServlet {

    private final AuthDAO authDAO = new AuthDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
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
        if ("changePassword".equals(action)) {
            handleChangePassword(request, response, session, sessionUser);
        } else {
            handleUpdateProfile(request, response, session, sessionUser);
        }
    }

    private void handleUpdateProfile(HttpServletRequest request, HttpServletResponse response,
                                     HttpSession session, UserSessionDTO sessionUser)
            throws ServletException, IOException {
        String fullName = request.getParameter("fullName");
        String phone = AuthDAO.normalizePhone(request.getParameter("phone"));
        String rawEmail = request.getParameter("email");
        String email = rawEmail != null ? rawEmail.trim() : "";
        boolean easyMode = "on".equals(request.getParameter("easyMode")) || "true".equals(request.getParameter("easyMode"));

        request.setAttribute("prefillFullName", fullName != null ? fullName.trim() : "");
        request.setAttribute("prefillPhone", phone);
        request.setAttribute("prefillEmail", email);
        request.setAttribute("prefillEasyMode", easyMode);

        if (fullName == null || fullName.trim().length() < 2) {
            forwardProfileError(request, response, "Vui lòng nhập họ và tên hợp lệ.");
            return;
        }
        if (!OtpDeliveryService.isValidVnPhone(phone)) {
            forwardProfileError(request, response, "Số điện thoại phải bắt đầu bằng số 0 và gồm 10–11 chữ số.");
            return;
        }
        if (email.isEmpty()) {
            forwardProfileError(request, response, "Vui lòng nhập địa chỉ Email (bắt buộc để nhận mã OTP và khôi phục mật khẩu).");
            return;
        }
        if (!OtpDeliveryService.isValidEmail(email)) {
            forwardProfileError(request, response, "Định dạng email không hợp lệ (ví dụ: ten@gmail.com).");
            return;
        }

        try {
            if (authDAO.existsByPhoneExcludingUser(phone, sessionUser.getUserId())) {
                forwardProfileError(request, response, "Số điện thoại này đã được tài khoản khác sử dụng.");
                return;
            }
            if (authDAO.existsByEmailExcludingUser(email, sessionUser.getUserId())) {
                forwardProfileError(request, response, "Email này đã được tài khoản khác sử dụng.");
                return;
            }

            authDAO.updateProfile(sessionUser.getUserId(), fullName, phone, email, easyMode);
            User refreshed = authDAO.findById(sessionUser.getUserId());
            session.setAttribute("currentUser", UserSessionDTO.fromEntity(refreshed));
            session.setAttribute("easyMode", easyMode);
            session.setAttribute("flashSuccess", "Đã cập nhật hồ sơ cá nhân thành công.");
            response.sendRedirect(request.getContextPath() + "/profile");
        } catch (SQLException e) {
            throw new ServletException("Database error updating profile", e);
        }
    }

    private void forwardProfileError(HttpServletRequest request, HttpServletResponse response, String message)
            throws ServletException, IOException {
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
            User user = authDAO.findById(sessionUser.getUserId());
            if (user == null || !PasswordUtil.verifyPassword(currentPassword, user.getPasswordHash())) {
                request.setAttribute("passwordError", "Mật khẩu hiện tại không đúng.");
                request.getRequestDispatcher("/WEB-INF/views/common/profile.jsp").forward(request, response);
                return;
            }
            if (currentPassword.equals(newPassword)) {
                request.setAttribute("passwordError", "Mật khẩu mới không được trùng với mật khẩu hiện tại.");
                request.getRequestDispatcher("/WEB-INF/views/common/profile.jsp").forward(request, response);
                return;
            }

            String pwdError = PasswordUtil.validatePasswordForRole(newPassword, user.getRole(), user.getPhone());
            if (pwdError != null) {
                request.setAttribute("passwordError", pwdError);
                request.getRequestDispatcher("/WEB-INF/views/common/profile.jsp").forward(request, response);
                return;
            }
            if (!newPassword.equals(confirmPassword)) {
                request.setAttribute("passwordError", "Mật khẩu xác nhận không khớp.");
                request.getRequestDispatcher("/WEB-INF/views/common/profile.jsp").forward(request, response);
                return;
            }

            authDAO.updatePassword(user.getUserId(), PasswordUtil.hashPassword(newPassword));
            RememberMeUtil.clearCookie(request, response);
            session.setAttribute("flashSuccess", "Đổi mật khẩu thành công.");
            response.sendRedirect(request.getContextPath() + "/profile");
        } catch (SQLException e) {
            throw new ServletException("Database error changing password", e);
        }
    }
}
