package com.carenest.management.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.User;
import com.carenest.common.util.Pagination;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Account queries shared by Manager and Admin. Only subclasses define the fixed SQL scope. */
public abstract class ManagedAccountDAO {
    private static final String STATUS = "CASE WHEN is_blocked = 1 THEN 'BLOCKED' ELSE status END";
    private static final String FILTER_TEMPLATE =
            "(? = '' OR role = ?) AND (? = '' OR %s OR LOCATE(?, email) > 0 "
            + "OR LOCATE(?, phone) > 0 OR CAST(user_id AS CHAR) = ?) "
            + "AND (? = '' OR " + STATUS + " = ?)";
    private final String scope;
    private final String select;
    private final String filter;

    ManagedAccountDAO(String scope) {
        this(scope, "LOCATE(?, full_name) > 0");
    }

    ManagedAccountDAO(String scope, String namePredicate) {
        this.scope = scope;
        this.filter = FILTER_TEMPLATE.formatted(namePredicate);
        // Never include passwords or OTPs in a management view.
        this.select = "SELECT user_id, full_name, phone, email, role, status, is_blocked, created_at "
                + "FROM Users WHERE " + scope;
    }

    String nameParameter(String search) {
        return search;
    }

    private void bindFilter(PreparedStatement ps, String role, String search, String status)
            throws SQLException {
        ps.setString(1, role);
        ps.setString(2, role);
        ps.setString(3, search);
        ps.setString(4, nameParameter(search));
        for (int i = 5; i <= 7; i++) ps.setString(i, search);
        ps.setString(8, status);
        ps.setString(9, status);
    }

    public Map<String, Long> getCounts(String role, String search, String status) throws SQLException {
        String sql = "SELECT COUNT(*) AS total, COUNT(CASE WHEN " + filter + " THEN 1 END) AS matched, "
                + "COUNT(CASE WHEN " + STATUS + " = 'ACTIVE' THEN 1 END) AS active, "
                + "COUNT(CASE WHEN " + STATUS + " = 'INACTIVE' THEN 1 END) AS inactive, "
                + "COUNT(CASE WHEN " + STATUS + " = 'BLOCKED' THEN 1 END) AS blocked "
                + "FROM Users WHERE " + scope;
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFilter(ps, role, search, status);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return Map.of("total", rs.getLong("total"), "active", rs.getLong("active"),
                        "inactive", rs.getLong("inactive"), "blocked", rs.getLong("blocked"),
                        "matched", rs.getLong("matched"));
            }
        }
    }

    public List<User> findAccounts(String role, String search, String status, Pagination pagination)
            throws SQLException {
        String sql = select + " AND " + filter + " ORDER BY user_id DESC LIMIT ? OFFSET ?";
        List<User> users = new ArrayList<>();
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFilter(ps, role, search, status);
            ps.setInt(10, Pagination.PAGE_SIZE);
            ps.setInt(11, pagination.getOffset());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) users.add(mapUser(rs));
            }
        }
        return users;
    }

    public User findById(int userId) throws SQLException {
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(select + " AND user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        }
    }

    public boolean updateStatus(int userId, String status) throws SQLException {
        String sql = "UPDATE Users SET status = ?, is_blocked = ?, otp_code = NULL, otp_expires_at = NULL "
                + "WHERE user_id = ? AND " + scope;
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setBoolean(2, "BLOCKED".equals(status));
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        }
    }

    private static User mapUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setFullName(rs.getString("full_name"));
        user.setPhone(rs.getString("phone"));
        user.setEmail(rs.getString("email"));
        user.setRole(rs.getString("role"));
        user.setStatus(rs.getString("status"));
        user.setBlocked(rs.getBoolean("is_blocked"));
        user.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return user;
    }
}
