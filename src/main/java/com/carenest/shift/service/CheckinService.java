package com.carenest.shift.service;

import com.carenest.common.dao.SystemRuleReadDAO;
import com.carenest.common.service.NotificationService;
import com.carenest.common.util.DbTransaction;
import com.carenest.common.util.GeoUtil;
import com.carenest.common.util.OtpUtil;
import com.carenest.common.util.PasswordUtil;
import com.carenest.shift.dao.CheckinDAO;
import com.carenest.shift.dao.CheckinDAO.CheckinLockSnapshot;
import com.carenest.shift.dto.CheckinDetailDTO;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Business service enforcing EVV check-in rules: shift ownership, single active shift,
 * unrestricted check-in timing with mandatory reason when early (&gt; 30 min before start),
 * GPS proximity against {@code EVV_RADIUS_METERS} (plus 6-digit EVV OTP fallback),
 * early-start schedule overlap checks, cross-day rescheduling, and customer notifications.
 */
public class CheckinService {

    public static final int DEFAULT_EVV_RADIUS_METERS = 50;
    public static final int CHECKIN_LEAD_WINDOW_MINUTES = 30;
    public static final int DEFAULT_BUFFER_BETWEEN_SHIFTS_MIN = 30;
    public static final int MIN_EARLY_REASON_LENGTH = 5;
    public static final int MAX_EARLY_REASON_LENGTH = 255;

    /**
     * Pure domain evaluation of early check-in timing and duration.
     */
    record EarlyCheckEvaluation(boolean early, long earlyMinutes, boolean crossDay, long durationMinutes) {
    }

    private final CheckinDAO checkinDAO;
    private final SystemRuleReadDAO ruleReadDAO;
    private final NotificationService notificationService;
    private final DbTransaction tx;

    public CheckinService() {
        this(new CheckinDAO(), new SystemRuleReadDAO(), new NotificationService(), new DbTransaction());
    }

    CheckinService(CheckinDAO checkinDAO, SystemRuleReadDAO ruleReadDAO, NotificationService notificationService) {
        this(checkinDAO, ruleReadDAO, notificationService, new DbTransaction());
    }

    CheckinService(CheckinDAO checkinDAO, SystemRuleReadDAO ruleReadDAO,
                   NotificationService notificationService, DbTransaction tx) {
        this.checkinDAO = checkinDAO;
        this.ruleReadDAO = ruleReadDAO;
        this.notificationService = notificationService;
        this.tx = tx;
    }

    /**
     * Loads EVV check-in context for {@code caregiverId}, ensures an EVV OTP exists when ready,
     * and evaluates early check-in &amp; schedule-overlap flags.
     */
    public CheckinDetailDTO loadCheckinDetail(int bookingId, int caregiverId) throws SQLException {
        try (Connection conn = tx.openConnection()) {
            CheckinDetailDTO dto = checkinDAO.findCheckinDetail(conn, bookingId, caregiverId);
            if (dto == null) {
                return null;
            }
            if (isAwaitingCheckinStatus(dto.getBookingStatus())
                    && (dto.getEvvOtp() == null || dto.getEvvOtp().isBlank())) {
                String otp = checkinDAO.ensureEvvOtpIfMissing(conn, bookingId, OtpUtil.generateSixDigitOtp());
                if (otp != null) {
                    dto.setEvvOtp(otp);
                }
            }
            int evvRadius = ruleReadDAO.readPositiveInt(conn, "EVV_RADIUS_METERS", DEFAULT_EVV_RADIUS_METERS);
            int bufferMin = ruleReadDAO.readPositiveInt(conn, "BUFFER_BETWEEN_SHIFTS_MIN", DEFAULT_BUFFER_BETWEEN_SHIFTS_MIN);
            dto.setEvvRadiusMeters(evvRadius);
            dto.setBufferBetweenShiftsMinutes(bufferMin);
            dto.setLeadWindowMinutes(CHECKIN_LEAD_WINDOW_MINUTES);
            dto.setBusyWithOtherShift(checkinDAO.hasOtherOngoingShift(conn, caregiverId, bookingId));

            if (dto.getStartTime() != null && dto.getEndTime() != null) {
                LocalDateTime now = LocalDateTime.now();
                EarlyCheckEvaluation early = evaluateEarlyCheckin(
                        dto.getStartTime(), dto.getEndTime(), now, CHECKIN_LEAD_WINDOW_MINUTES);
                dto.setTooEarlyToCheckin(early.early());
                if (early.early()) {
                    dto.setEarlyMinutes(early.earlyMinutes());
                    dto.setCrossDayEarlyCheckin(early.crossDay());
                    boolean overlap = checkinDAO.hasOverlappingAssignedShift(
                            conn, caregiverId, bookingId, now, now.plusMinutes(early.durationMinutes()), bufferMin);
                    dto.setEarlyScheduleConflict(overlap);
                }
            }
            return dto;
        }
    }

    /**
     * Generates missing 6-digit EVV OTPs for pre-check-in bookings visible to {@code userId}.
     */
    public void ensureEvvOtpsForCustomer(int userId) throws SQLException {
        try (Connection conn = tx.openConnection()) {
            List<Integer> ids = checkinDAO.findBookingsMissingEvvOtpForCustomer(conn, userId);
            for (int id : ids) {
                checkinDAO.ensureEvvOtpIfMissing(conn, id, OtpUtil.generateSixDigitOtp());
            }
        }
    }

    public CheckinResult processCaregiverCheckin(int bookingId, int caregiverId, String mode,
                                                 Double lat, Double lng, String inputOtp) throws SQLException {
        return processCaregiverCheckin(bookingId, caregiverId, mode, lat, lng, inputOtp, null);
    }

    /**
     * Executes atomic caregiver check-in via {@code gps} or fallback {@code otp}.
     * Early check-ins (&gt; 30 min before scheduled start) are allowed when conflict-free and accompanied by a reason.
     */
    public CheckinResult processCaregiverCheckin(int bookingId, int caregiverId, String mode,
                                                 Double lat, Double lng, String inputOtp,
                                                 String earlyReason) throws SQLException {
        boolean gpsMode = "gps".equalsIgnoreCase(mode);
        boolean otpMode = "otp".equalsIgnoreCase(mode);
        if (!gpsMode && !otpMode) {
            return CheckinResult.error("Phương thức Check-in không hợp lệ.");
        }

        Double validLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : null;
        Double validLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : null;
        if (gpsMode && (validLat == null || validLng == null)) {
            return CheckinResult.error("Không lấy được tọa độ GPS hợp lệ. Vui lòng bật định vị trình duyệt hoặc chuyển sang nhập mã EVV OTP.");
        }
        String cleanOtp = inputOtp != null ? inputOtp.trim() : "";
        if (otpMode && !cleanOtp.matches("\\d{6}")) {
            return CheckinResult.error("Vui lòng nhập đủ 6 chữ số mã EVV OTP.");
        }

        return tx.run(conn -> {
            CheckinLockSnapshot snap = checkinDAO.lockCaregiverAndBooking(conn, bookingId, caregiverId);
            CheckinResult preError = validateShiftState(conn, snap, bookingId, caregiverId);
            if (preError != null) {
                conn.rollback();
                return preError;
            }

            LocalDateTime now = LocalDateTime.now();
            EarlyCheckEvaluation early = evaluateEarlyCheckin(
                    snap.startTime(), snap.endTime(), now, CHECKIN_LEAD_WINDOW_MINUTES);

            String validatedEarlyReason = null;
            if (early.early()) {
                int bufferMin = ruleReadDAO.readPositiveInt(
                        conn, "BUFFER_BETWEEN_SHIFTS_MIN", DEFAULT_BUFFER_BETWEEN_SHIFTS_MIN);
                if (checkinDAO.hasOverlappingAssignedShift(
                        conn, caregiverId, bookingId, now, now.plusMinutes(early.durationMinutes()), bufferMin)) {
                    conn.rollback();
                    return CheckinResult.error("Không thể Check-in sớm lúc này vì ca làm nếu bắt đầu ngay sẽ trùng lịch (kèm đệm di chuyển) với một ca khác bạn đã nhận.");
                }
                validatedEarlyReason = validateEarlyReason(earlyReason);
                if (validatedEarlyReason == null) {
                    conn.rollback();
                    return CheckinResult.error("Đang Check-in sớm (" + early.earlyMinutes()
                            + " phút trước giờ hẹn) — vui lòng nhập lý do Check-in sớm (tối thiểu "
                            + MIN_EARLY_REASON_LENGTH + " ký tự).");
                }
            }

            VerificationOutcome verify = verifyAttendance(conn, snap, gpsMode, validLat, validLng, cleanOtp);
            if (verify.errorResult() != null) {
                conn.rollback();
                return verify.errorResult();
            }

            LocalDateTime rescheduledStart = (early.early() && early.crossDay()) ? now : null;
            LocalDateTime rescheduledEnd = (early.early() && early.crossDay())
                    ? now.plusMinutes(early.durationMinutes()) : null;

            boolean updated = checkinDAO.markBookingInProgress(
                    conn, bookingId, verify.checkinMethod(), validLat, validLng,
                    validatedEarlyReason, rescheduledStart, rescheduledEnd);
            if (!updated) {
                conn.rollback();
                return CheckinResult.error("Không thể hoàn tất Check-in lúc này. Vui lòng tải lại trang và thử lại.");
            }

            sendCheckinNotifications(conn, snap, bookingId, early, validatedEarlyReason);
            return buildSuccessMessage(
                    gpsMode ? "GPS" : "mã EVV OTP", verify.distanceMeters(), early, validatedEarlyReason);
        });
    }

    static EarlyCheckEvaluation evaluateEarlyCheckin(Timestamp startTs, Timestamp endTs,
                                                     LocalDateTime now, int leadWindowMinutes) {
        if (startTs == null || endTs == null) {
            return new EarlyCheckEvaluation(false, 0L, false, 0L);
        }
        LocalDateTime startLdt = startTs.toLocalDateTime();
        LocalDateTime endLdt = endTs.toLocalDateTime();
        boolean early = now.isBefore(startLdt.minusMinutes(leadWindowMinutes));
        if (!early) {
            return new EarlyCheckEvaluation(false, 0L, false, 0L);
        }
        long earlyMinutes = Math.max(1L, Duration.between(now, startLdt).toMinutes());
        long durationMinutes = Math.max(1L, Duration.between(startLdt, endLdt).toMinutes());
        boolean crossDay = startLdt.toLocalDate().isAfter(now.toLocalDate());
        return new EarlyCheckEvaluation(true, earlyMinutes, crossDay, durationMinutes);
    }

    private CheckinResult validateShiftState(Connection conn, CheckinLockSnapshot snap,
                                             int bookingId, int caregiverId) throws SQLException {
        if (snap == null) {
            return CheckinResult.error("Không tìm thấy ca làm việc hoặc bạn không phải điều dưỡng phụ trách đơn này.");
        }
        if ("IN_PROGRESS".equals(snap.bookingStatus()) || "WAIT_REPORT".equals(snap.bookingStatus())
                || "PENDING_FINAL_PAYMENT".equals(snap.bookingStatus())
                || "READY_TO_CHECKOUT".equals(snap.bookingStatus())
                || "COMPLETED".equals(snap.bookingStatus())) {
            return CheckinResult.error("Ca làm việc này đã được Check-in trước đó.");
        }
        if (!isAwaitingCheckinStatus(snap.bookingStatus())) {
            return CheckinResult.error("Trạng thái đơn hiện tại không cho phép Check-in.");
        }
        if (checkinDAO.hasOtherOngoingShift(conn, caregiverId, bookingId)) {
            return CheckinResult.error("Bạn đang có một ca khác chưa hoàn tất Check-out. Hãy Check-out ca hiện tại trước.");
        }
        return null;
    }

    private VerificationOutcome verifyAttendance(Connection conn, CheckinLockSnapshot snap, boolean gpsMode,
                                                 Double validLat, Double validLng, String cleanOtp) {
        if (gpsMode) {
            if (snap.pickupLat() == null || snap.pickupLng() == null) {
                return new VerificationOutcome(null, null,
                        CheckinResult.error("Đơn chưa có tọa độ điểm hẹn hợp lệ. Vui lòng dùng mã EVV OTP."));
            }
            int evvRadiusMeters = ruleReadDAO.readPositiveInt(conn, "EVV_RADIUS_METERS", DEFAULT_EVV_RADIUS_METERS);
            double distanceMeters = GeoUtil.distanceMeters(validLat, validLng, snap.pickupLat(), snap.pickupLng());
            long roundedMeters = Math.round(distanceMeters);
            if (distanceMeters > evvRadiusMeters) {
                return new VerificationOutcome(null, null, CheckinResult.error(
                        "Vị trí hiện tại cách điểm hẹn khoảng " + roundedMeters
                                + " m (vượt giới hạn " + evvRadiusMeters
                                + " m). Vui lòng đến gần địa chỉ chăm sóc hoặc nhập mã EVV OTP dự phòng."));
            }
            return new VerificationOutcome("GPS_AUTO_OVERRIDE", roundedMeters, null);
        }

        if (snap.evvOtp() == null || !PasswordUtil.slowEquals(cleanOtp, snap.evvOtp())) {
            return new VerificationOutcome(null, null,
                    CheckinResult.error("Mã EVV OTP không chính xác. Vui lòng kiểm tra lại."));
        }
        return new VerificationOutcome("OTP_GPS", null, null);
    }

    private void sendCheckinNotifications(Connection conn, CheckinLockSnapshot snap, int bookingId,
                                          EarlyCheckEvaluation early, String earlyReason) throws SQLException {
        if (snap.bookingCode() == null || snap.notifyUserIds().isEmpty()) {
            return;
        }
        String title = early.early()
                ? "Điều dưỡng báo đến sớm đơn #" + snap.bookingCode()
                : "Điều dưỡng đã báo đến nơi đơn #" + snap.bookingCode();
        String message = early.early()
                ? "Điều dưỡng báo đến sớm " + early.earlyMinutes() + " phút. Lý do: " + earlyReason
                        + ". Nếu chưa thấy điều dưỡng đến, hãy bấm Báo cáo sự cố tại Lịch hẹn."
                : "Điều dưỡng đã báo đến nơi cho ca #" + snap.bookingCode()
                        + ". Nếu chưa thấy điều dưỡng đến nơi, hãy bấm Báo cáo sự cố tại Lịch hẹn.";
        notificationService.notifyUsers(
                conn, snap.notifyUserIds(), bookingId, "SHIFT_CHECKED_IN",
                title, message, "/customer/appointments");
    }

    private String validateEarlyReason(String rawReason) {
        String trimmed = rawReason != null ? rawReason.trim() : "";
        if (trimmed.length() < MIN_EARLY_REASON_LENGTH) {
            return null;
        }
        return trimmed.length() > MAX_EARLY_REASON_LENGTH
                ? trimmed.substring(0, MAX_EARLY_REASON_LENGTH) : trimmed;
    }

    private boolean isAwaitingCheckinStatus(String status) {
        return "CONFIRMED".equals(status) || "CHECKIN_PENDING_OVERRIDE".equals(status);
    }

    private CheckinResult buildSuccessMessage(String via, Long meters,
                                              EarlyCheckEvaluation early, String earlyReason) {
        String distText = meters != null ? " (cách điểm hẹn " + meters + " m)" : "";
        if (early.early() && early.crossDay()) {
            return CheckinResult.completed("Check-in sớm bằng " + via + distText
                    + " thành công (lịch ca đã cập nhật bắt đầu ngay; lý do: " + earlyReason + ").");
        }
        if (early.early()) {
            return CheckinResult.completed("Check-in sớm (" + early.earlyMinutes() + " phút trước giờ hẹn) bằng "
                    + via + distText + " thành công (lý do: " + earlyReason + ").");
        }
        return CheckinResult.completed("Check-in bằng " + via + distText + " thành công! Ca chăm sóc đã bắt đầu.");
    }

    private record VerificationOutcome(String checkinMethod, Long distanceMeters, CheckinResult errorResult) {
    }

    /**
     * Outcome wrapper returned by {@link #processCaregiverCheckin}.
     */
    public record CheckinResult(Outcome outcome, String message) {
        public enum Outcome {
            COMPLETED,
            ERROR
        }

        public static CheckinResult completed(String message) {
            return new CheckinResult(Outcome.COMPLETED, message);
        }

        public static CheckinResult error(String message) {
            return new CheckinResult(Outcome.ERROR, message);
        }
    }
}
