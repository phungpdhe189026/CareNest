package com.carenest.shift.dao;

import com.carenest.common.DbContext;
import com.carenest.common.util.ShiftTimeUtil;
import com.carenest.loyalty.service.LoyaltyService;
import com.carenest.shift.dto.CheckoutDetailDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * JDBC data access for caregiver EVV Check-out ({@code /caregiver/checkout}).
 * Preserves the rule that Post-Shift Report submission and {@code PAID} settlement
 * must both be satisfied before check-out can transition a shift to {@code COMPLETED}.
 */
public class CheckoutDAO {

    public static final int DEFAULT_MIN_SHIFT_MINUTES = 15;
    public static final int DEFAULT_COMMISSION_PCT = 20;

    /**
     * Loads check-out context for {@code caregiverId}, ensuring a 6-digit EVV OTP exists when ready.
     */
    public CheckoutDetailDTO findCheckoutDetail(int bookingId, int caregiverId) throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.booking_mode, b.booking_status, "
                + "b.payment_method, b.payment_status, (b.total_amount + COALESCE(b.points_discount, 0)) AS total_amount, "
                + "b.start_time, b.end_time, b.checkin_time, b.checkin_method, b.checkout_time, "
                + "b.pickup_address, b.pickup_lat, b.pickup_lng, b.evv_otp, "
                + "s.service_name, r.full_name AS recipient_name, r.home_phone AS recipient_phone, "
                + "u.full_name AS customer_name, u.phone AS customer_phone, "
                + "pr.report_id, pr.health_summary, pr.minor_incidents, pr.has_abnormal_trend, pr.submitted_at "
                + "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "JOIN Users u ON b.creator_user_id = u.user_id "
                + "LEFT JOIN PostShiftReports pr ON pr.booking_id = b.booking_id "
                + "WHERE b.booking_id = ? AND b.caregiver_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            CheckoutDetailDTO dto = null;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, bookingId);
                ps.setInt(2, caregiverId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        dto = mapDetail(rs);
                    }
                }
            }
            if (dto == null) {
                return null;
            }
            dto.setEvvRadiusMeters(CheckinDAO.readRuleInt(conn, "EVV_RADIUS_METERS", CheckinDAO.DEFAULT_EVV_RADIUS_METERS));
            dto.setMinShiftMinutes(CheckinDAO.readRuleInt(conn, "MIN_SHIFT_CHECKOUT_MIN", DEFAULT_MIN_SHIFT_MINUTES));
            int commissionPct = CheckinDAO.readRuleInt(conn, "CAREGIVER_COMMISSION_PCT", DEFAULT_COMMISSION_PCT);
            dto.setCommissionPct(commissionPct);
            if (dto.getTotalAmount() != null) {
                dto.setEstimatedPayout(computePayout(dto.getTotalAmount(), commissionPct));
            }
            if (dto.isReadyToCheckout() && (dto.getEvvOtp() == null || dto.getEvvOtp().isBlank())) {
                String otp = CheckinDAO.ensureEvvOtp(conn, bookingId);
                if (otp != null) {
                    dto.setEvvOtp(otp);
                }
            }
            return dto;
        }
    }

    /**
     * Completes EVV Check-out inside a transaction, recording {@code checkout_time}, {@code checkout_lat},
     * {@code checkout_lng}, {@code caregiver_payout}, clearing {@code evv_otp}, and notifying the customer/guardian.
     */
    public boolean completeEvvCheckout(int bookingId, int caregiverId, Double lat, Double lng,
                                       int minShiftMinutes, boolean otpVerified) throws SQLException {
        String lockSql = "SELECT b.booking_code, (b.total_amount + COALESCE(b.points_discount, 0)) AS total_amount, b.booking_status, b.payment_status, "
                + "b.checkin_time, b.creator_user_id, b.payer_user_id, "
                + "r.elderly_user_id, r.guardian_user_id, "
                + "EXISTS (SELECT 1 FROM PostShiftReports pr WHERE pr.booking_id = b.booking_id) AS has_report "
                + "FROM Bookings b "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE b.booking_id = ? AND b.caregiver_id = ? FOR UPDATE";
        String updateSql = "UPDATE Bookings "
                + "SET booking_status = 'COMPLETED', "
                + "    checkout_time = NOW(), "
                + "    checkout_lat = COALESCE(?, checkout_lat), "
                + "    checkout_lng = COALESCE(?, checkout_lng), "
                + "    caregiver_payout = ?, "
                + "    evv_otp = NULL "
                + "WHERE booking_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String bookingCode = null;
                BigDecimal totalAmount = null;
                String status = null;
                String paymentStatus = null;
                Timestamp checkinTs = null;
                Set<Integer> recipientUsers = new LinkedHashSet<>();
                boolean hasReport = false;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, bookingId);
                    ps.setInt(2, caregiverId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            bookingCode = rs.getString("booking_code");
                            totalAmount = rs.getBigDecimal("total_amount");
                            status = rs.getString("booking_status");
                            paymentStatus = rs.getString("payment_status");
                            checkinTs = rs.getTimestamp("checkin_time");
                            hasReport = rs.getBoolean("has_report");
                            addOptionalUser(recipientUsers, rs, "creator_user_id");
                            addOptionalUser(recipientUsers, rs, "payer_user_id");
                            addOptionalUser(recipientUsers, rs, "elderly_user_id");
                            addOptionalUser(recipientUsers, rs, "guardian_user_id");
                        }
                    }
                }

                boolean validStatus = "READY_TO_CHECKOUT".equals(status) || "WAIT_REPORT".equals(status);
                if (totalAmount == null || !validStatus || !"PAID".equals(paymentStatus) || !hasReport) {
                    conn.rollback();
                    return false;
                }

                LocalDateTime now = LocalDateTime.now();
                if (!otpVerified && checkinTs != null) {
                    long elapsedMin = Duration.between(checkinTs.toLocalDateTime(), now).toMinutes();
                    if (elapsedMin < minShiftMinutes) {
                        conn.rollback();
                        return false;
                    }
                }

                int commissionPct = CheckinDAO.readRuleInt(conn, "CAREGIVER_COMMISSION_PCT", DEFAULT_COMMISSION_PCT);
                BigDecimal payout = computePayout(totalAmount, commissionPct);

                try (PreparedStatement psUp = conn.prepareStatement(updateSql)) {
                    CheckinDAO.setOptionalCoord(psUp, 1, lat);
                    CheckinDAO.setOptionalCoord(psUp, 2, lng);
                    psUp.setBigDecimal(3, payout);
                    psUp.setInt(4, bookingId);
                    if (psUp.executeUpdate() <= 0) {
                        conn.rollback();
                        return false;
                    }
                }

                String durationText = checkinTs != null
                        ? ShiftTimeUtil.formatDuration(checkinTs, Timestamp.valueOf(now))
                        : null;
                String title = "Hoàn tất ca #" + bookingCode;
                String message = "Điều dưỡng đã hoàn tất Check-out lúc "
                        + now.format(DateTimeFormatter.ofPattern("HH:mm"))
                        + (durationText != null ? " (thời lượng " + durationText + ")" : "")
                        + ". Bạn có thể xem chi tiết và đánh giá dịch vụ.";
                insertCompletionNotifications(conn, recipientUsers, bookingId, title, message);
                LoyaltyService.settle(conn, LoyaltyService.Source.BOOKING, bookingId);

                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private BigDecimal computePayout(BigDecimal totalAmount, int commissionPct) {
        return totalAmount
                .multiply(BigDecimal.valueOf(100 - commissionPct))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private void addOptionalUser(Set<Integer> target, ResultSet rs, String col) throws SQLException {
        int id = rs.getInt(col);
        if (!rs.wasNull() && id > 0) {
            target.add(id);
        }
    }

    private void insertCompletionNotifications(Connection conn, Set<Integer> userIds, int bookingId,
                                               String title, String message) throws SQLException {
        if (userIds.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, 'SHIFT_COMPLETED', ?, ?, '/customer/appointments')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int uid : userIds) {
                ps.setInt(1, uid);
                ps.setInt(2, bookingId);
                ps.setString(3, title);
                ps.setString(4, message);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private CheckoutDetailDTO mapDetail(ResultSet rs) throws SQLException {
        CheckoutDetailDTO d = new CheckoutDetailDTO();
        d.setBookingId(rs.getInt("booking_id"));
        d.setBookingCode(rs.getString("booking_code"));
        d.setBookingMode(rs.getString("booking_mode"));
        d.setBookingStatus(rs.getString("booking_status"));
        d.setPaymentMethod(rs.getString("payment_method"));
        d.setPaymentStatus(rs.getString("payment_status"));
        d.setTotalAmount(rs.getBigDecimal("total_amount"));
        d.setServiceName(rs.getString("service_name"));
        d.setStartTime(rs.getTimestamp("start_time"));
        d.setEndTime(rs.getTimestamp("end_time"));
        d.setCheckinTime(rs.getTimestamp("checkin_time"));
        d.setCheckinMethod(rs.getString("checkin_method"));
        d.setCheckoutTime(rs.getTimestamp("checkout_time"));
        d.setPickupAddress(rs.getString("pickup_address"));
        d.setPickupLat(rs.getDouble("pickup_lat"));
        d.setPickupLng(rs.getDouble("pickup_lng"));
        d.setEvvOtp(rs.getString("evv_otp"));
        d.setRecipientName(rs.getString("recipient_name"));
        d.setRecipientPhone(rs.getString("recipient_phone"));
        d.setCustomerName(rs.getString("customer_name"));
        d.setCustomerPhone(rs.getString("customer_phone"));
        int reportId = rs.getInt("report_id");
        d.setHasReport(!rs.wasNull() && reportId > 0);
        d.setReportSummary(rs.getString("health_summary"));
        d.setReportIncidents(rs.getString("minor_incidents"));
        d.setReportAbnormalTrend(rs.getBoolean("has_abnormal_trend"));
        d.setReportSubmittedAt(rs.getTimestamp("submitted_at"));
        return d;
    }
}
