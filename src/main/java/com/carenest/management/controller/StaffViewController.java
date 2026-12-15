package com.carenest.management.controller;

import com.carenest.common.util.AuthUtil;
import com.carenest.management.service.IncidentService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet(name = "StaffViewController", urlPatterns = {"/staff/sos", "/staff/reviews", "/staff/incidents"})
public class StaffViewController extends HttpServlet {

    private final IncidentService incidentService = new IncidentService();

    // Nhận GET /staff/incidents -> gọi incidentService.getCancelledPaidIncidents() -> forward sang staff/incidents.jsp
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
            } catch (SQLException e) {
                throw new ServletException("Failed to load cancelled paid bookings", e);
            }
            request.getRequestDispatcher("/WEB-INF/views/staff/incidents.jsp").forward(request, response);
            return;
        }
        String view = "/staff/sos".equals(path)
                ? "/WEB-INF/views/staff/sos.jsp"
                : "/WEB-INF/views/staff/reviews.jsp";
        request.getRequestDispatcher(view).forward(request, response);
    }

    // Nhận POST /staff/incidents (action=resolve) -> gọi incidentService.resolveIncident() chuyển sang REFUNDED_EXTERNAL -> redirect về /staff/incidents
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (AuthUtil.requireRole(request, response, "STAFF") == null) {
            return;
        }
        if ("/staff/incidents".equals(request.getServletPath())
                && "resolve".equals(request.getParameter("action"))) {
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
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }
}
