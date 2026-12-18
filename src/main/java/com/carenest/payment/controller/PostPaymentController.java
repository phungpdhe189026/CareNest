package com.carenest.payment.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.Payment;
import com.carenest.payment.dao.PaymentDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Handles post-service payment (Pay Later after Post-Shift Report) via Cash or VNPAY Sandbox,
 * unlocking final Caregiver Check-out ({@code READY_TO_CHECKOUT}).
 */
@WebServlet(name = "PostPaymentController", urlPatterns = {"/customer/booking/post-payment"})
public class PostPaymentController extends HttpServlet {

    private final BookingDAO bookingDAO = new BookingDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = request.getSession(false) != null
                ? (UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        try {
            int bookingId = Integer.parseInt(request.getParameter("bookingId"));
            String channel = request.getParameter("channel");
            Booking booking = bookingDAO.getBookingById(bookingId);
            if (booking == null || !booking.isCreatorOrPayer(user.getUserId())
                    || !"UNPAID".equals(booking.getPaymentStatus())
                    || !"PENDING_FINAL_PAYMENT".equals(booking.getBookingStatus())) {
                response.sendRedirect(request.getContextPath() + "/customer/appointments?error=invalid_state");
                return;
            }

            if ("CASH".equalsIgnoreCase(channel)) {
                String txnRef = "CASH-" + booking.getBookingCode() + "-" + System.currentTimeMillis();
                Payment p = new Payment();
                p.setBookingId(bookingId);
                p.setPayerUserId(user.getUserId());
                p.setGatewayTxnRef(txnRef);
                p.setAmount(booking.getTotalAmount());
                p.setChannel("CASH");
                p.setStatus("PENDING");
                if (paymentDAO.createPayment(p, booking.getBookingStatus()) < 1
                        || paymentDAO.confirmPayment(p) != PaymentDAO.Outcome.PAID) {
                    response.sendRedirect(request.getContextPath() + "/customer/appointments?payment=changed");
                    return;
                }
                response.sendRedirect(request.getContextPath() + "/customer/appointments?payment=success&bookingId=" + bookingId);
            } else {
                response.sendRedirect(request.getContextPath() + "/payment/vnpay/create?bookingId=" + bookingId);
            }
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/customer/appointments?error=invalid_state");
        } catch (SQLException e) {
            throw new ServletException("Failed to process post-service payment", e);
        }
    }
}
