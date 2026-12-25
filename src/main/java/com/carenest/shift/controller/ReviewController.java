package com.carenest.shift.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.shift.service.ReviewService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/**
 * Thin customer controller to view Post-Shift Status Report and submit/edit Caregiver Review.
 */
@WebServlet(name = "ReviewController", urlPatterns = {"/customer/review"})
public class ReviewController extends HttpServlet {

    private final ReviewService reviewService = new ReviewService();

    /**
     * Xử lý GET /customer/review: kiểm tra đăng nhập và quyền sở hữu booking, tải báo cáo sau ca
     * cùng đánh giá hiện có (nếu đã gửi thì hiển thị chỉ đọc) và forward sang customer/review.jsp.
     */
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
            Map<String, Object> model = reviewService.loadReviewPage(bookingId, user.getUserId());
            String status = (String) model.get("status");

            if ("NOT_FOUND".equals(status)) {
                response.sendRedirect(request.getContextPath() + "/customer/appointments?error=invalid_booking");
                return;
            }
            if ("FORBIDDEN".equals(status)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                request.setAttribute("requestedPath", "/customer/review");
                request.getRequestDispatcher("/WEB-INF/views/common/403.jsp").forward(request, response);
                return;
            }

            request.setAttribute("booking", model.get("booking"));
            request.setAttribute("existingReview", model.get("existingReview"));
            request.setAttribute("selectedTags", model.get("selectedTags"));
            request.setAttribute("freeComment", model.get("freeComment"));
            request.getRequestDispatcher("/WEB-INF/views/customer/review.jsp").forward(request, response);
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/customer/appointments?error=invalid_booking");
        } catch (SQLException e) {
            throw new ServletException("Failed to load report & review page", e);
        }
    }

    /**
     * Xử lý POST /customer/review: nhận số sao, các tiêu chí chọn và nhận xét, gọi ReviewService lưu đánh giá 1 lần duy nhất
     * (chặn gửi lại nếu ALREADY_REVIEWED) rồi redirect về trang review theo mẫu PRG.
     */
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
            String[] criteriaTags = request.getParameterValues("criteriaTags");
            String comment = request.getParameter("comment");

            String outcome = reviewService.saveOrUpdateReview(bookingId, user.getUserId(), rating, criteriaTags, comment);
            if ("FORBIDDEN".equals(outcome)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                request.setAttribute("requestedPath", "/customer/review");
                request.getRequestDispatcher("/WEB-INF/views/common/403.jsp").forward(request, response);
                return;
            }
            if ("CREATED".equals(outcome)) {
                response.sendRedirect(request.getContextPath() + "/customer/review?bookingId="
                        + bookingId + "&saved=created");
                return;
            }
            response.sendRedirect(request.getContextPath() + "/customer/review?bookingId="
                    + bookingId + "&error=" + outcome.toLowerCase());
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/customer/appointments?error=invalid_booking");
        } catch (SQLException e) {
            throw new ServletException("Failed to submit review", e);
        }
    }
}
