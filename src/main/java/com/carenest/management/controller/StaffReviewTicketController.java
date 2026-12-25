package com.carenest.management.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.management.service.StaffReviewTicketService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/**
 * Thin controller for Staff Reviews moderation and reply (/staff/reviews).
 */
@WebServlet(name = "StaffReviewTicketController", urlPatterns = {"/staff/reviews"})
public class StaffReviewTicketController extends HttpServlet {

    private final StaffReviewTicketService service = new StaffReviewTicketService();

    /**
     * Xử lý GET /staff/reviews: nhận bộ lọc mức sao, trạng thái phản hồi, từ khóa và số trang,
     * gọi StaffReviewTicketService tải KPI + danh sách đánh giá (20 dòng/trang) và forward sang staff/reviews.jsp.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            Map<String, Object> model = service.loadDashboard(
                    request.getParameter("ratingFilter"),
                    request.getParameter("replyFilter"),
                    request.getParameter("rq"),
                    request.getParameter("page"));
            model.forEach(request::setAttribute);
        } catch (SQLException e) {
            throw new ServletException("Failed to load staff reviews", e);
        }
        request.getRequestDispatcher("/WEB-INF/views/staff/reviews.jsp").forward(request, response);
    }

    /**
     * Xử lý POST /staff/reviews (action=reply_review): lưu phản hồi của Staff cho đánh giá,
     * tự động gửi thông báo REVIEW_REPLIED về cho khách hàng rồi redirect về /staff/reviews.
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

        String action = request.getParameter("action");
        String baseRedirect = request.getContextPath() + "/staff/reviews";

        try {
            if ("reply_review".equals(action)) {
                int reviewId = Integer.parseInt(request.getParameter("reviewId"));
                String reply = request.getParameter("staffReply");
                boolean ok = service.replyReview(reviewId, user.getUserId(), reply);
                response.sendRedirect(baseRedirect + "?replied=" + (ok ? "1" : "0"));
            } else {
                response.sendRedirect(baseRedirect);
            }
        } catch (NumberFormatException e) {
            response.sendRedirect(baseRedirect + "?replied=0");
        } catch (SQLException e) {
            throw new ServletException("Failed to process staff review action: " + action, e);
        }
    }
}
