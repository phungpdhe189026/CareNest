package com.carenest.payment.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.Payment;
import com.carenest.common.util.AuthUtil;
import com.carenest.device.dao.DeviceOrderDAO;
import com.carenest.management.dao.ServiceDAO;
import com.carenest.payment.dao.PaymentDAO;
import com.carenest.payment.service.VnpayConfig;
import com.carenest.payment.service.VnpayConfig.Callback;
import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Map;

@WebServlet(name = "VnpayReturnController", urlPatterns = {
        VnpayConfig.VNP_RETURN_PATH, "/payment/vnpay/ipn",
        "/payment/vnpay/device/return", "/payment/vnpay/device/ipn"
})
public class VnpayReturnController extends HttpServlet {
    private final PaymentDAO payments = new PaymentDAO();
    private final BookingDAO bookings = new BookingDAO();
    private final ServiceDAO services = new ServiceDAO();
    private final DeviceOrderDAO devices = new DeviceOrderDAO();

    private enum Result {
        PAID("00", "Confirm Success"), ALREADY_PAID("02", "Order already confirmed"),
        FAILED("00", "Transaction unsuccessful"), UNKNOWN("01", "Order not found"),
        WRONG_AMOUNT("04", "Invalid amount"), INVALID("97", "Invalid signature"),
        ERROR("99", "Unable to process payment");

        final String code;
        final String message;

        Result(String code, String message) {
            this.code = code;
            this.message = message;
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        boolean ipn = path.endsWith("/ipn");
        Callback callback = VnpayConfig.verifyCallback(request.getParameterMap());
        // An unverified reference may only choose the failure page. Never use it to look up an order.
        String ref = callback == null ? request.getParameter("vnp_TxnRef") : callback.reference();
        boolean device = path.contains("/device/") || (ref != null && ref.startsWith("DEV"));
        try {
            Booking booking = null;
            Result result;
            if (callback == null) {
                result = Result.INVALID;
            } else if (callback.successful() && !callback.transactionNo().matches("[0-9]{1,15}")) {
                result = Result.ERROR;
            } else if (device) {
                result = payDevice(callback);
            } else {
                Payment payment = payments.getVnpayPayment(callback.reference());
                if (payment != null) booking = bookings.getBookingById(payment.getBookingId());
                result = booking == null ? Result.UNKNOWN : payBooking(callback, payment, booking);
            }

            if (ipn) {
                writeIpn(response, result);
                return;
            }
            boolean success = result == Result.PAID || result == Result.ALREADY_PAID;
            if (device) {
                response.sendRedirect(request.getContextPath() + "/customer/devices?tab=orders&payment="
                        + (success ? "success" : "failed"));
            } else {
                showBookingResult(request, response, booking, success);
            }
        } catch (SQLException | IllegalArgumentException | IllegalStateException ex) {
            if (!ipn) throw new ServletException("Error processing VNPAY return", ex);
            log("VNPAY IPN failed", ex);
            writeIpn(response, Result.ERROR);
        }
    }

    private Result payDevice(Callback callback) throws SQLException {
        String ref = callback.reference();
        if (!ref.matches("DEV[1-9][0-9]*X[0-9]{14}X[0-9a-f]{32}")) return Result.UNKNOWN;
        int id;
        try {
            id = Integer.parseInt(ref.substring(3, ref.indexOf('X')));
        } catch (NumberFormatException ex) {
            return Result.UNKNOWN;
        }
        Map<String, Object> order = devices.getOrder(id);
        if (order == null || !"BANK_TRANSFER".equals(order.get("payment_method"))) return Result.UNKNOWN;
        BigDecimal total = (BigDecimal) order.get("total_amount");
        if (!callback.matchesDevice((String) order.get("order_code"), total)) return Result.INVALID;
        if (!callback.matchesAmount(total)) return Result.WRONG_AMOUNT;
        if (!callback.successful()) return Result.FAILED;
        return devices.recordOnlinePayment(id, total) ? Result.PAID : Result.ALREADY_PAID;
    }

    private Result payBooking(Callback callback, Payment payment, Booking booking) throws SQLException {
        if (!callback.matchesAmount(payment.getAmount()) || !callback.matchesAmount(booking.getTotalAmount())) {
            return Result.WRONG_AMOUNT;
        }
        if ("SUCCESS".equals(payment.getStatus())) return Result.ALREADY_PAID;
        if (!callback.successful()) {
            payments.markPaymentFailed(callback.reference());
            return Result.FAILED;
        }
        if (!"PENDING".equals(payment.getStatus())) return Result.ERROR;
        if (!"UNPAID".equals(booking.getPaymentStatus())) return checkConcurrentPayment(callback.reference());

        String status = booking.getBookingStatus();
        String next = status;
        LocalDateTime expires = null;
        if ("PENDING_PAYMENT".equals(status)) {
            LocalDateTime now = LocalDateTime.now();
            boolean instant = BookingDAO.MODE_INSTANT.equalsIgnoreCase(booking.getBookingMode())
                    || !booking.getStartTime().isAfter(now);
            next = instant ? "SEARCHING_CAREGIVER" : "WAIT_CAREGIVER_ACCEPT";
            if (instant) expires = now.plusMinutes(bookings.getInstantSearchTimeoutMinutes());
        } else if (booking.isPayLaterStage()) {
            if ("PENDING_FINAL_PAYMENT".equals(status)) next = "READY_TO_CHECKOUT";
        } else {
            return Result.ERROR;
        }

        int id = booking.getBookingId();
        if (!payments.markPaymentSuccess(callback.reference(), id, payment.getAmount(), status, next, expires)) {
            return checkConcurrentPayment(callback.reference());
        }
        if ("SEARCHING_CAREGIVER".equals(next)) bookings.scanAndAssignInstantBooking(id);
        return Result.PAID;
    }

    private Result checkConcurrentPayment(String reference) throws SQLException {
        Payment current = payments.getVnpayPayment(reference);
        return current != null && "SUCCESS".equals(current.getStatus()) ? Result.ALREADY_PAID : Result.ERROR;
    }

    private void showBookingResult(HttpServletRequest request, HttpServletResponse response,
                                   Booking booking, boolean success) throws SQLException, ServletException, IOException {
        UserSessionDTO user = AuthUtil.getSessionUser(request);
        boolean caregiver = user != null && "CAREGIVER".equals(user.getRole());
        if (!success || booking == null || caregiver || user == null
                || !booking.isCreatorOrPayer(user.getUserId()) || booking.isPayLaterStage()) {
            String target = caregiver ? "/caregiver/shifts" : "/customer/appointments";
            response.sendRedirect(request.getContextPath() + target + "?payment=" + (success ? "success" : "failed")
                    + (booking == null ? "" : "&bookingId=" + booking.getBookingId()));
            return;
        }

        Booking updated = bookings.getBookingById(booking.getBookingId());
        request.setAttribute("booking", updated);
        request.setAttribute("service", services.getServiceById(updated.getServiceId()));
        if (updated.getCaregiverId() != null) {
            request.setAttribute("assignedCaregiver", bookings.getCaregiverInfoById(updated.getCaregiverId()));
        }
        request.getRequestDispatcher("/WEB-INF/views/customer/booking-confirm.jsp").forward(request, response);
    }

    private void writeIpn(HttpServletResponse response, Result result) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        response.getWriter().write(new Gson().toJson(Map.of("RspCode", result.code, "Message", result.message)));
    }
}
