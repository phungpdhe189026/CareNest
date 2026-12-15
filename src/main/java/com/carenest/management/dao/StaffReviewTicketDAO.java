package com.carenest.management.dao;

import com.carenest.common.DbContext;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO for Staff Reviews moderation and customer reply (/staff/reviews).
 */
public class StaffReviewTicketDAO {

    public Map<String, Integer> getKpis() throws SQLException {
        Map<String, Integer> kpis = new HashMap<>();
        kpis.put("totalReviews", 0);
        kpis.put("lowRatingReviews", 0);
        kpis.put("unrepliedReviews", 0);
        kpis.put("hiddenReviews", 0);

        String reviewSql = "SELECT "
                + "COUNT(*) AS total_cnt, "
                + "SUM(CASE WHEN rating <= 3 THEN 1 ELSE 0 END) AS low_cnt, "
                + "SUM(CASE WHEN staff_reply IS NULL OR TRIM(staff_reply) = '' THEN 1 ELSE 0 END) AS unreplied_cnt, "
                + "SUM(CASE WHEN is_auto_hidden = 1 THEN 1 ELSE 0 END) AS hidden_cnt "
                + "FROM Reviews";

        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(reviewSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                kpis.put("totalReviews", rs.getInt("total_cnt"));
                kpis.put("lowRatingReviews", rs.getInt("low_cnt"));
                kpis.put("unrepliedReviews", rs.getInt("unreplied_cnt"));
                kpis.put("hiddenReviews", rs.getInt("hidden_cnt"));
            }
        }
        return kpis;
    }

    public List<Map<String, Object>> searchReviews(String ratingFilter, String replyFilter, String keyword)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT r.review_id, r.booking_id, r.rating, r.comment, r.is_auto_hidden, r.hidden_reason, "
                + "r.staff_reply, r.replied_at, r.created_at, "
                + "b.booking_code, s.service_name, "
                + "cust.full_name AS customer_name, cust.phone AS customer_phone, "
                + "cg.full_name AS caregiver_name, "
                + "stf.full_name AS staff_name "
                + "FROM Reviews r "
                + "JOIN Bookings b ON r.booking_id = b.booking_id "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN Users cust ON r.customer_user_id = cust.user_id "
                + "JOIN Users cg ON r.caregiver_id = cg.user_id "
                + "LEFT JOIN Users stf ON r.replied_by_staff_id = stf.user_id "
                + "WHERE 1=1 ");

        List<Object> params = new ArrayList<>();
        if ("LOW".equals(ratingFilter)) {
            sql.append("AND r.rating <= 3 ");
        } else if ("HIGH".equals(ratingFilter)) {
            sql.append("AND r.rating >= 4 ");
        } else if ("HIDDEN".equals(ratingFilter)) {
            sql.append("AND r.is_auto_hidden = 1 ");
        }

        if ("UNREPLIED".equals(replyFilter)) {
            sql.append("AND (r.staff_reply IS NULL OR TRIM(r.staff_reply) = '') ");
        } else if ("REPLIED".equals(replyFilter)) {
            sql.append("AND r.staff_reply IS NOT NULL AND TRIM(r.staff_reply) != '' ");
        }

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            sql.append("AND (cust.full_name LIKE ? OR cg.full_name LIKE ? OR b.booking_code LIKE ? OR COALESCE(r.comment, '') LIKE ?) ");
            for (int i = 0; i < 4; i++) {
                params.add(like);
            }
        }

        sql.append("ORDER BY r.rating ASC, r.created_at DESC");

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, String.valueOf(params.get(i)));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("reviewId", rs.getInt("review_id"));
                    row.put("bookingId", rs.getInt("booking_id"));
                    row.put("bookingCode", rs.getString("booking_code"));
                    row.put("serviceName", rs.getString("service_name"));
                    row.put("rating", rs.getInt("rating"));
                    row.put("comment", rs.getString("comment"));
                    row.put("autoHidden", rs.getBoolean("is_auto_hidden"));
                    row.put("hiddenReason", rs.getString("hidden_reason"));
                    row.put("staffReply", rs.getString("staff_reply"));
                    row.put("repliedAt", rs.getTimestamp("replied_at"));
                    row.put("createdAt", rs.getTimestamp("created_at"));
                    row.put("customerName", rs.getString("customer_name"));
                    row.put("customerPhone", rs.getString("customer_phone"));
                    row.put("caregiverName", rs.getString("caregiver_name"));
                    row.put("staffName", rs.getString("staff_name"));
                    list.add(row);
                }
            }
        }
        return list;
    }

    public boolean replyReview(int reviewId, int staffId, String staffReply) throws SQLException {
        String sql = "UPDATE Reviews SET staff_reply = ?, replied_by_staff_id = ?, replied_at = NOW() "
                + "WHERE review_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, staffReply);
            ps.setInt(2, staffId);
            ps.setInt(3, reviewId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean toggleReviewVisibility(int reviewId, boolean hide, String reason) throws SQLException {
        String sql = "UPDATE Reviews SET is_auto_hidden = ?, hidden_reason = ? WHERE review_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, hide);
            ps.setString(2, hide ? reason : null);
            ps.setInt(3, reviewId);
            return ps.executeUpdate() > 0;
        }
    }
}
