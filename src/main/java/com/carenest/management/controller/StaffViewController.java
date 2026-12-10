package com.carenest.management.controller;

import com.carenest.booking.dao.BookingDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet(name = "StaffViewController", urlPatterns = {"/staff/sos", "/staff/reviews", "/staff/incidents"})
public class StaffViewController extends HttpServlet {

    private final BookingDAO bookingDAO = new BookingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if ("/staff/incidents".equals(path)) {
            try {
                request.setAttribute("incidents", bookingDAO.getCancelledPaidBookings());
            } catch (SQLException e) {
                throw new ServletException("Failed to load cancelled paid bookings", e);
            }
            request.getRequestDispatcher("/WEB-INF/views/staff/incidents.jsp").forward(request, response);
            return;
        }
        String view = "/staff/sos".equals(path)
                ? "/WEB-INF/views/staff/sos.jsp"
                : "/WEB-INF/views/staff/reviews.jsp";
        request.getRequestDispatcher(view).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/staff/incidents".equals(request.getServletPath())
                && "resolve".equals(request.getParameter("action"))) {
            try {
                int bookingId = Integer.parseInt(request.getParameter("bookingId"));
                bookingDAO.markIncidentResolved(bookingId);
                response.sendRedirect(request.getContextPath() + "/staff/incidents?resolved=1");
                return;
            } catch (SQLException | NumberFormatException e) {
                throw new ServletException("Failed to resolve incident", e);
            }
        }
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }
}
