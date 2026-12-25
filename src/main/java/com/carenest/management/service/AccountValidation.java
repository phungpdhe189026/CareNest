package com.carenest.management.service;

import com.carenest.auth.dao.AuthDAO;
import com.carenest.auth.service.OtpDeliveryService;
import com.carenest.common.entity.User;
import com.carenest.common.util.PasswordUtil;
import java.sql.SQLException;

public final class AccountValidation {
    private AccountValidation() {}

    public static boolean isValidEmployeeStatus(String status) {
        return "ACTIVE".equals(status) || "BLOCKED".equals(status);
    }

    public static boolean isValidStatus(String status, String role) {
        return isValidEmployeeStatus(status)
                || ("INACTIVE".equals(status) && !"STAFF".equals(role) && !"CAREGIVER".equals(role));
    }

    public static void prepareEmployee(User user, String password, boolean creating) throws SQLException {
        validateContact(user);
        boolean caregiver = "CAREGIVER".equals(user.getRole());
        boolean omitted = password == null || (caregiver ? password.isBlank() : password.isEmpty());
        if (!creating && omitted) {
            user.setPasswordHash(null);
            return;
        }
        if (caregiver) {
            if (omitted || password.length() < 6) {
                throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
            }
        } else {
            String error = PasswordUtil.validatePasswordForRole(password, user.getRole(), user.getPhone());
            if (error != null) throw new IllegalArgumentException(error);
        }
        user.setPasswordHash(PasswordUtil.hashPassword(password));
    }

    public static void validateContact(User user) throws SQLException {
        boolean caregiver = "CAREGIVER".equals(user.getRole());
        user.setFullName(trim(user.getFullName()));
        user.setPhone(caregiver ? trim(user.getPhone()) : AuthDAO.normalizePhone(user.getPhone()));
        user.setEmail(trim(user.getEmail()));
        int minLength = caregiver ? 1 : 2;
        if (user.getFullName().length() < minLength || user.getFullName().length() > 100) {
            throw new IllegalArgumentException("Họ và tên phải có từ " + minLength + " đến 100 ký tự.");
        }
        if (caregiver ? !user.getPhone().matches("^0[0-9]{9}$") : !OtpDeliveryService.isValidVnPhone(user.getPhone())) {
            throw new IllegalArgumentException(caregiver
                    ? "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0."
                    : "Số điện thoại phải bắt đầu bằng số 0 và gồm 10–11 chữ số.");
        }
        if (user.getEmail().length() > 100 || !OtpDeliveryService.isValidEmail(user.getEmail())) {
            throw new IllegalArgumentException("Vui lòng nhập email hợp lệ, tối đa 100 ký tự.");
        }
        AuthDAO accounts = new AuthDAO();
        if (accounts.existsByPhoneExcludingUser(user.getPhone(), user.getUserId())) {
            throw new IllegalArgumentException("Số điện thoại này đã được tài khoản khác sử dụng.");
        }
        if (accounts.existsByEmailExcludingUser(user.getEmail(), user.getUserId())) {
            throw new IllegalArgumentException("Email này đã được tài khoản khác sử dụng.");
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
