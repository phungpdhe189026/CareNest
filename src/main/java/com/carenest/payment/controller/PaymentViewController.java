package com.carenest.payment.controller;

import com.carenest.loyalty.controller.LoyaltyView;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Booking;
import com.carenest.device.service.DeviceOrderService;
import com.carenest.management.dao.ServiceDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/** Read-only payment view. Existing Booking actions and gateway URLs remain unchanged. */
@WebServlet(name = "PaymentViewController", urlPatterns = {"/payment"})
public class PaymentViewController extends HttpServlet {
    private final DeviceOrderService devices = new DeviceOrderService();
    private final BookingDAO bookings = new BookingDAO();
    private final ServiceDAO services = new ServiceDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        UserSessionDTO user = req.getSession(false) == null ? null : (UserSessionDTO) req.getSession(false).getAttribute("currentUser");
        if (user == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (!devices.isCustomer(user)) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String type = req.getParameter("type");
        if (!"DEVICE".equals(type) && !"BOOKING".equals(type)) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            int id = Integer.parseInt(req.getParameter("id"));
            if (id <= 0) throw new NumberFormatException();
            if ("DEVICE".equals(type)) {
                Map<String, Object> order = devices.getCustomerOrder(user, id);
                if (order == null) {
                    res.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                String target = "BANK_TRANSFER".equals(order.get("payment_method")) ? "?pay=" + id : "?tab=orders";
                res.sendRedirect(req.getContextPath() + "/customer/devices" + target);
                return;
            } else {
                Booking booking = bookings.getBookingById(id);
                if (booking == null || !booking.isCreatorOrPayer(user.getUserId())) {
                    res.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                if (!java.util.Set.of("PENDING_PAYMENT","PENDING_FINAL_PAYMENT").contains(booking.getBookingStatus()) || !"UNPAID".equals(booking.getPaymentStatus())) {
                    res.sendError(HttpServletResponse.SC_CONFLICT, "Vui lòng sử dụng thao tác thanh toán phù hợp trong Lịch hẹn.");
                    return;
                }
                LoyaltyView.load(req, user.getUserId(), id);
                req.setAttribute("booking", booking);
                req.setAttribute("service", services.getServiceById(booking.getServiceId()));
            }
            req.setAttribute("paymentType", type);
            req.getRequestDispatcher("/WEB-INF/views/customer/booking-payment.jsp").forward(req, res);
        } catch (NumberFormatException ex) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
        } catch (SQLException ex) {
            throw new ServletException("Unable to load payment view", ex);
        }
    }
}
