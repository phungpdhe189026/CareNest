package com.carenest.booking.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.AuthUtil;
import com.carenest.management.dao.ShiftIncidentTicketDAO;
import com.carenest.management.dao.ShiftIncidentTicketDAO.SubmitOutcome;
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

    private final ShiftIncidentTicketDAO ticketDAO = new ShiftIncidentTicketDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(request, response, "ELDERLY", "FAMILY");
        if (user == null) {
            return;
        }
        String redirectBase = request.getContextPath() + "/customer/appointments";
        Integer bookingId = parsePositiveInt(request.getParameter("bookingId"));
        if (bookingId == null) {
            response.sendRedirect(redirectBase + "?incidentError=invalid");
            return;
        }

        String category = request.getParameter("issueCategory");
        String details = request.getParameter("details");
        String cleanDetails = details != null ? details.trim() : "";

        String ticketType;
        String baseSummary;
        if ("NOT_ARRIVED_CHECKIN".equals(category)) {
            ticketType = "EVV_MISMATCH";
            baseSummary = "Điều dưỡng đã ấn Check-in nhưng chưa thấy đến nơi";
        } else if ("NOT_ARRIVED_CHECKOUT".equals(category)) {
            ticketType = "EVV_MISMATCH";
            baseSummary = "Điều dưỡng đã ấn Check-out nhưng không thấy đến / chưa hoàn thành ca";
        } else if ("OTHER".equals(category)) {
            ticketType = "SHIFT_INCIDENT";
            baseSummary = "Sự cố dịch vụ trong ca chăm sóc";
        } else {
            response.sendRedirect(redirectBase + "?incidentError=invalid");
            return;
        }

        if ("OTHER".equals(category) && cleanDetails.length() < 5) {
            response.sendRedirect(redirectBase + "?incidentError=missing_details");
            return;
        }
        String description = cleanDetails.isEmpty() ? baseSummary : (baseSummary + " — " + cleanDetails);

        try {
            SubmitOutcome outcome = ticketDAO.submitCustomerIncident(
                    bookingId, user.getUserId(), ticketType, description);
            switch (outcome) {
                case CREATED -> response.sendRedirect(redirectBase + "?incidentReported=1");
                case ALREADY_OPEN -> response.sendRedirect(redirectBase + "?incidentError=already_open");
                case NOT_ELIGIBLE -> response.sendRedirect(redirectBase + "?incidentError=not_eligible");
            }
        } catch (SQLException e) {
            throw new ServletException("Unable to submit incident report", e);
        }
    }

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
