package com.carenest.management.dao;

import static com.carenest.auth.dao.AuthDAO.normalizePhone;
import com.carenest.common.DbContext;
import com.carenest.common.entity.User;
import com.carenest.common.util.Pagination;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** DAO for Manager operations on Staff accounts. */
public class StaffManagementDAO {

    // Management views deliberately never select password hashes or OTPs.
    private static final String STAFF_SELECT = "SELECT user_id, full_name, phone, email, role, status, "
            + "is_blocked, created_at FROM Users WHERE role = 'STAFF' ";

    private static final String STAFF_FILTER =
            "(? = '' OR LOCATE(?, full_name) > 0 OR LOCATE(?, email) > 0 "
            + "OR LOCATE(?, phone) > 0 OR CAST(user_id AS CHAR) = ?) "
            + "AND (? = '' OR (CASE WHEN is_blocked = 1 THEN 'BLOCKED' ELSE status END) = ?)";

    private static void bindFilter(PreparedStatement ps, String search, String status) throws SQLException {
        for (int i = 1; i <= 5; i++) ps.setString(i, search);
        ps.setString(6, status);
        ps.setString(7, status);
    }

    public Map<String, Long> getStaffCounts(String search, String status) throws SQLException {
        String sql = "SELECT COUNT(*) AS total, COUNT(CASE WHEN " + STAFF_FILTER + " THEN 1 END) AS matched, "
                + "COALESCE(SUM(is_blocked = 0 AND status = 'ACTIVE'), 0) AS active, "
                + "COALESCE(SUM(is_blocked = 0 AND status = 'INACTIVE'), 0) AS inactive, "
                + "COALESCE(SUM(is_blocked = 1 OR status = 'BLOCKED'), 0) AS blocked "
                + "FROM Users WHERE role = 'STAFF'";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFilter(ps, search, status);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return Map.of("total", rs.getLong("total"), "active", rs.getLong("active"),
                        "inactive", rs.getLong("inactive"), "blocked", rs.getLong("blocked"),
                        "matched", rs.getLong("matched"));
            }
        }
    }

    public List<User> findStaff(String search, String status, Pagination pagination) throws SQLException {
        String sql = STAFF_SELECT + "AND " + STAFF_FILTER + " ORDER BY user_id DESC LIMIT ? OFFSET ?";
        List<User> users = new ArrayList<>();
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFilter(ps, search, status);
            ps.setInt(8, Pagination.PAGE_SIZE);
            ps.setInt(9, pagination.getOffset());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) users.add(mapStaff(rs));
            }
        }
        return users;
    }

    public User findStaffById(int userId) throws SQLException {
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(STAFF_SELECT + "AND user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapStaff(rs) : null;
            }
        }
    }

    public void createStaff(User user) throws SQLException {
        String sql = "INSERT INTO Users (full_name, phone, email, password_hash, role, status, is_blocked) "
                + "VALUES (?, ?, ?, ?, 'STAFF', ?, ?)";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, normalizePhone(user.getPhone()));
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getStatus());
            ps.setBoolean(6, "BLOCKED".equals(user.getStatus()));
            ps.executeUpdate();
        }
    }

    public boolean updateStaff(User user) throws SQLException {
        boolean changePassword = user.getPasswordHash() != null;
        String sql = "UPDATE Users SET full_name = ?, phone = ?, email = ?"
                + (changePassword ? ", password_hash = ?, otp_code = NULL, otp_expires_at = NULL" : "")
                + " WHERE user_id = ? AND role = 'STAFF'";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, normalizePhone(user.getPhone()));
            ps.setString(3, user.getEmail());
            int index = 4;
            if (changePassword) ps.setString(index++, user.getPasswordHash());
            ps.setInt(index, user.getUserId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStaffStatus(int userId, String status) throws SQLException {
        String sql = "UPDATE Users SET status = ?, is_blocked = ?, otp_code = NULL, otp_expires_at = NULL "
                + "WHERE user_id = ? AND role = 'STAFF'";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setBoolean(2, "BLOCKED".equals(status));
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        }
    }

    private User mapStaff(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setFullName(rs.getString("full_name"));
        user.setPhone(rs.getString("phone"));
        user.setEmail(rs.getString("email"));
        user.setRole(rs.getString("role"));
        user.setStatus(rs.getString("status"));
        user.setBlocked(rs.getBoolean("is_blocked"));
        Timestamp created = rs.getTimestamp("created_at");
        user.setCreatedAt(created == null ? null : created.toLocalDateTime());
        return user;
    }
}
