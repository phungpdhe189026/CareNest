package com.carenest.management.service;

import com.carenest.management.dao.StaffReviewTicketDAO;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Service layer for Staff Reviews moderation and customer reply (/staff/reviews).
 */
public class StaffReviewTicketService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    private final StaffReviewTicketDAO dao = new StaffReviewTicketDAO();

    public Map<String, Object> loadDashboard(
            String rawRatingFilter,
            String rawReplyFilter,
            String rawReviewKeyword,
            String rawPage) throws SQLException {

        String ratingFilter = normalizeRatingFilter(rawRatingFilter);
        String replyFilter = normalizeReplyFilter(rawReplyFilter);
        String reviewKeyword = rawReviewKeyword != null ? rawReviewKeyword.trim() : "";
        int page = Math.max(1, parseIntOrDefault(rawPage, 1));

        int totalRows = dao.countReviews(ratingFilter, replyFilter, reviewKeyword);
        int totalPages = Math.max(1, (int) Math.ceil((double) totalRows / DEFAULT_PAGE_SIZE));
        if (page > totalPages) {
            page = totalPages;
        }
        int startItem = totalRows == 0 ? 0 : (page - 1) * DEFAULT_PAGE_SIZE + 1;
        int endItem = Math.min(totalRows, page * DEFAULT_PAGE_SIZE);

        Map<String, Object> model = new HashMap<>();
        model.put("kpis", dao.getKpis());
        model.put("reviews", dao.searchReviews(ratingFilter, replyFilter, reviewKeyword, page, DEFAULT_PAGE_SIZE));
        model.put("ratingFilter", ratingFilter);
        model.put("replyFilter", replyFilter);
        model.put("rq", reviewKeyword);
        model.put("page", page);
        model.put("pageSize", DEFAULT_PAGE_SIZE);
        model.put("totalRows", totalRows);
        model.put("totalPages", totalPages);
        model.put("startItem", startItem);
        model.put("endItem", endItem);
        return model;
    }

    private int parseIntOrDefault(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public boolean replyReview(int reviewId, int staffId, String staffReply) throws SQLException {
        if (staffReply == null || staffReply.isBlank()) {
            return false;
        }
        return dao.replyReview(reviewId, staffId, staffReply.trim());
    }

    private String normalizeRatingFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "LOW", "HIGH", "ALL" -> raw.trim();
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
