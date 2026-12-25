package com.carenest.common.util;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Shared formatting and variance helpers for scheduled booking slots vs actual EVV check-in/check-out timestamps.
 */
public final class ShiftTimeUtil {
    public static final int DEFAULT_EARLY_LEAD_MINUTES = 30;

    private ShiftTimeUtil() {
    }

    /**
     * Returns how many minutes earlier than {@code scheduledStart} the caregiver checked in,
     * only when strictly before {@code scheduledStart - leadWindowMinutes}; otherwise {@code 0}.
     */
    public static long computeEarlyMinutes(Timestamp scheduledStart, Timestamp checkinTime, int leadWindowMinutes) {
        if (scheduledStart == null || checkinTime == null) {
            return 0L;
        }
        LocalDateTime startLdt = scheduledStart.toLocalDateTime();
        LocalDateTime ciLdt = checkinTime.toLocalDateTime();
        if (!ciLdt.isBefore(startLdt.minusMinutes(leadWindowMinutes))) {
            return 0L;
        }
        return Math.max(1L, Duration.between(ciLdt, startLdt).toMinutes());
    }

    /**
     * Formats actual worked duration between check-in and check-out in Vietnamese (e.g. "2 giờ", "1 giờ 30 phút").
     */
    public static String formatDuration(Timestamp checkinTime, Timestamp checkoutTime) {
        if (checkinTime == null || checkoutTime == null) {
            return null;
        }
        long mins = Math.max(0L, Duration.between(checkinTime.toLocalDateTime(), checkoutTime.toLocalDateTime()).toMinutes());
        if (mins < 60) {
            return mins + " phút";
        }
        long hours = mins / 60;
        long rem = mins % 60;
        return rem > 0 ? (hours + " giờ " + rem + " phút") : (hours + " giờ");
    }

    /**
     * Translates internal EVV check-in method codes to user-friendly Vietnamese labels.
     */
    public static String formatCheckinMethod(String method) {
        if (method == null || method.isBlank()) {
            return "";
        }
        return switch (method.trim()) {
            case "GPS_AUTO_OVERRIDE" -> "GPS tại điểm hẹn";
            case "OTP_GPS" -> "Mã EVV OTP";
            case "REMOTE_APPROVE" -> "Khách duyệt từ xa";
            default -> "Đã xác thực";
        };
    }

    /**
     * Translates internal {@code Bookings.booking_status} codes to readable Vietnamese labels.
     */
    public static String formatBookingStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Chưa xác định";
        }
        return switch (status.trim().toUpperCase()) {
            case "PENDING_PAYMENT" -> "Chờ thanh toán";
            case "SEARCHING_CAREGIVER" -> "Đang tìm điều dưỡng";
            case "WAIT_CAREGIVER_ACCEPT" -> "Chờ điều dưỡng nhận lịch";
            case "CONFIRMED" -> "Đã xác nhận";
            case "WAIT_REPLACEMENT_CONFIRM" -> "Chờ xác nhận đổi điều dưỡng";
            case "CHECKIN_PENDING_OVERRIDE" -> "Sẵn sàng Check-in";
            case "IN_PROGRESS" -> "Đang trong ca";
            case "WAIT_REPORT" -> "Chờ báo cáo sau ca";
            case "PENDING_FINAL_PAYMENT" -> "Chờ thanh toán sau ca";
            case "READY_TO_CHECKOUT" -> "Sẵn sàng Check-out";
            case "COMPLETED" -> "Đã hoàn thành";
            case "CANCELLED" -> "Đã hủy";
            default -> "Đang cập nhật";
        };
    }

    /**
     * Translates internal {@code Bookings.payment_method} codes to readable Vietnamese labels.
     */
    public static String formatPaymentMethod(String method) {
        if (method == null || method.isBlank()) {
            return "Thanh toán";
        }
        return switch (method.trim().toUpperCase()) {
            case "PAY_NOW" -> "Thanh toán ngay";
            case "FAMILY_PAY" -> "Người thân trả hộ";
            case "PAY_LATER" -> "Trả sau";
            default -> "Thanh toán";
        };
    }

    /**
     * Translates system {@code Bookings.cancel_reason} machine codes to readable Vietnamese text
     * while preserving free-text reasons entered by users or staff.
     */
    public static String formatCancelReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return "Không có";
        }
        return switch (reason.trim().toUpperCase()) {
            case "NO_CAREGIVER_FOUND_TIMEOUT" -> "Hết thời gian tìm điều dưỡng phù hợp";
            case "NO_CAREGIVER_AVAILABLE" -> "Hiện chưa có điều dưỡng sẵn sàng cho lịch này";
            case "PAYMENT_TIMEOUT" -> "Quá hạn thanh toán";
            case "CUSTOMER_CANCELLED" -> "Khách hàng hủy lịch";
            case "STAFF_CANCELLED" -> "Điều phối viên hủy lịch";
            default -> reason.trim();
        };
    }
}
