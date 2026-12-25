package com.carenest.management.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.AuthUtil;
import com.carenest.common.util.JsonUtil;
import com.carenest.health.dto.SosAlertViewDTO;
import com.carenest.health.service.TelemetrySosService;
import com.carenest.management.service.IncidentService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet(name = "StaffViewController", urlPatterns = {"/staff/sos", "/staff/incidents"})
public class StaffViewController extends HttpServlet {

    private final IncidentService incidentService = new IncidentService();
    private final TelemetrySosService telemetrySosService = new TelemetrySosService();

    /**
     * Xử lý GET cho /staff/incidents (tải danh sách đơn hủy cần hoàn tiền + danh sách phiếu khiếu nại khách hàng)
     * và /staff/sos (tải hàng đợi cảnh báo SOS dạng HTML hoặc JSON polling).
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (AuthUtil.requireRole(request, response, "STAFF") == null) {
            return;
        }
        String path = request.getServletPath();
        if ("/staff/incidents".equals(path)) {
            try {
                request.setAttribute("incidents", incidentService.getCancelledPaidIncidents());
                request.setAttribute("evvTickets", incidentService.listShiftIncidentTickets());
            } catch (SQLException e) {
                throw new ServletException("Failed to load staff incidents", e);
            }
            request.getRequestDispatcher("/WEB-INF/views/staff/incidents.jsp").forward(request, response);
            return;
        }
        if ("/staff/sos".equals(path)) {
            try {
                List<SosAlertViewDTO> alerts = telemetrySosService.loadStaffSosAlerts();
                if ("json".equalsIgnoreCase(request.getParameter("format"))) {
                    Map<String, Object> payload = new HashMap<>();
                    payload.put("alerts", alerts);
                    response.setContentType("application/json; charset=UTF-8");
                    response.getWriter().write(JsonUtil.toJson(payload));
                    return;
                }
                request.setAttribute("alerts", alerts);
                request.setAttribute("rules", telemetrySosService.loadHealthRules());
            } catch (SQLException e) {
                throw new ServletException("Failed to load Staff SOS alerts", e);
            }
            request.getRequestDispatcher("/WEB-INF/views/staff/sos.jsp").forward(request, response);
            return;
        }
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    /**
     * Xử lý POST cho /staff/incidents (action=resolve: đánh dấu đã hoàn tiền ngoài hệ thống;
     * action=resolve_ticket: đóng phiếu khiếu nại & tùy chọn ghi nhận vi phạm bậc thang cho điều dưỡng)
     * và /staff/sos (action=resolve: đóng cảnh báo SOS).
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO staff = AuthUtil.requireRole(request, response, "STAFF");
        if (staff == null) {
            return;
        }
        String path = request.getServletPath();
        if ("/staff/incidents".equals(path) && "resolve".equals(request.getParameter("action"))) {
            String bookingIdRaw = request.getParameter("bookingId");
            int bookingId;
            try {
                bookingId = Integer.parseInt(bookingIdRaw != null ? bookingIdRaw.trim() : "");
            } catch (NumberFormatException e) {
                response.sendRedirect(request.getContextPath() + "/staff/incidents?error=invalid_id");
                return;
            }
            try {
                if (!incidentService.resolveIncident(bookingId)) {
                    response.sendRedirect(request.getContextPath() + "/staff/incidents?error=invalid_id");
                    return;
                }
                response.sendRedirect(request.getContextPath() + "/staff/incidents?resolved=1");
                return;
            } catch (SQLException e) {
                throw new ServletException("Failed to resolve incident", e);
            }
        }
        if ("/staff/incidents".equals(path) && "resolve_ticket".equals(request.getParameter("action"))) {
            String ticketIdRaw = request.getParameter("ticketId");
            int ticketId;
            try {
                ticketId = Integer.parseInt(ticketIdRaw != null ? ticketIdRaw.trim() : "");
            } catch (NumberFormatException e) {
                response.sendRedirect(request.getContextPath() + "/staff/incidents?tab=tickets&error=invalid_id");
                return;
            }
            String reply = request.getParameter("staffReply");
            boolean recordViolation = "RECORD".equalsIgnoreCase(request.getParameter("penaltyDecision"));
            String violationType = request.getParameter("violationType");
            String actionTaken = request.getParameter("actionTaken");
            String suspendDays = request.getParameter("suspendDays");
            String violationReason = request.getParameter("violationReason");
            try {
                boolean ok = incidentService.resolveShiftIncidentTicketWithPenalty(
                        ticketId, staff.getUserId(), reply,
                        recordViolation, violationType, actionTaken, suspendDays, violationReason);
                response.sendRedirect(request.getContextPath() + "/staff/incidents?tab=tickets&"
                        + (ok ? (recordViolation ? "ticketResolved=1&violationRecorded=1" : "ticketResolved=1") : "error=invalid_id"));
                return;
            } catch (SQLException e) {
                throw new ServletException("Failed to resolve customer incident ticket", e);
            }
        }
        if ("/staff/sos".equals(path) && "resolve".equals(request.getParameter("action"))) {
            int alertId = 0;
            String rawId = request.getParameter("alertId");
            if (rawId != null) {
                try {
                    alertId = Integer.parseInt(rawId.trim());
                } catch (NumberFormatException ignored) {
                }
            }
            String note = request.getParameter("resolutionNote");
            try {
                boolean ok = alertId > 0 && telemetrySosService.resolveAlertByStaff(alertId, staff.getUserId(), note);
                response.sendRedirect(request.getContextPath() + "/staff/sos" + (ok ? "?msg=resolved" : "?err=not_found"));
                return;
            } catch (SQLException e) {
                throw new ServletException("Failed to resolve SOS alert", e);
            }
        }
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }
}
