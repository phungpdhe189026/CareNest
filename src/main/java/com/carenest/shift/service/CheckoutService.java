package com.carenest.shift.service;

import com.carenest.common.util.GeoUtil;
import com.carenest.common.util.PasswordUtil;
import com.carenest.shift.dao.CheckoutDAO;
import com.carenest.shift.dto.CheckoutDetailDTO;
import java.sql.SQLException;

/**
 * Business service enforcing EVV check-out rules: caregiver ownership, post-shift report and {@code PAID}
 * prerequisites, minimum elapsed-time guard for GPS auto check-out, GPS proximity against {@code EVV_RADIUS_METERS},
 * and customer-verified EVV OTP fallback.
 */
public class CheckoutService {

    private final CheckoutDAO checkoutDAO;

    public CheckoutService() {
        this(new CheckoutDAO());
    }

    CheckoutService(CheckoutDAO checkoutDAO) {
        this.checkoutDAO = checkoutDAO;
    }

    public CheckoutDetailDTO loadCheckoutDetail(int bookingId, int caregiverId) throws SQLException {
        return checkoutDAO.findCheckoutDetail(bookingId, caregiverId);
    }

    /**
     * Evaluates and executes a caregiver check-out attempt via {@code gps} or {@code otp}.
     */
    public CheckoutResult processCaregiverCheckout(int bookingId, int caregiverId, String mode,
                                                   Double lat, Double lng, String inputOtp) throws SQLException {
        CheckoutDetailDTO detail = loadCheckoutDetail(bookingId, caregiverId);
        if (detail == null) {
            return CheckoutResult.error("Không tìm thấy ca làm việc hoặc bạn không phải điều dưỡng phụ trách đơn này.");
        }
        if (detail.isCompletedAlready()) {
            return CheckoutResult.error("Ca làm việc này đã hoàn tất Check-out trước đó.");
        }
        if (!detail.isHasReport()) {
            return CheckoutResult.error("Chưa thể Check-out: vui lòng nộp Báo cáo sau ca trước.");
        }
        if (!detail.isPaid()) {
            return CheckoutResult.error("Chưa thể Check-out: khách hàng cần hoàn tất thanh toán trước khi Check-out.");
        }
        if (!detail.isReadyStatus()) {
            return CheckoutResult.error("Trạng thái đơn hiện tại (" + detail.getBookingStatus() + ") chưa sẵn sàng Check-out.");
        }

        Double validLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : null;
        Double validLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : null;

        if ("gps".equalsIgnoreCase(mode)) {
            if (detail.isTooEarlyToCheckout()) {
                return CheckoutResult.error("Thời gian chăm sóc thực tế mới đạt " + detail.getElapsedMinutes()
                        + " phút (dưới ngưỡng tối thiểu " + detail.getMinShiftMinutes()
                        + " phút). Tạm khóa Check-out GPS tự động — vui lòng nhập mã EVV OTP 6 số từ khách hàng để xác nhận kết thúc sớm.");
            }
            return handleGpsCheckout(detail, caregiverId, validLat, validLng);
        }
        if ("otp".equalsIgnoreCase(mode)) {
            return handleOtpCheckout(detail, caregiverId, inputOtp, validLat, validLng);
        }
        return CheckoutResult.error("Phương thức Check-out không hợp lệ.");
    }

    private CheckoutResult handleGpsCheckout(CheckoutDetailDTO detail, int caregiverId,
                                             Double lat, Double lng) throws SQLException {
        if (lat == null || lng == null) {
            return CheckoutResult.error("Không lấy được tọa độ GPS hợp lệ. Vui lòng bật định vị trình duyệt hoặc nhập mã EVV OTP 6 số.");
        }
        double distanceMeters = GeoUtil.distanceMeters(lat, lng, detail.getPickupLat(), detail.getPickupLng());
        long roundedMeters = Math.round(distanceMeters);
        if (distanceMeters > detail.getEvvRadiusMeters()) {
            return CheckoutResult.error("Vị trí hiện tại cách điểm hẹn khoảng " + roundedMeters
                    + " m (vượt giới hạn " + detail.getEvvRadiusMeters()
                    + " m). Vui lòng đứng gần địa chỉ chăm sóc hoặc dùng mã EVV OTP 6 số từ khách hàng.");
        }
        boolean ok = checkoutDAO.completeEvvCheckout(
                detail.getBookingId(), caregiverId, lat, lng, detail.getMinShiftMinutes(), false);
        return ok
                ? CheckoutResult.completed("Check-out GPS thành công (cách điểm hẹn " + roundedMeters
                        + " m)! Ca #" + detail.getBookingCode() + " đã hoàn tất và mở khóa lịch rảnh.")
                : CheckoutResult.error("Không thể hoàn tất Check-out GPS lúc này. Vui lòng tải lại trang và thử lại.");
    }

    private CheckoutResult handleOtpCheckout(CheckoutDetailDTO detail, int caregiverId,
                                             String inputOtp, Double lat, Double lng) throws SQLException {
        String cleanOtp = inputOtp != null ? inputOtp.trim() : "";
        if (!cleanOtp.matches("\\d{6}")) {
            return CheckoutResult.error("Vui lòng nhập đủ 6 chữ số mã EVV OTP từ khách hàng.");
        }
        if (detail.getEvvOtp() == null || !PasswordUtil.slowEquals(cleanOtp, detail.getEvvOtp())) {
            return CheckoutResult.error("Mã EVV OTP không chính xác. Vui lòng kiểm tra lại trên Lịch hẹn của khách hàng.");
        }
        boolean ok = checkoutDAO.completeEvvCheckout(
                detail.getBookingId(), caregiverId, lat, lng, detail.getMinShiftMinutes(), true);
        return ok
                ? CheckoutResult.completed("Check-out bằng mã EVV OTP thành công! Ca #" + detail.getBookingCode()
                        + " đã hoàn tất và mở khóa lịch rảnh.")
                : CheckoutResult.error("Không thể hoàn tất Check-out lúc này. Vui lòng tải lại trang và thử lại.");
    }

    public record CheckoutResult(boolean completed, String message) {
        public static CheckoutResult completed(String message) {
            return new CheckoutResult(true, message);
        }

        public static CheckoutResult error(String message) {
            return new CheckoutResult(false, message);
        }
    }
}
