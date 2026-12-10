package com.carenest.payment.controller;

import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Booking;
import com.carenest.management.dao.ServiceDAO;
import com.carenest.payment.dao.PaymentDAO;
import com.carenest.payment.service.VnpayConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

/**
 * Handles VNPAY Sandbox callback return URL, verifies signature, and activates the booking flow.
 */
@WebServlet(name = "VnpayReturnController", urlPatterns = {"/payment/vnpay/return"})
public class VnpayReturnController extends HttpServlet {

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Map<String, String> fields = new HashMap<>();
        for (Enumeration<String> params = request.getParameterNames(); params.hasMoreElements();) {
            String fieldName = params.nextElement();
            String fieldValue = request.getParameter(fieldName);
            if (fieldValue != null && !fieldValue.isEmpty()) {
                fields.put(fieldName, fieldValue);
            }
        }

        String vnpSecureHash = fields.remove("vnp_SecureHash");
        fields.remove("vnp_SecureHashType");
        String signValue = VnpayConfig.hashAllFields(fields);

        String txnRef = request.getParameter("vnp_TxnRef");
        String responseCode = request.getParameter("vnp_ResponseCode");

        try {
            int bookingId = paymentDAO.getBookingIdByTxnRef(txnRef);
            Booking booking = bookingDAO.getBookingById(bookingId);
            boolean validSignature = signValue.equalsIgnoreCase(vnpSecureHash);
            com.carenest.auth.dto.UserSessionDTO currentUser = request.getSession(false) != null
                    ? (com.carenest.auth.dto.UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
            boolean isCaregiver = currentUser != null && "CAREGIVER".equals(currentUser.getRole());

            if (validSignature && "00".equals(responseCode) && booking != null) {
                BigDecimal paidAmount = new BigDecimal(request.getParameter("vnp_Amount")).divide(BigDecimal.valueOf(100));

                String st = booking.getBookingStatus();
                if ("IN_PROGRESS".equals(st) || "WAIT_REPORT".equals(st)
                        || "PENDING_FINAL_PAYMENT".equals(st) || "READY_TO_CHECKOUT".equals(st)) {
                    String targetStatus = "PENDING_FINAL_PAYMENT".equals(st) ? "READY_TO_CHECKOUT" : st;
                    paymentDAO.markPaymentSuccess(txnRef, bookingId, paidAmount, targetStatus);
                    String redirectPath = isCaregiver
                            ? "/caregiver/shifts?payment=success&bookingId=" + bookingId
                            : "/customer/appointments?payment=success&bookingId=" + bookingId;
                    response.sendRedirect(request.getContextPath() + redirectPath);
                    return;
                }

                if ("PENDING_PAYMENT".equals(booking.getBookingStatus())) {
                    boolean isInstant = BookingDAO.MODE_INSTANT.equalsIgnoreCase(booking.getBookingMode())
                            || !booking.getStartTime().isAfter(LocalDateTime.now());
                    String nextStatus = isInstant ? "SEARCHING_CAREGIVER" : "WAIT_CAREGIVER_ACCEPT";
                    LocalDateTime searchExpiresAt = isInstant
                            ? LocalDateTime.now().plusMinutes(bookingDAO.getInstantSearchTimeoutMinutes())
                            : null;
                    paymentDAO.markPaymentSuccess(txnRef, bookingId, paidAmount, nextStatus, searchExpiresAt);
                    if (isInstant) {
                        bookingDAO.scanAndAssignInstantBooking(bookingId);
                    }
                }

                Booking updatedBooking = bookingDAO.getBookingById(bookingId);
                request.setAttribute("booking", updatedBooking);
                request.setAttribute("service", serviceDAO.getServiceById(updatedBooking.getServiceId()));
                if (updatedBooking.getCaregiverId() != null) {
                    request.setAttribute("assignedCaregiver", bookingDAO.getCaregiverInfoById(updatedBooking.getCaregiverId()));
                }
                request.getRequestDispatcher("/WEB-INF/views/customer/booking-confirm.jsp").forward(request, response);
            } else {
                paymentDAO.markPaymentFailed(txnRef);
                String failPath = isCaregiver
                        ? "/caregiver/shifts?payment=failed&bookingId=" + bookingId
                        : "/customer/appointments?payment=failed&bookingId=" + bookingId;
                response.sendRedirect(request.getContextPath() + failPath);
            }
        } catch (SQLException e) {
            throw new ServletException("Error processing VNPAY return", e);
        }
    }
}
