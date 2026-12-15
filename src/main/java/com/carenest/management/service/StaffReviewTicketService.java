package com.carenest.management.service;

import com.carenest.management.dao.StaffReviewTicketDAO;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Service layer for Staff Reviews moderation and customer reply (/staff/reviews).
 */
public class StaffReviewTicketService {

    private final StaffReviewTicketDAO dao = new StaffReviewTicketDAO();

    public Map<String, Object> loadDashboard(
            String rawRatingFilter,
            String rawReplyFilter,
            String rawReviewKeyword) throws SQLException {

        String ratingFilter = normalizeRatingFilter(rawRatingFilter);
        String replyFilter = normalizeReplyFilter(rawReplyFilter);
        String reviewKeyword = rawReviewKeyword != null ? rawReviewKeyword.trim() : "";

        Map<String, Object> model = new HashMap<>();
        model.put("kpis", dao.getKpis());
        model.put("reviews", dao.searchReviews(ratingFilter, replyFilter, reviewKeyword));
        model.put("ratingFilter", ratingFilter);
        model.put("replyFilter", replyFilter);
        model.put("rq", reviewKeyword);
        return model;
    }

    public boolean replyReview(int reviewId, int staffId, String staffReply) throws SQLException {
        if (staffReply == null || staffReply.isBlank()) {
            return false;
        }
        return dao.replyReview(reviewId, staffId, staffReply.trim());
    }

    public boolean toggleReviewVisibility(int reviewId, boolean hide, String reason) throws SQLException {
        String cleanReason = (reason != null && !reason.isBlank()) ? reason.trim() : "Vi phạm tiêu chuẩn cộng đồng";
        return dao.toggleReviewVisibility(reviewId, hide, cleanReason);
    }

    private String normalizeRatingFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "LOW", "HIGH", "HIDDEN", "ALL" -> raw.trim();
            default -> "ALL";
        };
    }

    private String normalizeReplyFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "UNREPLIED", "REPLIED", "ALL" -> raw.trim();
            default -> "ALL";
        };
    }
}
