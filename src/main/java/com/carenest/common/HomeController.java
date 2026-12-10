package com.carenest.common;

import com.carenest.auth.dto.UserSessionDTO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Public landing page controller for AnTâmCare.
 * Redirects already-authenticated (or Remember-Me restored) users directly to their role dashboard.
 */
@WebServlet(name = "HomeController", urlPatterns = {"", "/home"})
public class HomeController extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"1".equals(request.getParameter("landing"))) {
            HttpSession session = request.getSession(false);
            UserSessionDTO currentUser = session != null
                    ? (UserSessionDTO) session.getAttribute("currentUser")
                    : null;
            if (currentUser != null) {
                String dashboardPath = currentUser.getDashboardPath();
                if (dashboardPath != null && !"/home".equals(dashboardPath)) {
                    response.sendRedirect(request.getContextPath() + dashboardPath);
                    return;
                }
            }
        }
        request.getRequestDispatcher("/WEB-INF/views/home/index.jsp").forward(request, response);
    }
}
