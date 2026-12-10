package com.carenest.auth.controller;

import com.carenest.auth.dao.AuthDAO;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.auth.service.OtpDeliveryService;
import com.carenest.auth.service.OtpDeliveryService.Channel;
import com.carenest.common.entity.User;
import com.carenest.common.util.OtpDeliveryException;
import com.carenest.common.util.OtpUtil;
import com.carenest.common.util.PasswordUtil;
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

    private final AuthDAO authDAO = new AuthDAO();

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

        Channel channel = OtpDeliveryService.detectChannel(trimmed);
        String formatError = OtpDeliveryService.validateIdentifierFormat(trimmed, channel);
        if (formatError != null) {
            request.setAttribute("errorMessage", formatError);
            AuthSessionHelper.forwardAuth(request, response, "login-otp");
            return;
        }

        if (AuthSessionHelper.isResendOnCooldown(session, OTP_LAST_SENT_ATTR)) {
            long sec = AuthSessionHelper.remainingCooldownSeconds(session, OTP_LAST_SENT_ATTR);
            request.setAttribute("errorMessage", "Vui lòng đợi " + sec + " giây trước khi yêu cầu gửi lại mã mới.");
            AuthSessionHelper.forwardAuth(request, response, errorMode);
            return;
        }

        if (!OtpDeliveryService.isChannelConfigured(channel)) {
            request.setAttribute("errorMessage", OtpDeliveryService.getUnconfiguredMessage(channel));
            AuthSessionHelper.forwardAuth(request, response, errorMode);
            return;
        }

        String displayTarget = channel == Channel.SMS ? AuthDAO.normalizePhone(trimmed) : trimmed;

        try {
            User user = authDAO.findByPhoneOrEmail(trimmed);
            session.setAttribute(OTP_TARGET_ATTR, displayTarget);
            session.setAttribute(OTP_CHANNEL_ATTR, channel.name());
            session.setAttribute(OTP_LAST_SENT_ATTR, LocalDateTime.now());
            session.setAttribute(OTP_FAIL_ATTR, 0);

            if (user != null) {
                if (!"ELDERLY".equals(user.getRole()) && !"FAMILY".equals(user.getRole())) {
                    clearSessionState(session);
                    session.removeAttribute(OTP_LAST_SENT_ATTR);
                    request.setAttribute("errorMessage",
                            "Tài khoản nhân sự vận hành vui lòng sử dụng tab Đăng nhập bằng Mật khẩu để đảm bảo an toàn.");
                    AuthSessionHelper.forwardAuth(request, response, "login");
                    return;
                }
                if (user.isBlocked() || !"ACTIVE".equals(user.getStatus())) {
                    clearSessionState(session);
                    session.removeAttribute(OTP_LAST_SENT_ATTR);
                    request.setAttribute("errorMessage", "Tài khoản này hiện đang bị khóa hoặc ngừng hoạt động.");
                    AuthSessionHelper.forwardAuth(request, response, "login-otp");
                    return;
                }

                String otp = OtpUtil.generateSixDigitOtp();
                authDAO.saveOtp(user.getUserId(), otp,
                        LocalDateTime.now().plusMinutes(AuthSessionHelper.OTP_EXPIRY_MINUTES));
                try {
                    OtpDeliveryService.sendOtp(user, channel, otp, "LOGIN_OTP");
                    session.setAttribute(OTP_USER_ID_ATTR, user.getUserId());
                } catch (OtpDeliveryException ex) {
                    authDAO.clearOtp(user.getUserId());
                    session.removeAttribute(OTP_USER_ID_ATTR);
                    session.removeAttribute(OTP_LAST_SENT_ATTR);
                    request.setAttribute("errorMessage", ex.getMessage());
                    AuthSessionHelper.forwardAuth(request, response, errorMode);
                    return;
                }
            } else {
                session.removeAttribute(OTP_USER_ID_ATTR);
            }

            String successText = channel == Channel.EMAIL
                    ? "Nếu email hợp lệ, mã xác nhận 6 số đã được gửi qua Gmail (hiệu lực 5 phút)."
                    : "Nếu số điện thoại hợp lệ, tin nhắn SMS chứa mã xác nhận 6 số đã được gửi (hiệu lực 5 phút).";
            request.setAttribute("successMessage", successText);
            AuthSessionHelper.forwardAuth(request, response, "login-otp-verify");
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
        if (inputOtp == null || inputOtp.isBlank() || targetUserId == null) {
            int fails = AuthSessionHelper.recordFailure(session, OTP_FAIL_ATTR, null);
            if (fails >= AuthSessionHelper.MAX_ATTEMPTS) {
                clearSessionState(session);
                request.setAttribute("errorMessage", "Bạn đã nhập sai OTP quá 5 lần. Vui lòng yêu cầu gửi lại mã mới.");
                AuthSessionHelper.forwardAuth(request, response, "login-otp");
                return;
            }
            request.setAttribute("errorMessage", "Mã OTP không đúng hoặc đã hết hạn.");
            AuthSessionHelper.forwardAuth(request, response, "login-otp-verify");
            return;
        }

        try {
            User user = authDAO.findById(targetUserId);
            boolean valid = user != null
                    && !user.isBlocked()
                    && "ACTIVE".equals(user.getStatus())
                    && user.getOtpCode() != null
                    && user.getOtpExpiresAt() != null
                    && LocalDateTime.now().isBefore(user.getOtpExpiresAt())
                    && PasswordUtil.slowEquals(inputOtp.trim(), user.getOtpCode());

            if (!valid) {
                int fails = AuthSessionHelper.recordFailure(session, OTP_FAIL_ATTR, null);
                if (fails >= AuthSessionHelper.MAX_ATTEMPTS) {
                    authDAO.clearOtp(targetUserId);
                    clearSessionState(session);
                    request.setAttribute("errorMessage", "Bạn đã nhập sai OTP quá 5 lần. Mã OTP đã bị hủy, vui lòng gửi lại mã mới.");
                    AuthSessionHelper.forwardAuth(request, response, "login-otp");
                    return;
                }
                request.setAttribute("errorMessage", "Mã OTP không chính xác hoặc đã quá hạn 5 phút.");
                AuthSessionHelper.forwardAuth(request, response, "login-otp-verify");
                return;
            }

            authDAO.clearOtp(targetUserId);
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
