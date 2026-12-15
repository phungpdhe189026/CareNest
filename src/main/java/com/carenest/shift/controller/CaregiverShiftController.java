package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.entity.PostShiftReport;
import com.carenest.common.util.GeoUtil;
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
 * Caregiver controller for Online/Offline toggle, accepting marketplace jobs,
 * Check-in, Post-Shift Report submission, Check-out, and shift cancellation.
 */
@WebServlet(name = "CaregiverShiftController", urlPatterns = {"/caregiver/shift"})
public class CaregiverShiftController extends HttpServlet {

    private final ShiftDAO shiftDAO = new ShiftDAO();

    // Nhận POST /caregiver/shift -> gọi shiftDAO xử lý bật/tắt Online, cập nhật GPS, nhận đơn Đặt trước (accept/claim), từ chối, check-out -> redirect về /caregiver/shifts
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
        String baseRedirect = request.getContextPath() + "/caregiver/shifts";
        try {
            if ("toggle_online".equals(action)) {
                boolean online = "true".equalsIgnoreCase(request.getParameter("online"))
                        || "1".equals(request.getParameter("online"));
                Double lat = GeoUtil.parseCoordinate(request.getParameter("lat"));
                Double lng = GeoUtil.parseCoordinate(request.getParameter("lng"));
                shiftDAO.setCaregiverOnline(user.getUserId(), online, lat, lng);
                String gpsFlag = (online && GeoUtil.isValidCoordinates(lat, lng)) ? "&gpsUpdated=1" : "";
                response.sendRedirect(baseRedirect + "?online=" + (online ? "1" : "0") + gpsFlag);
                return;
            }
            if ("update_location".equals(action)) {
                Double lat = GeoUtil.parseCoordinate(request.getParameter("lat"));
                Double lng = GeoUtil.parseCoordinate(request.getParameter("lng"));
                boolean updated = GeoUtil.isValidCoordinates(lat, lng)
                        && shiftDAO.updateCaregiverLocation(user.getUserId(), lat, lng);
                response.sendRedirect(baseRedirect + "?gpsUpdated=" + (updated ? "1" : "0"));
                return;
            }

            int bookingId = Integer.parseInt(request.getParameter("bookingId"));
            if ("accept".equals(action) || "claim".equals(action)) {
                String result = shiftDAO.acceptMarketBooking(bookingId, user.getUserId());
                if ("OK".equals(result)) {
                    response.sendRedirect(request.getContextPath() + "/caregiver/health-profile?bookingId="
                            + bookingId + "&claimed=1");
                } else {
                    response.sendRedirect(baseRedirect + "?acceptError=" + result);
                }
            } else if ("start".equals(action)) {
                // Route all check-in requests through EVV GPS/OTP verification.
                response.sendRedirect(request.getContextPath() + "/caregiver/checkin?bookingId=" + bookingId);
            } else if ("cancel".equals(action)) {
                String reason = request.getParameter("cancelReason");
                boolean ok = shiftDAO.cancelShiftByCaregiver(bookingId, user.getUserId(), reason);
                response.sendRedirect(baseRedirect + "?cancelled=" + (ok ? "1" : "0"));
            } else if ("submit_report".equals(action)) {
                PostShiftReport report = new PostShiftReport();
                report.setBookingId(bookingId);
                report.setCaregiverId(user.getUserId());
                report.setSystolicBp(parseOptionalInt(request.getParameter("systolicBp")));
                report.setDiastolicBp(parseOptionalInt(request.getParameter("diastolicBp")));
                report.setHeartRate(parseOptionalInt(request.getParameter("heartRate")));
                String temp = request.getParameter("temperature");
                if (temp != null && !temp.isBlank()) {
                    report.setTemperature(new BigDecimal(temp.trim()));
                }
                report.setMinorIncidents(request.getParameter("minorIncidents"));
                report.setHealthSummary(request.getParameter("healthSummary"));
                report.setAbnormalTrend("true".equals(request.getParameter("hasAbnormalTrend")));
                String nextStatus = shiftDAO.submitPostShiftReport(report);
                response.sendRedirect(baseRedirect + (nextStatus != null
                        ? "?reported=1&nextStatus=" + nextStatus
                        : "?reported=0"));
            } else if ("checkout".equals(action) || "complete".equals(action)) {
                boolean ok = shiftDAO.checkoutService(bookingId, user.getUserId());
                response.sendRedirect(baseRedirect + (ok ? "?checkout=1" : "?checkoutError=1"));
            } else {
                response.sendRedirect(baseRedirect);
            }
        } catch (SQLException | NumberFormatException e) {
            throw new ServletException("Failed to process shift action: " + action, e);
        }
    }

    private Integer parseOptionalInt(String val) {
        return (val != null && !val.isBlank()) ? Integer.parseInt(val.trim()) : null;
    }
}
