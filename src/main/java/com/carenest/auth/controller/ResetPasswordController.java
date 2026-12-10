package com.carenest.auth.controller;

import com.carenest.auth.dao.AuthDAO;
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
 * Step 3 of UC-04: Sets a new password after OTP verification and invalidates the OTP.
 */
@WebServlet(name = "ResetPasswordController", urlPatterns = {"/reset-password"})
public class ResetPasswordController extends HttpServlet {

    private final AuthDAO authDAO = new AuthDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(ForgotPasswordController.RESET_VERIFIED_ID_ATTR) == null) {
            response.sendRedirect(request.getContextPath() + "/forgot-password");
            return;
        }
        AuthSessionHelper.forwardAuth(request, response, "reset");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Integer verifiedUserId = session != null
                ? (Integer) session.getAttribute(ForgotPasswordController.RESET_VERIFIED_ID_ATTR)
                : null;
        if (verifiedUserId == null) {
            response.sendRedirect(request.getContextPath() + "/forgot-password");
            return;
        }

        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        try {
            User user = authDAO.findById(verifiedUserId);
            if (user == null || user.isBlocked() || !"ACTIVE".equals(user.getStatus())) {
                session.invalidate();
                RememberMeUtil.clearCookie(request, response);
                response.sendRedirect(request.getContextPath() + "/login?error=blocked");
                return;
            }

            String pwdError = PasswordUtil.validatePasswordForRole(newPassword, user.getRole(), user.getPhone());
            if (pwdError != null) {
                request.setAttribute("errorMessage", pwdError);
                AuthSessionHelper.forwardAuth(request, response, "reset");
                return;
            }
            if (!newPassword.equals(confirmPassword)) {
                request.setAttribute("errorMessage", "Mật khẩu xác nhận không khớp.");
                AuthSessionHelper.forwardAuth(request, response, "reset");
                return;
            }

            authDAO.updatePasswordAndClearOtp(verifiedUserId, PasswordUtil.hashPassword(newPassword));
            clearResetSession(session);
            RememberMeUtil.clearCookie(request, response);
            response.sendRedirect(request.getContextPath() + "/login?msg=reset_success");
        } catch (SQLException e) {
            throw new ServletException("Database error resetting password", e);
        }
    }

    private void clearResetSession(HttpSession session) {
        session.removeAttribute(ForgotPasswordController.RESET_VERIFIED_ID_ATTR);
        session.removeAttribute(ForgotPasswordController.RESET_TARGET_ID_ATTR);
        session.removeAttribute(ForgotPasswordController.RESET_TARGET_INPUT_ATTR);
        session.removeAttribute(ForgotPasswordController.RESET_TARGET_CHANNEL_ATTR);
        session.removeAttribute(ForgotPasswordController.RESET_LAST_SENT_ATTR);
        session.removeAttribute(ForgotPasswordController.RESET_OTP_FAIL_ATTR);
    }
}
