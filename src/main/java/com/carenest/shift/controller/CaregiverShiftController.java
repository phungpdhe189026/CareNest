package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.entity.PostShiftReport;
import com.carenest.shift.dao.ShiftDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;

/**
 * Caregiver controller for starting service, completing service, and submitting Post-Shift Status Report.
 */
@WebServlet(name = "CaregiverShiftController", urlPatterns = {"/caregiver/shift"})
public class CaregiverShiftController extends HttpServlet {

    private final ShiftDAO shiftDAO = new ShiftDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = request.getSession(false) != null
                ? (UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        String action = request.getParameter("action");
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        try {
            if ("start".equals(action)) {
                boolean ok = shiftDAO.startService(bookingId, user.getUserId());
                response.sendRedirect(request.getContextPath() + "/caregiver/shifts?started=" + (ok ? "1" : "0"));
            } else if ("claim".equals(action)) {
                boolean ok = shiftDAO.claimFutureBooking(bookingId, user.getUserId());
                response.sendRedirect(request.getContextPath() + "/caregiver/shifts" + (ok ? "?claimed=1" : "?claimError=conflict"));
            } else if ("cancel".equals(action)) {
                String reason = request.getParameter("cancelReason");
                boolean ok = shiftDAO.cancelShiftByCaregiver(bookingId, user.getUserId(), reason);
                response.sendRedirect(request.getContextPath() + "/caregiver/shifts?cancelled=" + (ok ? "1" : "0"));
            } else if ("complete".equals(action)) {
                String nextStatus = shiftDAO.completeService(bookingId, user.getUserId());
                response.sendRedirect(request.getContextPath() + "/caregiver/shifts?completed="
                        + (nextStatus != null ? nextStatus : "error"));
            } else if ("submit_report".equals(action)) {
                PostShiftReport report = new PostShiftReport();
                report.setBookingId(bookingId);
                report.setCaregiverId(user.getUserId());
                report.setSystolicBp(parseOptionalInt(request.getParameter("systolicBp")));
                report.setDiastolicBp(parseOptionalInt(request.getParameter("diastolicBp")));
                report.setHeartRate(parseOptionalInt(request.getParameter("heartRate")));
                String temp = request.getParameter("temperature");
                if (temp != null && !temp.isBlank()) {
                    report.setTemperature(new BigDecimal(temp));
                }
                report.setMinorIncidents(request.getParameter("minorIncidents"));
                report.setHealthSummary(request.getParameter("healthSummary"));
                report.setAbnormalTrend("true".equals(request.getParameter("hasAbnormalTrend")));
                shiftDAO.submitPostShiftReport(report);
                response.sendRedirect(request.getContextPath() + "/caregiver/shifts?reported=1");
            } else {
                response.sendRedirect(request.getContextPath() + "/caregiver/shifts");
            }
        } catch (SQLException | NumberFormatException e) {
            throw new ServletException("Failed to process shift action: " + action, e);
        }
    }

    private Integer parseOptionalInt(String val) {
        return (val != null && !val.isBlank()) ? Integer.parseInt(val.trim()) : null;
    }
}
