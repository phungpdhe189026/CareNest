package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.shift.dao.ShiftDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet(name = "CaregiverViewController", urlPatterns = {"/caregiver/shifts"})
public class CaregiverViewController extends HttpServlet {

    private final ShiftDAO shiftDAO = new ShiftDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = request.getSession(false) != null
                ? (UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        try {
            request.setAttribute("shifts", shiftDAO.getShiftsByCaregiverId(user.getUserId()));
            request.setAttribute("openFutureBookings", shiftDAO.getOpenFutureBookings());
            request.setAttribute("nowMillis", System.currentTimeMillis());
        } catch (SQLException e) {
            throw new ServletException("Failed to load caregiver shifts", e);
        }
        request.getRequestDispatcher("/WEB-INF/views/caregiver/shifts.jsp").forward(request, response);
    }
}
