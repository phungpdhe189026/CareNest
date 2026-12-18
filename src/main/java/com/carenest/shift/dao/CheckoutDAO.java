package com.carenest.shift.dao;

import com.carenest.common.util.JdbcHelper;
import com.carenest.shift.dto.CheckoutDetailDTO;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Pure JDBC data access for caregiver EVV Check-out ({@code /caregiver/checkout}).
 * Business validation, payout calculation, notifications, and loyalty settlement live in {@link com.carenest.shift.service.CheckoutService}.
 */
public class CheckoutDAO {

    /**
     * Locked booking snapshot returned within a check-out transaction.
     */
    public record CheckoutLockSnapshot(
            String bookingCode,
            BigDecimal totalAmount,
            String bookingStatus,
            String paymentStatus,
            Timestamp checkinTime,
            boolean hasReport,
            Set<Integer> recipientUserIds) {
    }

    /**
     * Reads raw check-out display data for {@code bookingId} assigned to {@code caregiverId}.
     */
    public CheckoutDetailDTO findCheckoutDetail(Connection conn, int bookingId, int caregiverId) throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.booking_mode, b.booking_status, "
                + "b.payment_method, b.payment_status, (b.total_amount + COALESCE(b.points_discount, 0)) AS total_amount, "
                + "b.start_time, b.end_time, b.checkin_time, b.checkin_method, b.early_checkin_reason, b.checkout_time, "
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

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapDetail(rs) : null;
            }
        }
    }

    /**
     * Acquires a row lock on the booking for check-out and loads its current settlement/report state.
     */
    public CheckoutLockSnapshot lockForCheckout(Connection conn, int bookingId, int caregiverId) throws SQLException {
        String lockSql = "SELECT b.booking_code, (b.total_amount + COALESCE(b.points_discount, 0)) AS total_amount, "
                + "b.booking_status, b.payment_status, b.checkin_time, b.creator_user_id, b.payer_user_id, "
                + "r.elderly_user_id, r.guardian_user_id, "
                + "EXISTS (SELECT 1 FROM PostShiftReports pr WHERE pr.booking_id = b.booking_id) AS has_report "
                + "FROM Bookings b "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE b.booking_id = ? AND b.caregiver_id = ? FOR UPDATE";

        try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Set<Integer> recipientUsers = new LinkedHashSet<>();
                addOptionalUser(recipientUsers, rs, "creator_user_id");
                addOptionalUser(recipientUsers, rs, "payer_user_id");
                addOptionalUser(recipientUsers, rs, "elderly_user_id");
                addOptionalUser(recipientUsers, rs, "guardian_user_id");
                return new CheckoutLockSnapshot(
                        rs.getString("booking_code"),
                        rs.getBigDecimal("total_amount"),
                        rs.getString("booking_status"),
                        rs.getString("payment_status"),
                        rs.getTimestamp("checkin_time"),
                        rs.getBoolean("has_report"),
                        recipientUsers);
            }
        }
    }

    /**
     * Transitions the locked booking to {@code COMPLETED}, storing departure coordinates,
     * calculated caregiver payout, and clearing {@code evv_otp}.
     */
    public boolean markBookingCompleted(Connection conn, int bookingId, Double lat, Double lng, BigDecimal payout)
            throws SQLException {
        String updateSql = "UPDATE Bookings "
                + "SET booking_status = 'COMPLETED', "
                + "    checkout_time = NOW(), "
                + "    checkout_lat = COALESCE(?, checkout_lat), "
                + "    checkout_lng = COALESCE(?, checkout_lng), "
                + "    caregiver_payout = ?, "
                + "    evv_otp = NULL "
                + "WHERE booking_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            JdbcHelper.setNullableDouble(ps, 1, lat);
            JdbcHelper.setNullableDouble(ps, 2, lng);
            ps.setBigDecimal(3, payout);
            ps.setInt(4, bookingId);
            return ps.executeUpdate() > 0;
        }
    }

    private void addOptionalUser(Set<Integer> target, ResultSet rs, String col) throws SQLException {
        Integer id = JdbcHelper.getNullableInt(rs, col);
        if (id != null && id > 0) {
            target.add(id);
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
        d.setEarlyCheckinReason(rs.getString("early_checkin_reason"));
        d.setCheckoutTime(rs.getTimestamp("checkout_time"));
        d.setPickupAddress(rs.getString("pickup_address"));
        d.setPickupLat(rs.getDouble("pickup_lat"));
        d.setPickupLng(rs.getDouble("pickup_lng"));
        d.setEvvOtp(rs.getString("evv_otp"));
        d.setRecipientName(rs.getString("recipient_name"));
        d.setRecipientPhone(rs.getString("recipient_phone"));
        d.setCustomerName(rs.getString("customer_name"));
        d.setCustomerPhone(rs.getString("customer_phone"));
        Integer reportId = JdbcHelper.getNullableInt(rs, "report_id");
        d.setHasReport(reportId != null && reportId > 0);
        d.setReportSummary(rs.getString("health_summary"));
        d.setReportIncidents(rs.getString("minor_incidents"));
        d.setReportAbnormalTrend(rs.getBoolean("has_abnormal_trend"));
        d.setReportSubmittedAt(rs.getTimestamp("submitted_at"));
        return d;
    }
}
