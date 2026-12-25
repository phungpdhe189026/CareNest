package com.carenest.booking.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.AuthUtil;
import com.carenest.management.service.IncidentService;
import com.carenest.management.service.IncidentService.CustomerIncidentResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Allows {@code ELDERLY} and {@code FAMILY} customers to report check-in/check-out attendance incidents
 * (e.g. caregiver checked in or checked out without arriving/serving) into {@code SupportTickets}.
 */
@WebServlet(name = "CustomerIncidentController", urlPatterns = {"/customer/report-incident"})
public class CustomerIncidentController extends HttpServlet {

    private final IncidentService incidentService = new IncidentService();

    /**
     * Xử lý POST /customer/report-incident (quyền ELDERLY hoặc FAMILY):
     * tiếp nhận khiếu nại sự cố ca làm việc từ khách hàng, gọi IncidentService kiểm tra hạn 24h & lưu SupportTickets,
     * sau đó redirect về /customer/appointments kèm cờ kết quả.
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(request, response, "ELDERLY", "FAMILY");
        if (user == null) {
            return;
        }
        String redirectBase = request.getContextPath() + "/customer/appointments";
        Integer bookingId = parsePositiveInt(request.getParameter("bookingId"));
        String category = request.getParameter("issueCategory");
        String details = request.getParameter("details");

        try {
            CustomerIncidentResult result = incidentService.submitCustomerIncident(
                    bookingId, user.getUserId(), category, details);
            if (result.created()) {
                response.sendRedirect(redirectBase + "?incidentReported=1");
            } else {
                response.sendRedirect(redirectBase + "?incidentError=" + result.errorCode());
            }
        } catch (SQLException e) {
            throw new ServletException("Unable to submit incident report", e);
        }
    }

    /**
     * Parse chuỗi sang số nguyên dương; trả về null nếu rỗng, <= 0 hoặc sai định dạng.
     */
    private Integer parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
