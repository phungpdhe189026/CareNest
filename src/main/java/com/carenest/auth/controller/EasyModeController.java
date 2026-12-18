package com.carenest.auth.controller;

import com.carenest.auth.dto.UserSessionDTO;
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
 * Toggles Easy Mode (large font &amp; high-contrast controls for 50-75 users) in session and DB.
 */
@WebServlet(name = "EasyModeController", urlPatterns = {"/toggle-easy-mode"})
public class EasyModeController extends HttpServlet {

    private final AuthService authService = new AuthService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (!user.isEasyModeAllowed()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        boolean nextEasyMode = !user.isEasyMode();
        try {
            if (!authService.updateEasyMode(user.getUserId(), nextEasyMode)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            user.setEasyMode(nextEasyMode);
            session.setAttribute("currentUser", user);
            session.setAttribute("easyMode", nextEasyMode);
            session.setAttribute("flashSuccess",
                    nextEasyMode ? "Đã bật Chế độ chữ lớn." : "Đã chuyển về cỡ chữ bình thường.");
        } catch (SQLException e) {
            throw new ServletException("Failed to toggle Easy Mode", e);
        }

        String returnTo = request.getParameter("returnTo");
        if (returnTo != null && returnTo.startsWith("/") && !returnTo.startsWith("//")
                && !returnTo.contains("\r") && !returnTo.contains("\n")) {
            response.sendRedirect(request.getContextPath() + returnTo);
        } else {
            response.sendRedirect(request.getContextPath() + user.getDashboardPath());
        }
    }
}
