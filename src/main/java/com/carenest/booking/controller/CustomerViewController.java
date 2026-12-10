package com.carenest.booking.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet(name = "CustomerViewController", urlPatterns = {
    "/customer/appointments", "/customer/health"
})
public class CustomerViewController extends HttpServlet {

    private final BookingDAO bookingDAO = new BookingDAO();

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
                request.setAttribute("bookings", bookingDAO.getBookingsByUser(user.getUserId()));
            } catch (SQLException e) {
                throw new ServletException("Failed to load appointments", e);
            }
        }
        String view = switch (path) {
            case "/customer/appointments" -> "/WEB-INF/views/customer/appointments.jsp";
            case "/customer/health" -> "/WEB-INF/views/customer/health.jsp";
            default -> "/WEB-INF/views/common/dashboard.jsp";
        };
        request.getRequestDispatcher(view).forward(request, response);
    }
}
