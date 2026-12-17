package com.carenest.shift.service;

import com.carenest.common.util.GeoUtil;
import com.carenest.shift.dao.CheckoutDAO;
import com.carenest.shift.dto.CheckoutDetailDTO;
import java.sql.SQLException;

/**
 * Business service for caregiver check-out ({@code /caregiver/checkout}): requires a submitted post-shift report
 * and {@code PAID} settlement, while allowing check-out from anywhere (no GPS radius or OTP lock) so a
 * caregiver can head home first or pause before checking out.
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
     * Executes caregiver check-out once report &amp; payment gates pass, optionally recording GPS if available.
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

        if (mode != null && !mode.isBlank()
                && !"confirm".equalsIgnoreCase(mode)
                && !"gps".equalsIgnoreCase(mode)
                && !"otp".equalsIgnoreCase(mode)) {
            return CheckoutResult.error("Phương thức Check-out không hợp lệ.");
        }

        Double validLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : null;
        Double validLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : null;

        boolean ok = checkoutDAO.completeEvvCheckout(
                detail.getBookingId(), caregiverId, validLat, validLng, detail.getMinShiftMinutes(), true);
        if (!ok) {
            return CheckoutResult.error("Không thể hoàn tất Check-out lúc này. Vui lòng tải lại trang và thử lại.");
        }
        return CheckoutResult.completed("Check-out hoàn tất ca #" + detail.getBookingCode()
                + " thành công! Lịch của bạn đã được mở khóa để sẵn sàng nhận đơn mới.");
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
