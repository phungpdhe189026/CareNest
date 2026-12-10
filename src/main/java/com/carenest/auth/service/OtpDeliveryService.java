package com.carenest.auth.service;

import com.carenest.auth.dao.AuthDAO;
import com.carenest.common.entity.User;
import com.carenest.common.util.EmailUtil;
import com.carenest.common.util.OtpDeliveryException;
import com.carenest.common.util.SmsUtil;
import java.util.regex.Pattern;

/**
 * Coordinates real OTP channel routing:
 * - Email identifier -&gt; real Gmail SMTP ({@link EmailUtil})
 * - Phone identifier -&gt; SMS Gateway ({@link SmsUtil}), currently paused via {@link #SMS_ENABLED}
 */
public final class OtpDeliveryService {

    /**
     * Toggles SMS OTP delivery. Temporarily disabled so OTP flows route through Email (Gmail SMTP) only;
     * set to {@code true} once an SMS gateway (TextBee or upgraded Twilio) is active.
     */
    public static final boolean SMS_ENABLED = false;

    public enum Channel {
        EMAIL,
        SMS
    }

    private static final Pattern VN_PHONE_PATTERN = Pattern.compile("^0[0-9]{9,10}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private OtpDeliveryService() {
    }

    public static boolean isSmsEnabled() {
        return SMS_ENABLED;
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidVnPhone(String normalizedPhone) {
        return normalizedPhone != null && VN_PHONE_PATTERN.matcher(normalizedPhone).matches();
    }

    public static Channel detectChannel(String identifier) {
        return identifier != null && identifier.contains("@") ? Channel.EMAIL : Channel.SMS;
    }

    public static String validateIdentifierFormat(String identifier, Channel channel) {
        if (identifier == null || identifier.isBlank()) {
            return SMS_ENABLED
                    ? "Vui lòng nhập số điện thoại hoặc email đã đăng ký."
                    : "Vui lòng nhập địa chỉ email đã đăng ký.";
        }
        String trimmed = identifier.trim();
        if (channel == Channel.EMAIL) {
            if (!isValidEmail(trimmed)) {
                return "Địa chỉ email không đúng định dạng (ví dụ: ten@gmail.com).";
            }
            return null;
        }
        if (!SMS_ENABLED) {
            return "Tính năng gửi mã OTP qua SMS đang tạm ngưng. Vui lòng nhập địa chỉ Email đã đăng ký để nhận mã OTP qua Gmail.";
        }
        String normalizedPhone = AuthDAO.normalizePhone(trimmed);
        if (!isValidVnPhone(normalizedPhone)) {
            return "Số điện thoại phải bắt đầu bằng số 0 (hoặc +84) và gồm 10–11 chữ số.";
        }
        return null;
    }

    public static boolean isChannelConfigured(Channel channel) {
        if (channel == Channel.EMAIL) {
            return EmailUtil.isConfigured();
        }
        return SMS_ENABLED && SmsUtil.isConfigured();
    }

    public static String getUnconfiguredMessage(Channel channel) {
        if (channel == Channel.EMAIL) {
            return "Hệ thống chưa cấu hình Gmail thật. Vui lòng điền Gmail và App Password 16 ký tự vào src/main/resources/mail.properties.";
        }
        if (!SMS_ENABLED) {
            return "Tính năng gửi mã OTP qua SMS đang tạm ngưng. Vui lòng nhập địa chỉ Email đã đăng ký để nhận mã OTP qua Gmail.";
        }
        return "Hệ thống chưa cấu hình cổng SMS thật (Twilio hoặc TextBee). Vui lòng điền thông tin vào src/main/resources/sms.properties.";
    }

    public static void sendOtp(User user, Channel channel, String otpCode, String purpose)
            throws OtpDeliveryException {
        if (channel == Channel.EMAIL) {
            EmailUtil.sendOtpEmail(user.getEmail(), user.getFullName(), otpCode, purpose);
        } else if (!SMS_ENABLED) {
            throw new OtpDeliveryException(
                    "Tính năng gửi mã OTP qua SMS đang tạm ngưng. Vui lòng sử dụng Email để nhận mã OTP.");
        } else {
            SmsUtil.sendOtpSms(user.getPhone(), otpCode, purpose);
        }
    }
}
