package com.carenest.booking.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.shift.service.CheckinService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Allows an {@code ELDERLY} or {@code FAMILY} customer to remotely approve a caregiver's
 * {@code CHECKIN_PENDING_OVERRIDE} request when GPS/OTP check-in is unavailable.
 */
@WebServlet(name = "CustomerCheckinApproveController", urlPatterns = {"/customer/checkin-approve"})
public class CustomerCheckinApproveController extends HttpServlet {

    private final CheckinService checkinService = new CheckinService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        try {
            int bookingId = Integer.parseInt(request.getParameter("bookingId"));
            String action = request.getParameter("action");
            if ("reject".equals(action)) {
                boolean ok = checkinService.rejectRemoteCheckinByCustomer(bookingId, user.getUserId());
                response.sendRedirect(request.getContextPath() + "/customer/appointments?checkinRejected=" + (ok ? "1" : "0"));
                return;
            }
            boolean ok = checkinService.approveRemoteCheckinByCustomer(bookingId, user.getUserId());
            response.sendRedirect(request.getContextPath() + "/customer/appointments?checkinApproved=" + (ok ? "1" : "0"));
        } catch (NumberFormatException ex) {
            response.sendRedirect(request.getContextPath() + "/customer/appointments?checkinApproved=0");
        } catch (SQLException ex) {
            throw new ServletException("Failed to approve remote caregiver check-in", ex);
        }
    }
}
