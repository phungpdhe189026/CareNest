package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.AuthUtil;
import com.carenest.common.util.GeoUtil;
import com.carenest.shift.dto.CheckoutDetailDTO;
import com.carenest.shift.service.CheckoutService;
import com.carenest.shift.service.CheckoutService.CheckoutResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Caregiver EVV Check-out controller ({@code /caregiver/checkout}): validates GPS proximity
 * or 6-digit EVV OTP after post-shift report submission and {@code PAID} settlement.
 */
@WebServlet(name = "CaregiverCheckoutController", urlPatterns = {"/caregiver/checkout"})
public class CaregiverCheckoutController extends HttpServlet {

    private static final String VIEW = "/WEB-INF/views/caregiver/checkout.jsp";
    private final CheckoutService checkoutService = new CheckoutService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(request, response, "CAREGIVER");
        if (user == null) {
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
            throw new ServletException("Failed to load caregiver check-out page", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(request, response, "CAREGIVER");
        if (user == null) {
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

        try {
            CheckoutResult result = checkoutService.processCaregiverCheckout(
                    bookingId, user.getUserId(), mode, lat, lng, evvOtp);
            if (result.completed()) {
                request.getSession(true).setAttribute("checkoutSuccessMsg", result.message());
                response.sendRedirect(request.getContextPath() + "/caregiver/shifts?checkout=1");
                return;
            }
            request.setAttribute("checkoutError", result.message());
            forwardDetailView(request, response, bookingId, user.getUserId());
        } catch (SQLException e) {
            throw new ServletException("Failed to process EVV check-out", e);
        }
    }

    private void forwardDetailView(HttpServletRequest request, HttpServletResponse response,
                                   int bookingId, int caregiverId)
            throws SQLException, ServletException, IOException {
        CheckoutDetailDTO detail = checkoutService.loadCheckoutDetail(bookingId, caregiverId);
        if (detail == null) {
            response.sendRedirect(request.getContextPath() + "/caregiver/shifts?acceptError=not_found");
            return;
        }
        // Never expose the customer's EVV OTP back to the caregiver DOM.
        detail.setEvvOtp(null);
        request.setAttribute("detail", detail);
        request.getRequestDispatcher(VIEW).forward(request, response);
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
