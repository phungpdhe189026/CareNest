package com.carenest.shift.service;

import com.carenest.common.util.GeoUtil;
import com.carenest.common.util.PasswordUtil;
import com.carenest.shift.dao.CheckinDAO;
import com.carenest.shift.dto.CheckinDetailDTO;
import java.sql.SQLException;

/**
 * Business service enforcing EVV check-in rules: shift ownership, single active shift,
 * time-window gating for GPS auto check-in, customer-verified early check-in via OTP or remote approval,
 * GPS proximity against {@code EVV_RADIUS_METERS}, and early-start schedule overlap checks.
 */
public class CheckinService {

    public static final int CHECKIN_LEAD_WINDOW_MINUTES = CheckinDAO.DEFAULT_LEAD_WINDOW_MINUTES;

    private final CheckinDAO checkinDAO;

    public CheckinService() {
        this(new CheckinDAO());
    }

    CheckinService(CheckinDAO checkinDAO) {
        this.checkinDAO = checkinDAO;
    }

    /**
     * Loads EVV check-in context for {@code caregiverId} and evaluates time-window &amp; overlap flags.
     */
    public CheckinDetailDTO loadCheckinDetail(int bookingId, int caregiverId) throws SQLException {
        return checkinDAO.findCheckinDetail(bookingId, caregiverId, CHECKIN_LEAD_WINDOW_MINUTES);
    }

    public void ensureEvvOtpsForCustomer(int userId) throws SQLException {
        checkinDAO.ensureEvvOtpsForCustomer(userId);
    }

    /**
     * Evaluates and executes a caregiver check-in attempt via {@code gps}, {@code otp}, or {@code remote_request}.
     */
    public CheckinResult processCaregiverCheckin(int bookingId, int caregiverId, String mode,
                                                 Double lat, Double lng, String inputOtp) throws SQLException {
        CheckinDetailDTO detail = loadCheckinDetail(bookingId, caregiverId);
        if (detail == null) {
            return CheckinResult.error("Không tìm thấy ca làm việc hoặc bạn không phải điều dưỡng phụ trách đơn này.");
        }
        if (detail.isCheckedInAlready()) {
            return CheckinResult.error("Ca làm việc này đã được Check-in trước đó.");
        }
        if (!"CONFIRMED".equals(detail.getBookingStatus()) && !"CHECKIN_PENDING_OVERRIDE".equals(detail.getBookingStatus())) {
            return CheckinResult.error("Trạng thái đơn hiện tại (" + detail.getBookingStatus() + ") không cho phép Check-in.");
        }
        if (detail.isBusyWithOtherShift()) {
            return CheckinResult.error("Bạn đang có một ca khác chưa hoàn tất Check-out. Hãy Check-out ca hiện tại trước.");
        }

        Double validLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : null;
        Double validLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : null;

        if ("gps".equalsIgnoreCase(mode)) {
            if (detail.isTooEarlyToCheckin()) {
                return CheckinResult.error("Check-in GPS tự động chỉ mở trước giờ hẹn tối đa "
                        + CHECKIN_LEAD_WINDOW_MINUTES
                        + " phút. Để Check-in sớm, vui lòng nhập mã EVV OTP 6 số từ khách hàng hoặc gửi yêu cầu xác nhận từ xa.");
            }
            return handleGpsCheckin(detail, caregiverId, validLat, validLng);
        }
        if ("otp".equalsIgnoreCase(mode)) {
            if (detail.isEarlyScheduleConflict()) {
                return CheckinResult.error("Không thể Check-in sớm lúc này vì ca làm nếu bắt đầu ngay sẽ trùng lịch (kèm đệm di chuyển) với một ca khác bạn đã nhận hôm nay.");
            }
            return handleOtpCheckin(detail, caregiverId, inputOtp, validLat, validLng);
        }
        if ("remote_request".equalsIgnoreCase(mode)) {
            if (detail.isEarlyScheduleConflict()) {
                return CheckinResult.error("Không thể gửi yêu cầu Check-in sớm lúc này vì ca làm nếu bắt đầu ngay sẽ trùng lịch (kèm đệm di chuyển) với một ca khác bạn đã nhận hôm nay.");
            }
            return handleRemoteRequest(detail, caregiverId, validLat, validLng);
        }
        return CheckinResult.error("Phương thức Check-in không hợp lệ.");
    }

    /**
     * Approves a caregiver's pending remote check-in request on behalf of the booking customer/elderly user.
     */
    public boolean approveRemoteCheckinByCustomer(int bookingId, int customerUserId) throws SQLException {
        return checkinDAO.approveRemoteCheckinByCustomer(bookingId, customerUserId, CHECKIN_LEAD_WINDOW_MINUTES);
    }

    /**
     * Rejects a pending remote check-in request and resets the booking back to {@code CONFIRMED}.
     */
    public boolean rejectRemoteCheckinByCustomer(int bookingId, int customerUserId) throws SQLException {
        return checkinDAO.rejectRemoteCheckinByCustomer(bookingId, customerUserId);
    }

    private CheckinResult handleGpsCheckin(CheckinDetailDTO detail, int caregiverId,
                                           Double lat, Double lng) throws SQLException {
        if (lat == null || lng == null) {
            return CheckinResult.error("Không lấy được tọa độ GPS hợp lệ. Vui lòng bật định vị trình duyệt hoặc chuyển sang nhập mã EVV OTP.");
        }
        double distanceMeters = GeoUtil.distanceMeters(lat, lng, detail.getPickupLat(), detail.getPickupLng());
        long roundedMeters = Math.round(distanceMeters);
        if (distanceMeters > detail.getEvvRadiusMeters()) {
            return CheckinResult.error("Vị trí hiện tại cách điểm hẹn khoảng " + roundedMeters
                    + " m (vượt giới hạn " + detail.getEvvRadiusMeters()
                    + " m). Vui lòng đến gần địa chỉ chăm sóc hoặc dùng mã EVV OTP / Xác nhận từ xa.");
        }
        boolean ok = checkinDAO.completeCheckin(
                detail.getBookingId(), caregiverId, "GPS_AUTO_OVERRIDE", lat, lng, CHECKIN_LEAD_WINDOW_MINUTES);
        return ok
                ? CheckinResult.completed("Check-in GPS thành công (cách điểm hẹn " + roundedMeters + " m)! Ca chăm sóc đã bắt đầu.")
                : CheckinResult.error("Không thể hoàn tất Check-in GPS lúc này. Vui lòng tải lại trang và thử lại.");
    }

    private CheckinResult handleOtpCheckin(CheckinDetailDTO detail, int caregiverId,
                                           String inputOtp, Double lat, Double lng) throws SQLException {
        String cleanOtp = inputOtp != null ? inputOtp.trim() : "";
        if (!cleanOtp.matches("\\d{6}")) {
            return CheckinResult.error("Vui lòng nhập đủ 6 chữ số mã EVV OTP từ khách hàng.");
        }
        if (detail.getEvvOtp() == null || !PasswordUtil.slowEquals(cleanOtp, detail.getEvvOtp())) {
            return CheckinResult.error("Mã EVV OTP không chính xác. Vui lòng kiểm tra lại với khách hàng.");
        }
        boolean ok = checkinDAO.completeCheckin(
                detail.getBookingId(), caregiverId, "OTP_GPS", lat, lng, CHECKIN_LEAD_WINDOW_MINUTES);
        if (!ok) {
            return CheckinResult.error("Không thể hoàn tất Check-in OTP lúc này (có thể trùng lịch với ca khác hôm nay). Vui lòng tải lại trang.");
        }
        if (detail.isCrossDayEarlyCheckin()) {
            return CheckinResult.completed("Check-in sớm bằng mã EVV OTP thành công (đã cập nhật lịch ca sang bắt đầu ngay bây giờ)! Ca chăm sóc đã bắt đầu.");
        }
        if (detail.isTooEarlyToCheckin()) {
            return CheckinResult.completed("Check-in sớm (" + detail.getEarlyMinutes() + " phút trước giờ hẹn) bằng mã EVV OTP thành công! Ca chăm sóc đã bắt đầu.");
        }
        return CheckinResult.completed("Check-in bằng mã EVV OTP thành công! Ca chăm sóc đã bắt đầu.");
    }

    private CheckinResult handleRemoteRequest(CheckinDetailDTO detail, int caregiverId,
                                              Double lat, Double lng) throws SQLException {
        if (detail.isPendingOverride()) {
            return CheckinResult.pending("Yêu cầu xác nhận từ xa đã được gửi trước đó. Đang chờ khách hàng bấm xác nhận trên Lịch hẹn.");
        }
        boolean ok = checkinDAO.requestRemoteOverride(
                detail.getBookingId(), caregiverId, lat, lng, CHECKIN_LEAD_WINDOW_MINUTES);
        if (!ok) {
            return CheckinResult.error("Không thể gửi yêu cầu xác nhận từ xa (kiểm tra trùng lịch hoặc trạng thái đơn).");
        }
        if (detail.isTooEarlyToCheckin()) {
            return CheckinResult.pending("Đã gửi yêu cầu xin Check-in sớm (trước " + detail.getEarlyMinutes()
                    + " phút) cho khách hàng. Khách cần bấm xác nhận trên Lịch hẹn trước khi ca bắt đầu.");
        }
        return CheckinResult.pending("Đã gửi yêu cầu xác nhận từ xa cho khách hàng. Khách hàng có thể bấm duyệt trên trang Lịch hẹn (hoặc đọc mã OTP cho bạn).");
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
