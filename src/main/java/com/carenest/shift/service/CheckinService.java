package com.carenest.shift.service;

import com.carenest.common.util.GeoUtil;
import com.carenest.common.util.PasswordUtil;
import com.carenest.shift.dao.CheckinDAO;
import com.carenest.shift.dto.CheckinDetailDTO;
import java.sql.SQLException;

/**
 * Business service enforcing EVV check-in rules: shift ownership, single active shift,
 * unrestricted check-in timing with mandatory reason when early (&gt; 30 min before start),
 * GPS proximity against {@code EVV_RADIUS_METERS} (plus 6-digit EVV OTP fallback),
 * and early-start schedule overlap checks.
 */
public class CheckinService {

    public static final int CHECKIN_LEAD_WINDOW_MINUTES = CheckinDAO.DEFAULT_LEAD_WINDOW_MINUTES;
    public static final int MIN_EARLY_REASON_LENGTH = 5;

    private final CheckinDAO checkinDAO;

    public CheckinService() {
        this(new CheckinDAO());
    }

    CheckinService(CheckinDAO checkinDAO) {
        this.checkinDAO = checkinDAO;
    }

    /**
     * Loads EVV check-in context for {@code caregiverId} and evaluates early check-in &amp; overlap flags.
     */
    public CheckinDetailDTO loadCheckinDetail(int bookingId, int caregiverId) throws SQLException {
        return checkinDAO.findCheckinDetail(bookingId, caregiverId, CHECKIN_LEAD_WINDOW_MINUTES);
    }

    public void ensureEvvOtpsForCustomer(int userId) throws SQLException {
        checkinDAO.ensureEvvOtpsForCustomer(userId);
    }

    public CheckinResult processCaregiverCheckin(int bookingId, int caregiverId, String mode,
                                                 Double lat, Double lng, String inputOtp) throws SQLException {
        return processCaregiverCheckin(bookingId, caregiverId, mode, lat, lng, inputOtp, null);
    }

    /**
     * Executes caregiver check-in via {@code gps} or fallback {@code otp}.
     * Early check-ins (&gt; 30 min before scheduled start) are allowed whenever a reason is provided.
     */
    public CheckinResult processCaregiverCheckin(int bookingId, int caregiverId, String mode,
                                                 Double lat, Double lng, String inputOtp,
                                                 String earlyReason) throws SQLException {
        CheckinDetailDTO detail = loadCheckinDetail(bookingId, caregiverId);
        if (detail == null) {
            return CheckinResult.error("Không tìm thấy ca làm việc hoặc bạn không phải điều dưỡng phụ trách đơn này.");
        }
        if (detail.isCheckedInAlready()) {
            return CheckinResult.error("Ca làm việc này đã được Check-in trước đó.");
        }
        if (!"CONFIRMED".equals(detail.getBookingStatus()) && !"CHECKIN_PENDING_OVERRIDE".equals(detail.getBookingStatus())) {
            return CheckinResult.error("Trạng thái đơn hiện tại không cho phép Check-in.");
        }
        if (detail.isBusyWithOtherShift()) {
            return CheckinResult.error("Bạn đang có một ca khác chưa hoàn tất Check-out. Hãy Check-out ca hiện tại trước.");
        }
        if (detail.isEarlyScheduleConflict()) {
            return CheckinResult.error("Không thể Check-in sớm lúc này vì ca làm nếu bắt đầu ngay sẽ trùng lịch (kèm đệm di chuyển) với một ca khác bạn đã nhận.");
        }

        String validatedEarlyReason = null;
        if (detail.isTooEarlyToCheckin()) {
            String trimmed = earlyReason != null ? earlyReason.trim() : "";
            if (trimmed.length() < MIN_EARLY_REASON_LENGTH) {
                return CheckinResult.error("Đang Check-in sớm (" + detail.getEarlyMinutes()
                        + " phút trước giờ hẹn) — vui lòng nhập lý do Check-in sớm (tối thiểu "
                        + MIN_EARLY_REASON_LENGTH + " ký tự).");
            }
            validatedEarlyReason = trimmed.length() > 255 ? trimmed.substring(0, 255) : trimmed;
        }

        Double validLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : null;
        Double validLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : null;

        if ("gps".equalsIgnoreCase(mode)) {
            return handleGpsCheckin(detail, caregiverId, validLat, validLng, validatedEarlyReason);
        }
        if ("otp".equalsIgnoreCase(mode)) {
            return handleOtpCheckin(detail, caregiverId, inputOtp, validLat, validLng, validatedEarlyReason);
        }
        return CheckinResult.error("Phương thức Check-in không hợp lệ.");
    }

    /**
     * Legacy customer approval support kept harmless if called on older links.
     */
    public boolean approveRemoteCheckinByCustomer(int bookingId, int customerUserId) throws SQLException {
        return checkinDAO.approveRemoteCheckinByCustomer(bookingId, customerUserId, CHECKIN_LEAD_WINDOW_MINUTES);
    }

    public boolean rejectRemoteCheckinByCustomer(int bookingId, int customerUserId) throws SQLException {
        return checkinDAO.rejectRemoteCheckinByCustomer(bookingId, customerUserId);
    }

    private CheckinResult handleGpsCheckin(CheckinDetailDTO detail, int caregiverId,
                                           Double lat, Double lng, String earlyReason) throws SQLException {
        if (lat == null || lng == null) {
            return CheckinResult.error("Không lấy được tọa độ GPS hợp lệ. Vui lòng bật định vị trình duyệt hoặc chuyển sang nhập mã EVV OTP.");
        }
        double distanceMeters = GeoUtil.distanceMeters(lat, lng, detail.getPickupLat(), detail.getPickupLng());
        long roundedMeters = Math.round(distanceMeters);
        if (distanceMeters > detail.getEvvRadiusMeters()) {
            return CheckinResult.error("Vị trí hiện tại cách điểm hẹn khoảng " + roundedMeters
                    + " m (vượt giới hạn " + detail.getEvvRadiusMeters()
                    + " m). Vui lòng đến gần địa chỉ chăm sóc hoặc nhập mã EVV OTP dự phòng.");
        }
        boolean ok = checkinDAO.completeCheckin(
                detail.getBookingId(), caregiverId, "GPS_AUTO_OVERRIDE",
                lat, lng, CHECKIN_LEAD_WINDOW_MINUTES, earlyReason);
        if (!ok) {
            return CheckinResult.error("Không thể hoàn tất Check-in GPS lúc này. Vui lòng tải lại trang và thử lại.");
        }
        return buildSuccessMessage("GPS", roundedMeters, detail, earlyReason);
    }

    private CheckinResult handleOtpCheckin(CheckinDetailDTO detail, int caregiverId,
                                           String inputOtp, Double lat, Double lng,
                                           String earlyReason) throws SQLException {
        String cleanOtp = inputOtp != null ? inputOtp.trim() : "";
        if (!cleanOtp.matches("\\d{6}")) {
            return CheckinResult.error("Vui lòng nhập đủ 6 chữ số mã EVV OTP.");
        }
        if (detail.getEvvOtp() == null || !PasswordUtil.slowEquals(cleanOtp, detail.getEvvOtp())) {
            return CheckinResult.error("Mã EVV OTP không chính xác. Vui lòng kiểm tra lại.");
        }
        boolean ok = checkinDAO.completeCheckin(
                detail.getBookingId(), caregiverId, "OTP_GPS",
                lat, lng, CHECKIN_LEAD_WINDOW_MINUTES, earlyReason);
        if (!ok) {
            return CheckinResult.error("Không thể hoàn tất Check-in OTP lúc này (kiểm tra trùng lịch hoặc trạng thái đơn).");
        }
        return buildSuccessMessage("mã EVV OTP", null, detail, earlyReason);
    }

    private CheckinResult buildSuccessMessage(String via, Long meters, CheckinDetailDTO detail, String earlyReason) {
        String distText = meters != null ? " (cách điểm hẹn " + meters + " m)" : "";
        if (detail.isCrossDayEarlyCheckin()) {
            return CheckinResult.completed("Check-in sớm bằng " + via + distText
                    + " thành công (lịch ca đã cập nhật bắt đầu ngay; lý do: " + earlyReason + ").");
        }
        if (detail.isTooEarlyToCheckin()) {
            return CheckinResult.completed("Check-in sớm (" + detail.getEarlyMinutes() + " phút trước giờ hẹn) bằng "
                    + via + distText + " thành công (lý do: " + earlyReason + ").");
        }
        return CheckinResult.completed("Check-in bằng " + via + distText + " thành công! Ca chăm sóc đã bắt đầu.");
    }

    /**
     * Outcome wrapper returned by {@link #processCaregiverCheckin}.
     */
    public record CheckinResult(Outcome outcome, String message) {
        public enum Outcome {
            COMPLETED,
            PENDING_OVERRIDE,
            ERROR
        }

        public static CheckinResult completed(String message) {
            return new CheckinResult(Outcome.COMPLETED, message);
        }

        public static CheckinResult pending(String message) {
            return new CheckinResult(Outcome.PENDING_OVERRIDE, message);
        }

        public static CheckinResult error(String message) {
            return new CheckinResult(Outcome.ERROR, message);
        }
    }
}
