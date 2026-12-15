package com.carenest.auth.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.entity.User;
import com.carenest.common.util.RememberMeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Shared helper for authentication controllers (session regeneration, rate limiting, view forwarding).
 */
final class AuthSessionHelper {

    static final int MAX_ATTEMPTS = 5;
    static final int LOCKOUT_MINUTES = 5;
    static final int OTP_EXPIRY_MINUTES = 5;
    static final int OTP_RESEND_COOLDOWN_SECONDS = 60;

    private AuthSessionHelper() {
    }

    static UserSessionDTO getCurrentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
    }

    static void forwardAuth(HttpServletRequest req, HttpServletResponse res, String mode)
            throws ServletException, IOException {
        if (req.getAttribute("prefillRememberMe") == null) {
            req.setAttribute("prefillRememberMe", RememberMeUtil.readRememberPreference(req));
        }
        req.setAttribute("authMode", mode);
        req.getRequestDispatcher("/WEB-INF/views/auth/auth.jsp").forward(req, res);
    }

    static boolean isRememberRequested(HttpServletRequest req) {
        String val = req.getParameter("rememberMe");
        return "true".equalsIgnoreCase(val) || "on".equalsIgnoreCase(val);
    }

    /**
     * Completes login safely: prevents Session Fixation by invalidating any prior session
     * and preserves only validated internal post-login redirect targets.
     */
    static void completeLogin(HttpServletRequest req, HttpServletResponse res, User user,
                              String flashSuccess, boolean rememberMe)
            throws IOException {
        String redirectTarget = null;
        HttpSession oldSession = req.getSession(false);
        if (oldSession != null) {
            Object saved = oldSession.getAttribute("postLoginRedirect");
            if (saved instanceof String s && isSafeInternalPath(s)) {
                redirectTarget = s;
            }
            oldSession.invalidate();
        }

        UserSessionDTO dto = UserSessionDTO.fromEntity(user);
        HttpSession newSession = req.getSession(true);
        newSession.setAttribute("currentUser", dto);
        newSession.setAttribute("easyMode", dto.isEasyMode());
        if (flashSuccess != null && !flashSuccess.isBlank()) {
            newSession.setAttribute("flashSuccess", flashSuccess);
        }
        RememberMeUtil.setRememberPreference(req, res, rememberMe);
        if (rememberMe) {
            RememberMeUtil.setCookie(req, res, user.getUserId(), user.getPasswordHash());
        } else {
            RememberMeUtil.clearCookie(req, res);
        }

        String destination = (redirectTarget != null) ? redirectTarget : dto.getDashboardPath();
        res.sendRedirect(req.getContextPath() + destination);
    }

    static boolean isBruteForceLocked(HttpSession session, String lockUntilAttr) {
        if (session == null) {
            return false;
        }
        Object lockObj = session.getAttribute(lockUntilAttr);
        if (lockObj instanceof LocalDateTime lockUntil) {
            if (LocalDateTime.now().isBefore(lockUntil)) {
                return true;
            }
            session.removeAttribute(lockUntilAttr);
        }
        return false;
    }

    static long remainingLockMinutes(HttpSession session, String lockUntilAttr) {
        Object lockObj = session != null ? session.getAttribute(lockUntilAttr) : null;
        if (lockObj instanceof LocalDateTime lockUntil) {
            long mins = Duration.between(LocalDateTime.now(), lockUntil).toMinutes() + 1;
            return Math.max(1, mins);
        }
        return LOCKOUT_MINUTES;
    }

    static int recordFailure(HttpSession session, String failAttr, String lockUntilAttr) {
        Integer count = (Integer) session.getAttribute(failAttr);
        int next = (count == null ? 0 : count) + 1;
        session.setAttribute(failAttr, next);
        if (next >= MAX_ATTEMPTS && lockUntilAttr != null) {
            session.setAttribute(lockUntilAttr, LocalDateTime.now().plusMinutes(LOCKOUT_MINUTES));
            session.setAttribute(failAttr, 0);
        }
        return next;
    }

    static void clearFailures(HttpSession session, String failAttr, String lockUntilAttr) {
        if (session == null) {
            return;
        }
        session.removeAttribute(failAttr);
        if (lockUntilAttr != null) {
            session.removeAttribute(lockUntilAttr);
        }
    }

    static boolean isResendOnCooldown(HttpSession session, String lastSentAttr) {
        if (session == null) {
            return false;
        }
        Object lastObj = session.getAttribute(lastSentAttr);
        if (lastObj instanceof LocalDateTime lastSent) {
            return LocalDateTime.now().isBefore(lastSent.plusSeconds(OTP_RESEND_COOLDOWN_SECONDS));
        }
        return false;
    }

    static long remainingCooldownSeconds(HttpSession session, String lastSentAttr) {
        Object lastObj = session != null ? session.getAttribute(lastSentAttr) : null;
        if (lastObj instanceof LocalDateTime lastSent) {
            long sec = Duration.between(LocalDateTime.now(), lastSent.plusSeconds(OTP_RESEND_COOLDOWN_SECONDS)).getSeconds();
            return Math.max(1, sec);
        }
        return OTP_RESEND_COOLDOWN_SECONDS;
    }

    private static boolean isSafeInternalPath(String path) {
        return path.startsWith("/") && !path.startsWith("//") && !path.contains("\r") && !path.contains("\n");
    }
}
