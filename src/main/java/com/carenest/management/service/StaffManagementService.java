package com.carenest.management.service;

import com.carenest.auth.dao.AuthDAO;
import com.carenest.auth.service.OtpDeliveryService;
import com.carenest.common.entity.User;
import com.carenest.common.util.PasswordUtil;
import com.carenest.management.dao.StaffManagementDAO;
import java.sql.SQLException;
import java.util.Set;

/** Staff-specific rules and persistence, reusing shared account validation. */
public class StaffManagementService {
    private static final Set<String> STATUSES = Set.of("ACTIVE", "INACTIVE", "BLOCKED");
    private final StaffManagementDAO dao;
    private final AuthDAO accountDAO = new AuthDAO();

    public StaffManagementService(StaffManagementDAO dao) {
        this.dao = dao;
    }

    public static boolean isValidStatus(String status) {
        return status != null && STATUSES.contains(status);
    }

    public void save(User user, String password, boolean creating) throws SQLException {
        if (!creating) requireStaff(user.getUserId());
        user.setFullName(trim(user.getFullName()));
        user.setPhone(AuthDAO.normalizePhone(user.getPhone()));
        user.setEmail(trim(user.getEmail()));
        if (user.getFullName().length() < 2 || user.getFullName().length() > 100) {
            throw new IllegalArgumentException("Họ và tên phải có từ 2 đến 100 ký tự.");
        }
        if (!OtpDeliveryService.isValidVnPhone(user.getPhone())) {
            throw new IllegalArgumentException("Số điện thoại phải bắt đầu bằng số 0 và gồm 10–11 chữ số.");
        }
        if (user.getEmail().length() > 100 || !OtpDeliveryService.isValidEmail(user.getEmail())) {
            throw new IllegalArgumentException("Vui lòng nhập email hợp lệ, tối đa 100 ký tự.");
        }
        if (creating && !isValidStatus(user.getStatus())) {
            throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ.");
        }
        boolean changePassword = password != null && !password.isEmpty();
        if (creating || changePassword) {
            String error = PasswordUtil.validatePasswordForRole(password, "STAFF", user.getPhone());
            if (error != null) throw new IllegalArgumentException(error);
        }
        int excludeId = creating ? 0 : user.getUserId();
        if (accountDAO.existsByPhoneExcludingUser(user.getPhone(), excludeId)) {
            throw new IllegalArgumentException("Số điện thoại này đã được tài khoản khác sử dụng.");
        }
        if (accountDAO.existsByEmailExcludingUser(user.getEmail(), excludeId)) {
            throw new IllegalArgumentException("Email này đã được tài khoản khác sử dụng.");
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
        if (!isValidStatus(status)) throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ.");
        requireStaff(userId);
        if (!dao.updateStaffStatus(userId, status)) requireStaff(userId);
    }

    public User requireStaff(int userId) throws SQLException {
        User user = userId > 0 ? dao.findStaffById(userId) : null;
        if (user == null) throw new IllegalArgumentException("Không tìm thấy tài khoản Staff.");
        return user;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
