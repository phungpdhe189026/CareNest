package com.carenest.auth.controller;

import com.carenest.auth.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Step 2 of UC-04: Verifies the 6-digit OTP code with expiry and attempt limits.
 */
@WebServlet(name = "VerifyOtpController", urlPatterns = {"/verify-otp"})
public class VerifyOtpController extends HttpServlet {

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(ForgotPasswordController.RESET_TARGET_INPUT_ATTR) == null) {
            response.sendRedirect(request.getContextPath() + "/forgot-password");
            return;
        }
        AuthSessionHelper.forwardAuth(request, response, "verify-otp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(ForgotPasswordController.RESET_TARGET_INPUT_ATTR) == null) {
            response.sendRedirect(request.getContextPath() + "/forgot-password");
            return;
        }

        String inputOtp = request.getParameter("otpCode");
        Integer targetUserId = (Integer) session.getAttribute(ForgotPasswordController.RESET_TARGET_ID_ATTR);
        try {
            if (!authService.verifyUserOtp(targetUserId, inputOtp)) {
                handleFailedOtp(request, response, session, targetUserId);
                return;
            }

            session.setAttribute(ForgotPasswordController.RESET_VERIFIED_ID_ATTR, targetUserId);
            response.sendRedirect(request.getContextPath() + "/reset-password");
        } catch (SQLException e) {
            throw new ServletException("Database error verifying reset OTP", e);
        }
    }

    private void handleFailedOtp(HttpServletRequest request, HttpServletResponse response,
                                 HttpSession session, Integer targetUserId)
            throws ServletException, IOException, SQLException {
        int fails = AuthSessionHelper.recordFailure(session, ForgotPasswordController.RESET_OTP_FAIL_ATTR, null);
        if (fails >= AuthSessionHelper.MAX_ATTEMPTS) {
            if (targetUserId != null) {
                authService.clearOtp(targetUserId);
            }
            session.removeAttribute(ForgotPasswordController.RESET_TARGET_ID_ATTR);
            session.removeAttribute(ForgotPasswordController.RESET_TARGET_INPUT_ATTR);
            session.removeAttribute(ForgotPasswordController.RESET_TARGET_CHANNEL_ATTR);
            request.setAttribute("errorMessage", "Bạn đã nhập sai mã xác nhận quá 5 lần. Vui lòng yêu cầu gửi lại mã mới.");
            AuthSessionHelper.forwardAuth(request, response, "forgot");
            return;
        }
        request.setAttribute("errorMessage", "Mã xác nhận không đúng hoặc đã hết hạn 5 phút.");
        AuthSessionHelper.forwardAuth(request, response, "verify-otp");
    }
}
