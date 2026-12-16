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
            default -> method.trim();
        };
    }
}
