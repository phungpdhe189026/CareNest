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

    /**
     * Tính KPI tổng quan đánh giá cho Staff: tổng số đánh giá, số đánh giá thấp (<=3 sao) và số đánh giá chưa phản hồi.
     */
    public Map<String, Integer> getKpis() throws SQLException {
        Map<String, Integer> kpis = new HashMap<>();
        kpis.put("totalReviews", 0);
        kpis.put("lowRatingReviews", 0);
        kpis.put("unrepliedReviews", 0);

        String reviewSql = "SELECT "
                + "COUNT(*) AS total_cnt, "
                + "SUM(CASE WHEN rating <= 3 THEN 1 ELSE 0 END) AS low_cnt, "
                + "SUM(CASE WHEN staff_reply IS NULL OR TRIM(staff_reply) = '' THEN 1 ELSE 0 END) AS unreplied_cnt "
                + "FROM Reviews";

        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(reviewSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                kpis.put("totalReviews", rs.getInt("total_cnt"));
                kpis.put("lowRatingReviews", rs.getInt("low_cnt"));
                kpis.put("unrepliedReviews", rs.getInt("unreplied_cnt"));
            }
        }
        return kpis;
    }

    /**
     * Đếm tổng số đánh giá khớp bộ lọc để phục vụ phân trang phía server.
     */
    public int countReviews(String ratingFilter, String replyFilter, String keyword) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildReviewWhere(ratingFilter, replyFilter, keyword, params);
        String sql = "SELECT COUNT(*) "
                + "FROM Reviews r "
                + "JOIN Bookings b ON r.booking_id = b.booking_id "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN Users cust ON r.customer_user_id = cust.user_id "
                + "JOIN Users cg ON r.caregiver_id = cg.user_id "
                + where;
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Truy vấn danh sách đánh giá có phân trang (ưu tiên xếp đánh giá sao thấp lên đầu để Staff xử lý trước).
     */
    public List<Map<String, Object>> searchReviews(
            String ratingFilter, String replyFilter, String keyword, int page, int pageSize)
            throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildReviewWhere(ratingFilter, replyFilter, keyword, params);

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
                + "LEFT JOIN Users stf ON r.replied_by_staff_id = stf.user_id ");
        sql.append(where);
        sql.append("ORDER BY r.rating ASC, r.created_at DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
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

    /**
     * Xây dựng mệnh đề WHERE động theo bộ lọc số sao, trạng thái phản hồi và từ khóa tìm kiếm.
     */
    private String buildReviewWhere(String ratingFilter, String replyFilter, String keyword, List<Object> params) {
        StringBuilder sql = new StringBuilder("WHERE 1=1 ");
        if ("LOW".equals(ratingFilter)) {
            sql.append("AND r.rating <= 3 ");
        } else if ("HIGH".equals(ratingFilter)) {
            sql.append("AND r.rating >= 4 ");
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
        return sql.toString();
    }

    /**
     * Gắn lần lượt danh sách tham số (Integer, String) vào PreparedStatement.
     */
    private void bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object val = params.get(i);
            if (val instanceof Integer iv) {
                ps.setInt(i + 1, iv);
            } else {
                ps.setString(i + 1, String.valueOf(val));
            }
        }
    }

    /**
     * Lưu phản hồi của Staff vào bảng Reviews và gửi thông báo REVIEW_REPLIED cho khách hàng
     * trong cùng một Transaction (khóa dòng FOR UPDATE).
     */
    public boolean replyReview(int reviewId, int staffId, String staffReply) throws SQLException {
        String findSql = "SELECT r.customer_user_id, r.booking_id, b.booking_code "
                + "FROM Reviews r JOIN Bookings b ON r.booking_id = b.booking_id "
                + "WHERE r.review_id = ? FOR UPDATE";
        String updateSql = "UPDATE Reviews SET staff_reply = ?, replied_by_staff_id = ?, replied_at = NOW() "
                + "WHERE review_id = ?";
        String notiSql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, 'REVIEW_REPLIED', ?, ?, ?)";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer customerId = null;
                Integer bookingId = null;
                String bookingCode = null;
                try (PreparedStatement ps = conn.prepareStatement(findSql)) {
                    ps.setInt(1, reviewId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            customerId = rs.getInt("customer_user_id");
                            bookingId = rs.getInt("booking_id");
                            bookingCode = rs.getString("booking_code");
                        }
                    }
                }
                if (customerId == null) {
                    conn.rollback();
                    return false;
                }

                int updated;
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, staffReply);
                    ps.setInt(2, staffId);
                    ps.setInt(3, reviewId);
                    updated = ps.executeUpdate();
                }
                if (updated <= 0) {
                    conn.rollback();
                    return false;
                }

                String title = "AnTâmCare đã phản hồi đánh giá đơn #" + bookingCode;
                String msg = staffReply.length() > 450 ? staffReply.substring(0, 450) : staffReply;
                try (PreparedStatement psNoti = conn.prepareStatement(notiSql)) {
                    psNoti.setInt(1, customerId);
                    psNoti.setInt(2, bookingId);
                    psNoti.setString(3, title.length() > 150 ? title.substring(0, 150) : title);
                    psNoti.setString(4, msg);
                    psNoti.setString(5, "/customer/review?bookingId=" + bookingId);
                    psNoti.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
