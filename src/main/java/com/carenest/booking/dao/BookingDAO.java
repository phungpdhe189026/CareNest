package com.carenest.booking.dao;

import com.carenest.loyalty.dao.LoyaltyDAO;
import com.carenest.payment.dao.PaymentDAO;
import com.carenest.loyalty.service.LoyaltyService;
import static com.carenest.loyalty.service.LoyaltyService.Source.BOOKING;
import static com.carenest.loyalty.dao.LoyaltyDAO.rows;
import static com.carenest.loyalty.dao.LoyaltyDAO.update;
import com.carenest.common.DbContext;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.CareRecipient;
import com.carenest.common.util.GeoUtil;
import com.carenest.common.util.OtpUtil;
import com.carenest.common.util.ShiftTimeUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data access object for Be-style platform bookings ({@code INSTANT} scan vs {@code SCHEDULED} marketplace),
 * caregiver matching with active-shift isolation and Haversine proximity, and external-refund cancellations.
 */
public class BookingDAO {

    public static final String MODE_INSTANT = "INSTANT";
    public static final String MODE_SCHEDULED = "SCHEDULED";

    public static final int DEFAULT_SEARCH_TIMEOUT_MIN = 15;
    public static final int DEFAULT_SEARCH_RADIUS_KM = 15;
    public static final int DEFAULT_BUFFER_BETWEEN_SHIFTS_MIN = 0;

    private static final String ONGOING_UNCHECKED_OUT_STATUSES =
            "'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT'";
    private static final String CANCELLABLE_BOOKING_STATUSES =
            "'PENDING_PAYMENT', 'SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT', 'CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM'";

    /**
     * Great-circle Haversine distance in kilometers.
     */
    public static double computeHaversineKm(double lat1, double lng1, double lat2, double lng2) {
        return GeoUtil.distanceKm(lat1, lng1, lat2, lng2);
    }

    public CareRecipient getRecipientByElderlyUser(int elderlyUserId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE elderly_user_id = ? LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, elderlyUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRecipient(rs);
                }
            }
        }
        return null;
    }

    public List<CareRecipient> getRecipientsByGuardian(int guardianUserId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE guardian_user_id = ? ORDER BY full_name";
        List<CareRecipient> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, guardianUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRecipient(rs));
                }
            }
        }
        return list;
    }

    public CareRecipient getRecipientById(int recipientId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE recipient_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRecipient(rs);
                }
            }
        }
        return null;
    }

    public CareRecipient createDefaultRecipientForElderly(int elderlyUserId, String fullName, String phone, String address)
            throws SQLException {
        String cleanAddress = (address != null && !address.isBlank()) ? address.trim() : "TP. Hà Nội";
        boolean isHanoi = cleanAddress.toLowerCase().contains("hà nội")
                || cleanAddress.toLowerCase().contains("ha noi");
        double defaultLat = isHanoi ? 21.0285110 : 10.7626220;
        double defaultLng = isHanoi ? 105.8544440 : 106.6601720;

        String sql = "INSERT INTO CareRecipients (elderly_user_id, full_name, home_phone, address, lat, lng) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, elderlyUserId);
            ps.setString(2, fullName);
            ps.setString(3, phone);
            ps.setString(4, cleanAddress);
            ps.setDouble(5, defaultLat);
            ps.setDouble(6, defaultLng);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return getRecipientById(keys.getInt(1));
                }
            }
        }
        return null;
    }

    private int insertBooking(Connection conn, Booking b) throws SQLException {
        String mode = MODE_INSTANT.equalsIgnoreCase(b.getBookingMode()) ? MODE_INSTANT : MODE_SCHEDULED;
        String sql = "INSERT INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, "
                + "service_id, caregiver_id, start_time, end_time, search_expires_at, pickup_address, pickup_lat, pickup_lng, "
                + "total_amount, payment_method, payment_status, booking_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, 'UNPAID', 'PENDING_PAYMENT')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, b.getBookingCode());
            ps.setString(2, mode);
            ps.setInt(3, b.getCreatorUserId());
            ps.setInt(4, b.getPayerUserId());
            ps.setInt(5, b.getRecipientId());
            ps.setInt(6, b.getServiceId());
            ps.setTimestamp(7, Timestamp.valueOf(b.getStartTime()));
            ps.setTimestamp(8, Timestamp.valueOf(b.getEndTime()));
            if (b.getSearchExpiresAt() != null) {
                ps.setTimestamp(9, Timestamp.valueOf(b.getSearchExpiresAt()));
            } else {
                ps.setNull(9, java.sql.Types.TIMESTAMP);
            }
            ps.setString(10, b.getPickupAddress());
            ps.setDouble(11, b.getPickupLat());
            ps.setDouble(12, b.getPickupLng());
            ps.setBigDecimal(13, b.getTotalAmount());
            ps.setString(14, b.getPaymentMethod());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Missing generated booking ID");
    }

    public int createBooking(Booking b, LoyaltyService.Choice choice) throws SQLException {
        try (var conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Acquire the payer lock before the foreign key takes a shared lock on Users.
                if (choice.points() > 0) LoyaltyDAO.balance(conn, b.getPayerUserId(), true);
                int id = insertBooking(conn, b);
                var net = LoyaltyService.checkout(conn, BOOKING, id, choice, true);
                b.setTotalAmount(net);
                if (net.signum() == 0 || "PAY_LATER".equals(b.getPaymentMethod())) {
                    activate(conn, b, id, net.signum() == 0);
                }
                conn.commit();
                return id;
            } catch (SQLException | RuntimeException ex) { conn.rollback(); throw ex; }
        }
    }

    public Booking applyPoints(int id, LoyaltyService.Choice choice, boolean later) throws SQLException {
        try (var conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Booking b = getBookingForUpdate(conn, id);
                if (b == null || !b.isCreatorOrPayer(choice.customer())
                        || (later && !"PENDING_PAYMENT".equals(b.getBookingStatus()))) throw LoyaltyService.invalid();
                var net = LoyaltyService.checkout(conn, BOOKING, id, choice, false);
                if ("PENDING_PAYMENT".equals(b.getBookingStatus()) && (later || net.signum() == 0)) {
                    activate(conn, b, id, net.signum() == 0);
                }
                conn.commit();
            } catch (SQLException | RuntimeException ex) { conn.rollback(); throw ex; }
        }
        return getBookingById(id);
    }

    private void activate(Connection conn, Booking b, int bookingId, boolean paidNow) throws SQLException {
        int timeoutMin = getRuleInt(conn, "INSTANT_SEARCH_TIMEOUT_MIN", DEFAULT_SEARCH_TIMEOUT_MIN);
        boolean isInstant = MODE_INSTANT.equalsIgnoreCase(b.getBookingMode())
                || !b.getStartTime().isAfter(LocalDateTime.now());

        String nextStatus = isInstant ? "SEARCHING_CAREGIVER" : "WAIT_CAREGIVER_ACCEPT";
        String updateSql = "UPDATE Bookings SET "
                + "payment_deadline_at = NULL, payment_method = ?, "
                + "payment_status = ?, "
                + "booking_status = ?, "
                + "search_expires_at = ? "
                + "WHERE booking_id = ? AND booking_status = 'PENDING_PAYMENT' "
                + "AND (payment_deadline_at IS NULL OR payment_deadline_at > NOW())";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setString(1, paidNow ? "PAY_NOW" : "PAY_LATER");
            ps.setString(2, paidNow ? "PAID" : "UNPAID");
            ps.setString(3, nextStatus);
            if (isInstant) {
                ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now().plusMinutes(timeoutMin)));
            } else {
                ps.setNull(4, java.sql.Types.TIMESTAMP);
            }
            ps.setInt(5, bookingId);
            if (ps.executeUpdate() != 1) throw LoyaltyService.invalid();
        }

        if (isInstant) {
            tryAssignBestOnlineCaregiver(conn, bookingId);
        }
    }

    /**
     * Activates a booking on Pay Later choice or after gateway payment succeeds.
     * INSTANT bookings enter {@code SEARCHING_CAREGIVER} and scan online free caregivers immediately;
     * SCHEDULED bookings enter {@code WAIT_CAREGIVER_ACCEPT} for caregivers to accept proactively.
     */
    public Booking activateBookingAfterPaymentChoice(int bookingId, boolean paidNow) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Booking b = getBookingForUpdate(conn, bookingId);
                if (b == null || !"PENDING_PAYMENT".equals(b.getBookingStatus())
                        || !"UNPAID".equals(b.getPaymentStatus())
                        || (paidNow && !PaymentDAO.canChangePayment(conn, bookingId))) {
                    throw LoyaltyService.invalid();
                }
                if (!paidNow) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE Payments SET status = 'FAILED' WHERE booking_id = ? AND status = 'PENDING'")) {
                        ps.setInt(1, bookingId);
                        ps.executeUpdate();
                    }
                }
                activate(conn, b, bookingId, paidNow);
                conn.commit();
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return getBookingById(bookingId);
    }

    /**
     * Triggers an immediate instant scan on an existing {@code SEARCHING_CAREGIVER} booking.
     *
     * @return assigned caregiver info map, or {@code null} if none online/free within radius right now
     */
    public Map<String, Object> scanAndAssignInstantBooking(int bookingId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Map<String, Object> matched = tryAssignBestOnlineCaregiver(conn, bookingId);
                conn.commit();
                return matched;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Excludes current caregiver and either immediately re-scans (for INSTANT or due bookings)
     * or returns the SCHEDULED booking to {@code WAIT_CAREGIVER_ACCEPT} marketplace.
     */
    public Map<String, Object> releaseCaregiverAndReopen(int bookingId, int oldCaregiverId, String reason)
            throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Booking b = getBookingForUpdate(conn, bookingId);
                if (b == null || b.getCaregiverId() == null || b.getCaregiverId() != oldCaregiverId) {
                    conn.rollback();
                    return null;
                }
                if (!"CONFIRMED".equals(b.getBookingStatus()) && !"WAIT_REPLACEMENT_CONFIRM".equals(b.getBookingStatus())) {
                    conn.rollback();
                    return null;
                }

                String exSql = "INSERT IGNORE INTO BookingExcludedCaregivers (booking_id, caregiver_id, cancel_reason) "
                        + "VALUES (?, ?, ?)";
                try (PreparedStatement psEx = conn.prepareStatement(exSql)) {
                    psEx.setInt(1, bookingId);
                    psEx.setInt(2, oldCaregiverId);
                    psEx.setString(3, (reason != null && !reason.isBlank()) ? reason.trim() : "RELEASED");
                    psEx.executeUpdate();
                }

                boolean scanNow = MODE_INSTANT.equalsIgnoreCase(b.getBookingMode())
                        || !b.getStartTime().isAfter(LocalDateTime.now());
                int timeoutMin = getRuleInt(conn, "INSTANT_SEARCH_TIMEOUT_MIN", DEFAULT_SEARCH_TIMEOUT_MIN);
                String targetStatus = scanNow ? "SEARCHING_CAREGIVER" : "WAIT_CAREGIVER_ACCEPT";

                String resetSql = "UPDATE Bookings SET caregiver_id = NULL, accepted_at = NULL, "
                        + "evv_otp = NULL, checkin_method = NULL, checkin_time = NULL, checkin_lat = NULL, checkin_lng = NULL, "
                        + "booking_status = ?, search_expires_at = ? WHERE booking_id = ?";
                try (PreparedStatement psUp = conn.prepareStatement(resetSql)) {
                    psUp.setString(1, targetStatus);
                    if (scanNow) {
                        psUp.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now().plusMinutes(timeoutMin)));
                    } else {
                        psUp.setNull(2, java.sql.Types.TIMESTAMP);
                    }
                    psUp.setInt(3, bookingId);
                    psUp.executeUpdate();
                }

                Map<String, Object> replacement = null;
                if (scanNow) {
                    replacement = tryAssignBestOnlineCaregiver(conn, bookingId);
                }
                conn.commit();
                return replacement;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Cancels a booking owned by {@code userId}.
     * No in-app wallet is used: previously {@code PAID} bookings are marked {@code REFUND_REQUIRED}
     * for external refund processing.
     */
    public boolean cancelBooking(int bookingId, int userId, String reason) throws SQLException {
        String sql = "UPDATE Bookings "
                + "SET booking_status = 'CANCELLED', "
                + "    payment_status = IF(payment_status='PAID' AND total_amount>0,'REFUND_REQUIRED','UNPAID'), "
                + "    cancel_reason = ?, "
                + "    cancelled_at = NOW() "
                + "WHERE booking_id = ? "
                + "  AND (creator_user_id = ? OR payer_user_id = ?) "
                + "  AND booking_status IN (" + CANCELLABLE_BOOKING_STATUSES + ")";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reason);
            ps.setInt(2, bookingId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);
            conn.setAutoCommit(false);
            try {
                boolean cancelled = ps.executeUpdate() > 0;
                if (cancelled) LoyaltyService.settle(conn, BOOKING, bookingId);
                conn.commit();
                return cancelled;
            } catch (SQLException | RuntimeException ex) { conn.rollback(); throw ex; }
        }
    }

    /**
     * Backward-compatible confirmation of Pay Later for {@code PENDING_PAYMENT} bookings.
     */
    public boolean confirmPayLater(int bookingId) throws SQLException {
        Booking updated = activateBookingAfterPaymentChoice(bookingId, false);
        return updated != null && !"PENDING_PAYMENT".equals(updated.getBookingStatus());
    }

    /**
     * Background scheduler tick executed periodically by {@code PlatformSchedulerListener}:
     * 1) Promote due {@code SCHEDULED} jobs with no caregiver at start time into {@code SEARCHING_CAREGIVER}.
     * 2) Scan online free caregivers for active {@code SEARCHING_CAREGIVER} jobs.
     * 3) Expire timed-out searches and flag paid orders with {@code REFUND_REQUIRED}.
     */
    public void processPlatformDispatchTick() throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            int timeoutMin = getRuleInt(conn, "INSTANT_SEARCH_TIMEOUT_MIN", DEFAULT_SEARCH_TIMEOUT_MIN);

            // Step 1: Scheduled jobs that reached start_time without an assigned caregiver become Instant scans
            String promoteSql = "UPDATE Bookings "
                    + "SET booking_status = 'SEARCHING_CAREGIVER', "
                    + "    search_expires_at = COALESCE(search_expires_at, DATE_ADD(NOW(), INTERVAL ? MINUTE)) "
                    + "WHERE booking_status = 'WAIT_CAREGIVER_ACCEPT' "
                    + "  AND caregiver_id IS NULL "
                    + "  AND start_time <= NOW()";
            try (PreparedStatement ps = conn.prepareStatement(promoteSql)) {
                ps.setInt(1, timeoutMin);
                ps.executeUpdate();
            }

            // Step 1b: Revoke CONFIRMED scheduled jobs at start_time if assigned caregiver has not checked out previous shift
            String revokeSql = "UPDATE Bookings b "
                    + "JOIN ( "
                    + "    SELECT DISTINCT b1.booking_id "
                    + "    FROM Bookings b1 "
                    + "    WHERE b1.booking_status = 'CONFIRMED' "
                    + "      AND b1.caregiver_id IS NOT NULL "
                    + "      AND b1.start_time <= NOW() "
                    + "      AND EXISTS ( "
                    + "          SELECT 1 FROM Bookings bAct "
                    + "          WHERE bAct.caregiver_id = b1.caregiver_id "
                    + "            AND bAct.booking_id <> b1.booking_id "
                    + "            AND bAct.booking_status IN (" + ONGOING_UNCHECKED_OUT_STATUSES + ") "
                    + "      ) "
                    + ") target ON b.booking_id = target.booking_id "
                    + "SET b.caregiver_id = NULL, "
                    + "    b.accepted_at = NULL, "
                    + "    b.evv_otp = NULL, "
                    + "    b.booking_status = 'SEARCHING_CAREGIVER', "
                    + "    b.search_expires_at = DATE_ADD(NOW(), INTERVAL ? MINUTE)";
            try (PreparedStatement ps = conn.prepareStatement(revokeSql)) {
                ps.setInt(1, timeoutMin);
                ps.executeUpdate();
            }

            // Step 2: Retry matching open instant scans
            List<Integer> openScanIds = new ArrayList<>();
            String listSql = "SELECT booking_id FROM Bookings "
                    + "WHERE booking_status = 'SEARCHING_CAREGIVER' "
                    + "  AND caregiver_id IS NULL "
                    + "  AND (search_expires_at IS NULL OR search_expires_at > NOW()) "
                    + "ORDER BY created_at ASC";
            try (PreparedStatement ps = conn.prepareStatement(listSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    openScanIds.add(rs.getInt("booking_id"));
                }
            }
            for (int id : openScanIds) {
                scanAndAssignInstantBooking(id);
            }

            String searchDue = "booking_status='SEARCHING_CAREGIVER' AND caregiver_id IS NULL AND search_expires_at<=NOW()";
            String paymentDue = "booking_status='PENDING_PAYMENT' AND payment_status='UNPAID' AND payment_deadline_at<=NOW()";
            expire(conn, searchDue, "NO_CAREGIVER_FOUND_TIMEOUT");
            expire(conn, paymentDue, "PAYMENT_TIMEOUT");
        }
    }

    private void expire(Connection c, String condition, String reason) throws SQLException {
        for (var row : rows(c, "SELECT booking_id, booking_code, creator_user_id, payer_user_id, total_amount, payment_status "
                + "FROM Bookings WHERE " + condition + " LIMIT 100")) {
            int id = ((Number) row.get("booking_id")).intValue();
            c.setAutoCommit(false);
            try {
                int changed = update(c, "UPDATE Bookings SET booking_status='CANCELLED', cancelled_at=NOW(), "
                        + "cancel_reason=?, payment_status=IF(payment_status='PAID' AND total_amount>0,'REFUND_REQUIRED','UNPAID') "
                        + "WHERE booking_id=? AND " + condition, reason, id);
                if (changed == 1) {
                    LoyaltyService.settle(c, BOOKING, id);
                    if ("NO_CAREGIVER_FOUND_TIMEOUT".equals(reason) || "PAYMENT_TIMEOUT".equals(reason)) {
                        insertAutoCancelNotifications(c, id, row, reason);
                    }
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) { c.rollback(); throw ex; }
            finally { c.setAutoCommit(true); }
        }
    }

    private void insertAutoCancelNotifications(Connection c, int bookingId, Map<String, Object> row, String reason)
            throws SQLException {
        java.util.Set<Integer> userIds = new java.util.LinkedHashSet<>();
        if (row.get("creator_user_id") instanceof Number n1) {
            userIds.add(n1.intValue());
        }
        if (row.get("payer_user_id") instanceof Number n2) {
            userIds.add(n2.intValue());
        }
        if (userIds.isEmpty()) {
            return;
        }
        String code = String.valueOf(row.get("booking_code"));
        boolean refundNeeded = "PAID".equals(row.get("payment_status"))
                && row.get("total_amount") instanceof java.math.BigDecimal amt
                && amt.signum() > 0;
        String title = "NO_CAREGIVER_FOUND_TIMEOUT".equals(reason)
                ? "Không tìm thấy điều dưỡng cho đơn #" + code
                : "Đơn #" + code + " đã tự động hủy";
        String msg = "Đơn #" + code + " đã bị hủy: " + ShiftTimeUtil.formatCancelReason(reason) + "."
                + (refundNeeded ? " Nhân viên CSKH sẽ hỗ trợ hoàn tiền ngoài hệ thống cho bạn." : "");
        String sql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, 'BOOKING_CANCELLED', ?, ?, '/customer/appointments')";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int uid : userIds) {
                ps.setInt(1, uid);
                ps.setInt(2, bookingId);
                ps.setString(3, title.length() <= 150 ? title : title.substring(0, 150));
                ps.setString(4, msg.length() <= 500 ? msg : msg.substring(0, 500));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public int getInstantSearchTimeoutMinutes() {
        try (Connection conn = DbContext.getConnection()) {
            return getRuleInt(conn, "INSTANT_SEARCH_TIMEOUT_MIN", DEFAULT_SEARCH_TIMEOUT_MIN);
        } catch (SQLException ignored) {
            return DEFAULT_SEARCH_TIMEOUT_MIN;
        }
    }

    public Map<String, Object> getCaregiverInfoById(int caregiverId) throws SQLException {
        String sql = "SELECT u.user_id, u.full_name, u.phone, u.email, c.bio, c.experience_years, "
                + "c.license_number, c.rating_avg, c.total_reviews, c.is_online, c.base_address "
                + "FROM Caregivers c "
                + "JOIN Users u ON c.caregiver_id = u.user_id "
                + "WHERE c.caregiver_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> cg = mapCaregiverRow(rs);
                    cg.put("online", rs.getBoolean("is_online"));
                    cg.put("baseAddress", rs.getString("base_address"));
                    return cg;
                }
            }
        }
        return null;
    }

    public Booking getBookingById(int bookingId) throws SQLException {
        String sql = "SELECT * FROM Bookings WHERE booking_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapBooking(rs);
                }
            }
        }
        return null;
    }

    public List<Map<String, Object>> getBookingsByUser(int userId) throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.booking_mode, b.booking_status, b.payment_method, b.payment_status, "
                + "(b.payment_deadline_at IS NULL OR b.payment_deadline_at > NOW()) AS within_deadline, "
                + "b.start_time, b.end_time, b.search_expires_at, b.pickup_address, b.total_amount, b.cancel_reason, b.payer_user_id, b.creator_user_id, "
                + "b.evv_otp, b.checkin_method, b.checkin_time, b.early_checkin_reason, b.checkout_time, "
                + "CASE WHEN b.booking_status = 'COMPLETED' AND COALESCE(b.checkout_time, b.end_time) < DATE_SUB(NOW(), INTERVAL 24 HOUR) THEN 0 ELSE 1 END AS can_report_incident, "
                + "(SELECT st.status FROM SupportTickets st WHERE st.booking_id = b.booking_id AND st.ticket_type IN ('EVV_MISMATCH','SHIFT_INCIDENT') ORDER BY st.ticket_id DESC LIMIT 1) AS incident_status, "
                + "(SELECT st.description FROM SupportTickets st WHERE st.booking_id = b.booking_id AND st.ticket_type IN ('EVV_MISMATCH','SHIFT_INCIDENT') ORDER BY st.ticket_id DESC LIMIT 1) AS incident_desc, "
                + "(SELECT st.staff_reply FROM SupportTickets st WHERE st.booking_id = b.booking_id AND st.ticket_type IN ('EVV_MISMATCH','SHIFT_INCIDENT') ORDER BY st.ticket_id DESC LIMIT 1) AS incident_reply, "
                + "s.service_name, b.caregiver_id, u.full_name AS caregiver_name, u.phone AS caregiver_phone, "
                + "c.rating_avg AS caregiver_rating, c.gender AS caregiver_gender, c.age AS caregiver_age, "
                + "c.experience_years AS caregiver_exp, c.license_number AS caregiver_license, c.base_address AS caregiver_address "
                + "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "LEFT JOIN Caregivers c ON b.caregiver_id = c.caregiver_id "
                + "LEFT JOIN Users u ON c.caregiver_id = u.user_id "
                + "WHERE b.creator_user_id = ? OR b.payer_user_id = ? OR r.elderly_user_id = ? "
                + "ORDER BY b.created_at DESC";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("bookingId", rs.getInt("booking_id"));
                    row.put("bookingCode", rs.getString("booking_code"));
                    row.put("bookingMode", rs.getString("booking_mode"));
                    row.put("canPay", rs.getBoolean("within_deadline")
                            && (rs.getInt("payer_user_id") == userId || rs.getInt("creator_user_id") == userId));
                    row.put("bookingStatus", rs.getString("booking_status"));
                    row.put("paymentMethod", rs.getString("payment_method"));
                    row.put("paymentStatus", rs.getString("payment_status"));
                    Timestamp startTs = rs.getTimestamp("start_time");
                    Timestamp endTs = rs.getTimestamp("end_time");
                    LocalDateTime startLdt = startTs.toLocalDateTime();
                    row.put("startTime", startLdt.toString().replace('T', ' '));
                    row.put("endTime", endTs.toLocalDateTime().toString().replace('T', ' '));
                    row.put("startTimeTs", startTs);
                    row.put("endTimeTs", endTs);
                    Timestamp exp = rs.getTimestamp("search_expires_at");
                    row.put("searchExpiresAt", exp != null ? exp.toLocalDateTime().toString().replace('T', ' ') : null);
                    row.put("pickupAddress", rs.getString("pickup_address"));
                    row.put("totalAmount", rs.getBigDecimal("total_amount"));
                    row.put("cancelReason", com.carenest.common.util.ShiftTimeUtil.formatCancelReason(rs.getString("cancel_reason")));
                    row.put("evvOtp", rs.getString("evv_otp"));
                    String checkinMethod = rs.getString("checkin_method");
                    Timestamp ci = rs.getTimestamp("checkin_time");
                    Timestamp co = rs.getTimestamp("checkout_time");
                    row.put("checkinMethod", checkinMethod);
                    row.put("checkinMethodDisplay", ShiftTimeUtil.formatCheckinMethod(checkinMethod));
                    row.put("earlyCheckinReason", rs.getString("early_checkin_reason"));
                    row.put("incidentStatus", rs.getString("incident_status"));
                    row.put("canReportIncident", rs.getInt("can_report_incident") == 1);
                    row.put("incidentDesc", rs.getString("incident_desc"));
                    row.put("incidentReply", rs.getString("incident_reply"));
                    row.put("checkinTime", ci != null ? ci.toLocalDateTime().toString().replace('T', ' ') : null);
                    row.put("checkoutTime", co != null ? co.toLocalDateTime().toString().replace('T', ' ') : null);
                    row.put("checkinTimeTs", ci);
                    row.put("checkoutTimeTs", co);
                    row.put("actualDurationDisplay", ShiftTimeUtil.formatDuration(ci, co));

                    LocalDateTime now = LocalDateTime.now();
                    boolean earlyReq = "CHECKIN_PENDING_OVERRIDE".equals(rs.getString("booking_status"))
                            && now.isBefore(startLdt.minusMinutes(ShiftTimeUtil.DEFAULT_EARLY_LEAD_MINUTES));
                    long earlyMin = earlyReq ? Math.max(1L, Duration.between(now, startLdt).toMinutes()) : 0L;
                    boolean crossDayEarly = earlyReq && startLdt.toLocalDate().isAfter(now.toLocalDate());
                    long earlyCheckedInMin = ShiftTimeUtil.computeEarlyMinutes(
                            startTs, ci, ShiftTimeUtil.DEFAULT_EARLY_LEAD_MINUTES);
                    row.put("earlyCheckinRequest", earlyReq);
                    row.put("earlyMinutes", earlyMin);
                    row.put("crossDayEarlyRequest", crossDayEarly);
                    row.put("earlyCheckedInMinutes", earlyCheckedInMin);
                    row.put("serviceName", rs.getString("service_name"));
                    row.put("caregiverId", rs.getObject("caregiver_id"));
                    row.put("caregiverName", rs.getString("caregiver_name"));
                    row.put("caregiverPhone", rs.getString("caregiver_phone"));
                    row.put("caregiverRating", rs.getDouble("caregiver_rating"));
                    row.put("caregiverGender", rs.getString("caregiver_gender"));
                    row.put("caregiverAge", rs.getObject("caregiver_age"));
                    row.put("caregiverExp", rs.getObject("caregiver_exp"));
                    row.put("caregiverLicense", rs.getString("caregiver_license"));
                    row.put("caregiverAddress", rs.getString("caregiver_address"));
                    list.add(row);
                }
            }
        }
        return list;
    }

    /**
     * Finds the closest online and free Caregiver within {@code CAREGIVER_SEARCH_RADIUS_KM}
     * and atomically claims the booking if still unassigned in {@code SEARCHING_CAREGIVER}.
     */
    private Map<String, Object> tryAssignBestOnlineCaregiver(Connection conn, int bookingId) throws SQLException {
        Booking b = getBookingForUpdate(conn, bookingId);
        if (b == null || b.getCaregiverId() != null || !"SEARCHING_CAREGIVER".equals(b.getBookingStatus())) {
            return null;
        }
        if (b.getSearchExpiresAt() != null && !b.getSearchExpiresAt().isAfter(LocalDateTime.now())) {
            return null;
        }

        int bufferMin = 0;
        int radiusKm = getRuleInt(conn, "CAREGIVER_SEARCH_RADIUS_KM", DEFAULT_SEARCH_RADIUS_KM);

        String candidateSql = "SELECT u.user_id, u.full_name, u.phone, u.email, c.bio, c.experience_years, "
                + "c.license_number, c.rating_avg, c.total_reviews, "
                + "COALESCE(c.current_lat, c.base_lat) AS eff_lat, "
                + "COALESCE(c.current_lng, c.base_lng) AS eff_lng "
                + "FROM Caregivers c "
                + "JOIN Users u ON c.caregiver_id = u.user_id "
                + "JOIN CaregiverServices cs ON c.caregiver_id = cs.caregiver_id "
                + "WHERE cs.service_id = ? "
                + "  AND c.is_available = 1 "
                + "  AND c.is_online = 1 "
                + "  AND (c.suspended_until IS NULL OR c.suspended_until <= NOW()) "
                + "  AND u.status = 'ACTIVE' "
                + "  AND u.is_blocked = 0 "
                + "  AND NOT EXISTS ( "
                + "      SELECT 1 FROM Bookings bAct "
                + "      WHERE bAct.caregiver_id = c.caregiver_id "
                + "        AND bAct.booking_status IN (" + ONGOING_UNCHECKED_OUT_STATUSES + ") "
                + "  ) "
                + "  AND NOT EXISTS ( "
                + "      SELECT 1 FROM Bookings bConf "
                + "      WHERE bConf.caregiver_id = c.caregiver_id "
                + "        AND bConf.booking_id <> ? "
                + "        AND bConf.booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM') "
                + "        AND bConf.start_time < DATE_ADD(?, INTERVAL ? MINUTE) "
                + "        AND bConf.end_time > DATE_SUB(?, INTERVAL ? MINUTE) "
                + "  ) "
                + "  AND c.caregiver_id NOT IN ( "
                + "      SELECT caregiver_id FROM BookingExcludedCaregivers WHERE booking_id = ? "
                + "  )";

        List<Map<String, Object>> candidates = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(candidateSql)) {
            ps.setInt(1, b.getServiceId());
            ps.setInt(2, bookingId);
            ps.setTimestamp(3, Timestamp.valueOf(b.getEndTime()));
            ps.setInt(4, bufferMin);
            ps.setTimestamp(5, Timestamp.valueOf(b.getStartTime()));
            ps.setInt(6, bufferMin);
            ps.setInt(7, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double cgLat = rs.getDouble("eff_lat");
                    double cgLng = rs.getDouble("eff_lng");
                    double distKm = computeHaversineKm(b.getPickupLat(), b.getPickupLng(), cgLat, cgLng);
                    if (distKm <= radiusKm) {
                        Map<String, Object> cg = mapCaregiverRow(rs);
                        cg.put("distanceKm", Math.round(distKm * 100.0) / 100.0);
                        candidates.add(cg);
                    }
                }
            }
        }

        if (candidates.isEmpty()) {
            return null;
        }

        candidates.sort(Comparator
                .comparingDouble((Map<String, Object> m) -> (Double) m.get("distanceKm"))
                .thenComparing((Map<String, Object> m) -> ((java.math.BigDecimal) m.get("ratingAvg")).doubleValue(),
                        Comparator.reverseOrder())
                .thenComparingInt(m -> -((Integer) m.get("experienceYears"))));

        Map<String, Object> best = candidates.get(0);
        int caregiverId = (Integer) best.get("caregiverId");

        String evvOtp = OtpUtil.generateSixDigitOtp();
        String assignSql = "UPDATE Bookings "
                + "SET caregiver_id = ?, booking_status = 'CONFIRMED', accepted_at = NOW(), "
                + "    evv_otp = COALESCE(evv_otp, ?) "
                + "WHERE booking_id = ? AND caregiver_id IS NULL AND booking_status = 'SEARCHING_CAREGIVER'";
        try (PreparedStatement psAssign = conn.prepareStatement(assignSql)) {
            psAssign.setInt(1, caregiverId);
            psAssign.setString(2, evvOtp);
            psAssign.setInt(3, bookingId);
            if (psAssign.executeUpdate() > 0) {
                return best;
            }
        }
        return null;
    }

    private Booking getBookingForUpdate(Connection conn, int bookingId) throws SQLException {
        String sql = "SELECT * FROM Bookings WHERE booking_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapBooking(rs);
                }
            }
        }
        return null;
    }

    private int getRuleInt(Connection conn, String key, int defaultValue) {
        String sql = "SELECT rule_value FROM SystemRules WHERE rule_key = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Integer.parseInt(rs.getString("rule_value").trim());
                }
            }
        } catch (SQLException | NumberFormatException ignored) {
            // Fall back to default operational rule if DB row is missing or non-numeric.
        }
        return defaultValue;
    }

    private Map<String, Object> mapCaregiverRow(ResultSet rs) throws SQLException {
        Map<String, Object> cg = new HashMap<>();
        cg.put("caregiverId", rs.getInt("user_id"));
        cg.put("fullName", rs.getString("full_name"));
        cg.put("phone", rs.getString("phone"));
        cg.put("email", rs.getString("email"));
        cg.put("bio", rs.getString("bio"));
        cg.put("experienceYears", rs.getInt("experience_years"));
        cg.put("licenseNumber", rs.getString("license_number"));
        cg.put("ratingAvg", rs.getBigDecimal("rating_avg"));
        cg.put("totalReviews", rs.getInt("total_reviews"));
        return cg;
    }

    private CareRecipient mapRecipient(ResultSet rs) throws SQLException {
        CareRecipient r = new CareRecipient();
        r.setRecipientId(rs.getInt("recipient_id"));
        int elderlyId = rs.getInt("elderly_user_id");
        r.setElderlyUserId(rs.wasNull() ? null : elderlyId);
        int guardianId = rs.getInt("guardian_user_id");
        r.setGuardianUserId(rs.wasNull() ? null : guardianId);
        r.setFullName(rs.getString("full_name"));
        r.setAddress(rs.getString("address"));
        r.setLat(rs.getDouble("lat"));
        r.setLng(rs.getDouble("lng"));
        r.setHomePhone(rs.getString("home_phone"));
        return r;
    }

    private Booking mapBooking(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setBookingId(rs.getInt("booking_id"));
        b.setBookingCode(rs.getString("booking_code"));
        b.setBookingMode(rs.getString("booking_mode"));
        b.setCreatorUserId(rs.getInt("creator_user_id"));
        b.setPayerUserId(rs.getInt("payer_user_id"));
        b.setRecipientId(rs.getInt("recipient_id"));
        b.setServiceId(rs.getInt("service_id"));
        int cgId = rs.getInt("caregiver_id");
        b.setCaregiverId(rs.wasNull() ? null : cgId);
        b.setStartTime(rs.getTimestamp("start_time").toLocalDateTime());
        b.setEndTime(rs.getTimestamp("end_time").toLocalDateTime());
        Timestamp expTs = rs.getTimestamp("search_expires_at");
        b.setSearchExpiresAt(expTs != null ? expTs.toLocalDateTime() : null);
        Timestamp accTs = rs.getTimestamp("accepted_at");
        b.setAcceptedAt(accTs != null ? accTs.toLocalDateTime() : null);
        b.setPickupAddress(rs.getString("pickup_address"));
        b.setPickupLat(rs.getDouble("pickup_lat"));
        b.setPickupLng(rs.getDouble("pickup_lng"));
        b.setTotalAmount(rs.getBigDecimal("total_amount"));
        b.setGatewayPaid(rs.getBigDecimal("gateway_paid"));
        b.setCaregiverPayout(rs.getBigDecimal("caregiver_payout"));
        b.setPaymentDeadlineAt(rs.getObject("payment_deadline_at", LocalDateTime.class));
        b.setPaymentMethod(rs.getString("payment_method"));
        b.setPaymentStatus(rs.getString("payment_status"));
        b.setBookingStatus(rs.getString("booking_status"));
        Timestamp ciTs = rs.getTimestamp("checkin_time");
        b.setCheckinTime(ciTs != null ? ciTs.toLocalDateTime() : null);
        Timestamp coTs = rs.getTimestamp("checkout_time");
        b.setCheckoutTime(coTs != null ? coTs.toLocalDateTime() : null);
        b.setCancelReason(rs.getString("cancel_reason"));
        return b;
    }

    public List<Map<String, Object>> getCancelledPaidBookings() throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.start_time, b.end_time, "
                + "b.total_amount, b.gateway_paid, "
                + "b.payment_method, b.payment_status, b.cancel_reason, b.cancelled_at, "
                + "s.service_name, u.full_name AS customer_name, u.phone AS customer_phone "
                + "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN Users u ON b.creator_user_id = u.user_id "
                + "WHERE b.booking_status = 'CANCELLED' "
                + "AND b.payment_status IN ('PAID', 'REFUND_REQUIRED', 'REFUNDED_EXTERNAL') "
                + "ORDER BY b.cancelled_at DESC, b.booking_id DESC";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("bookingId", rs.getInt("booking_id"));
                row.put("bookingCode", rs.getString("booking_code"));
                row.put("startTime", rs.getTimestamp("start_time"));
                row.put("endTime", rs.getTimestamp("end_time"));
                row.put("totalAmount", rs.getBigDecimal("total_amount"));
                row.put("gatewayPaid", rs.getBigDecimal("gateway_paid"));
                row.put("paymentMethod", rs.getString("payment_method"));
                row.put("paymentStatus", rs.getString("payment_status"));
                String cancelReason = rs.getString("cancel_reason");
                row.put("cancelReason", cancelReason);
                row.put("cancelReasonDisplay", ShiftTimeUtil.formatCancelReason(cancelReason));
                row.put("cancelledAt", rs.getTimestamp("cancelled_at"));
                row.put("serviceName", rs.getString("service_name"));
                row.put("customerName", rs.getString("customer_name"));
                row.put("customerPhone", rs.getString("customer_phone"));
                list.add(row);
            }
        }
        return list;
    }

    public boolean markIncidentResolved(int bookingId) throws SQLException {
        String sql = "UPDATE Bookings SET payment_status = 'REFUNDED_EXTERNAL' "
                + "WHERE booking_id = ? AND booking_status = 'CANCELLED' "
                + "AND payment_status IN ('PAID', 'REFUND_REQUIRED')";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            return ps.executeUpdate() > 0;
        }
    }
}
