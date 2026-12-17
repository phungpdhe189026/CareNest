package com.carenest.auth.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.auth.service.AuthService;
import com.carenest.auth.service.AuthService.OtpSendResult;
import com.carenest.auth.service.OtpDeliveryService.Channel;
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
 * Step 1 of UC-04: Accepts phone/email, routes OTP via real SMS (TextBee) or Gmail SMTP, and applies anti-enumeration.
 */
@WebServlet(name = "ForgotPasswordController", urlPatterns = {"/forgot-password"})
public class ForgotPasswordController extends HttpServlet {

    static final String RESET_TARGET_ID_ATTR = "resetTargetUserId";
    static final String RESET_TARGET_INPUT_ATTR = "resetTargetIdentifier";
    static final String RESET_TARGET_CHANNEL_ATTR = "resetTargetChannel";
    static final String RESET_LAST_SENT_ATTR = "resetOtpLastSent";
    static final String RESET_OTP_FAIL_ATTR = "resetOtpFailCount";
    static final String RESET_VERIFIED_ID_ATTR = "resetVerifiedUserId";

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO currentUser = AuthSessionHelper.getCurrentUser(request);
        if (currentUser != null) {
            response.sendRedirect(request.getContextPath() + currentUser.getDashboardPath());
            return;
        }
        AuthSessionHelper.forwardAuth(request, response, "forgot");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(true);
        String identifier = request.getParameter("identifier");
        String fromStep = request.getParameter("fromStep");
        boolean isResendFromVerify = "verify-otp".equals(fromStep)
                && session.getAttribute(RESET_TARGET_INPUT_ATTR) != null;
        String errorMode = isResendFromVerify ? "verify-otp" : "forgot";

        String trimmed = identifier != null ? identifier.trim() : "";
        request.setAttribute("prefillIdentifier", trimmed);

        boolean cooldownActive = AuthSessionHelper.isResendOnCooldown(session, RESET_LAST_SENT_ATTR);
        long cooldownSec = cooldownActive
                ? AuthSessionHelper.remainingCooldownSeconds(session, RESET_LAST_SENT_ATTR)
                : 0L;

        try {
            OtpSendResult res = authService.sendPasswordResetOtp(trimmed, cooldownActive, cooldownSec);
            switch (res.outcome()) {
                case INVALID_FORMAT -> {
                    request.setAttribute("errorMessage", res.errorMessage());
                    AuthSessionHelper.forwardAuth(request, response, "forgot");
                }
                case COOLDOWN, UNCONFIGURED, ROLE_RESTRICTED, BLOCKED -> {
                    request.setAttribute("errorMessage", res.errorMessage());
                    AuthSessionHelper.forwardAuth(request, response, errorMode);
                }
                case DELIVERY_FAILED -> {
                    session.removeAttribute(RESET_VERIFIED_ID_ATTR);
                    session.setAttribute(RESET_TARGET_INPUT_ATTR, res.displayTarget());
                    session.setAttribute(RESET_TARGET_CHANNEL_ATTR, res.channel().name());
                    session.removeAttribute(RESET_TARGET_ID_ATTR);
                    session.removeAttribute(RESET_LAST_SENT_ATTR);
                    request.setAttribute("errorMessage", res.errorMessage());
                    AuthSessionHelper.forwardAuth(request, response, errorMode);
                }
                case SENT_TO_USER, SENT_NO_USER -> {
                    session.removeAttribute(RESET_VERIFIED_ID_ATTR);
                    session.setAttribute(RESET_TARGET_INPUT_ATTR, res.displayTarget());
                    session.setAttribute(RESET_TARGET_CHANNEL_ATTR, res.channel().name());
                    session.setAttribute(RESET_LAST_SENT_ATTR, LocalDateTime.now());
                    session.setAttribute(RESET_OTP_FAIL_ATTR, 0);
                    if (res.user() != null) {
                        session.setAttribute(RESET_TARGET_ID_ATTR, res.user().getUserId());
                    } else {
                        session.removeAttribute(RESET_TARGET_ID_ATTR);
                    }
                    String channelMsg = res.channel() == Channel.EMAIL
                            ? "Nếu email tồn tại và đang hoạt động, mã xác nhận 6 số đã được gửi qua Gmail tới hộp thư của bạn (dùng trong 5 phút)."
                            : "Nếu số điện thoại tồn tại và đang hoạt động, tin nhắn chứa mã xác nhận 6 số đã được gửi tới máy của bạn (dùng trong 5 phút).";
                    session.setAttribute("flashInfo", channelMsg);
                    response.sendRedirect(request.getContextPath() + "/verify-otp");
                }
            }
        } catch (SQLException e) {
            throw new ServletException("Database error generating reset OTP", e);
        }
    }
}
