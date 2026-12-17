package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.GeoUtil;
import com.carenest.shift.dto.CheckinDetailDTO;
import com.carenest.shift.service.CheckinService;
import com.carenest.shift.service.CheckinService.CheckinResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Caregiver EVV Check-in controller ({@code /caregiver/checkin}): validates GPS proximity,
 * 6-digit EVV OTP, or customer remote approval requests before starting a shift.
 */
@WebServlet(name = "CaregiverCheckinController", urlPatterns = {"/caregiver/checkin"})
public class CaregiverCheckinController extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/caregiver/checkin.jsp";
    private final CheckinService checkinService = new CheckinService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = getCurrentUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        Integer bookingId = parsePositiveInt(request.getParameter("bookingId"));
        if (bookingId == null) {
            response.sendRedirect(request.getContextPath() + "/caregiver/shifts");
            return;
        }
        try {
            forwardDetailView(request, response, bookingId, user.getUserId());
        } catch (SQLException e) {
            throw new ServletException("Failed to load caregiver check-in page", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = getCurrentUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        Integer bookingId = parsePositiveInt(request.getParameter("bookingId"));
        if (bookingId == null) {
            response.sendRedirect(request.getContextPath() + "/caregiver/shifts");
            return;
        }

        String mode = request.getParameter("mode");
        Double lat = GeoUtil.parseCoordinate(request.getParameter("lat"));
        Double lng = GeoUtil.parseCoordinate(request.getParameter("lng"));
        String evvOtp = request.getParameter("evvOtp");
        String earlyReason = request.getParameter("earlyReason");

        try {
            CheckinResult result = checkinService.processCaregiverCheckin(
                    bookingId, user.getUserId(), mode, lat, lng, evvOtp, earlyReason);

            if (result.outcome() == CheckinResult.Outcome.COMPLETED) {
                HttpSession session = request.getSession(true);
                session.setAttribute("checkinSuccessMsg", result.message());
                response.sendRedirect(request.getContextPath() + "/caregiver/shifts?started=1");
                return;
            }
            if (result.outcome() == CheckinResult.Outcome.PENDING_OVERRIDE) {
                response.sendRedirect(request.getContextPath()
                        + "/caregiver/checkin?bookingId=" + bookingId + "&pending=1");
                return;
            }

            request.setAttribute("earlyReasonValue", earlyReason);
            request.setAttribute("checkinError", result.message());
            forwardDetailView(request, response, bookingId, user.getUserId());
        } catch (SQLException e) {
            throw new ServletException("Failed to process EVV check-in", e);
        }
    }

    private void forwardDetailView(HttpServletRequest request, HttpServletResponse response,
                                   int bookingId, int caregiverId)
            throws SQLException, ServletException, IOException {
        CheckinDetailDTO detail = checkinService.loadCheckinDetail(bookingId, caregiverId);
        if (detail == null) {
            response.sendRedirect(request.getContextPath() + "/caregiver/shifts?acceptError=not_found");
            return;
        }
        // Never expose the customer's EVV OTP back to the caregiver view.
        detail.setEvvOtp(null);
        request.setAttribute("detail", detail);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    private UserSessionDTO getCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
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
