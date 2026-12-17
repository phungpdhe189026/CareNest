package com.carenest.auth.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.auth.service.AuthService;
import com.carenest.auth.service.AuthService.OtpSendResult;
import com.carenest.auth.service.OtpDeliveryService.Channel;
import com.carenest.common.entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Passwordless OTP Login controller (UC-02 friendly mode for Elderly &amp; Family customers).
 * Routes SMS OTP via TextBee for phone numbers and Email OTP via Gmail SMTP for email addresses.
 */
@WebServlet(name = "LoginOtpController", urlPatterns = {"/login-otp"})
public class LoginOtpController extends HttpServlet {

    private static final String OTP_USER_ID_ATTR = "otpLoginUserId";
    private static final String OTP_TARGET_ATTR = "otpLoginTarget";
    private static final String OTP_CHANNEL_ATTR = "otpLoginChannel";
    private static final String OTP_FAIL_ATTR = "otpLoginFailCount";
    private static final String OTP_LAST_SENT_ATTR = "otpLoginLastSent";

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO currentUser = AuthSessionHelper.getCurrentUser(request);
        if (currentUser != null) {
            response.sendRedirect(request.getContextPath() + currentUser.getDashboardPath());
            return;
        }
        HttpSession session = request.getSession(false);
        String step = request.getParameter("step");
        if ("verify".equals(step) && session != null && session.getAttribute(OTP_TARGET_ATTR) != null) {
            AuthSessionHelper.forwardAuth(request, response, "login-otp-verify");
            return;
        }
        AuthSessionHelper.forwardAuth(request, response, "login-otp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if ("verify".equals(action)) {
            handleVerifyOtp(request, response);
        } else {
            handleSendOtp(request, response);
        }
    }

    private void handleSendOtp(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(true);
        String identifier = request.getParameter("identifier");
        String trimmed = identifier != null ? identifier.trim() : "";
        request.setAttribute("prefillIdentifier", trimmed);

        String errorMode = session.getAttribute(OTP_TARGET_ATTR) != null ? "login-otp-verify" : "login-otp";
        boolean cooldownActive = AuthSessionHelper.isResendOnCooldown(session, OTP_LAST_SENT_ATTR);
        long cooldownSec = cooldownActive
                ? AuthSessionHelper.remainingCooldownSeconds(session, OTP_LAST_SENT_ATTR)
                : 0L;

        try {
            OtpSendResult res = authService.sendLoginOtp(trimmed, cooldownActive, cooldownSec);
            switch (res.outcome()) {
                case INVALID_FORMAT -> {
                    request.setAttribute("errorMessage", res.errorMessage());
                    AuthSessionHelper.forwardAuth(request, response, "login-otp");
                }
                case COOLDOWN, UNCONFIGURED -> {
                    request.setAttribute("errorMessage", res.errorMessage());
                    AuthSessionHelper.forwardAuth(request, response, errorMode);
                }
                case ROLE_RESTRICTED -> {
                    clearSessionState(session);
                    session.removeAttribute(OTP_LAST_SENT_ATTR);
                    request.setAttribute("errorMessage", res.errorMessage());
                    AuthSessionHelper.forwardAuth(request, response, "login");
                }
                case BLOCKED -> {
                    clearSessionState(session);
                    session.removeAttribute(OTP_LAST_SENT_ATTR);
                    request.setAttribute("errorMessage", res.errorMessage());
                    AuthSessionHelper.forwardAuth(request, response, "login-otp");
                }
                case DELIVERY_FAILED -> {
                    session.setAttribute(OTP_TARGET_ATTR, res.displayTarget());
                    session.setAttribute(OTP_CHANNEL_ATTR, res.channel().name());
                    session.removeAttribute(OTP_USER_ID_ATTR);
                    session.removeAttribute(OTP_LAST_SENT_ATTR);
                    request.setAttribute("errorMessage", res.errorMessage());
                    AuthSessionHelper.forwardAuth(request, response, errorMode);
                }
                case SENT_TO_USER, SENT_NO_USER -> {
                    session.setAttribute(OTP_TARGET_ATTR, res.displayTarget());
                    session.setAttribute(OTP_CHANNEL_ATTR, res.channel().name());
                    session.setAttribute(OTP_LAST_SENT_ATTR, LocalDateTime.now());
                    session.setAttribute(OTP_FAIL_ATTR, 0);
                    if (res.user() != null) {
                        session.setAttribute(OTP_USER_ID_ATTR, res.user().getUserId());
                    } else {
                        session.removeAttribute(OTP_USER_ID_ATTR);
                    }
                    String successText = res.channel() == Channel.EMAIL
                            ? "Nếu email hợp lệ, mã xác nhận 6 số đã được gửi qua Gmail (hiệu lực 5 phút)."
                            : "Nếu số điện thoại hợp lệ, tin nhắn SMS chứa mã xác nhận 6 số đã được gửi (hiệu lực 5 phút).";
                    request.setAttribute("successMessage", successText);
                    AuthSessionHelper.forwardAuth(request, response, "login-otp-verify");
                }
            }
        } catch (SQLException e) {
            throw new ServletException("Database error generating login OTP", e);
        }
    }

    private void handleVerifyOtp(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(OTP_TARGET_ATTR) == null) {
            response.sendRedirect(request.getContextPath() + "/login-otp");
            return;
        }

        String inputOtp = request.getParameter("otpCode");
        boolean rememberMe = AuthSessionHelper.isRememberRequested(request);
        request.setAttribute("prefillRememberMe", rememberMe);
        Integer targetUserId = (Integer) session.getAttribute(OTP_USER_ID_ATTR);

        try {
            User user = authService.verifyLoginOtpAndFetchUser(targetUserId, inputOtp);
            if (user == null) {
                int fails = AuthSessionHelper.recordFailure(session, OTP_FAIL_ATTR, null);
                if (fails >= AuthSessionHelper.MAX_ATTEMPTS) {
                    if (targetUserId != null) {
                        authService.clearOtp(targetUserId);
                    }
                    clearSessionState(session);
                    request.setAttribute("errorMessage", targetUserId == null
                            ? "Bạn đã nhập sai mã xác nhận quá 5 lần. Vui lòng yêu cầu gửi lại mã mới."
                            : "Bạn đã nhập sai mã xác nhận quá 5 lần. Mã cũ đã bị hủy, vui lòng gửi lại mã mới.");
                    AuthSessionHelper.forwardAuth(request, response, "login-otp");
                    return;
                }
                request.setAttribute("errorMessage", targetUserId == null
                        ? "Mã xác nhận không đúng hoặc đã hết hạn."
                        : "Mã xác nhận không đúng hoặc đã quá hạn 5 phút.");
                AuthSessionHelper.forwardAuth(request, response, "login-otp-verify");
                return;
            }

            clearSessionState(session);
            session.removeAttribute(OTP_LAST_SENT_ATTR);
            AuthSessionHelper.completeLogin(request, response, user,
                    "Đăng nhập nhanh thành công! Chào mừng " + user.getFullName() + ".", rememberMe);
        } catch (SQLException e) {
            throw new ServletException("Database error verifying login OTP", e);
        }
    }

    private void clearSessionState(HttpSession session) {
        session.removeAttribute(OTP_USER_ID_ATTR);
        session.removeAttribute(OTP_TARGET_ATTR);
        session.removeAttribute(OTP_CHANNEL_ATTR);
        session.removeAttribute(OTP_FAIL_ATTR);
    }
}
