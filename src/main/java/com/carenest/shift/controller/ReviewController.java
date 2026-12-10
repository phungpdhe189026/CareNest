package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.PostShiftReport;
import com.carenest.common.entity.Review;
import com.carenest.shift.dao.ShiftDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Customer controller to view Post-Shift Status Report and submit Rate & Review.
 */
@WebServlet(name = "ReviewController", urlPatterns = {"/customer/review"})
public class ReviewController extends HttpServlet {

    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final BookingDAO bookingDAO = new BookingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = request.getSession(false) != null
                ? (UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        try {
            int bookingId = Integer.parseInt(request.getParameter("bookingId"));
            Booking booking = bookingDAO.getBookingById(bookingId);
            PostShiftReport report = shiftDAO.getReportByBookingId(bookingId);
            request.setAttribute("booking", booking);
            request.setAttribute("report", report);
            request.getRequestDispatcher("/WEB-INF/views/customer/review.jsp").forward(request, response);
        } catch (SQLException | NumberFormatException e) {
            throw new ServletException("Failed to load report & review page", e);
        }
    }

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
            int rating = Integer.parseInt(request.getParameter("rating"));
            String comment = request.getParameter("comment");

            Booking booking = bookingDAO.getBookingById(bookingId);
            if (booking == null || booking.getCaregiverId() == null) {
                response.sendRedirect(request.getContextPath() + "/customer/booking?error=invalid_booking");
                return;
            }

            Review review = new Review();
            review.setBookingId(bookingId);
            review.setCustomerUserId(user.getUserId());
            review.setCaregiverId(booking.getCaregiverId());
            review.setRating(rating);
            review.setComment(comment);

            shiftDAO.submitReview(review);
            response.sendRedirect(request.getContextPath() + "/customer/appointments?reviewed=1");
        } catch (SQLException | NumberFormatException e) {
            throw new ServletException("Failed to submit review", e);
        }
    }
}
