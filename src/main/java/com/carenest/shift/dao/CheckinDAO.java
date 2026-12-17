package com.carenest.shift.dao;

import com.carenest.common.DbContext;
import com.carenest.common.util.OtpUtil;
import com.carenest.shift.dto.CheckinDetailDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC data access for caregiver EVV GPS/OTP check-in and customer remote check-in approval.
 */
public class CheckinDAO {

    public static final int DEFAULT_EVV_RADIUS_METERS = 50;
    public static final int DEFAULT_LEAD_WINDOW_MINUTES = 30;
    public static final int DEFAULT_BUFFER_BETWEEN_SHIFTS_MIN = 30;

    private static final String ONGOING_UNCHECKED_OUT_STATUSES =
            "'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT'";
    private static final String CHECKIN_ALLOWED_STATUSES =
            "'CONFIRMED', 'CHECKIN_PENDING_OVERRIDE'";
    private static final String OTP_VISIBLE_STATUSES =
            "'CONFIRMED', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT'";

    /**
     * Loads a shift assigned to {@code caregiverId} and ensures an {@code evv_otp} exists while awaiting check-in.
     */
    public CheckinDetailDTO findCheckinDetail(int bookingId, int caregiverId) throws SQLException {
        return findCheckinDetail(bookingId, caregiverId, DEFAULT_LEAD_WINDOW_MINUTES);
    }

    /**
     * Loads a shift assigned to {@code caregiverId}, ensures an {@code evv_otp} exists while awaiting check-in,
     * and evaluates early-check-in + schedule-overlap constraints.
     */
    public CheckinDetailDTO findCheckinDetail(int bookingId, int caregiverId, int leadWindowMinutes) throws SQLException {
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
            dto.setEvvRadiusMeters(readRuleInt(conn, "EVV_RADIUS_METERS", DEFAULT_EVV_RADIUS_METERS));
            dto.setBusyWithOtherShift(hasOtherOngoingShift(conn, caregiverId, bookingId));
            int bufferMin = readRuleInt(conn, "BUFFER_BETWEEN_SHIFTS_MIN", DEFAULT_BUFFER_BETWEEN_SHIFTS_MIN);
            dto.setBufferBetweenShiftsMinutes(bufferMin);
            dto.setLeadWindowMinutes(leadWindowMinutes);
            if (dto.getStartTime() != null && dto.getEndTime() != null) {
                LocalDateTime now = LocalDateTime.now();
                EarlyCheckState early = inspectEarlyCheckState(
                        conn, caregiverId, bookingId, dto.getStartTime(), dto.getEndTime(), now, leadWindowMinutes, bufferMin);
                dto.setTooEarlyToCheckin(early.early());
                if (early.early()) {
                    dto.setEarlyMinutes(Math.max(1L, Duration.between(now, dto.getStartTime().toLocalDateTime()).toMinutes()));
                    dto.setCrossDayEarlyCheckin(early.crossDay());
                    dto.setEarlyScheduleConflict(early.scheduleOverlap());
                }
            }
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
                + "  AND b.booking_status IN (" + OTP_VISIBLE_STATUSES + ") "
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
        return completeCheckin(bookingId, caregiverId, checkinMethod, lat, lng, DEFAULT_LEAD_WINDOW_MINUTES, null);
    }

    public boolean completeCheckin(int bookingId, int caregiverId, String checkinMethod,
                                   Double lat, Double lng, int leadWindowMinutes) throws SQLException {
        return completeCheckin(bookingId, caregiverId, checkinMethod, lat, lng, leadWindowMinutes, null);
    }

    /**
     * Transitions an assigned shift into {@code IN_PROGRESS} after EVV verification,
     * allowing early check-in when an {@code earlyReason} is recorded and preventing early schedule overlaps.
     */
    public boolean completeCheckin(int bookingId, int caregiverId, String checkinMethod,
                                   Double lat, Double lng, int leadWindowMinutes, String earlyReason) throws SQLException {
        String lockCaregiverSql = "SELECT caregiver_id FROM Caregivers WHERE caregiver_id = ? FOR UPDATE";
        String lockBookingSql = "SELECT b.booking_code, b.booking_status, b.start_time, b.end_time, "
                + "b.creator_user_id, b.payer_user_id, r.elderly_user_id, r.guardian_user_id "
                + "FROM Bookings b LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE b.booking_id = ? AND b.caregiver_id = ? FOR UPDATE";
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
                String bookingCode = null;
                String status = null;
                Timestamp startTs = null;
                Timestamp endTs = null;
                java.util.Set<Integer> notifyUsers = new java.util.LinkedHashSet<>();
                try (PreparedStatement psBook = conn.prepareStatement(lockBookingSql)) {
                    psBook.setInt(1, bookingId);
                    psBook.setInt(2, caregiverId);
                    try (ResultSet rs = psBook.executeQuery()) {
                        if (rs.next()) {
                            bookingCode = rs.getString("booking_code");
                            status = rs.getString("booking_status");
                            startTs = rs.getTimestamp("start_time");
                            endTs = rs.getTimestamp("end_time");
                            addOptionalInt(notifyUsers, rs, "creator_user_id");
                            addOptionalInt(notifyUsers, rs, "payer_user_id");
                            addOptionalInt(notifyUsers, rs, "elderly_user_id");
                            addOptionalInt(notifyUsers, rs, "guardian_user_id");
                        }
                    }
                }
                if (!"CONFIRMED".equals(status) && !"CHECKIN_PENDING_OVERRIDE".equals(status)) {
                    conn.rollback();
                    return false;
                }
                int bufferMin = readRuleInt(conn, "BUFFER_BETWEEN_SHIFTS_MIN", DEFAULT_BUFFER_BETWEEN_SHIFTS_MIN);
                LocalDateTime now = LocalDateTime.now();
                EarlyCheckState early = inspectEarlyCheckState(
                        conn, caregiverId, bookingId, startTs, endTs, now, leadWindowMinutes, bufferMin);
                String trimmedReason = earlyReason != null ? earlyReason.trim() : "";
                if (trimmedReason.length() > 255) {
                    trimmedReason = trimmedReason.substring(0, 255);
                }
                if (early.scheduleOverlap() || (early.early() && trimmedReason.isEmpty())) {
                    conn.rollback();
                    return false;
                }
                String reasonToStore = early.early() ? trimmedReason : null;
                boolean ok = markBookingInProgress(
                        conn, bookingId, checkinMethod, lat, lng, reasonToStore, CHECKIN_ALLOWED_STATUSES, early);
                if (ok && bookingCode != null && !notifyUsers.isEmpty()) {
                    long earlyMin = (early.early() && startTs != null)
                            ? Math.max(1L, Duration.between(now, startTs.toLocalDateTime()).toMinutes())
                            : 0L;
                    insertCheckinNotifications(conn, notifyUsers, bookingId, bookingCode, earlyMin, reasonToStore);
                }
                conn.commit();
                return ok;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean requestRemoteOverride(int bookingId, int caregiverId, Double lat, Double lng) throws SQLException {
        return requestRemoteOverride(bookingId, caregiverId, lat, lng, DEFAULT_LEAD_WINDOW_MINUTES);
    }

    /**
     * Transitions a {@code CONFIRMED} shift to {@code CHECKIN_PENDING_OVERRIDE} so the customer
     * can confirm the caregiver's arrival remotely (including customer-approved early check-ins).
     */
    public boolean requestRemoteOverride(int bookingId, int caregiverId, Double lat, Double lng,
                                         int leadWindowMinutes) throws SQLException {
        String lockCaregiverSql = "SELECT caregiver_id FROM Caregivers WHERE caregiver_id = ? FOR UPDATE";
        String lockBookingSql = "SELECT booking_status, start_time, end_time FROM Bookings "
                + "WHERE booking_id = ? AND caregiver_id = ? FOR UPDATE";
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
                String status = null;
                Timestamp startTs = null;
                Timestamp endTs = null;
                try (PreparedStatement psBook = conn.prepareStatement(lockBookingSql)) {
                    psBook.setInt(1, bookingId);
                    psBook.setInt(2, caregiverId);
                    try (ResultSet rs = psBook.executeQuery()) {
                        if (rs.next()) {
                            status = rs.getString("booking_status");
                            startTs = rs.getTimestamp("start_time");
                            endTs = rs.getTimestamp("end_time");
                        }
                    }
                }
                if (!"CONFIRMED".equals(status)) {
                    conn.rollback();
                    return false;
                }
                int bufferMin = readRuleInt(conn, "BUFFER_BETWEEN_SHIFTS_MIN", DEFAULT_BUFFER_BETWEEN_SHIFTS_MIN);
                EarlyCheckState early = inspectEarlyCheckState(
                        conn, caregiverId, bookingId, startTs, endTs, LocalDateTime.now(), leadWindowMinutes, bufferMin);
                if (early.scheduleOverlap()) {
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

    public boolean approveRemoteCheckinByCustomer(int bookingId, int customerUserId) throws SQLException {
        return approveRemoteCheckinByCustomer(bookingId, customerUserId, DEFAULT_LEAD_WINDOW_MINUTES);
    }

    /**
     * Allows the booking owner/payer or linked elderly recipient to approve a pending remote check-in.
     */
    public boolean approveRemoteCheckinByCustomer(int bookingId, int customerUserId, int leadWindowMinutes) throws SQLException {
        String lockSql = "SELECT b.caregiver_id, b.booking_status, b.start_time, b.end_time "
                + "FROM Bookings b "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE b.booking_id = ? "
                + "  AND (b.creator_user_id = ? OR b.payer_user_id = ? OR r.elderly_user_id = ?) "
                + "FOR UPDATE";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer caregiverId = null;
                String status = null;
                Timestamp startTs = null;
                Timestamp endTs = null;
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
                            startTs = rs.getTimestamp("start_time");
                            endTs = rs.getTimestamp("end_time");
                        }
                    }
                }
                if (caregiverId == null || !"CHECKIN_PENDING_OVERRIDE".equals(status)
                        || hasOtherOngoingShift(conn, caregiverId, bookingId)) {
                    conn.rollback();
                    return false;
                }
                int bufferMin = readRuleInt(conn, "BUFFER_BETWEEN_SHIFTS_MIN", DEFAULT_BUFFER_BETWEEN_SHIFTS_MIN);
                EarlyCheckState early = inspectEarlyCheckState(
                        conn, caregiverId, bookingId, startTs, endTs, LocalDateTime.now(), leadWindowMinutes, bufferMin);
                if (early.scheduleOverlap()) {
                    conn.rollback();
                    return false;
                }
                boolean ok = markBookingInProgress(
                        conn, bookingId, "REMOTE_APPROVE", null, null, null, "'CHECKIN_PENDING_OVERRIDE'", early);
                conn.commit();
                return ok;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public static String ensureEvvOtp(Connection conn, int bookingId) throws SQLException {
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

    public static int readRuleInt(Connection conn, String key, int defaultValue) {
        String sql = "SELECT rule_value FROM SystemRules WHERE rule_key = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int parsed = Integer.parseInt(rs.getString("rule_value").trim());
                    if (parsed > 0) {
                        return parsed;
                    }
                }
            }
        } catch (SQLException | NumberFormatException ignored) {
            // Fall back to default operational rule if row is absent.
        }
        return defaultValue;
    }

    private EarlyCheckState inspectEarlyCheckState(Connection conn, int caregiverId, int bookingId,
                                                   Timestamp startTs, Timestamp endTs, LocalDateTime now,
                                                   int leadWindowMinutes, int bufferMin) throws SQLException {
        if (startTs == null || endTs == null) {
            return new EarlyCheckState(false, false, 0L, false);
        }
        LocalDateTime startLdt = startTs.toLocalDateTime();
        LocalDateTime endLdt = endTs.toLocalDateTime();
        boolean early = now.isBefore(startLdt.minusMinutes(leadWindowMinutes));
        if (!early) {
            return new EarlyCheckState(false, false, 0L, false);
        }
        long durationMin = Math.max(1L, Duration.between(startLdt, endLdt).toMinutes());
        boolean overlap = hasEarlyScheduleOverlap(conn, caregiverId, bookingId, now, now.plusMinutes(durationMin), bufferMin);
        boolean crossDay = startLdt.toLocalDate().isAfter(now.toLocalDate());
        return new EarlyCheckState(true, crossDay, durationMin, overlap);
    }

    private boolean hasEarlyScheduleOverlap(Connection conn, int caregiverId, int bookingId,
                                            LocalDateTime actualStart, LocalDateTime actualEnd,
                                            int bufferMin) throws SQLException {
        String sql = "SELECT 1 FROM Bookings "
                + "WHERE caregiver_id = ? AND booking_id <> ? "
                + "  AND booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', " + ONGOING_UNCHECKED_OUT_STATUSES + ") "
                + "  AND start_time < DATE_ADD(?, INTERVAL ? MINUTE) "
                + "  AND end_time > DATE_SUB(?, INTERVAL ? MINUTE) "
                + "LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            ps.setInt(2, bookingId);
            ps.setTimestamp(3, Timestamp.valueOf(actualEnd));
            ps.setInt(4, bufferMin);
            ps.setTimestamp(5, Timestamp.valueOf(actualStart));
            ps.setInt(6, bufferMin);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean markBookingInProgress(Connection conn, int bookingId, String checkinMethod,
                                          Double lat, Double lng, String earlyReason, String allowedStatuses,
                                          EarlyCheckState earlyState) throws SQLException {
        String rescheduleClause = earlyState.crossDay()
                ? ", start_time = NOW(), end_time = DATE_ADD(NOW(), INTERVAL ? MINUTE) "
                : " ";
        String sql = "UPDATE Bookings "
                + "SET booking_status = 'IN_PROGRESS', "
                + "    checkin_method = ?, "
                + "    checkin_time = NOW(), "
                + "    checkin_lat = COALESCE(?, checkin_lat), "
                + "    checkin_lng = COALESCE(?, checkin_lng), "
                + "    early_checkin_reason = ?"
                + rescheduleClause
                + "WHERE booking_id = ? "
                + "  AND booking_status IN (" + allowedStatuses + ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setString(idx++, checkinMethod);
            setOptionalCoord(ps, idx++, lat);
            setOptionalCoord(ps, idx++, lng);
            if (earlyReason != null && !earlyReason.isBlank()) {
                ps.setString(idx++, earlyReason);
            } else {
                ps.setNull(idx++, Types.VARCHAR);
            }
            if (earlyState.crossDay()) {
                ps.setLong(idx++, earlyState.durationMinutes());
            }
            ps.setInt(idx, bookingId);
            return ps.executeUpdate() > 0;
        }
    }

    private void addOptionalInt(java.util.Set<Integer> target, ResultSet rs, String col) throws SQLException {
        int val = rs.getInt(col);
        if (!rs.wasNull() && val > 0) {
            target.add(val);
        }
    }

    private void insertCheckinNotifications(Connection conn, java.util.Set<Integer> userIds,
                                            int bookingId, String bookingCode, long earlyMinutes,
                                            String earlyReason) throws SQLException {
        String title = earlyMinutes > 0
                ? "Điều dưỡng Check-in sớm đơn #" + bookingCode
                : "Điều dưỡng đã Check-in đơn #" + bookingCode;
        String message = earlyMinutes > 0
                ? "Điều dưỡng đã Check-in sớm " + earlyMinutes + " phút. Lý do: " + earlyReason
                        + ". Nếu chưa thấy điều dưỡng đến, hãy bấm Báo cáo sự cố tại Lịch hẹn."
                : "Điều dưỡng đã Check-in ca #" + bookingCode
                        + ". Nếu chưa thấy điều dưỡng đến nơi, hãy bấm Báo cáo sự cố tại Lịch hẹn.";
        String sql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, 'SHIFT_CHECKED_IN', ?, ?, '/customer/appointments')";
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

    private record EarlyCheckState(boolean early, boolean crossDay, long durationMinutes, boolean scheduleOverlap) {
    }

    public static void setOptionalCoord(PreparedStatement ps, int index, Double value) throws SQLException {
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
        d.setEarlyCheckinReason(rs.getString("early_checkin_reason"));
        d.setContractType(rs.getString("contract_type"));
        return d;
    }
}
