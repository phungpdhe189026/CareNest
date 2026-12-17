package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.AuthUtil;
import com.carenest.common.util.GeoUtil;
import com.carenest.shift.service.CaregiverShiftService;
import com.carenest.shift.service.CaregiverShiftService.ReportSubmitResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Caregiver controller for Online/Offline toggle, accepting marketplace jobs,
 * Check-in, Post-Shift Report submission, Check-out, and shift cancellation.
 */
@WebServlet(name = "CaregiverShiftController", urlPatterns = {"/caregiver/shift"})
public class CaregiverShiftController extends HttpServlet {

    private final CaregiverShiftService shiftService = new CaregiverShiftService();

    // Nhận POST /caregiver/shift -> gọi CaregiverShiftService xử lý bật/tắt Online, cập nhật GPS, nhận đơn, hủy ca, nộp báo cáo -> redirect về /caregiver/shifts
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(request, response, "CAREGIVER");
        if (user == null) {
            return;
        }
        String action = request.getParameter("action");
        String baseRedirect = request.getContextPath() + "/caregiver/shifts";
        try {
            if ("toggle_online".equals(action)) {
                boolean online = "true".equalsIgnoreCase(request.getParameter("online"))
                        || "1".equals(request.getParameter("online"));
                Double lat = GeoUtil.parseCoordinate(request.getParameter("lat"));
                Double lng = GeoUtil.parseCoordinate(request.getParameter("lng"));
                shiftService.setCaregiverOnline(user.getUserId(), online, lat, lng);
                String gpsFlag = (online && GeoUtil.isValidCoordinates(lat, lng)) ? "&gpsUpdated=1" : "";
                response.sendRedirect(baseRedirect + "?online=" + (online ? "1" : "0") + gpsFlag);
                return;
            }
            if ("update_location".equals(action)) {
                Double lat = GeoUtil.parseCoordinate(request.getParameter("lat"));
                Double lng = GeoUtil.parseCoordinate(request.getParameter("lng"));
                boolean updated = shiftService.updateCaregiverLocation(user.getUserId(), lat, lng);
                response.sendRedirect(baseRedirect + "?gpsUpdated=" + (updated ? "1" : "0"));
                return;
            }

            Integer bookingId = parsePositiveInt(request.getParameter("bookingId"));
            if (bookingId == null) {
                response.sendRedirect(baseRedirect + "?acceptError=not_found");
                return;
            }
            if ("accept".equals(action) || "claim".equals(action)) {
                String result = shiftService.acceptMarketBooking(bookingId, user.getUserId());
                if ("OK".equals(result)) {
                    response.sendRedirect(baseRedirect + "?tab=open&claimed=1");
                } else {
                    response.sendRedirect(baseRedirect + "?tab=open&acceptError=" + result);
                }
            } else if ("start".equals(action)) {
                // Route all check-in requests through EVV GPS/OTP verification.
                response.sendRedirect(request.getContextPath() + "/caregiver/checkin?bookingId=" + bookingId);
            } else if ("cancel".equals(action)) {
                String reason = request.getParameter("cancelReason");
                boolean ok = shiftService.cancelShiftByCaregiver(bookingId, user.getUserId(), reason);
                response.sendRedirect(baseRedirect + "?cancelled=" + (ok ? "1" : "0"));
            } else if ("submit_report".equals(action)) {
                ReportSubmitResult res = shiftService.submitPostShiftReport(
                        bookingId,
                        user.getUserId(),
                        request.getParameter("systolicBp"),
                        request.getParameter("diastolicBp"),
                        request.getParameter("heartRate"),
                        request.getParameter("temperature"),
                        request.getParameter("minorIncidents"),
                        request.getParameter("healthSummary"),
                        "true".equals(request.getParameter("hasAbnormalTrend")));
                if (res.ok()) {
                    response.sendRedirect(baseRedirect + "?reported=1&nextStatus=" + res.nextStatus());
                } else {
                    request.getSession(true).setAttribute("shiftActionError", res.errorMessage());
                    response.sendRedirect(baseRedirect + "?reported=0");
                }
            } else if ("checkout".equals(action) || "complete".equals(action)) {
                // Route all check-out requests through EVV verification.
                response.sendRedirect(request.getContextPath() + "/caregiver/checkout?bookingId=" + bookingId);
            } else {
                response.sendRedirect(baseRedirect);
            }
        } catch (SQLException e) {
            throw new ServletException("Failed to process shift action: " + action, e);
        }
    }

    private Integer parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
