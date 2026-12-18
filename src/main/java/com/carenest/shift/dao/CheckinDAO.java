package com.carenest.shift.dao;

import com.carenest.common.util.JdbcHelper;
import com.carenest.shift.dto.CheckinDetailDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure JDBC data access for caregiver EVV Check-in ({@code /caregiver/checkin}).
 * Early check-in rules, distance/OTP verification, and notification messaging live in {@link com.carenest.shift.service.CheckinService}.
 */
public class CheckinDAO {

    private static final String ONGOING_UNCHECKED_OUT_STATUSES =
            "'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT'";
    private static final String CHECKIN_ALLOWED_STATUSES =
            "'CONFIRMED', 'CHECKIN_PENDING_OVERRIDE'";
    private static final String OTP_VISIBLE_STATUSES =
            "'CONFIRMED', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT'";

    /**
     * Locked caregiver/booking row data returned within a check-in transaction.
     */
    public record CheckinLockSnapshot(
            String bookingCode,
            String bookingStatus,
            Timestamp startTime,
            Timestamp endTime,
            Double pickupLat,
            Double pickupLng,
            String evvOtp,
            Set<Integer> notifyUserIds) {
    }

    /**
     * Reads raw check-in display details for {@code bookingId} assigned to {@code caregiverId}.
     */
    public CheckinDetailDTO findCheckinDetail(Connection conn, int bookingId, int caregiverId) throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.booking_mode, b.booking_status, "
                + "b.start_time, b.end_time, b.pickup_address, b.pickup_lat, b.pickup_lng, "
                + "b.evv_otp, b.checkin_method, b.checkin_time, b.checkin_lat, b.checkin_lng, "
                + "b.early_checkin_reason, "
                + "s.service_name, r.full_name AS recipient_name, r.home_phone AS recipient_phone, "
                + "u.full_name AS customer_name, u.phone AS customer_phone, "
                + "c.contract_type "
                + "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "JOIN Users u ON b.creator_user_id = u.user_id "
                + "JOIN Caregivers c ON b.caregiver_id = c.caregiver_id "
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
     * Stores {@code candidateOtp} if the booking has no {@code evv_otp} yet and returns the persisted code.
     */
    public String ensureEvvOtpIfMissing(Connection conn, int bookingId, String candidateOtp) throws SQLException {
        String updateSql = "UPDATE Bookings SET evv_otp = ? "
                + "WHERE booking_id = ? AND (evv_otp IS NULL OR evv_otp = '')";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setString(1, candidateOtp);
            ps.setInt(2, bookingId);
            if (ps.executeUpdate() > 0) {
                return candidateOtp;
            }
        }
        String readSql = "SELECT evv_otp FROM Bookings WHERE booking_id = ?";
        try (PreparedStatement psRead = conn.prepareStatement(readSql)) {
            psRead.setInt(1, bookingId);
            try (ResultSet rs = psRead.executeQuery()) {
                return rs.next() ? rs.getString("evv_otp") : null;
            }
        }
    }

    /**
     * Finds active pre-check-in bookings belonging to {@code userId} that do not yet have an EVV OTP.
     */
    public List<Integer> findBookingsMissingEvvOtpForCustomer(Connection conn, int userId) throws SQLException {
        String sql = "SELECT b.booking_id FROM Bookings b "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE (b.creator_user_id = ? OR b.payer_user_id = ? OR r.elderly_user_id = ?) "
                + "  AND b.booking_status IN (" + OTP_VISIBLE_STATUSES + ") "
                + "  AND (b.evv_otp IS NULL OR b.evv_otp = '')";
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("booking_id"));
                }
            }
        }
        return ids;
    }

    /**
     * Locks the caregiver row and the assigned booking row for atomic check-in verification.
     */
    public CheckinLockSnapshot lockCaregiverAndBooking(Connection conn, int bookingId, int caregiverId)
            throws SQLException {
        String lockCaregiverSql = "SELECT caregiver_id FROM Caregivers WHERE caregiver_id = ? FOR UPDATE";
        try (PreparedStatement psLock = conn.prepareStatement(lockCaregiverSql)) {
            psLock.setInt(1, caregiverId);
            psLock.executeQuery();
        }

        String lockBookingSql = "SELECT b.booking_code, b.booking_status, b.start_time, b.end_time, "
                + "b.pickup_lat, b.pickup_lng, b.evv_otp, "
                + "b.creator_user_id, b.payer_user_id, r.elderly_user_id, r.guardian_user_id "
                + "FROM Bookings b LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE b.booking_id = ? AND b.caregiver_id = ? FOR UPDATE";
        try (PreparedStatement psBook = conn.prepareStatement(lockBookingSql)) {
            psBook.setInt(1, bookingId);
            psBook.setInt(2, caregiverId);
            try (ResultSet rs = psBook.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Set<Integer> notifyUsers = new LinkedHashSet<>();
                addOptionalInt(notifyUsers, rs, "creator_user_id");
                addOptionalInt(notifyUsers, rs, "payer_user_id");
                addOptionalInt(notifyUsers, rs, "elderly_user_id");
                addOptionalInt(notifyUsers, rs, "guardian_user_id");
                return new CheckinLockSnapshot(
                        rs.getString("booking_code"),
                        rs.getString("booking_status"),
                        rs.getTimestamp("start_time"),
                        rs.getTimestamp("end_time"),
                        JdbcHelper.getNullableDouble(rs, "pickup_lat"),
                        JdbcHelper.getNullableDouble(rs, "pickup_lng"),
                        rs.getString("evv_otp"),
                        notifyUsers);
            }
        }
    }

    public boolean hasOtherOngoingShift(Connection conn, int caregiverId, int excludeBookingId) throws SQLException {
        String sql = "SELECT 1 FROM Bookings "
                + "WHERE caregiver_id = ? AND booking_id <> ? "
                + "  AND booking_status IN (" + ONGOING_UNCHECKED_OUT_STATUSES + ") "
                + "LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            ps.setInt(2, excludeBookingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasOverlappingAssignedShift(Connection conn, int caregiverId, int excludeBookingId,
                                               LocalDateTime actualStart, LocalDateTime actualEnd,
                                               int bufferMinutes) throws SQLException {
        String sql = "SELECT 1 FROM Bookings "
                + "WHERE caregiver_id = ? AND booking_id <> ? "
                + "  AND booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', " + ONGOING_UNCHECKED_OUT_STATUSES + ") "
                + "  AND start_time < DATE_ADD(?, INTERVAL ? MINUTE) "
                + "  AND end_time > DATE_SUB(?, INTERVAL ? MINUTE) "
                + "LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            ps.setInt(2, excludeBookingId);
            ps.setTimestamp(3, Timestamp.valueOf(actualEnd));
            ps.setInt(4, bufferMinutes);
            ps.setTimestamp(5, Timestamp.valueOf(actualStart));
            ps.setInt(6, bufferMinutes);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Transitions an assigned shift to {@code IN_PROGRESS} and optionally updates scheduled bounds
     * when {@code rescheduledStart} and {@code rescheduledEnd} are supplied.
     */
    public boolean markBookingInProgress(Connection conn, int bookingId, String checkinMethod,
                                         Double lat, Double lng, String earlyReason,
                                         LocalDateTime rescheduledStart, LocalDateTime rescheduledEnd)
            throws SQLException {
        boolean reschedule = rescheduledStart != null && rescheduledEnd != null;
        String rescheduleClause = reschedule ? ", start_time = ?, end_time = ? " : " ";
        String sql = "UPDATE Bookings "
                + "SET booking_status = 'IN_PROGRESS', "
                + "    checkin_method = ?, "
                + "    checkin_time = NOW(), "
                + "    checkin_lat = COALESCE(?, checkin_lat), "
                + "    checkin_lng = COALESCE(?, checkin_lng), "
                + "    early_checkin_reason = ?"
                + rescheduleClause
                + "WHERE booking_id = ? "
                + "  AND booking_status IN (" + CHECKIN_ALLOWED_STATUSES + ")";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setString(idx++, checkinMethod);
            JdbcHelper.setNullableDouble(ps, idx++, lat);
            JdbcHelper.setNullableDouble(ps, idx++, lng);
            if (earlyReason != null && !earlyReason.isBlank()) {
                ps.setString(idx++, earlyReason);
            } else {
                ps.setNull(idx++, java.sql.Types.VARCHAR);
            }
            if (reschedule) {
                ps.setTimestamp(idx++, Timestamp.valueOf(rescheduledStart));
                ps.setTimestamp(idx++, Timestamp.valueOf(rescheduledEnd));
            }
            ps.setInt(idx, bookingId);
            return ps.executeUpdate() > 0;
        }
    }

    private void addOptionalInt(Set<Integer> target, ResultSet rs, String col) throws SQLException {
        Integer val = JdbcHelper.getNullableInt(rs, col);
        if (val != null && val > 0) {
            target.add(val);
        }
    }

    private CheckinDetailDTO mapDetail(ResultSet rs) throws SQLException {
        CheckinDetailDTO d = new CheckinDetailDTO();
        d.setBookingId(rs.getInt("booking_id"));
        d.setBookingCode(rs.getString("booking_code"));
        d.setBookingMode(rs.getString("booking_mode"));
        d.setBookingStatus(rs.getString("booking_status"));
        d.setServiceName(rs.getString("service_name"));
        d.setStartTime(rs.getTimestamp("start_time"));
        d.setEndTime(rs.getTimestamp("end_time"));
        d.setPickupAddress(rs.getString("pickup_address"));
        d.setPickupLat(rs.getDouble("pickup_lat"));
        d.setPickupLng(rs.getDouble("pickup_lng"));
        d.setRecipientName(rs.getString("recipient_name"));
        d.setRecipientPhone(rs.getString("recipient_phone"));
        d.setCustomerName(rs.getString("customer_name"));
        d.setCustomerPhone(rs.getString("customer_phone"));
        d.setEvvOtp(rs.getString("evv_otp"));
        d.setCheckinMethod(rs.getString("checkin_method"));
        d.setCheckinTime(rs.getTimestamp("checkin_time"));
        d.setCheckinLat(JdbcHelper.getNullableDouble(rs, "checkin_lat"));
        d.setCheckinLng(JdbcHelper.getNullableDouble(rs, "checkin_lng"));
        d.setEarlyCheckinReason(rs.getString("early_checkin_reason"));
        d.setContractType(rs.getString("contract_type"));
        return d;
    }
}
