package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.AuthUtil;
import com.carenest.shift.service.CaregiverShiftService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

@WebServlet(name = "CaregiverViewController", urlPatterns = {"/caregiver/shifts"})
public class CaregiverViewController extends HttpServlet {

    private final CaregiverShiftService caregiverShiftService = new CaregiverShiftService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(request, response, "CAREGIVER");
        if (user == null) {
            return;
        }
        try {
            Map<String, Object> data = caregiverShiftService.loadDashboardData(user.getUserId());
            data.forEach(request::setAttribute);
        } catch (SQLException e) {
            throw new ServletException("Failed to load caregiver shifts", e);
        }
        request.getRequestDispatcher("/WEB-INF/views/caregiver/shifts.jsp").forward(request, response);
    }
}
