package com.carenest.management.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class AdminAccountDAO extends ManagedAccountDAO {
    private static final String MANAGED_ROLES = "role IN ('MANAGER', 'STAFF', 'CAREGIVER', 'ELDERLY', 'FAMILY')";

    public AdminAccountDAO() {
        super(MANAGED_ROLES);
    }

    public void createManager(User user, String passwordHash) throws SQLException {
        String sql = "INSERT INTO Users (full_name, phone, email, password_hash, role, status, is_blocked) "
                + "VALUES (?, ?, ?, ?, 'MANAGER', ?, ?)";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getPhone());
            ps.setString(3, user.getEmail());
            ps.setString(4, passwordHash);
            ps.setString(5, user.getStatus());
            ps.setBoolean(6, "BLOCKED".equals(user.getStatus()));
            ps.executeUpdate();
        }
    }

    public boolean updateContact(User user) throws SQLException {
        String sql = "UPDATE Users SET full_name = ?, phone = ?, email = ?, otp_code = NULL, otp_expires_at = NULL "
                + "WHERE user_id = ? AND " + MANAGED_ROLES;
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getPhone());
            ps.setString(3, user.getEmail());
            ps.setInt(4, user.getUserId());
            return ps.executeUpdate() > 0;
        }
    }
}
