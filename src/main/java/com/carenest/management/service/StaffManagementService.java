package com.carenest.management.service;

import com.carenest.common.entity.User;
import com.carenest.common.util.PasswordUtil;
import com.carenest.management.dao.StaffManagementDAO;
import java.sql.SQLException;

/** Staff-specific rules and persistence, reusing shared account validation. */
public class StaffManagementService {
    private final StaffManagementDAO dao;

    public StaffManagementService(StaffManagementDAO dao) {
        this.dao = dao;
    }

    public void save(User user, String password, boolean creating) throws SQLException {
        if (!creating) requireStaff(user.getUserId());
        AccountValidation.validateContact(user);
        if (creating && !AccountValidation.isValidStatus(user.getStatus())) {
            throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ.");
        }
        boolean changePassword = password != null && !password.isEmpty();
        if (creating || changePassword) {
            String error = PasswordUtil.validatePasswordForRole(password, "STAFF", user.getPhone());
            if (error != null) throw new IllegalArgumentException(error);
        }
        user.setRole("STAFF");
        user.setPasswordHash(changePassword ? PasswordUtil.hashPassword(password) : null);
        if (creating) {
            dao.createStaff(user);
        } else if (!dao.updateStaff(user)) {
            // MySQL can report zero changed rows when the submitted values are unchanged.
            requireStaff(user.getUserId());
        }
    }

    public void changeStatus(int userId, String status) throws SQLException {
        if (!AccountValidation.isValidStatus(status)) throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ.");
        requireStaff(userId);
        if (!dao.updateStatus(userId, status)) requireStaff(userId);
    }

    public User requireStaff(int userId) throws SQLException {
        User user = userId > 0 ? dao.findById(userId) : null;
        if (user == null) throw new IllegalArgumentException("Không tìm thấy tài khoản Staff.");
        return user;
    }
}
