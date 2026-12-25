package com.carenest.auth.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.auth.service.AuthService;
import com.carenest.auth.service.AuthService.RegisterResult;
import com.carenest.common.entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Handles customer self-registration (UC-01: ELDERLY or FAMILY only).
 */
@WebServlet(name = "RegisterController", urlPatterns = {"/register"})
public class RegisterController extends HttpServlet {

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO currentUser = AuthSessionHelper.getCurrentUser(request);
        if (currentUser != null) {
            response.sendRedirect(request.getContextPath() + currentUser.getDashboardPath());
            return;
        }
        AuthSessionHelper.forwardAuth(request, response, "register");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String role = request.getParameter("role");
        String fullName = request.getParameter("fullName");
        String rawPhone = request.getParameter("phone");
        String rawEmail = request.getParameter("email");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");

        String phone = authService.normalizePhone(rawPhone);
        String email = rawEmail != null ? rawEmail.trim() : "";

        request.setAttribute("prefillRole", role);
        request.setAttribute("prefillFullName", fullName != null ? fullName.trim() : "");
        request.setAttribute("prefillPhone", phone);
        request.setAttribute("prefillEmail", email);

        try {
            RegisterResult result = authService.registerCustomer(
                    role, fullName, rawPhone, rawEmail, password, confirmPassword);
            if (!result.ok()) {
                request.setAttribute("errorMessage", result.errorMessage());
                AuthSessionHelper.forwardAuth(request, response, "register");
                return;
            }
            User createdUser = result.user();
            AuthSessionHelper.completeLogin(request, response, createdUser,
                    "Đăng ký tài khoản thành công! Chào mừng " + createdUser.getFullName() + " đến với AnTâmCare.", false);
        } catch (SQLException e) {
            throw new ServletException("Database error during registration", e);
        }
    }
}
