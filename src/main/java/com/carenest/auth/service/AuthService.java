package com.carenest.auth.service;

import com.carenest.auth.dao.AuthDAO;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.auth.service.OtpDeliveryService.Channel;
import com.carenest.common.entity.User;
import com.carenest.common.util.OtpDeliveryException;
import com.carenest.common.util.OtpUtil;
import com.carenest.common.util.PasswordUtil;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Service layer for customer/staff authentication, registration, OTP flows, and personal profile updates.
 */
public class AuthService {

    public static final int MIN_FULL_NAME_LENGTH = 2;
    public static final int MAX_FULL_NAME_LENGTH = 100;
    public static final int MAX_EMAIL_LENGTH = 100;
    public static final int OTP_EXPIRY_MINUTES = 5;

    private final AuthDAO authDAO;

    public AuthService() {
        this(new AuthDAO());
    }

    AuthService(AuthDAO authDAO) {
        this.authDAO = authDAO;
    }

    public String normalizePhone(String rawPhone) {
        return AuthDAO.normalizePhone(rawPhone);
    }

    public User findUserById(int userId) throws SQLException {
        return userId > 0 ? authDAO.findById(userId) : null;
    }

    /**
     * Toggles Easy Mode only for roles that support accessibility text scaling ({@code ELDERLY}, {@code FAMILY}, {@code CAREGIVER}).
     */
    public boolean updateEasyMode(int userId, boolean easyMode) throws SQLException {
        User current = findUserById(userId);
        if (current == null || !UserSessionDTO.supportsProfileEasyMode(current.getRole())) {
            return false;
        }
        authDAO.updateEasyMode(userId, easyMode);
        return true;
    }

    public void clearOtp(int userId) throws SQLException {
        if (userId > 0) {
            authDAO.clearOtp(userId);
        }
    }

    /**
     * Validates credentials and account state for password-based login.
     */
    public PasswordAuthResult authenticateByPassword(String identifier, String password) throws SQLException {
        if (identifier == null || identifier.isBlank() || password == null || password.isEmpty()) {
            return new PasswordAuthResult(PasswordAuthOutcome.MISSING_INPUT, null,
                    "Vui lòng nhập đầy đủ số điện thoại/email và mật khẩu.");
        }
        User user = authDAO.findByPhoneOrEmail(identifier);
        if (user == null || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            return new PasswordAuthResult(PasswordAuthOutcome.INVALID_CREDENTIALS, null,
                    "Số điện thoại/Email hoặc mật khẩu không chính xác.");
        }
        if (user.isBlocked() || "BLOCKED".equals(user.getStatus())) {
            return new PasswordAuthResult(PasswordAuthOutcome.BLOCKED, null,
                    "Tài khoản này đang bị khóa. Vui lòng liên hệ bộ phận hỗ trợ.");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            return new PasswordAuthResult(PasswordAuthOutcome.INACTIVE, null,
                    "Tài khoản hiện không ở trạng thái hoạt động.");
        }
        return new PasswordAuthResult(PasswordAuthOutcome.SUCCESS, user, null);
    }

    /**
     * Validates and registers a new {@code ELDERLY} or {@code FAMILY} customer account.
     */
    public RegisterResult registerCustomer(String role, String fullName, String rawPhone, String rawEmail,
                                         String password, String confirmPassword) throws SQLException {
        if (!"ELDERLY".equals(role) && !"FAMILY".equals(role)) {
            return RegisterResult.error("Loại tài khoản đăng ký không hợp lệ.");
        }
        String phone = AuthDAO.normalizePhone(rawPhone);
        String email = rawEmail != null ? rawEmail.trim() : "";

        String contactError = validateContactFields(fullName, phone, email);
        if (contactError != null) {
            return RegisterResult.error(contactError);
        }

        String pwdError = PasswordUtil.validatePasswordForRole(password, role, phone);
        if (pwdError != null) {
            return RegisterResult.error(pwdError);
        }
        if (!password.equals(confirmPassword)) {
            return RegisterResult.error("Mật khẩu xác nhận không khớp.");
        }

        if (authDAO.isPhoneBlocked(phone)) {
            return RegisterResult.error("Số điện thoại này đang nằm trong danh sách hạn chế sử dụng dịch vụ.");
        }
        if (authDAO.existsByPhone(phone)) {
            return RegisterResult.error("Số điện thoại này đã được đăng ký. Vui lòng chuyển sang Đăng nhập.");
        }
        if (authDAO.existsByEmail(email)) {
            return RegisterResult.error("Email này đã được sử dụng cho tài khoản khác.");
        }

        User newUser = new User();
        newUser.setFullName(fullName.trim());
        newUser.setPhone(phone);
        newUser.setEmail(email);
        newUser.setPasswordHash(PasswordUtil.hashPassword(password));
        newUser.setRole(role);
        newUser.setStatus("ACTIVE");
        newUser.setEasyMode("ELDERLY".equals(role));

        authDAO.registerCustomer(newUser);
        User createdUser = authDAO.findById(newUser.getUserId());
        return RegisterResult.success(createdUser);
    }

    /**
     * Validates contact fields and updates an authenticated user's personal profile.
     */
    public ProfileUpdateResult updateProfile(int userId, String fullName, String rawPhone,
                                             String rawEmail, boolean easyMode) throws SQLException {
        String phone = AuthDAO.normalizePhone(rawPhone);
        String email = rawEmail != null ? rawEmail.trim() : "";

        String contactError = validateContactFields(fullName, phone, email);
        if (contactError != null) {
            return ProfileUpdateResult.error(contactError);
        }
        if (authDAO.existsByPhoneExcludingUser(phone, userId)) {
            return ProfileUpdateResult.error("Số điện thoại này đã được tài khoản khác sử dụng.");
        }
        if (authDAO.existsByEmailExcludingUser(email, userId)) {
            return ProfileUpdateResult.error("Email này đã được tài khoản khác sử dụng.");
        }

        User current = findUserById(userId);
        if (current == null) {
            return ProfileUpdateResult.error("Không tìm thấy tài khoản.");
        }
        boolean effectiveEasyMode = UserSessionDTO.supportsProfileEasyMode(current.getRole()) && easyMode;
        authDAO.updateProfile(userId, fullName, phone, email, effectiveEasyMode);
        User refreshed = authDAO.findById(userId);
        return ProfileUpdateResult.success(refreshed);
    }

    /**
     * Validates current password, role password policy, and confirmation before changing password.
     */
    public ServiceResult changePassword(int userId, String currentPassword, String newPassword,
                                        String confirmPassword) throws SQLException {
        User user = authDAO.findById(userId);
        if (user == null || !PasswordUtil.verifyPassword(currentPassword, user.getPasswordHash())) {
            return ServiceResult.error("Mật khẩu hiện tại không đúng.");
        }
        if (currentPassword != null && currentPassword.equals(newPassword)) {
            return ServiceResult.error("Mật khẩu mới không được trùng với mật khẩu hiện tại.");
        }
        String pwdError = PasswordUtil.validatePasswordForRole(newPassword, user.getRole(), user.getPhone());
        if (pwdError != null) {
            return ServiceResult.error(pwdError);
        }
        if (!newPassword.equals(confirmPassword)) {
            return ServiceResult.error("Mật khẩu xác nhận không khớp.");
        }
        authDAO.updatePassword(user.getUserId(), PasswordUtil.hashPassword(newPassword));
        return ServiceResult.success();
    }

    /**
     * Sends a 6-digit OTP for passwordless customer login ({@code ELDERLY}/{@code FAMILY} only).
     */
    public OtpSendResult sendLoginOtp(String trimmedIdentifier, boolean cooldownActive,
                                      long cooldownRemainingSec) throws SQLException {
        return sendOtpInternal(trimmedIdentifier, cooldownActive, cooldownRemainingSec,
                "LOGIN_OTP", true, true);
    }

    /**
     * Sends a 6-digit OTP for password recovery while applying anti-enumeration rules.
     */
    public OtpSendResult sendPasswordResetOtp(String trimmedIdentifier, boolean cooldownActive,
                                              long cooldownRemainingSec) throws SQLException {
        return sendOtpInternal(trimmedIdentifier, cooldownActive, cooldownRemainingSec,
                "RESET_PASSWORD", false, false);
    }

    /**
     * Verifies a 6-digit OTP code for an active, unblocked user.
     */
    public boolean verifyUserOtp(Integer userId, String inputOtp) throws SQLException {
        if (userId == null || userId <= 0 || inputOtp == null || inputOtp.isBlank()) {
            return false;
        }
        User user = authDAO.findById(userId);
        return isValidOtpForUser(user, inputOtp);
    }

    /**
     * Verifies and returns the active user when login OTP matches.
     */
    public User verifyLoginOtpAndFetchUser(Integer userId, String inputOtp) throws SQLException {
        if (userId == null || userId <= 0 || inputOtp == null || inputOtp.isBlank()) {
            return null;
        }
        User user = authDAO.findById(userId);
        if (!isValidOtpForUser(user, inputOtp)) {
            return null;
        }
        authDAO.clearOtp(userId);
        return user;
    }

    /**
     * Validates and applies a new password during password reset after OTP verification.
     */
    public ResetPasswordResult resetPassword(int verifiedUserId, String newPassword,
                                             String confirmPassword) throws SQLException {
        User user = authDAO.findById(verifiedUserId);
        if (user == null || user.isBlocked() || !"ACTIVE".equals(user.getStatus())) {
            return new ResetPasswordResult(ResetPasswordOutcome.BLOCKED_OR_INACTIVE, null);
        }
        String pwdError = PasswordUtil.validatePasswordForRole(newPassword, user.getRole(), user.getPhone());
        if (pwdError != null) {
            return new ResetPasswordResult(ResetPasswordOutcome.VALIDATION_ERROR, pwdError);
        }
        if (!newPassword.equals(confirmPassword)) {
            return new ResetPasswordResult(ResetPasswordOutcome.VALIDATION_ERROR, "Mật khẩu xác nhận không khớp.");
        }
        authDAO.updatePasswordAndClearOtp(verifiedUserId, PasswordUtil.hashPassword(newPassword));
        return new ResetPasswordResult(ResetPasswordOutcome.SUCCESS, null);
    }

    String validateContactFields(String fullName, String normalizedPhone, String trimmedEmail) {
        String cleanName = fullName != null ? fullName.trim() : "";
        if (cleanName.length() < MIN_FULL_NAME_LENGTH) {
            return "Vui lòng nhập họ và tên hợp lệ.";
        }
        if (cleanName.length() > MAX_FULL_NAME_LENGTH) {
            return "Họ và tên không được vượt quá " + MAX_FULL_NAME_LENGTH + " ký tự.";
        }
        if (!OtpDeliveryService.isValidVnPhone(normalizedPhone)) {
            return "Số điện thoại phải bắt đầu bằng số 0 và gồm 10–11 chữ số.";
        }
        if (trimmedEmail == null || trimmedEmail.isEmpty()) {
            return "Vui lòng nhập địa chỉ Email (dùng để nhận mã xác nhận 6 số và lấy lại mật khẩu).";
        }
        if (trimmedEmail.length() > MAX_EMAIL_LENGTH) {
            return "Email không được vượt quá " + MAX_EMAIL_LENGTH + " ký tự.";
        }
        if (!OtpDeliveryService.isValidEmail(trimmedEmail)) {
            return "Định dạng email không hợp lệ (ví dụ: ten@gmail.com).";
        }
        return null;
    }

    private OtpSendResult sendOtpInternal(String trimmedIdentifier, boolean cooldownActive,
                                          long cooldownRemainingSec, String purpose,
                                          boolean customerRolesOnly, boolean revealBlocked) throws SQLException {
        String trimmed = trimmedIdentifier != null ? trimmedIdentifier.trim() : "";
        Channel channel = OtpDeliveryService.detectChannel(trimmed);
        String formatError = OtpDeliveryService.validateIdentifierFormat(trimmed, channel);
        if (formatError != null) {
            return new OtpSendResult(OtpSendOutcome.INVALID_FORMAT, null, null, channel, formatError);
        }
        if (cooldownActive) {
            return new OtpSendResult(OtpSendOutcome.COOLDOWN, null, null, channel,
                    "Vui lòng đợi " + cooldownRemainingSec + " giây trước khi yêu cầu gửi lại mã mới.");
        }
        if (!OtpDeliveryService.isChannelConfigured(channel)) {
            return new OtpSendResult(OtpSendOutcome.UNCONFIGURED, null, null, channel,
                    OtpDeliveryService.getUnconfiguredMessage(channel));
        }

        String displayTarget = channel == Channel.SMS ? AuthDAO.normalizePhone(trimmed) : trimmed;
        User user = authDAO.findByPhoneOrEmail(trimmed);
        if (user == null) {
            return new OtpSendResult(OtpSendOutcome.SENT_NO_USER, null, displayTarget, channel, null);
        }
        if (customerRolesOnly && !"ELDERLY".equals(user.getRole()) && !"FAMILY".equals(user.getRole())) {
            return new OtpSendResult(OtpSendOutcome.ROLE_RESTRICTED, null, displayTarget, channel,
                    "Tài khoản nhân sự vận hành vui lòng sử dụng tab Đăng nhập bằng Mật khẩu để đảm bảo an toàn.");
        }
        if (user.isBlocked() || !"ACTIVE".equals(user.getStatus())) {
            if (revealBlocked) {
                return new OtpSendResult(OtpSendOutcome.BLOCKED, null, displayTarget, channel,
                        "Tài khoản này hiện đang bị khóa hoặc ngừng hoạt động.");
            }
            return new OtpSendResult(OtpSendOutcome.SENT_NO_USER, null, displayTarget, channel, null);
        }

        String otp = OtpUtil.generateSixDigitOtp();
        authDAO.saveOtp(user.getUserId(), otp, LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        try {
            OtpDeliveryService.sendOtp(user, channel, otp, purpose);
            return new OtpSendResult(OtpSendOutcome.SENT_TO_USER, user, displayTarget, channel, null);
        } catch (OtpDeliveryException ex) {
            authDAO.clearOtp(user.getUserId());
            return new OtpSendResult(OtpSendOutcome.DELIVERY_FAILED, null, displayTarget, channel, ex.getMessage());
        }
    }

    private boolean isValidOtpForUser(User user, String inputOtp) {
        return user != null
                && !user.isBlocked()
                && "ACTIVE".equals(user.getStatus())
                && user.getOtpCode() != null
                && user.getOtpExpiresAt() != null
                && LocalDateTime.now().isBefore(user.getOtpExpiresAt())
                && PasswordUtil.slowEquals(inputOtp.trim(), user.getOtpCode());
    }

    public enum PasswordAuthOutcome {
        SUCCESS,
        MISSING_INPUT,
        INVALID_CREDENTIALS,
        BLOCKED,
        INACTIVE
    }

    public record PasswordAuthResult(PasswordAuthOutcome outcome, User user, String message) {
        public boolean isSuccess() {
            return outcome == PasswordAuthOutcome.SUCCESS;
        }
    }

    public record RegisterResult(boolean ok, User user, String errorMessage) {
        static RegisterResult success(User user) {
            return new RegisterResult(true, user, null);
        }

        static RegisterResult error(String message) {
            return new RegisterResult(false, null, message);
        }
    }

    public record ProfileUpdateResult(boolean ok, User refreshedUser, String errorMessage) {
        static ProfileUpdateResult success(User user) {
            return new ProfileUpdateResult(true, user, null);
        }

        static ProfileUpdateResult error(String message) {
            return new ProfileUpdateResult(false, null, message);
        }
    }

    public record ServiceResult(boolean ok, String message) {
        static ServiceResult success() {
            return new ServiceResult(true, null);
        }

        static ServiceResult error(String message) {
            return new ServiceResult(false, message);
        }
    }

    public enum OtpSendOutcome {
        SENT_TO_USER,
        SENT_NO_USER,
        INVALID_FORMAT,
        COOLDOWN,
        UNCONFIGURED,
        ROLE_RESTRICTED,
        BLOCKED,
        DELIVERY_FAILED
    }

    public record OtpSendResult(OtpSendOutcome outcome, User user, String displayTarget,
                                Channel channel, String errorMessage) {
    }

    public enum ResetPasswordOutcome {
        SUCCESS,
        BLOCKED_OR_INACTIVE,
        VALIDATION_ERROR
    }

    public record ResetPasswordResult(ResetPasswordOutcome outcome, String message) {
    }
}
