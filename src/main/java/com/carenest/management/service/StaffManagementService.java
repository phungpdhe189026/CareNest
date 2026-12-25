package com.carenest.management.service;

import com.carenest.common.entity.User;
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
        if (creating && !AccountValidation.isValidEmployeeStatus(user.getStatus())) {
            throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ.");
        }
        user.setRole("STAFF");
        AccountValidation.prepareEmployee(user, password, creating);
        if (creating) {
            dao.createStaff(user);
        } else if (!dao.updateStaff(user)) {
            // MySQL can report zero changed rows when the submitted values are unchanged.
            requireStaff(user.getUserId());
        }
    }

    public void changeStatus(int userId, String status) throws SQLException {
        if (!AccountValidation.isValidEmployeeStatus(status)) throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ.");
        requireStaff(userId);
        if (!dao.updateStatus(userId, status)) requireStaff(userId);
    }

    public User requireStaff(int userId) throws SQLException {
        User user = userId > 0 ? dao.findById(userId) : null;
        if (user == null) throw new IllegalArgumentException("Không tìm thấy tài khoản Staff.");
        return user;
    }
}
