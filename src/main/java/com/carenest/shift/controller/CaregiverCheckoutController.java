package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.AuthUtil;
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
 * Caregiver check-out controller ({@code /caregiver/checkout}): completes a shift
 * once the post-shift report is submitted and {@code PAID} settlement is confirmed.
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

        try {
            CheckoutResult result = checkoutService.processCaregiverCheckout(bookingId, user.getUserId());
            if (result.completed()) {
                request.getSession(true).setAttribute("checkoutSuccessMsg", result.message());
                response.sendRedirect(request.getContextPath() + "/caregiver/shifts?checkout=1");
                return;
            }
            request.setAttribute("checkoutError", result.message());
            forwardDetailView(request, response, bookingId, user.getUserId());
        } catch (SQLException e) {
            throw new ServletException("Failed to process check-out", e);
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
