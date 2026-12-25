package com.carenest.payment.controller;

import java.time.LocalDateTime;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.Payment;
import com.carenest.common.util.AuthUtil;
import com.carenest.device.service.DeviceOrderService;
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
import java.util.Map;
import java.util.UUID;

@WebServlet(name = "VnpayCreateController", urlPatterns = {"/payment/vnpay/create", "/payment/vnpay/device/create"})
public class VnpayCreateController extends HttpServlet {
    private final BookingDAO bookings = new BookingDAO();
    private final PaymentDAO payments = new PaymentDAO();
    private final DeviceOrderService devices = new DeviceOrderService();

    private record Checkout(String reference, BigDecimal total, String info, LocalDateTime deadline) {}

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(request, response, "FAMILY", "ELDERLY", "CAREGIVER");
        if (user == null) return;

        // Keep existing bookingId links and deviceOrderId links working alongside type + id.
        boolean legacyDevice = request.getServletPath().equals("/payment/vnpay/device/create");
        String type = request.getParameter("type");
        if (type == null && legacyDevice) type = "DEVICE";
        if (type == null && request.getParameter("bookingId") != null) type = "BOOKING";
        boolean device = "DEVICE".equals(type);
        if ((!device && !"BOOKING".equals(type)) || (legacyDevice && !device)
                || request.getParameter(device ? "bookingId" : "deviceOrderId") != null
                || request.getParameterMap().values().stream().anyMatch(values -> values.length != 1)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        if (device && !devices.isCustomer(user)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            String legacyId = request.getParameter(device ? "deviceOrderId" : "bookingId");
            String id = request.getParameter("id");
            if (id != null && legacyId != null) throw new NumberFormatException();
            int orderId = Integer.parseInt(id != null ? id : legacyId);
            if (orderId <= 0) throw new NumberFormatException();
            Checkout checkout = device ? deviceCheckout(user, orderId, request, response)
                    : bookingCheckout(user, orderId, response);
            if (checkout == null) return;

            String returnUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort()
                    + request.getContextPath() + VnpayConfig.VNP_RETURN_PATH;
            response.sendRedirect(VnpayConfig.paymentUrl(checkout.reference(), checkout.total(), checkout.info(),
                    returnUrl, request.getRemoteAddr(), checkout.deadline()));
        } catch (NumberFormatException ex) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        } catch (SQLException ex) {
            throw new ServletException("Failed to initiate VNPAY payment", ex);
        }
    }

    private Checkout deviceCheckout(UserSessionDTO user, int id, HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {
        Map<String, Object> order = devices.getCustomerOrder(user, id);
        if (order == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return null;
        }
        if (!devices.canPayOnline(order)) {
            response.sendRedirect(request.getContextPath() + "/customer/devices?tab=orders");
            return null;
        }
        String code = (String) order.get("order_code");
        BigDecimal total = (BigDecimal) order.get("total_amount");
        return new Checkout(VnpayConfig.deviceReference(id, code, total), total, "Thanh toan thiet bi " + code, (LocalDateTime) order.get("payment_deadline_at"));
    }

    private Checkout bookingCheckout(UserSessionDTO user, int id, HttpServletResponse response)
            throws SQLException, IOException {
        Booking booking = bookings.getBookingById(id);
        boolean caregiver = "CAREGIVER".equals(user.getRole());
        boolean authorized = booking != null && (caregiver
                ? Integer.valueOf(user.getUserId()).equals(booking.getCaregiverId())
                : booking.isCreatorOrPayer(user.getUserId()));
        if (!authorized) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return null;
        }
        boolean payNow = !caregiver && "PENDING_PAYMENT".equals(booking.getBookingStatus());
        if (!"UNPAID".equals(booking.getPaymentStatus()) || (!payNow && !booking.isPayLaterStage())) {
            response.sendError(HttpServletResponse.SC_CONFLICT);
            return null;
        }

        String reference = booking.getBookingCode() + "-" + UUID.randomUUID().toString().replace("-", "");
        Payment payment = new Payment();
        payment.setBookingId(id);
        payment.setPayerUserId(user.getUserId());
        payment.setGatewayTxnRef(reference);
        payment.setAmount(booking.getTotalAmount());
        payment.setChannel("VNPAY");
        payment.setStatus("PENDING");
        if (payments.createPayment(payment, booking.getBookingStatus()) < 1) {
            response.sendError(409, "Đơn đã hết hạn, thay đổi hoặc có giao dịch đang chờ xử lý.");
            return null;
        }
        return new Checkout(reference, booking.getTotalAmount(), "Thanh toan CareNest " + booking.getBookingCode(), payment.getExpiresAt());
    }
}
