package com.carenest.shift.dao;

import com.carenest.loyalty.service.LoyaltyService;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.DbContext;
import com.carenest.common.entity.Caregiver;
import com.carenest.common.entity.PostShiftReport;
import com.carenest.common.entity.Review;
import com.carenest.common.util.GeoUtil;
import com.carenest.common.util.OtpUtil;
import com.carenest.shift.dto.CaregiverLocationDTO;
import com.carenest.shift.dto.CaregiverShiftDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Data access object for Caregiver online toggle, platform order marketplace,
 * Check-in -> Post-Shift Report -> Check-out lifecycle, and Customer Reviews.
 */
public class ShiftDAO {

    private static final String ONGOING_UNCHECKED_OUT_STATUSES =
            "'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT'";
    private static final int DEFAULT_COMMISSION_PCT = 20;

    private final BookingDAO bookingDAO = new BookingDAO();

    public boolean isCaregiverOnline(int caregiverId) throws SQLException {
        String sql = "SELECT is_online FROM Caregivers WHERE caregiver_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean("is_online");
            }
        }
    }

    public String getCaregiverContractType(int caregiverId) throws SQLException {
        String sql = "SELECT contract_type FROM Caregivers WHERE caregiver_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("contract_type") : null;
            }
        }
    }

    public boolean setCaregiverOnline(int caregiverId, boolean online) throws SQLException {
        return setCaregiverOnline(caregiverId, online, null, null);
    }

    /**
     * Updates a caregiver's online flag and, when going online with valid browser GPS coordinates,
     * saves {@code current_lat} and {@code current_lng} for instant proximity matching.
     */
    public boolean setCaregiverOnline(int caregiverId, boolean online, Double lat, Double lng) throws SQLException {
        boolean hasCoords = online && GeoUtil.isValidCoordinates(lat, lng);
        String sql = hasCoords
                ? "UPDATE Caregivers SET is_online = ?, current_lat = ?, current_lng = ?, location_updated_at = NOW() "
                    + "WHERE caregiver_id = ? AND is_available = 1"
                : "UPDATE Caregivers SET is_online = ?, location_updated_at = NOW() "
                    + "WHERE caregiver_id = ? AND is_available = 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, online);
            if (hasCoords) {
                ps.setDouble(2, lat);
                ps.setDouble(3, lng);
                ps.setInt(4, caregiverId);
            } else {
                ps.setInt(2, caregiverId);
            }
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Refreshes an online caregiver's current GPS coordinates without toggling offline.
     */
    public boolean updateCaregiverLocation(int caregiverId, double lat, double lng) throws SQLException {
        if (!GeoUtil.isValidCoordinates(lat, lng)) {
            return false;
        }
        String sql = "UPDATE Caregivers SET current_lat = ?, current_lng = ?, location_updated_at = NOW() "
                + "WHERE caregiver_id = ? AND is_available = 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, lat);
            ps.setDouble(2, lng);
            ps.setInt(3, caregiverId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Loads a caregiver's current live GPS (if updated) and registered base location for map display.
     */
    public CaregiverLocationDTO getCaregiverLocationInfo(int caregiverId) throws SQLException {
        String sql = "SELECT base_address, base_lat, base_lng, current_lat, current_lng, location_updated_at "
                + "FROM Caregivers WHERE caregiver_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    CaregiverLocationDTO dto = new CaregiverLocationDTO();
                    dto.setBaseAddress(rs.getString("base_address"));
                    dto.setBaseLat(rs.getDouble("base_lat"));
                    dto.setBaseLng(rs.getDouble("base_lng"));
                    Object curLat = rs.getObject("current_lat");
                    Object curLng = rs.getObject("current_lng");
                    Double cLat = curLat != null ? ((Number) curLat).doubleValue() : null;
                    Double cLng = curLng != null ? ((Number) curLng).doubleValue() : null;
                    dto.setCurrentLat(cLat);
                    dto.setCurrentLng(cLng);
                    boolean live = GeoUtil.isValidCoordinates(cLat, cLng);
                    dto.setLiveGps(live);
                    dto.setEffectiveLat(live ? cLat : dto.getBaseLat());
                    dto.setEffectiveLng(live ? cLng : dto.getBaseLng());
                    dto.setLocationUpdatedAt(rs.getTimestamp("location_updated_at"));
                    return dto;
                }
            }
        }
        return null;
    }

    public boolean isCaregiverBusyWithShift(int caregiverId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            return hasOngoingUncheckedOutShift(conn, caregiverId, null);
        }
    }

    public List<CaregiverShiftDTO> getShiftsByCaregiverId(int caregiverId) throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.booking_mode, "
                + "CASE WHEN bec.caregiver_id IS NOT NULL THEN 'CANCELLED' ELSE b.booking_status END AS booking_status, "
                + "COALESCE(bec.cancel_reason, b.cancel_reason) AS cancel_reason, "
                + "b.payment_method, b.payment_status, "
                + "b.start_time, b.end_time, b.checkin_time, b.checkin_method, b.early_checkin_reason, b.checkout_time, "
                + "b.search_expires_at, b.pickup_address, b.pickup_lat, b.pickup_lng, "
                + "b.total_amount, b.caregiver_payout, "
                + "s.service_name, r.full_name AS recipient_name, r.gender AS recipient_gender, "
                + "TIMESTAMPDIFF(YEAR, r.dob, CURDATE()) AS recipient_age, "
                + "r.chronic_conditions, r.health_notes, "
                + "EXISTS (SELECT 1 FROM PostShiftReports pr WHERE pr.booking_id = b.booking_id) AS has_report "
                + "FROM Bookings b "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "LEFT JOIN BookingExcludedCaregivers bec ON b.booking_id = bec.booking_id AND bec.caregiver_id = ? "
                + "WHERE (b.caregiver_id = ? OR bec.caregiver_id IS NOT NULL) "
                + "ORDER BY b.start_time ASC, COALESCE(b.checkin_time, b.start_time) ASC, b.booking_id ASC";
        boolean canViewHealthProfile = Caregiver.isLaborContract(getCaregiverContractType(caregiverId));
        List<CaregiverShiftDTO> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            ps.setInt(2, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CaregiverShiftDTO dto = mapShiftDto(rs);
                    dto.setCheckinTime(rs.getTimestamp("checkin_time"));
                    dto.setCheckinMethod(rs.getString("checkin_method"));
                    dto.setEarlyCheckinReason(rs.getString("early_checkin_reason"));
                    dto.setCheckoutTime(rs.getTimestamp("checkout_time"));
                    dto.setHasReport(rs.getBoolean("has_report"));
                    if (!canViewHealthProfile) {
                        dto.setChronicConditions(null);
                        dto.setHealthNotes(null);
                    }
                    list.add(dto);
                }
            }
            list.sort(Comparator.comparing(CaregiverShiftDTO::getDistanceKm, Comparator.nullsLast(Comparator.naturalOrder())));
            return list;
        }
    }

    /**
     * Returns open {@code SEARCHING_CAREGIVER} (instant / fallback) orders within search radius
     * for a caregiver who is currently online, free (no un-checked-out shift), and has no overlap.
     */
    public List<CaregiverShiftDTO> getOpenInstantBookingsForCaregiver(int caregiverId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            CaregiverLocation cgLoc = loadCaregiverLocation(conn, caregiverId);
            if (cgLoc == null || !cgLoc.online || !cgLoc.available || hasOngoingUncheckedOutShift(conn, caregiverId, null)) {
                return List.of();
            }
            int bufferMin = 0;
            int radiusKm = getRuleInt(conn, "CAREGIVER_SEARCH_RADIUS_KM", BookingDAO.DEFAULT_SEARCH_RADIUS_KM);

            String sql = openMarketBaseSelect()
                    + "WHERE b.caregiver_id IS NULL "
                    + "  AND b.booking_status = 'SEARCHING_CAREGIVER' "
                    + "  AND (b.search_expires_at IS NULL OR b.search_expires_at > NOW()) "
                    + "  AND NOT EXISTS ( "
                    + "      SELECT 1 FROM BookingExcludedCaregivers bec "
                    + "      WHERE bec.booking_id = b.booking_id AND bec.caregiver_id = ? "
                    + "  ) "
                    + "  AND NOT EXISTS ( "
                    + "      SELECT 1 FROM Bookings bConf "
                    + "      WHERE bConf.caregiver_id = ? "
                    + "        AND bConf.booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM') "
                    + "        AND bConf.start_time < DATE_ADD(b.end_time, INTERVAL ? MINUTE) "
                    + "        AND bConf.end_time > DATE_SUB(b.start_time, INTERVAL ? MINUTE) "
                    + "  ) "
                    + "ORDER BY b.created_at ASC";

            List<CaregiverShiftDTO> list = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, caregiverId);
                ps.setInt(2, caregiverId);
                ps.setInt(3, caregiverId);
                ps.setInt(4, bufferMin);
                ps.setInt(5, bufferMin);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        double dist = BookingDAO.computeHaversineKm(
                                cgLoc.lat, cgLoc.lng, rs.getDouble("pickup_lat"), rs.getDouble("pickup_lng"));
                        if (dist <= radiusKm) {
                            CaregiverShiftDTO dto = mapShiftDto(rs);
                            dto.setDistanceKm(Math.round(dist * 100.0) / 100.0);
                            list.add(dto);
                        }
                    }
                }
            }
            list.sort(Comparator.comparing(CaregiverShiftDTO::getDistanceKm, Comparator.nullsLast(Comparator.naturalOrder())));
            return list;
        }
    }

    /**
     * Returns open future {@code SCHEDULED} orders in {@code WAIT_CAREGIVER_ACCEPT} that match
     * the caregiver's skills, are not excluded, and do not overlap existing confirmed shifts.
     */
    public List<CaregiverShiftDTO> getOpenScheduledBookingsForCaregiver(int caregiverId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            CaregiverLocation cgLoc = loadCaregiverLocation(conn, caregiverId);
            if (cgLoc == null || !cgLoc.available) {
                return List.of();
            }
            int bufferMin = 0;

            String sql = openMarketBaseSelect()
                    + "JOIN CaregiverServices cgs ON b.service_id = cgs.service_id AND cgs.caregiver_id = ? "
                    + "WHERE b.caregiver_id IS NULL "
                    + "  AND b.booking_status = 'WAIT_CAREGIVER_ACCEPT' "
                    + "  AND b.start_time > NOW() "
                    + "  AND NOT EXISTS ( "
                    + "      SELECT 1 FROM BookingExcludedCaregivers bec "
                    + "      WHERE bec.booking_id = b.booking_id AND bec.caregiver_id = ? "
                    + "  ) "
                    + "  AND NOT EXISTS ( "
                    + "      SELECT 1 FROM Bookings bConf "
                    + "      WHERE bConf.caregiver_id = ? "
                    + "        AND bConf.booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', " + ONGOING_UNCHECKED_OUT_STATUSES + ") "
                    + "        AND bConf.start_time < DATE_ADD(b.end_time, INTERVAL ? MINUTE) "
                    + "        AND bConf.end_time > DATE_SUB(b.start_time, INTERVAL ? MINUTE) "
                    + "  ) "
                    + "ORDER BY b.start_time ASC";

            List<CaregiverShiftDTO> list = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, caregiverId);
                ps.setInt(2, caregiverId);
                ps.setInt(3, caregiverId);
                ps.setInt(4, caregiverId);
                ps.setInt(5, bufferMin);
                ps.setInt(6, bufferMin);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        CaregiverShiftDTO dto = mapShiftDto(rs);
                        double dist = BookingDAO.computeHaversineKm(
                                cgLoc.lat, cgLoc.lng, rs.getDouble("pickup_lat"), rs.getDouble("pickup_lng"));
                        dto.setDistanceKm(Math.round(dist * 100.0) / 100.0);
                        list.add(dto);
                    }
                }
            }
            return list;
        }
    }

    /**
     * Atomically lets a caregiver claim an open booking from either the instant scan queue
     * ({@code SEARCHING_CAREGIVER}) or the future scheduled marketplace ({@code WAIT_CAREGIVER_ACCEPT}).
     *
     * @return {@code "OK"} or a concise rejection code
     */
    public String acceptMarketBooking(int bookingId, int caregiverId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CaregiverLocation cg = loadCaregiverLocation(conn, caregiverId);
                if (cg == null || !cg.available || !cg.activeUser) {
                    conn.rollback();
                    return "not_eligible";
                }

                String lockSql = "SELECT booking_id, service_id, caregiver_id, booking_status, start_time, end_time, search_expires_at "
                        + "FROM Bookings WHERE booking_id = ? FOR UPDATE";
                int serviceId;
                Integer currentCg;
                String status;
                Timestamp startTs;
                Timestamp endTs;
                Timestamp expTs;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "not_found";
                        }
                        serviceId = rs.getInt("service_id");
                        int cgVal = rs.getInt("caregiver_id");
                        currentCg = rs.wasNull() ? null : cgVal;
                        status = rs.getString("booking_status");
                        startTs = rs.getTimestamp("start_time");
                        endTs = rs.getTimestamp("end_time");
                        expTs = rs.getTimestamp("search_expires_at");
                    }
                }

                if (currentCg != null || (!"SEARCHING_CAREGIVER".equals(status) && !"WAIT_CAREGIVER_ACCEPT".equals(status))) {
                    conn.rollback();
                    return "already_taken";
                }
                if ("SEARCHING_CAREGIVER".equals(status)) {
                    if (expTs != null && expTs.toLocalDateTime().isBefore(LocalDateTime.now())) {
                        conn.rollback();
                        return "expired";
                    }
                    if (!cg.online) {
                        conn.rollback();
                        return "offline";
                    }
                    if (hasOngoingUncheckedOutShift(conn, caregiverId, bookingId)) {
                        conn.rollback();
                        return "busy_in_shift";
                    }
                }

                if (!caregiverSupportsService(conn, caregiverId, serviceId)
                        || isExcludedCaregiver(conn, bookingId, caregiverId)) {
                    conn.rollback();
                    return "not_eligible";
                }

                int bufferMin = 0;
                if (hasScheduleOverlap(conn, caregiverId, bookingId, startTs, endTs, bufferMin)) {
                    conn.rollback();
                    return "schedule_conflict";
                }

                String evvOtp = OtpUtil.generateSixDigitOtp();
                String claimSql = "UPDATE Bookings SET caregiver_id = ?, booking_status = 'CONFIRMED', accepted_at = NOW(), "
                        + "evv_otp = COALESCE(evv_otp, ?) "
                        + "WHERE booking_id = ? AND caregiver_id IS NULL "
                        + "  AND booking_status IN ('SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT')";
                int rows;
                try (PreparedStatement psClaim = conn.prepareStatement(claimSql)) {
                    psClaim.setInt(1, caregiverId);
                    psClaim.setString(2, evvOtp);
                    psClaim.setInt(3, bookingId);
                    rows = psClaim.executeUpdate();
                }
                if (rows == 0) {
                    conn.rollback();
                    return "already_taken";
                }
                conn.commit();
                return "OK";
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Releases a confirmed shift cancelled by caregiver: adds caregiver to exclusion table
     * and either immediately re-scans (instant / due booking) or returns future scheduled job to market.
     */
    public boolean cancelShiftByCaregiver(int bookingId, int caregiverId, String reason) throws SQLException {
        String lockSql = "SELECT booking_id FROM Bookings WHERE booking_id = ? AND caregiver_id = ? "
                + "AND booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE')";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(lockSql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
            }
        }
        String cleanReason = (reason != null && !reason.isBlank()) ? reason.trim() : "CAREGIVER_CANCELLED";
        bookingDAO.releaseCaregiverAndReopen(bookingId, caregiverId, cleanReason);
        return true;
    }

    /**
     * Check-in to start a confirmed shift. Blocks check-in if caregiver still has another
     * ongoing un-checked-out shift.
     */
    public boolean startService(int bookingId, int caregiverId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            if (hasOngoingUncheckedOutShift(conn, caregiverId, bookingId)) {
                return false;
            }
            String sql = "UPDATE Bookings SET booking_status = 'IN_PROGRESS', checkin_time = NOW() "
                    + "WHERE booking_id = ? AND caregiver_id = ? "
                    + "AND booking_status IN ('CONFIRMED', 'CHECKIN_PENDING_OVERRIDE')";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, bookingId);
                ps.setInt(2, caregiverId);
                return ps.executeUpdate() > 0;
            }
        }
    }

    /**
     * Submits Post-Shift Status Report while shift is {@code IN_PROGRESS}.
     * Automatically advances booking to {@code READY_TO_CHECKOUT} if {@code PAID},
     * or {@code PENDING_FINAL_PAYMENT} if {@code UNPAID} ({@code PAY_LATER}).
     *
     * @return next booking status or {@code null} if invalid state/ownership
     */
    public String submitPostShiftReport(PostShiftReport r) throws SQLException {
        String checkSql = "SELECT payment_status, booking_status FROM Bookings "
                + "WHERE booking_id = ? AND caregiver_id = ? FOR UPDATE";
        String insertSql = "INSERT INTO PostShiftReports (booking_id, caregiver_id, systolic_bp, diastolic_bp, "
                + "heart_rate, temperature, minor_incidents, health_summary, has_abnormal_trend) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE systolic_bp = VALUES(systolic_bp), diastolic_bp = VALUES(diastolic_bp), "
                + "heart_rate = VALUES(heart_rate), temperature = VALUES(temperature), "
                + "minor_incidents = VALUES(minor_incidents), health_summary = VALUES(health_summary), "
                + "has_abnormal_trend = VALUES(has_abnormal_trend), submitted_at = NOW()";
        String updateBookingSql = "UPDATE Bookings SET booking_status = ? WHERE booking_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String paymentStatus = null;
                String currentStatus = null;
                try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
                    psCheck.setInt(1, r.getBookingId());
                    psCheck.setInt(2, r.getCaregiverId());
                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (rs.next()) {
                            paymentStatus = rs.getString("payment_status");
                            currentStatus = rs.getString("booking_status");
                        }
                    }
                }
                if (paymentStatus == null || (!"IN_PROGRESS".equals(currentStatus) && !"WAIT_REPORT".equals(currentStatus))) {
                    conn.rollback();
                    return null;
                }

                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, r.getBookingId());
                    ps.setInt(2, r.getCaregiverId());
                    ps.setObject(3, r.getSystolicBp());
                    ps.setObject(4, r.getDiastolicBp());
                    ps.setObject(5, r.getHeartRate());
                    ps.setBigDecimal(6, r.getTemperature());
                    ps.setString(7, r.getMinorIncidents());
                    ps.setString(8, r.getHealthSummary());
                    ps.setBoolean(9, r.isAbnormalTrend());
                    ps.executeUpdate();
                }

                String nextStatus = "PAID".equals(paymentStatus) ? "READY_TO_CHECKOUT" : "PENDING_FINAL_PAYMENT";
                try (PreparedStatement psUp = conn.prepareStatement(updateBookingSql)) {
                    psUp.setString(1, nextStatus);
                    psUp.setInt(2, r.getBookingId());
                    psUp.executeUpdate();
                }
                conn.commit();
                return nextStatus;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Completes final Check-out ONLY after Post-Shift Report is submitted AND payment is {@code PAID}.
     * Sets {@code checkout_time = NOW()}, computes {@code caregiver_payout}, transitions to {@code COMPLETED},
     * and releases the caregiver back to the free pool.
     */
    public boolean checkoutService(int bookingId, int caregiverId) throws SQLException {
        String checkSql = "SELECT (b.total_amount+b.points_discount) AS total_amount, b.booking_status, b.payment_status, "
                + "EXISTS (SELECT 1 FROM PostShiftReports pr WHERE pr.booking_id = b.booking_id) AS has_report "
                + "FROM Bookings b WHERE b.booking_id = ? AND b.caregiver_id = ? FOR UPDATE";
        String updateSql = "UPDATE Bookings SET booking_status = 'COMPLETED', checkout_time = NOW(), "
                + "caregiver_payout = ? WHERE booking_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal totalAmount = null;
                String status = null;
                String paymentStatus = null;
                boolean hasReport = false;
                try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                    ps.setInt(1, bookingId);
                    ps.setInt(2, caregiverId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            totalAmount = rs.getBigDecimal("total_amount");
                            status = rs.getString("booking_status");
                            paymentStatus = rs.getString("payment_status");
                            hasReport = rs.getBoolean("has_report");
                        }
                    }
                }

                boolean validStatus = "READY_TO_CHECKOUT".equals(status) || "WAIT_REPORT".equals(status);
                if (totalAmount == null || !validStatus || !"PAID".equals(paymentStatus) || !hasReport) {
                    conn.rollback();
                    return false;
                }

                int commissionPct = getRuleInt(conn, "CAREGIVER_COMMISSION_PCT", DEFAULT_COMMISSION_PCT);
                BigDecimal payout = totalAmount
                        .multiply(BigDecimal.valueOf(100 - commissionPct))
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

                try (PreparedStatement psUp = conn.prepareStatement(updateSql)) {
                    psUp.setBigDecimal(1, payout);
                    psUp.setInt(2, bookingId);
                    psUp.executeUpdate();
                }
                LoyaltyService.settle(conn, LoyaltyService.Source.BOOKING, bookingId);
                conn.commit();
                return true;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public PostShiftReport getReportByBookingId(int bookingId) throws SQLException {
        String sql = "SELECT * FROM PostShiftReports WHERE booking_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PostShiftReport r = new PostShiftReport();
                    r.setReportId(rs.getInt("report_id"));
                    r.setBookingId(rs.getInt("booking_id"));
                    r.setCaregiverId(rs.getInt("caregiver_id"));
                    r.setSystolicBp((Integer) rs.getObject("systolic_bp"));
                    r.setDiastolicBp((Integer) rs.getObject("diastolic_bp"));
                    r.setHeartRate((Integer) rs.getObject("heart_rate"));
                    r.setTemperature(rs.getBigDecimal("temperature"));
                    r.setMinorIncidents(rs.getString("minor_incidents"));
                    r.setHealthSummary(rs.getString("health_summary"));
                    r.setAbnormalTrend(rs.getBoolean("has_abnormal_trend"));
                    return r;
                }
            }
        }
        return null;
    }

    public boolean isBookingOwnedByCustomer(int bookingId, int userId) throws SQLException {
        String sql = "SELECT 1 FROM Bookings b "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE b.booking_id = ? "
                + "AND (b.creator_user_id = ? OR b.payer_user_id = ? OR r.elderly_user_id = ? OR r.guardian_user_id = ?)";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);
            ps.setInt(5, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Review getReviewByBookingId(int bookingId) throws SQLException {
        String sql = "SELECT review_id, booking_id, customer_user_id, caregiver_id, rating, comment, "
                + "is_auto_hidden, hidden_reason, staff_reply, replied_by_staff_id, replied_at, created_at "
                + "FROM Reviews WHERE booking_id = ? LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Review r = new Review();
                    r.setReviewId(rs.getInt("review_id"));
                    r.setBookingId(rs.getInt("booking_id"));
                    r.setCustomerUserId(rs.getInt("customer_user_id"));
                    r.setCaregiverId(rs.getInt("caregiver_id"));
                    r.setRating(rs.getInt("rating"));
                    r.setComment(rs.getString("comment"));
                    r.setAutoHidden(rs.getBoolean("is_auto_hidden"));
                    r.setHiddenReason(rs.getString("hidden_reason"));
                    r.setStaffReply(rs.getString("staff_reply"));
                    r.setRepliedByStaffId((Integer) rs.getObject("replied_by_staff_id"));
                    if (rs.getTimestamp("replied_at") != null) {
                        r.setRepliedAt(rs.getTimestamp("replied_at").toLocalDateTime());
                    }
                    if (rs.getTimestamp("created_at") != null) {
                        r.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    }
                    return r;
                }
            }
        }
        return null;
    }

    public boolean updateReview(Review review) throws SQLException {
        String updateSql = "UPDATE Reviews SET rating = ?, comment = ? "
                + "WHERE booking_id = ? AND customer_user_id = ?";
        String updateCgSql = "UPDATE Caregivers SET "
                + "rating_avg = (SELECT COALESCE(AVG(rating), 5.00) FROM Reviews WHERE caregiver_id = ?), "
                + "total_reviews = (SELECT COUNT(*) FROM Reviews WHERE caregiver_id = ?) "
                + "WHERE caregiver_id = ?";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setInt(1, review.getRating());
                    ps.setString(2, review.getComment());
                    ps.setInt(3, review.getBookingId());
                    ps.setInt(4, review.getCustomerUserId());
                    updated = ps.executeUpdate();
                }
                if (updated > 0) {
                    try (PreparedStatement psCg = conn.prepareStatement(updateCgSql)) {
                        psCg.setInt(1, review.getCaregiverId());
                        psCg.setInt(2, review.getCaregiverId());
                        psCg.setInt(3, review.getCaregiverId());
                        psCg.executeUpdate();
                    }
                }
                conn.commit();
                return updated > 0;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean submitReview(Review review) throws SQLException {
        String insertSql = "INSERT INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment) "
                + "VALUES (?, ?, ?, ?, ?)";
        String updateCgSql = "UPDATE Caregivers SET "
                + "rating_avg = (SELECT COALESCE(AVG(rating), 5.00) FROM Reviews WHERE caregiver_id = ?), "
                + "total_reviews = (SELECT COUNT(*) FROM Reviews WHERE caregiver_id = ?) "
                + "WHERE caregiver_id = ?";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, review.getBookingId());
                    ps.setInt(2, review.getCustomerUserId());
                    ps.setInt(3, review.getCaregiverId());
                    ps.setInt(4, review.getRating());
                    ps.setString(5, review.getComment());
                    ps.executeUpdate();
                }
                try (PreparedStatement psCg = conn.prepareStatement(updateCgSql)) {
                    psCg.setInt(1, review.getCaregiverId());
                    psCg.setInt(2, review.getCaregiverId());
                    psCg.setInt(3, review.getCaregiverId());
                    psCg.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private String openMarketBaseSelect() {
        return "SELECT b.booking_id, b.booking_code, b.booking_mode, b.booking_status, b.payment_method, b.payment_status, "
                + "b.start_time, b.end_time, b.search_expires_at, b.pickup_address, b.pickup_lat, b.pickup_lng, "
                + "b.total_amount, b.caregiver_payout, s.service_name, r.full_name AS recipient_name, r.gender AS recipient_gender, "
                + "TIMESTAMPDIFF(YEAR, r.dob, CURDATE()) AS recipient_age, r.chronic_conditions, r.health_notes "
                + "FROM Bookings b "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CaregiverServices cs ON cs.service_id = b.service_id AND cs.caregiver_id = ? ";
    }

    private CaregiverShiftDTO mapShiftDto(ResultSet rs) throws SQLException {
        CaregiverShiftDTO dto = new CaregiverShiftDTO();
        dto.setBookingId(rs.getInt("booking_id"));
        dto.setBookingCode(rs.getString("booking_code"));
        dto.setBookingMode(rs.getString("booking_mode"));
        dto.setBookingStatus(rs.getString("booking_status"));
        try {
            dto.setCancelReason(rs.getString("cancel_reason"));
        } catch (SQLException ignored) {
        }
        dto.setPaymentMethod(rs.getString("payment_method"));
        dto.setPaymentStatus(rs.getString("payment_status"));
        dto.setServiceName(rs.getString("service_name"));
        dto.setStartTime(rs.getTimestamp("start_time"));
        dto.setEndTime(rs.getTimestamp("end_time"));
        dto.setSearchExpiresAt(rs.getTimestamp("search_expires_at"));
        dto.setPickupAddress(rs.getString("pickup_address"));
        Object pLat = rs.getObject("pickup_lat");
        Object pLng = rs.getObject("pickup_lng");
        dto.setPickupLat(pLat != null ? ((Number) pLat).doubleValue() : null);
        dto.setPickupLng(pLng != null ? ((Number) pLng).doubleValue() : null);
        dto.setTotalAmount(rs.getBigDecimal("total_amount"));
        dto.setCaregiverPayout(rs.getBigDecimal("caregiver_payout"));
        dto.setRecipientName(rs.getString("recipient_name"));
        dto.setRecipientGender(rs.getString("recipient_gender"));
        int age = rs.getInt("recipient_age");
        dto.setRecipientAge(rs.wasNull() ? null : age);
        dto.setChronicConditions(rs.getString("chronic_conditions"));
        dto.setHealthNotes(rs.getString("health_notes"));
        return dto;
    }

    private CaregiverLocation loadCaregiverLocation(Connection conn, int caregiverId) throws SQLException {
        String sql = "SELECT c.is_available, c.is_online, COALESCE(c.current_lat, c.base_lat) AS eff_lat, "
                + "COALESCE(c.current_lng, c.base_lng) AS eff_lng, u.status, u.is_blocked "
                + "FROM Caregivers c JOIN Users u ON c.caregiver_id = u.user_id WHERE c.caregiver_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    CaregiverLocation loc = new CaregiverLocation();
                    loc.available = rs.getBoolean("is_available");
                    loc.online = rs.getBoolean("is_online");
                    loc.lat = rs.getDouble("eff_lat");
                    loc.lng = rs.getDouble("eff_lng");
                    loc.activeUser = "ACTIVE".equals(rs.getString("status")) && !rs.getBoolean("is_blocked");
                    return loc;
                }
            }
        }
        return null;
    }

    private boolean hasOngoingUncheckedOutShift(Connection conn, int caregiverId, Integer excludeBookingId)
            throws SQLException {
        String sql = "SELECT 1 FROM Bookings WHERE caregiver_id = ? "
                + "AND booking_status IN (" + ONGOING_UNCHECKED_OUT_STATUSES + ") "
                + (excludeBookingId != null ? "AND booking_id <> ? " : "")
                + "LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            if (excludeBookingId != null) {
                ps.setInt(2, excludeBookingId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean caregiverSupportsService(Connection conn, int caregiverId, int serviceId) throws SQLException {
        String sql = "SELECT 1 FROM CaregiverServices WHERE caregiver_id = ? AND service_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            ps.setInt(2, serviceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean isExcludedCaregiver(Connection conn, int bookingId, int caregiverId) throws SQLException {
        String sql = "SELECT 1 FROM BookingExcludedCaregivers WHERE booking_id = ? AND caregiver_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean hasScheduleOverlap(Connection conn, int caregiverId, int bookingId,
                                       Timestamp startTs, Timestamp endTs, int bufferMin) throws SQLException {
        String sql = "SELECT 1 FROM Bookings "
                + "WHERE caregiver_id = ? AND booking_id <> ? "
                + "  AND booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', " + ONGOING_UNCHECKED_OUT_STATUSES + ") "
                + "  AND start_time < DATE_ADD(?, INTERVAL ? MINUTE) "
                + "  AND end_time > DATE_SUB(?, INTERVAL ? MINUTE) "
                + "LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            ps.setInt(2, bookingId);
            ps.setTimestamp(3, endTs);
            ps.setInt(4, bufferMin);
            ps.setTimestamp(5, startTs);
            ps.setInt(6, bufferMin);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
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
            // Fall back to default operational rule.
        }
        return defaultValue;
    }

    private static final class CaregiverLocation {
        boolean available;
        boolean online;
        boolean activeUser;
        double lat;
        double lng;
    }
}
