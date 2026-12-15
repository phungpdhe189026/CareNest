package com.carenest.booking.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.service.BookingService;
import com.carenest.common.util.AuthUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

// UC-05 có controller riêng; lớp này chỉ tiếp nhận yêu cầu lịch hẹn.
@WebServlet(name = "CustomerViewController", urlPatterns = {
    "/customer/appointments"
})
public class CustomerViewController extends HttpServlet {

    private final BookingService bookingService = new BookingService();

    // Nhận GET /customer/appointments -> gọi bookingService.loadCustomerAppointments() lấy danh sách đơn -> forward sang appointments.jsp
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if ("/customer/appointments".equals(path)) {
            UserSessionDTO user = AuthUtil.requireRole(request, response, "CUSTOMER", "FAMILY", "ELDERLY");
            if (user == null) {
                return;
            }
            try {
                request.setAttribute("bookings", bookingService.loadCustomerAppointments(user.getUserId()));
            } catch (SQLException e) {
                throw new ServletException("Failed to load appointments", e);
            }
        }
        String view = switch (path) {
            case "/customer/appointments" -> "/WEB-INF/views/customer/appointments.jsp";
            default -> "/WEB-INF/views/common/dashboard.jsp";
        };
        request.getRequestDispatcher(view).forward(request, response);
    }
}
