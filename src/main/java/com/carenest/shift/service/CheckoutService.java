package com.carenest.shift.service;

import com.carenest.common.dao.SystemRuleReadDAO;
import com.carenest.common.service.NotificationService;
import com.carenest.common.util.DbTransaction;
import com.carenest.common.util.GeoUtil;
import com.carenest.common.util.ShiftTimeUtil;
import com.carenest.loyalty.service.LoyaltyService;
import com.carenest.shift.dao.CheckoutDAO;
import com.carenest.shift.dao.CheckoutDAO.CheckoutLockSnapshot;
import com.carenest.shift.dto.CheckoutDetailDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Business service for caregiver EVV check-out ({@code /caregiver/checkout}):
 * enforces post-shift report and {@code PAID} gates, computes caregiver payout from
 * {@code CAREGIVER_COMMISSION_PCT}, allows check-out from anywhere (optional GPS coordinates),
 * dispatches completion notifications, and triggers loyalty settlement.
 */
public class CheckoutService {

    public static final int DEFAULT_EVV_RADIUS_METERS = 50;
    public static final int DEFAULT_MIN_SHIFT_MINUTES = 15;
    public static final int DEFAULT_COMMISSION_PCT = 20;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @FunctionalInterface
    interface LoyaltyBookingSettler {
        void settle(Connection conn, int bookingId) throws SQLException;
    }

    private final CheckoutDAO checkoutDAO;
    private final SystemRuleReadDAO ruleReadDAO;
    private final NotificationService notificationService;
    private final LoyaltyBookingSettler loyaltySettler;
    private final DbTransaction tx;

    public CheckoutService() {
        this(
                new CheckoutDAO(),
                new SystemRuleReadDAO(),
                new NotificationService(),
                (conn, bookingId) -> LoyaltyService.settle(conn, LoyaltyService.Source.BOOKING, bookingId),
                new DbTransaction());
    }

    CheckoutService(CheckoutDAO checkoutDAO, SystemRuleReadDAO ruleReadDAO,
                    NotificationService notificationService, LoyaltyBookingSettler loyaltySettler) {
        this(checkoutDAO, ruleReadDAO, notificationService, loyaltySettler, new DbTransaction());
    }

    CheckoutService(CheckoutDAO checkoutDAO, SystemRuleReadDAO ruleReadDAO,
                    NotificationService notificationService, LoyaltyBookingSettler loyaltySettler,
                    DbTransaction tx) {
        this.checkoutDAO = checkoutDAO;
        this.ruleReadDAO = ruleReadDAO;
        this.notificationService = notificationService;
        this.loyaltySettler = loyaltySettler;
        this.tx = tx;
    }

    /**
     * Loads check-out context and computes estimated caregiver earnings for display.
     */
    public CheckoutDetailDTO loadCheckoutDetail(int bookingId, int caregiverId) throws SQLException {
        try (Connection conn = tx.openConnection()) {
            CheckoutDetailDTO dto = checkoutDAO.findCheckoutDetail(conn, bookingId, caregiverId);
            if (dto == null) {
                return null;
            }
            dto.setEvvRadiusMeters(ruleReadDAO.readPositiveInt(conn, "EVV_RADIUS_METERS", DEFAULT_EVV_RADIUS_METERS));
            dto.setMinShiftMinutes(ruleReadDAO.readPositiveInt(conn, "MIN_SHIFT_CHECKOUT_MIN", DEFAULT_MIN_SHIFT_MINUTES));
            int commissionPct = ruleReadDAO.readPositiveInt(conn, "CAREGIVER_COMMISSION_PCT", DEFAULT_COMMISSION_PCT);
            dto.setCommissionPct(commissionPct);
            if (dto.getTotalAmount() != null) {
                dto.setEstimatedPayout(computePayout(dto.getTotalAmount(), commissionPct));
            }
            return dto;
        }
    }

    /**
     * Executes atomic caregiver check-out once report &amp; payment gates pass,
     * computing payout, sending notifications, and settling loyalty rewards inside one transaction.
     */
    public CheckoutResult processCaregiverCheckout(int bookingId, int caregiverId, String mode,
                                                   Double lat, Double lng, String inputOtp) throws SQLException {
        if (!isAllowedMode(mode)) {
            return CheckoutResult.error("Phương thức Check-out không hợp lệ.");
        }
        Double validLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : null;
        Double validLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : null;

        return tx.run(conn -> {
            CheckoutLockSnapshot snap = checkoutDAO.lockForCheckout(conn, bookingId, caregiverId);
            CheckoutResult gateError = validateCheckoutGates(snap);
            if (gateError != null) {
                conn.rollback();
                return gateError;
            }

            int commissionPct = ruleReadDAO.readPositiveInt(conn, "CAREGIVER_COMMISSION_PCT", DEFAULT_COMMISSION_PCT);
            BigDecimal payout = computePayout(snap.totalAmount(), commissionPct);

            if (!checkoutDAO.markBookingCompleted(conn, bookingId, validLat, validLng, payout)) {
                conn.rollback();
                return CheckoutResult.error("Không thể hoàn tất Check-out lúc này. Vui lòng tải lại trang và thử lại.");
            }

            LocalDateTime now = LocalDateTime.now();
            String durationText = snap.checkinTime() != null
                    ? ShiftTimeUtil.formatDuration(snap.checkinTime(), Timestamp.valueOf(now))
                    : null;
            String title = "Hoàn tất ca #" + snap.bookingCode();
            String message = "Điều dưỡng đã hoàn tất Check-out lúc "
                    + now.format(TIME_FMT)
                    + (durationText != null ? " (thời lượng " + durationText + ")" : "")
                    + ". Bạn có thể xem chi tiết và đánh giá dịch vụ.";

            notificationService.notifyUsers(
                    conn, snap.recipientUserIds(), bookingId, "SHIFT_COMPLETED",
                    title, message, "/customer/appointments");
            loyaltySettler.settle(conn, bookingId);

            return CheckoutResult.completed("Check-out hoàn tất ca #" + snap.bookingCode()
                    + " thành công! Lịch của bạn đã được mở khóa để sẵn sàng nhận đơn mới.");
        });
    }

    static BigDecimal computePayout(BigDecimal totalAmount, int commissionPct) {
        if (totalAmount == null) {
            return BigDecimal.ZERO;
        }
        int clampedPct = Math.max(0, Math.min(100, commissionPct));
        return totalAmount
                .multiply(BigDecimal.valueOf(100 - clampedPct))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private CheckoutResult validateCheckoutGates(CheckoutLockSnapshot snap) {
        if (snap == null || snap.totalAmount() == null) {
            return CheckoutResult.error("Không tìm thấy ca làm việc hoặc bạn không phải điều dưỡng phụ trách đơn này.");
        }
        if ("COMPLETED".equals(snap.bookingStatus())) {
            return CheckoutResult.error("Ca làm việc này đã hoàn tất Check-out trước đó.");
        }
        if (!snap.hasReport()) {
            return CheckoutResult.error("Chưa thể Check-out: vui lòng nộp Báo cáo sau ca trước.");
        }
        if (!"PAID".equals(snap.paymentStatus())) {
            return CheckoutResult.error("Chưa thể Check-out: khách hàng cần hoàn tất thanh toán trước khi Check-out.");
        }
        if (!"READY_TO_CHECKOUT".equals(snap.bookingStatus()) && !"WAIT_REPORT".equals(snap.bookingStatus())) {
            return CheckoutResult.error("Trạng thái đơn hiện tại (" + snap.bookingStatus() + ") chưa sẵn sàng Check-out.");
        }
        return null;
    }

    private boolean isAllowedMode(String mode) {
        return mode == null || mode.isBlank()
                || "confirm".equalsIgnoreCase(mode)
                || "gps".equalsIgnoreCase(mode)
                || "otp".equalsIgnoreCase(mode);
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
