package com.carenest.shift.service;

import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.Review;
import com.carenest.shift.dao.ShiftDAO;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Service layer for customer Caregiver Review creation/editing.
 */
public class ReviewService {

    private static final String CRITERIA_PREFIX = "[Tiêu chí: ";
    private static final String CRITERIA_SUFFIX = "]";

    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final BookingDAO bookingDAO = new BookingDAO();

    /**
     * Tải dữ liệu cho trang Báo cáo sau ca & Đánh giá (/customer/review):
     * kiểm tra tồn tại booking, kiểm tra quyền sở hữu của khách hàng, tải review hiện có (nếu đã gửi)
     * và tách riêng các thẻ tiêu chí (criteria tags) với phần nhận xét tự do.
     */
    public Map<String, Object> loadReviewPage(int bookingId, int userId) throws SQLException {
        Map<String, Object> result = new HashMap<>();
        Booking booking = bookingDAO.getBookingById(bookingId);
        if (booking == null) {
            result.put("status", "NOT_FOUND");
            return result;
        }
        if (!shiftDAO.isBookingOwnedByCustomer(bookingId, userId)) {
            result.put("status", "FORBIDDEN");
            return result;
        }

        Review existingReview = shiftDAO.getReviewByBookingId(bookingId);

        Set<String> selectedTags = Collections.emptySet();
        String freeComment = "";
        if (existingReview != null && existingReview.getComment() != null) {
            String raw = existingReview.getComment();
            if (raw.startsWith(CRITERIA_PREFIX)) {
                int endIdx = raw.indexOf(CRITERIA_SUFFIX);
                if (endIdx > CRITERIA_PREFIX.length()) {
                    String tagPart = raw.substring(CRITERIA_PREFIX.length(), endIdx);
                    selectedTags = new LinkedHashSet<>();
                    for (String t : tagPart.split(";")) {
                        String trimmed = t.trim();
                        if (!trimmed.isEmpty()) {
                            selectedTags.add(trimmed);
                        }
                    }
                    freeComment = raw.substring(endIdx + 1).trim();
                } else {
                    freeComment = raw;
                }
            } else {
                freeComment = raw;
            }
        }

        result.put("status", "OK");
        result.put("booking", booking);
        result.put("existingReview", existingReview);
        result.put("selectedTags", selectedTags);
        result.put("freeComment", freeComment);
        return result;
    }

    /**
     * Lưu đánh giá 1 lần duy nhất cho ca đã hoàn thành (COMPLETED) thuộc quyền sở hữu của khách hàng.
     * Chặn gửi lại nếu ca đã được đánh giá trước đó (trả về ALREADY_REVIEWED), đồng thời cập nhật điểm TB Caregiver.
     */
    public String saveOrUpdateReview(int bookingId, int userId, int rating, String[] criteriaTags, String rawComment)
            throws SQLException {
        Booking booking = bookingDAO.getBookingById(bookingId);
        if (booking == null || booking.getCaregiverId() == null) {
            return "INVALID_BOOKING";
        }
        if (!shiftDAO.isBookingOwnedByCustomer(bookingId, userId)) {
            return "FORBIDDEN";
        }
        if (!"COMPLETED".equals(booking.getBookingStatus())) {
            return "NOT_COMPLETED";
        }

        int safeRating = Math.max(1, Math.min(5, rating));
        String formattedComment = buildCommentWithCriteria(criteriaTags, rawComment);

        Review existing = shiftDAO.getReviewByBookingId(bookingId);
        if (existing != null) {
            return "ALREADY_REVIEWED";
        }

        Review review = new Review();
        review.setBookingId(bookingId);
        review.setCustomerUserId(userId);
        review.setCaregiverId(booking.getCaregiverId());
        review.setRating(safeRating);
        review.setComment(formattedComment);
        boolean ok = shiftDAO.submitReview(review);
        return ok ? "CREATED" : "ERROR";
    }

    /**
     * Ghép danh sách tiêu chí đánh giá (dạng "[Tiêu chí: A; B]") với nhận xét tự do
     * và cắt tối đa 500 ký tự theo giới hạn cột comment trong DB.
     */
    private String buildCommentWithCriteria(String[] criteriaTags, String rawComment) {
        StringBuilder sb = new StringBuilder();
        if (criteriaTags != null && criteriaTags.length > 0) {
            Set<String> cleanTags = new LinkedHashSet<>();
            Arrays.stream(criteriaTags)
                  .filter(t -> t != null && !t.isBlank())
                  .map(String::trim)
                  .forEach(cleanTags::add);
            if (!cleanTags.isEmpty()) {
                sb.append(CRITERIA_PREFIX).append(String.join("; ", cleanTags)).append(CRITERIA_SUFFIX);
            }
        }
        if (rawComment != null && !rawComment.isBlank()) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(rawComment.trim());
        }
        String combined = sb.toString();
        return combined.length() > 500 ? combined.substring(0, 500) : combined;
    }
}
