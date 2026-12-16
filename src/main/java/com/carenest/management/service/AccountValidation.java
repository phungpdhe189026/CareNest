package com.carenest.management.service;

import com.carenest.auth.dao.AuthDAO;
import com.carenest.auth.service.OtpDeliveryService;
import com.carenest.common.entity.User;
import java.sql.SQLException;
import java.util.Set;

public final class AccountValidation {
    private static final Set<String> STATUSES = Set.of("ACTIVE", "INACTIVE", "BLOCKED");

    private AccountValidation() {}

    public static boolean isValidStatus(String status) {
        return status != null && STATUSES.contains(status);
    }

    public static void validateContact(User user) throws SQLException {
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
