package com.carenest.shift.dao;

import com.carenest.common.DbContext;
import com.carenest.common.util.OtpUtil;
import com.carenest.shift.dto.CheckinDetailDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC data access for caregiver EVV GPS/OTP check-in and customer remote check-in approval.
 */
public class CheckinDAO {

    public static final int DEFAULT_EVV_RADIUS_METERS = 200;

    private static final String ONGOING_UNCHECKED_OUT_STATUSES =
            "'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT'";
    private static final String CHECKIN_ALLOWED_STATUSES =
            "'CONFIRMED', 'CHECKIN_PENDING_OVERRIDE'";

    /**
     * Loads a shift assigned to {@code caregiverId} and ensures an {@code evv_otp} exists while awaiting check-in.
     */
    public CheckinDetailDTO findCheckinDetail(int bookingId, int caregiverId) throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.booking_mode, b.booking_status, "
                + "b.start_time, b.end_time, b.pickup_address, b.pickup_lat, b.pickup_lng, "
                + "b.evv_otp, b.checkin_method, b.checkin_time, b.checkin_lat, b.checkin_lng, "
                + "s.service_name, r.full_name AS recipient_name, r.home_phone AS recipient_phone, "
                + "u.full_name AS customer_name, u.phone AS customer_phone, "
                + "c.contract_type "
                + "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "JOIN Users u ON b.creator_user_id = u.user_id "
                + "JOIN Caregivers c ON b.caregiver_id = c.caregiver_id "
                + "WHERE b.booking_id = ? AND b.caregiver_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            CheckinDetailDTO dto = null;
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
            if (("CONFIRMED".equals(dto.getBookingStatus()) || "CHECKIN_PENDING_OVERRIDE".equals(dto.getBookingStatus()))
                    && (dto.getEvvOtp() == null || dto.getEvvOtp().isBlank())) {
                String otp = ensureEvvOtp(conn, bookingId);
                if (otp != null) {
                    dto.setEvvOtp(otp);
                }
            }
            dto.setEvvRadiusMeters(readEvvRadiusMeters(conn));
            dto.setBusyWithOtherShift(hasOtherOngoingShift(conn, caregiverId, bookingId));
            return dto;
        }
    }

    /**
     * Ensures every active pre-check-in booking visible to {@code userId} has a 6-digit EVV OTP.
     */
    public void ensureEvvOtpsForCustomer(int userId) throws SQLException {
        String findSql = "SELECT b.booking_id FROM Bookings b "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE (b.creator_user_id = ? OR b.payer_user_id = ? OR r.elderly_user_id = ?) "
                + "  AND b.booking_status IN (" + CHECKIN_ALLOWED_STATUSES + ") "
                + "  AND (b.evv_otp IS NULL OR b.evv_otp = '')";
        try (Connection conn = DbContext.getConnection()) {
            List<Integer> ids = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(findSql)) {
                ps.setInt(1, userId);
                ps.setInt(2, userId);
                ps.setInt(3, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ids.add(rs.getInt("booking_id"));
                    }
                }
            }
            for (int id : ids) {
                ensureEvvOtp(conn, id);
            }
        }
    }

    /**
     * Transitions an assigned shift into {@code IN_PROGRESS} after EVV verification,
     * locking the caregiver row to serialize concurrent check-in attempts.
     */
    public boolean completeCheckin(int bookingId, int caregiverId, String checkinMethod,
                                   Double lat, Double lng) throws SQLException {
        String lockCaregiverSql = "SELECT caregiver_id FROM Caregivers WHERE caregiver_id = ? FOR UPDATE";
        String sql = "UPDATE Bookings "
                + "SET booking_status = 'IN_PROGRESS', "
                + "    checkin_method = ?, "
                + "    checkin_time = NOW(), "
                + "    checkin_lat = COALESCE(?, checkin_lat), "
                + "    checkin_lng = COALESCE(?, checkin_lng) "
                + "WHERE booking_id = ? "
                + "  AND caregiver_id = ? "
                + "  AND booking_status IN (" + CHECKIN_ALLOWED_STATUSES + ")";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psLock = conn.prepareStatement(lockCaregiverSql)) {
                    psLock.setInt(1, caregiverId);
                    psLock.executeQuery();
                }
                if (hasOtherOngoingShift(conn, caregiverId, bookingId)) {
                    conn.rollback();
                    return false;
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, checkinMethod);
                    setOptionalCoord(ps, 2, lat);
                    setOptionalCoord(ps, 3, lng);
                    ps.setInt(4, bookingId);
                    ps.setInt(5, caregiverId);
                    boolean ok = ps.executeUpdate() > 0;
                    conn.commit();
                    return ok;
                }
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Transitions a {@code CONFIRMED} shift to {@code CHECKIN_PENDING_OVERRIDE} so the customer
     * can confirm the caregiver's arrival remotely when GPS/OTP is unavailable.
     */
    public boolean requestRemoteOverride(int bookingId, int caregiverId, Double lat, Double lng) throws SQLException {
        String lockCaregiverSql = "SELECT caregiver_id FROM Caregivers WHERE caregiver_id = ? FOR UPDATE";
        String sql = "UPDATE Bookings "
                + "SET booking_status = 'CHECKIN_PENDING_OVERRIDE', "
                + "    checkin_lat = COALESCE(?, checkin_lat), "
                + "    checkin_lng = COALESCE(?, checkin_lng) "
                + "WHERE booking_id = ? "
                + "  AND caregiver_id = ? "
                + "  AND booking_status = 'CONFIRMED'";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psLock = conn.prepareStatement(lockCaregiverSql)) {
                    psLock.setInt(1, caregiverId);
                    psLock.executeQuery();
                }
                if (hasOtherOngoingShift(conn, caregiverId, bookingId)) {
                    conn.rollback();
                    return false;
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    setOptionalCoord(ps, 1, lat);
                    setOptionalCoord(ps, 2, lng);
                    ps.setInt(3, bookingId);
                    ps.setInt(4, caregiverId);
                    boolean ok = ps.executeUpdate() > 0;
                    conn.commit();
                    return ok;
                }
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Rejects a pending remote check-in request when the caregiver has not actually arrived,
     * returning the booking to {@code CONFIRMED}.
     */
    public boolean rejectRemoteCheckinByCustomer(int bookingId, int customerUserId) throws SQLException {
        String sql = "UPDATE Bookings b "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "SET b.booking_status = 'CONFIRMED', b.checkin_lat = NULL, b.checkin_lng = NULL "
                + "WHERE b.booking_id = ? "
                + "  AND b.booking_status = 'CHECKIN_PENDING_OVERRIDE' "
                + "  AND (b.creator_user_id = ? OR b.payer_user_id = ? OR r.elderly_user_id = ?)";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, customerUserId);
            ps.setInt(3, customerUserId);
            ps.setInt(4, customerUserId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Allows the booking owner/payer or linked elderly recipient to approve a pending remote check-in.
     */
    public boolean approveRemoteCheckinByCustomer(int bookingId, int customerUserId) throws SQLException {
        String lockSql = "SELECT b.caregiver_id, b.booking_status "
                + "FROM Bookings b "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE b.booking_id = ? "
                + "  AND (b.creator_user_id = ? OR b.payer_user_id = ? OR r.elderly_user_id = ?) "
                + "FOR UPDATE";
        String approveSql = "UPDATE Bookings "
                + "SET booking_status = 'IN_PROGRESS', "
                + "    checkin_method = 'REMOTE_APPROVE', "
                + "    checkin_time = NOW() "
                + "WHERE booking_id = ? AND booking_status = 'CHECKIN_PENDING_OVERRIDE'";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer caregiverId = null;
                String status = null;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, bookingId);
                    ps.setInt(2, customerUserId);
                    ps.setInt(3, customerUserId);
                    ps.setInt(4, customerUserId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            int cg = rs.getInt("caregiver_id");
                            caregiverId = rs.wasNull() ? null : cg;
                            status = rs.getString("booking_status");
                        }
                    }
                }
                if (caregiverId == null || !"CHECKIN_PENDING_OVERRIDE".equals(status)
                        || hasOtherOngoingShift(conn, caregiverId, bookingId)) {
                    conn.rollback();
                    return false;
                }
                try (PreparedStatement psUp = conn.prepareStatement(approveSql)) {
                    psUp.setInt(1, bookingId);
                    boolean ok = psUp.executeUpdate() > 0;
                    conn.commit();
                    return ok;
                }
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private String ensureEvvOtp(Connection conn, int bookingId) throws SQLException {
        String otp = OtpUtil.generateSixDigitOtp();
        String updateSql = "UPDATE Bookings SET evv_otp = ? "
                + "WHERE booking_id = ? AND (evv_otp IS NULL OR evv_otp = '')";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setString(1, otp);
            ps.setInt(2, bookingId);
            if (ps.executeUpdate() > 0) {
                return otp;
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

    private boolean hasOtherOngoingShift(Connection conn, int caregiverId, int excludeBookingId) throws SQLException {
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

    private int readEvvRadiusMeters(Connection conn) {
        String sql = "SELECT rule_value FROM SystemRules WHERE rule_key = 'EVV_RADIUS_METERS' LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int parsed = Integer.parseInt(rs.getString("rule_value").trim());
                if (parsed > 0) {
                    return parsed;
                }
            }
        } catch (SQLException | NumberFormatException ignored) {
            // Fall back to default EVV radius if rule row is absent.
        }
        return DEFAULT_EVV_RADIUS_METERS;
    }

    private void setOptionalCoord(PreparedStatement ps, int index, Double value) throws SQLException {
        if (value != null) {
            ps.setDouble(index, value);
        } else {
            ps.setNull(index, Types.DECIMAL);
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
        Object latObj = rs.getObject("checkin_lat");
        Object lngObj = rs.getObject("checkin_lng");
        d.setCheckinLat(latObj != null ? ((Number) latObj).doubleValue() : null);
        d.setCheckinLng(lngObj != null ? ((Number) lngObj).doubleValue() : null);
        d.setContractType(rs.getString("contract_type"));
        return d;
    }
}
