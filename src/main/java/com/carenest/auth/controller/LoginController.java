package com.carenest.auth.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.auth.service.AuthService;
import com.carenest.auth.service.AuthService.PasswordAuthOutcome;
import com.carenest.auth.service.AuthService.PasswordAuthResult;
import com.carenest.common.entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Handles password-based login (UC-02) supporting phone number or email.
 */
@WebServlet(name = "LoginController", urlPatterns = {"/login"})
public class LoginController extends HttpServlet {

    private static final String FAIL_ATTR = "loginFailCount";
    private static final String LOCK_ATTR = "loginLockUntil";
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO currentUser = AuthSessionHelper.getCurrentUser(request);
        if (currentUser != null) {
            response.sendRedirect(request.getContextPath() + currentUser.getDashboardPath());
            return;
        }

        String msg = request.getParameter("msg");
        if ("logged_out".equals(msg)) {
            request.setAttribute("successMessage", "Bạn đã đăng xuất an toàn khỏi hệ thống.");
        } else if ("reset_success".equals(msg)) {
            request.setAttribute("successMessage", "Đặt lại mật khẩu thành công! Vui lòng đăng nhập bằng mật khẩu mới.");
        }
        if ("blocked".equals(request.getParameter("error"))) {
            request.setAttribute("errorMessage", "Tài khoản của bạn đã bị khóa hoặc ngừng hoạt động. Vui lòng liên hệ bộ phận hỗ trợ.");
        }

        AuthSessionHelper.forwardAuth(request, response, "login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(true);
        String identifier = request.getParameter("identifier");
        String password = request.getParameter("password");
        boolean rememberMe = AuthSessionHelper.isRememberRequested(request);
        request.setAttribute("prefillIdentifier", identifier != null ? identifier.trim() : "");
        request.setAttribute("prefillRememberMe", rememberMe);

        if (AuthSessionHelper.isBruteForceLocked(session, LOCK_ATTR)) {
            long mins = AuthSessionHelper.remainingLockMinutes(session, LOCK_ATTR);
            request.setAttribute("errorMessage",
                    "Bạn đã nhập sai quá 5 lần. Vui lòng thử lại sau " + mins
                    + " phút hoặc dùng tính năng Đăng nhập nhanh bằng mã OTP / Quên mật khẩu.");
            AuthSessionHelper.forwardAuth(request, response, "login");
            return;
        }

        try {
            PasswordAuthResult result = authService.authenticateByPassword(identifier, password);
            if (!result.isSuccess()) {
                if (result.outcome() == PasswordAuthOutcome.INVALID_CREDENTIALS) {
                    AuthSessionHelper.recordFailure(session, FAIL_ATTR, LOCK_ATTR);
                }
                request.setAttribute("errorMessage", result.message());
                AuthSessionHelper.forwardAuth(request, response, "login");
                return;
            }

            User user = result.user();
            AuthSessionHelper.clearFailures(session, FAIL_ATTR, LOCK_ATTR);
            AuthSessionHelper.completeLogin(request, response, user,
                    "Chào mừng " + user.getFullName() + " quay trở lại AnTâmCare!", rememberMe);
        } catch (SQLException e) {
            throw new ServletException("Database error during login", e);
        }
    }
}
