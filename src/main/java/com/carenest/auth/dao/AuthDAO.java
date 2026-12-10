package com.carenest.auth.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;

/**
 * JDBC Data Access Object for authentication, account registration, OTP verification, and profile updates.
 */
public class AuthDAO {

    private static final String BASE_SELECT =
            "SELECT user_id, phone, email, password_hash, full_name, role, status, easy_mode, "
            + "late_cancel_count, pay_later_locked, is_blocked, "
            + "otp_code, otp_expires_at, created_at FROM Users ";

    public User findByPhoneOrEmail(String identifier) throws SQLException {
        if (identifier == null || identifier.isBlank()) {
            return null;
        }
        String trimmed = identifier.trim();
        String normalizedPhone = normalizePhone(trimmed);
        String sql = BASE_SELECT + "WHERE phone = ? OR LOWER(email) = LOWER(?) LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizedPhone);
            ps.setString(2, trimmed);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        }
    }

    public User findById(int userId) throws SQLException {
        String sql = BASE_SELECT + "WHERE user_id = ? LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        }
    }

    public boolean existsByPhone(String phone) throws SQLException {
        String sql = "SELECT 1 FROM Users WHERE phone = ? LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizePhone(phone));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsByPhoneExcludingUser(String phone, int excludeUserId) throws SQLException {
        String sql = "SELECT 1 FROM Users WHERE phone = ? AND user_id <> ? LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizePhone(phone));
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsByEmail(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return false;
        }
        String sql = "SELECT 1 FROM Users WHERE LOWER(email) = LOWER(?) LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsByEmailExcludingUser(String email, int excludeUserId) throws SQLException {
        if (email == null || email.isBlank()) {
            return false;
        }
        String sql = "SELECT 1 FROM Users WHERE LOWER(email) = LOWER(?) AND user_id <> ? LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isPhoneBlocked(String phone) throws SQLException {
        String sql = "SELECT 1 FROM Users WHERE phone = ? AND (is_blocked = 1 OR status = 'BLOCKED') LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizePhone(phone));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Inserts a new Customer user (ELDERLY or FAMILY) and returns the generated user_id.
     */
    public int registerCustomer(User user) throws SQLException {
        String sql = "INSERT INTO Users (phone, email, password_hash, full_name, role, status, easy_mode) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, normalizePhone(user.getPhone()));
            if (user.getEmail() == null || user.getEmail().isBlank()) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, user.getEmail().trim());
            }
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getFullName().trim());
            ps.setString(5, user.getRole());
            ps.setString(6, user.getStatus());
            ps.setBoolean(7, user.isEasyMode());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    user.setUserId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Failed to retrieve generated user_id on registration");
    }

    public void saveOtp(int userId, String otpCode, LocalDateTime expiresAt) throws SQLException {
        String sql = "UPDATE Users SET otp_code = ?, otp_expires_at = ? WHERE user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, otpCode);
            ps.setTimestamp(2, Timestamp.valueOf(expiresAt));
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }

    public void clearOtp(int userId) throws SQLException {
        String sql = "UPDATE Users SET otp_code = NULL, otp_expires_at = NULL WHERE user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    public void updatePasswordAndClearOtp(int userId, String newPasswordHash) throws SQLException {
        String sql = "UPDATE Users SET password_hash = ?, otp_code = NULL, otp_expires_at = NULL WHERE user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPasswordHash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void updatePassword(int userId, String newPasswordHash) throws SQLException {
        String sql = "UPDATE Users SET password_hash = ? WHERE user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPasswordHash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void updateProfile(int userId, String fullName, String phone, String email, boolean easyMode) throws SQLException {
        String sql = "UPDATE Users SET full_name = ?, phone = ?, email = ?, easy_mode = ? WHERE user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName.trim());
            ps.setString(2, normalizePhone(phone));
            ps.setString(3, email.trim());
            ps.setBoolean(4, easyMode);
            ps.setInt(5, userId);
            ps.executeUpdate();
        }
    }

    public void updateEasyMode(int userId, boolean easyMode) throws SQLException {
        String sql = "UPDATE Users SET easy_mode = ? WHERE user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, easyMode);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public static String normalizePhone(String phone) {
        if (phone == null) {
            return "";
        }
        if (phone.contains("@")) {
            return phone.trim();
        }
        String cleaned = phone.replaceAll("[\\s\\-.()]+", "");
        if (cleaned.startsWith("+84") && cleaned.length() >= 12) {
            return "0" + cleaned.substring(3);
        }
        if (cleaned.startsWith("0084") && cleaned.length() >= 13) {
            return "0" + cleaned.substring(4);
        }
        if (cleaned.startsWith("84") && cleaned.length() >= 11) {
            return "0" + cleaned.substring(2);
        }
        return cleaned;
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getInt("user_id"));
        u.setPhone(rs.getString("phone"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setRole(rs.getString("role"));
        u.setStatus(rs.getString("status"));
        u.setEasyMode(rs.getBoolean("easy_mode"));
        u.setLateCancelCount(rs.getInt("late_cancel_count"));
        u.setPayLaterLocked(rs.getBoolean("pay_later_locked"));
        u.setBlocked(rs.getBoolean("is_blocked"));
        u.setOtpCode(rs.getString("otp_code"));
        Timestamp otpExp = rs.getTimestamp("otp_expires_at");
        u.setOtpExpiresAt(otpExp != null ? otpExp.toLocalDateTime() : null);
        Timestamp created = rs.getTimestamp("created_at");
        u.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        return u;
    }
}
