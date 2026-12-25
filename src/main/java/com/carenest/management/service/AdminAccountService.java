package com.carenest.management.service;

import com.carenest.common.entity.User;
import com.carenest.common.util.PasswordUtil;
import com.carenest.management.dao.AdminAccountDAO;
import java.sql.SQLException;

public class AdminAccountService {
    private final AdminAccountDAO accounts;
    private final CaregiverManagementService caregivers = new CaregiverManagementService();

    public AdminAccountService(AdminAccountDAO accounts) {
        this.accounts = accounts;
    }

    public User requireAccount(int id) throws SQLException {
        User user = id > 0 ? accounts.findById(id) : null;
        if (user == null) throw new IllegalArgumentException("Không tìm thấy tài khoản thuộc phạm vi quản lý.");
        return user;
    }

    public void createManager(User user, String password) throws SQLException {
        validateStatus(user.getStatus(), "MANAGER");
        AccountValidation.validateContact(user);
        String error = PasswordUtil.validatePasswordForRole(password, "MANAGER", user.getPhone());
        if (error != null) throw new IllegalArgumentException(error);
        accounts.createManager(user, PasswordUtil.hashPassword(password));
    }

    public void updateContact(User user) throws SQLException {
        requireAccount(user.getUserId());
        AccountValidation.validateContact(user);
        if (!accounts.updateContact(user)) requireAccount(user.getUserId());
    }

    public void changeStatus(int userId, String status) throws SQLException {
        String role = requireAccount(userId).getRole();
        if ("CAREGIVER".equals(role)) {
            caregivers.changeStatus(userId, status, CaregiverManagementService.StatusActor.ADMIN);
            return;
        }
        validateStatus(status, role);
        if (!accounts.updateStatus(userId, status)) requireAccount(userId);
    }

    private static void validateStatus(String status, String role) {
        if (!AccountValidation.isValidStatus(status, role)) {
            throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ.");
        }
    }
}
