package com.carenest.booking.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.shift.service.CheckinService;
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

    private final BookingDAO bookingDAO = new BookingDAO();
    private final CheckinService checkinService = new CheckinService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if ("/customer/appointments".equals(path)) {
            UserSessionDTO user = request.getSession(false) != null
                    ? (UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
            if (user == null) {
                response.sendRedirect(request.getContextPath() + "/login");
                return;
            }
            try {
                bookingDAO.processPlatformDispatchTick();
                checkinService.ensureEvvOtpsForCustomer(user.getUserId());
                request.setAttribute("bookings", bookingDAO.getBookingsByUser(user.getUserId()));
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
