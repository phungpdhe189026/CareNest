package com.carenest.management.dao;

import static com.carenest.auth.dao.AuthDAO.normalizePhone;
import com.carenest.common.DbContext;
import com.carenest.common.entity.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** The Manager's Staff tab cannot access accounts outside the Staff role. */
public class StaffManagementDAO extends ManagedAccountDAO {
    public StaffManagementDAO() {
        super("role = 'STAFF'");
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
}
