package com.carenest.management.dao;

import com.carenest.loyalty.service.LoyaltyService;
import com.carenest.payment.dao.PaymentDAO;
import static com.carenest.loyalty.service.LoyaltyService.Source.BOOKING;
import com.carenest.common.DbContext;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO for Staff manual booking dispatch, service SLA timing monitoring (late/overdue),
 * caregiver-incident cancelled orders recovery, and BookingExcludedCaregivers CRUD.
 */
public class StaffDispatchDAO {

    private static final String DISPATCHABLE_STATUSES =
            "'SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT', 'CONFIRMED', "
            + "'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS'";

    private static final String CG_INCIDENT_CANCELLED_EXPR =
            "(b.booking_status = 'CANCELLED' AND ("
            + "EXISTS (SELECT 1 FROM BookingExcludedCaregivers bec WHERE bec.booking_id = b.booking_id) "
            + "OR COALESCE(b.cancel_reason, '') LIKE '%Caregiver%' "
            + "OR COALESCE(b.cancel_reason, '') LIKE '%Điều dưỡng%' "
            + "OR COALESCE(b.cancel_reason, '') LIKE '%nhân viên%'))";

    private static final String LATE_SERVICE_EXPR =
            "((b.booking_status IN ('SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT', 'CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE') AND b.start_time < NOW()) "
            + "OR (b.booking_status = 'IN_PROGRESS' AND b.end_time < NOW()))";

    /**
     * Tính 5 chỉ số KPI trên màn hình Điều phối ca: đơn trễ giờ, chờ gán người, đã có ĐD,
     * đơn hủy do ĐD báo sự cố và tổng lượt loại trừ trong BookingExcludedCaregivers.
     */
    public Map<String, Integer> getDispatchKpis() throws SQLException {
        Map<String, Integer> kpis = new HashMap<>();
        kpis.put("unassignedCount", 0);
        kpis.put("assignedCount", 0);
        kpis.put("lateServiceCount", 0);
        kpis.put("cgCancelledCount", 0);
        kpis.put("exclusionCount", 0);

        String bookingSql = "SELECT "
                + "COALESCE(SUM(CASE WHEN b.booking_status IN ('SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT') THEN 1 ELSE 0 END), 0) AS unassigned_cnt, "
                + "COALESCE(SUM(CASE WHEN b.booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS') THEN 1 ELSE 0 END), 0) AS assigned_cnt, "
                + "COALESCE(SUM(CASE WHEN " + LATE_SERVICE_EXPR + " THEN 1 ELSE 0 END), 0) AS late_cnt, "
                + "COALESCE(SUM(CASE WHEN " + CG_INCIDENT_CANCELLED_EXPR + " THEN 1 ELSE 0 END), 0) AS cg_cancel_cnt "
                + "FROM Bookings b";
        String exclSql = "SELECT COUNT(*) AS cnt FROM BookingExcludedCaregivers";

        try (Connection conn = DbContext.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(bookingSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    kpis.put("unassignedCount", rs.getInt("unassigned_cnt"));
                    kpis.put("assignedCount", rs.getInt("assigned_cnt"));
                    kpis.put("lateServiceCount", rs.getInt("late_cnt"));
                    kpis.put("cgCancelledCount", rs.getInt("cg_cancel_cnt"));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(exclSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    kpis.put("exclusionCount", rs.getInt("cnt"));
                }
            }
        }
        return kpis;
    }

    /**
     * Đếm tổng số đơn điều phối khớp bộ lọc để phục vụ phân trang 20 bản ghi/trang.
     */
    public int countDispatchBookings(
            String tabFilter, String modeFilter, String slaFilter, LocalDate dateFilter, String keyword)
            throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildDispatchWhere(tabFilter, modeFilter, slaFilter, dateFilter, keyword, params);
        String sql = "SELECT COUNT(*) "
                + "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients cr ON b.recipient_id = cr.recipient_id "
                + "JOIN Users cust ON b.creator_user_id = cust.user_id "
                + "LEFT JOIN Users cg ON b.caregiver_id = cg.user_id "
                + where;
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Truy vấn danh sách đơn điều phối có phân trang, ưu tiên xếp các đơn trễ giờ và sự cố lên đầu,
     * kèm thông tin điều dưỡng, khách hàng, báo cáo sau ca và tóm tắt lịch sử loại trừ.
     */
    public List<Map<String, Object>> searchDispatchBookings(
            String tabFilter, String modeFilter, String slaFilter, LocalDate dateFilter,
            String keyword, int page, int pageSize) throws SQLException {

        List<Object> params = new ArrayList<>();
        String where = buildDispatchWhere(tabFilter, modeFilter, slaFilter, dateFilter, keyword, params);

        StringBuilder sql = new StringBuilder(
                "SELECT b.booking_id, b.booking_code, b.booking_mode, b.booking_status, "
                + "b.payment_method, b.payment_status, b.start_time, b.end_time, b.checkin_time, "
                + "b.search_expires_at, b.pickup_address, b.total_amount, b.caregiver_id, "
                + "b.cancel_reason, b.cancelled_at, "
                + "TIMESTAMPDIFF(MINUTE, b.start_time, NOW()) AS mins_since_start, "
                + "TIMESTAMPDIFF(MINUTE, b.end_time, NOW()) AS mins_since_end, "
                + "TIMESTAMPDIFF(MINUTE, b.start_time, b.checkin_time) AS checkin_late_mins, "
                + "CASE WHEN " + CG_INCIDENT_CANCELLED_EXPR + " THEN 1 ELSE 0 END AS is_cg_cancelled, "
                + "CASE WHEN " + LATE_SERVICE_EXPR + " THEN 1 ELSE 0 END AS is_late_service, "
                + "CASE WHEN b.end_time <= NOW() THEN 1 ELSE 0 END AS is_past_end_time, "
                + "EXISTS (SELECT 1 FROM PostShiftReports psr WHERE psr.booking_id = b.booking_id) AS has_report, "
                + "s.service_id, s.service_name, s.service_type, "
                + "cr.full_name AS recipient_name, "
                + "cust.full_name AS customer_name, cust.phone AS customer_phone, "
                + "cg.full_name AS caregiver_name, cg.phone AS caregiver_phone, "
                + "(SELECT COUNT(*) FROM BookingExcludedCaregivers bec WHERE bec.booking_id = b.booking_id) AS excluded_count, "
                + "(SELECT uEx.full_name FROM BookingExcludedCaregivers bec "
                + " JOIN Users uEx ON bec.caregiver_id = uEx.user_id "
                + " WHERE bec.booking_id = b.booking_id ORDER BY bec.cancelled_at DESC LIMIT 1) AS last_excluded_name, "
                + "(SELECT bec.cancel_reason FROM BookingExcludedCaregivers bec "
                + " WHERE bec.booking_id = b.booking_id ORDER BY bec.cancelled_at DESC LIMIT 1) AS last_excluded_reason "
                + "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients cr ON b.recipient_id = cr.recipient_id "
                + "JOIN Users cust ON b.creator_user_id = cust.user_id "
                + "LEFT JOIN Users cg ON b.caregiver_id = cg.user_id ");

        sql.append(where);
        sql.append("ORDER BY CASE WHEN ").append(LATE_SERVICE_EXPR).append(" THEN 0 ")
           .append("WHEN ").append(CG_INCIDENT_CANCELLED_EXPR).append(" THEN 1 ")
           .append("WHEN b.caregiver_id IS NULL THEN 2 ELSE 3 END, b.start_time ASC ")
           .append("LIMIT ? OFFSET ?");

        params.add(pageSize);
        params.add((page - 1) * pageSize);

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("bookingId", rs.getInt("booking_id"));
                    row.put("bookingCode", rs.getString("booking_code"));
                    row.put("bookingMode", rs.getString("booking_mode"));
                    row.put("bookingStatus", rs.getString("booking_status"));
                    row.put("paymentMethod", rs.getString("payment_method"));
                    row.put("paymentStatus", rs.getString("payment_status"));
                    row.put("startTime", rs.getTimestamp("start_time"));
                    row.put("endTime", rs.getTimestamp("end_time"));
                    row.put("checkinTime", rs.getTimestamp("checkin_time"));
                    row.put("searchExpiresAt", rs.getTimestamp("search_expires_at"));
                    row.put("pickupAddress", rs.getString("pickup_address"));
                    row.put("totalAmount", rs.getBigDecimal("total_amount"));
                    row.put("cancelReason", rs.getString("cancel_reason"));
                    row.put("cancelledAt", rs.getTimestamp("cancelled_at"));
                    row.put("minsSinceStart", rs.getInt("mins_since_start"));
                    row.put("minsSinceEnd", rs.getInt("mins_since_end"));
                    int chkLate = rs.getInt("checkin_late_mins");
                    row.put("checkinLateMins", rs.wasNull() ? null : chkLate);
                    row.put("cgCancelled", rs.getInt("is_cg_cancelled") == 1);
                    row.put("lateService", rs.getInt("is_late_service") == 1);
                    row.put("pastEndTime", rs.getInt("is_past_end_time") == 1);
                    row.put("hasReport", rs.getInt("has_report") == 1);

                    int cgId = rs.getInt("caregiver_id");
                    row.put("caregiverId", rs.wasNull() ? null : cgId);
                    row.put("caregiverName", rs.getString("caregiver_name"));
                    row.put("caregiverPhone", rs.getString("caregiver_phone"));
                    row.put("serviceId", rs.getInt("service_id"));
                    row.put("serviceName", rs.getString("service_name"));
                    row.put("serviceType", rs.getString("service_type"));
                    row.put("recipientName", rs.getString("recipient_name"));
                    row.put("customerName", rs.getString("customer_name"));
                    row.put("customerPhone", rs.getString("customer_phone"));
                    row.put("excludedCount", rs.getInt("excluded_count"));
                    row.put("lastExcludedName", rs.getString("last_excluded_name"));
                    row.put("lastExcludedReason", rs.getString("last_excluded_reason"));
                    list.add(row);
                }
            }
        }
        return list;
    }

    /**
     * Lấy danh sách ứng viên điều dưỡng sẵn sàng cho modal Gán/Đổi ĐD:
     * đúng dịch vụ, tài khoản ACTIVE/không khóa/không đình chỉ, không nằm trong danh sách loại trừ,
     * không đang Check-in ca khác, không trùng lịch (đệm 30 phút), tính khoảng cách Haversine và xếp Online/gần nhất lên đầu.
     */
    public Map<String, Object> getBookingCandidatesPayload(int bookingId) throws SQLException {
        Map<String, Object> payload = new HashMap<>();
        String bSql = "SELECT b.booking_id, b.booking_code, b.service_id, b.caregiver_id, "
                + "b.start_time, b.end_time, b.pickup_lat, b.pickup_lng, s.service_name "
                + "FROM Bookings b JOIN Services s ON b.service_id = s.service_id WHERE b.booking_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            int serviceId;
            Integer currentCgId;
            Timestamp startTs;
            Timestamp endTs;
            double pickLat;
            double pickLng;

            try (PreparedStatement ps = conn.prepareStatement(bSql)) {
                ps.setInt(1, bookingId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        payload.put("found", false);
                        return payload;
                    }
                    payload.put("found", true);
                    payload.put("bookingCode", rs.getString("booking_code"));
                    payload.put("serviceName", rs.getString("service_name"));
                    serviceId = rs.getInt("service_id");
                    int cg = rs.getInt("caregiver_id");
                    currentCgId = rs.wasNull() ? null : cg;
                    startTs = rs.getTimestamp("start_time");
                    endTs = rs.getTimestamp("end_time");
                    pickLat = rs.getDouble("pickup_lat");
                    pickLng = rs.getDouble("pickup_lng");
                }
            }

            String candSql = "SELECT u.user_id, u.full_name, u.phone, c.is_online, c.experience_years, "
                    + "c.rating_avg, c.total_reviews, c.base_address, c.violation_count, "
                    + "ROUND(6371 * ACOS(LEAST(1.0, GREATEST(-1.0, "
                    + "  COS(RADIANS(?)) * COS(RADIANS(COALESCE(c.current_lat, c.base_lat))) "
                    + "  * COS(RADIANS(COALESCE(c.current_lng, c.base_lng)) - RADIANS(?)) "
                    + "  + SIN(RADIANS(?)) * SIN(RADIANS(COALESCE(c.current_lat, c.base_lat)))"
                    + "))), 1) AS distance_km "
                    + "FROM Caregivers c "
                    + "JOIN Users u ON c.caregiver_id = u.user_id "
                    + "JOIN CaregiverServices cs ON c.caregiver_id = cs.caregiver_id "
                    + "WHERE cs.service_id = ? "
                    + "  AND u.role = 'CAREGIVER' AND u.status = 'ACTIVE' AND u.is_blocked = 0 "
                    + "  AND c.is_available = 1 "
                    + "  AND (c.suspended_until IS NULL OR c.suspended_until <= NOW()) "
                    + (currentCgId != null ? "  AND c.caregiver_id <> ? " : "")
                    + "  AND c.caregiver_id NOT IN ("
                    + "      SELECT bec.caregiver_id FROM BookingExcludedCaregivers bec WHERE bec.booking_id = ?"
                    + "  ) "
                    + "  AND NOT EXISTS ("
                    + "      SELECT 1 FROM Bookings bActive "
                    + "      WHERE bActive.caregiver_id = c.caregiver_id "
                    + "        AND bActive.booking_id <> ? "
                    + "        AND ("
                    + "            bActive.booking_status IN ('IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT') "
                    + "            OR (bActive.checkin_time IS NOT NULL AND bActive.checkout_time IS NULL "
                    + "                AND bActive.booking_status NOT IN ('COMPLETED', 'CANCELLED'))"
                    + "        )"
                    + "  ) "
                    + "  AND NOT EXISTS ("
                    + "      SELECT 1 FROM Bookings bOther "
                    + "      WHERE bOther.caregiver_id = c.caregiver_id "
                    + "        AND bOther.booking_id <> ? "
                    + "        AND bOther.booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT') "
                    + "        AND bOther.start_time < DATE_ADD(?, INTERVAL 30 MINUTE) "
                    + "        AND bOther.end_time > DATE_SUB(?, INTERVAL 30 MINUTE)"
                    + "  ) "
                    + "ORDER BY c.is_online DESC, distance_km ASC, c.rating_avg DESC";

            List<Map<String, Object>> candidates = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(candSql)) {
                int idx = 1;
                ps.setDouble(idx++, pickLat);
                ps.setDouble(idx++, pickLng);
                ps.setDouble(idx++, pickLat);
                ps.setInt(idx++, serviceId);
                if (currentCgId != null) {
                    ps.setInt(idx++, currentCgId);
                }
                ps.setInt(idx++, bookingId);
                ps.setInt(idx++, bookingId);
                ps.setInt(idx++, bookingId);
                ps.setTimestamp(idx++, endTs);
                ps.setTimestamp(idx, startTs);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> c = new HashMap<>();
                        c.put("caregiverId", rs.getInt("user_id"));
                        c.put("fullName", rs.getString("full_name"));
                        c.put("phone", rs.getString("phone"));
                        c.put("online", rs.getBoolean("is_online"));
                        c.put("experienceYears", rs.getInt("experience_years"));
                        c.put("ratingAvg", rs.getBigDecimal("rating_avg"));
                        c.put("totalReviews", rs.getInt("total_reviews"));
                        c.put("baseAddress", rs.getString("base_address"));
                        c.put("violationCount", rs.getInt("violation_count"));
                        c.put("distanceKm", rs.getDouble("distance_km"));
                        candidates.add(c);
                    }
                }
            }

            String exclSql = "SELECT bec.caregiver_id, u.full_name, u.phone, bec.cancel_reason, "
                    + "DATE_FORMAT(bec.cancelled_at, '%H:%i %d/%m/%Y') AS cancelled_at_str "
                    + "FROM BookingExcludedCaregivers bec "
                    + "JOIN Users u ON bec.caregiver_id = u.user_id "
                    + "WHERE bec.booking_id = ? ORDER BY bec.cancelled_at DESC";
            List<Map<String, Object>> excluded = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(exclSql)) {
                ps.setInt(1, bookingId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> ex = new HashMap<>();
                        ex.put("caregiverId", rs.getInt("caregiver_id"));
                        ex.put("fullName", rs.getString("full_name"));
                        ex.put("phone", rs.getString("phone"));
                        ex.put("reason", rs.getString("cancel_reason"));
                        ex.put("cancelledAt", rs.getString("cancelled_at_str"));
                        excluded.add(ex);
                    }
                }
            }

            payload.put("candidates", candidates);
            payload.put("excluded", excluded);
            return payload;
        }
    }

    /**
     * Gán mới hoặc đổi điều dưỡng cho đơn đặt lịch (không ghi nhận vi phạm cho ĐD cũ).
     */
    public String assignOrReplaceCaregiver(int bookingId, int newCaregiverId, String reason) throws SQLException {
        return assignOrReplaceCaregiver(bookingId, newCaregiverId, reason, false, null, null);
    }

    /**
     * Gán mới, đổi điều dưỡng hoặc khôi phục đơn hủy do sự cố trong Transaction (khóa dòng FOR UPDATE):
     * chặn nếu đã có PostShiftReports hoặc quá giờ end_time; kiểm tra ứng viên không bị đình chỉ/đang bận/trùng lịch;
     * ghi loại trừ + tùy chọn ghi vi phạm cho ĐD cũ; cập nhật CONFIRMED và gửi thông báo cho các bên liên quan.
     */
    public String assignOrReplaceCaregiver(int bookingId, int newCaregiverId, String reason,
                                           boolean recordViolation, String violationType, Integer handledByUserId)
            throws SQLException {
        String lockBookingSql = "SELECT booking_code, booking_status, payment_status, creator_user_id, service_id, "
                + "caregiver_id, start_time, end_time, "
                + "CASE WHEN end_time <= NOW() THEN 1 ELSE 0 END AS is_past_end_time, "
                + "EXISTS (SELECT 1 FROM PostShiftReports psr WHERE psr.booking_id = Bookings.booking_id) AS has_report "
                + "FROM Bookings WHERE booking_id = ? FOR UPDATE";
        String verifyCgSql = "SELECT u.full_name, c.suspended_until FROM Caregivers c "
                + "JOIN Users u ON c.caregiver_id = u.user_id "
                + "JOIN CaregiverServices cs ON c.caregiver_id = cs.caregiver_id "
                + "WHERE c.caregiver_id = ? AND cs.service_id = ? "
                + "AND u.status = 'ACTIVE' AND u.is_blocked = 0 AND c.is_available = 1";
        String activeShiftSql = "SELECT 1 FROM Bookings WHERE caregiver_id = ? AND booking_id <> ? "
                + "AND (booking_status IN ('IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT') "
                + "OR (checkin_time IS NOT NULL AND checkout_time IS NULL AND booking_status NOT IN ('COMPLETED', 'CANCELLED'))) "
                + "LIMIT 1";
        String conflictSql = "SELECT 1 FROM Bookings WHERE caregiver_id = ? AND booking_id <> ? "
                + "AND booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT') "
                + "AND start_time < DATE_ADD(?, INTERVAL 30 MINUTE) AND end_time > DATE_SUB(?, INTERVAL 30 MINUTE) LIMIT 1";
        String exclInsertSql = "INSERT INTO BookingExcludedCaregivers (booking_id, caregiver_id, cancel_reason, cancelled_at) "
                + "VALUES (?, ?, ?, NOW()) "
                + "ON DUPLICATE KEY UPDATE cancel_reason = VALUES(cancel_reason), cancelled_at = NOW()";
        String updateBookingSql = "UPDATE Bookings SET caregiver_id = ?, "
                + "payment_method = IF(booking_status='CANCELLED' AND payment_status='UNPAID' AND total_amount>0, 'PAY_LATER', payment_method), "
                + "payment_deadline_at = NULL, booking_status = 'CONFIRMED', "
                + "payment_status = CASE WHEN payment_status = 'REFUND_REQUIRED' OR total_amount=0 THEN 'PAID' ELSE payment_status END, "
                + "cancel_reason = NULL, cancelled_at = NULL, "
                + "accepted_at = NOW(), checkin_time = NULL, checkin_method = NULL, checkin_lat = NULL, checkin_lng = NULL "
                + "WHERE booking_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String bookingCode;
                String status;
                String paymentStatus;
                int creatorUserId;
                int serviceId;
                Integer oldCaregiverId;
                Timestamp startTs;
                Timestamp endTs;
                boolean pastEndTime;
                boolean hasReport;

                try (PreparedStatement ps = conn.prepareStatement(lockBookingSql)) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "Không tìm thấy đơn đặt lịch.";
                        }
                        bookingCode = rs.getString("booking_code");
                        status = rs.getString("booking_status");
                        paymentStatus = rs.getString("payment_status");
                        creatorUserId = rs.getInt("creator_user_id");
                        serviceId = rs.getInt("service_id");
                        int cg = rs.getInt("caregiver_id");
                        oldCaregiverId = rs.wasNull() ? null : cg;
                        startTs = rs.getTimestamp("start_time");
                        endTs = rs.getTimestamp("end_time");
                        pastEndTime = rs.getInt("is_past_end_time") == 1;
                        hasReport = rs.getInt("has_report") == 1;
                    }
                }

                if ("COMPLETED".equals(status)) {
                    conn.rollback();
                    return "Không thể điều phối đơn đã hoàn thành.";
                }
                if (hasReport) {
                    conn.rollback();
                    return "Ca làm việc này đã nộp Báo cáo sau ca, không thể đổi điều dưỡng.";
                }
                if (pastEndTime) {
                    conn.rollback();
                    return "Ca làm việc này đã quá giờ thực hiện, không thể gán hoặc đổi điều dưỡng.";
                }
                if ("WAIT_REPORT".equals(status) || "PENDING_FINAL_PAYMENT".equals(status)
                        || "READY_TO_CHECKOUT".equals(status)) {
                    conn.rollback();
                    return "Ca đang ở giai đoạn chờ báo cáo sau ca hoặc chờ thanh toán cuối, không thể đổi điều dưỡng.";
                }
                if ("CANCELLED".equals(status) && "REFUNDED_EXTERNAL".equals(paymentStatus)) {
                    conn.rollback();
                    return "Đơn này đã được hoàn tiền ngoài hệ thống, không thể khôi phục gán ca.";
                }

                if ("PENDING_PAYMENT".equals(status) || ("CANCELLED".equals(status) && "UNPAID".equals(paymentStatus)
                        && PaymentDAO.pendingUntil(conn, bookingId) != null)) {
                    conn.rollback();
                    return "Đơn đang chờ thanh toán. Vui lòng kiểm tra lại sau khi giao dịch kết thúc.";
                }
                if ("CANCELLED".equals(status) && !LoyaltyService.restore(conn, bookingId)) {
                    conn.rollback();
                    return "Khách hàng không còn đủ điểm để khôi phục đơn đã giảm giá.";
                }
                String newCgName;
                try (PreparedStatement ps = conn.prepareStatement(verifyCgSql)) {
                    ps.setInt(1, newCaregiverId);
                    ps.setInt(2, serviceId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "Điều dưỡng được chọn không hỗ trợ dịch vụ này hoặc đang tạm ngưng hoạt động.";
                        }
                        Timestamp suspUntil = rs.getTimestamp("suspended_until");
                        if (suspUntil != null && suspUntil.getTime() > System.currentTimeMillis()) {
                            conn.rollback();
                            return "Điều dưỡng được chọn hiện đang bị tạm đình chỉ nhận ca.";
                        }
                        newCgName = rs.getString("full_name");
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(activeShiftSql)) {
                    ps.setInt(1, newCaregiverId);
                    ps.setInt(2, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            conn.rollback();
                            return "Điều dưỡng này hiện đang Check-in trong một ca làm việc khác chưa hoàn tất.";
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(conflictSql)) {
                    ps.setInt(1, newCaregiverId);
                    ps.setInt(2, bookingId);
                    ps.setTimestamp(3, endTs);
                    ps.setTimestamp(4, startTs);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            conn.rollback();
                            return "Điều dưỡng này đã có ca khác trùng khung giờ.";
                        }
                    }
                }

                String cleanReason = (reason != null && !reason.isBlank())
                        ? reason.trim()
                        : "Điều phối viên thay đổi nhân sự theo tình huống vận hành";

                if (oldCaregiverId != null && oldCaregiverId != newCaregiverId) {
                    try (PreparedStatement psEx = conn.prepareStatement(exclInsertSql)) {
                        psEx.setInt(1, bookingId);
                        psEx.setInt(2, oldCaregiverId);
                        psEx.setString(3, cleanReason);
                        psEx.executeUpdate();
                    }
                    if (recordViolation) {
                        new CaregiverViolationDAO().recordViolationInTx(
                                conn, oldCaregiverId, bookingId, null,
                                normalizeViolationType(violationType, "NO_SHOW"),
                                "WARNING", null, cleanReason, handledByUserId);
                    }
                    insertNotification(conn, oldCaregiverId, bookingId, "STAFF_DISPATCH_REPLACED",
                            "Ca #" + bookingCode + " đã được chuyển điều phối",
                            "Điều phối viên đã chuyển ca #" + bookingCode + " sang nhân sự thay thế. Lý do: " + cleanReason,
                            "/caregiver/shifts");
                }

                try (PreparedStatement psUp = conn.prepareStatement(updateBookingSql)) {
                    psUp.setInt(1, newCaregiverId);
                    psUp.setInt(2, bookingId);
                    psUp.executeUpdate();
                }

                insertNotification(conn, newCaregiverId, bookingId, "STAFF_DISPATCH_ASSIGNED",
                        "Bạn được phân công ca #" + bookingCode,
                        "Điều phối viên vừa gán ca #" + bookingCode + " cho bạn. Vui lòng kiểm tra lịch và Check-in đúng giờ.",
                        "/caregiver/shifts");

                String custTitle = ("CANCELLED".equals(status) || oldCaregiverId != null)
                        ? "Đã điều phối điều dưỡng thay thế cho đơn #" + bookingCode
                        : "Đã phân công điều dưỡng cho đơn #" + bookingCode;
                insertNotification(conn, creatorUserId, bookingId, "STAFF_DISPATCH_CUSTOMER",
                        custTitle,
                        "Điều dưỡng " + newCgName + " sẽ phụ trách ca chăm sóc #" + bookingCode + " của gia đình.",
                        "/customer/appointments");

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
     * Thu hồi đơn đặt trước về chợ đơn (không ghi nhận vi phạm cho ĐD hiện tại).
     */
    public String unassignBackToMarket(int bookingId, String reason, boolean excludeCurrent) throws SQLException {
        return unassignBackToMarket(bookingId, reason, excludeCurrent, false, null, null);
    }

    /**
     * Thu hồi đơn đặt trước (SCHEDULED) về chợ đơn (WAIT_CAREGIVER_ACCEPT) trong Transaction:
     * chặn đơn INSTANT, chặn nếu đã nộp báo cáo sau ca hoặc quá giờ kết thúc; tùy chọn loại trừ & ghi vi phạm ĐD cũ.
     */
    public String unassignBackToMarket(int bookingId, String reason, boolean excludeCurrent,
                                       boolean recordViolation, String violationType, Integer handledByUserId)
            throws SQLException {
        String lockSql = "SELECT booking_code, booking_mode, booking_status, caregiver_id, start_time, end_time, "
                + "EXISTS (SELECT 1 FROM PostShiftReports psr WHERE psr.booking_id = Bookings.booking_id) AS has_report "
                + "FROM Bookings WHERE booking_id = ? FOR UPDATE";
        String exclSql = "INSERT INTO BookingExcludedCaregivers (booking_id, caregiver_id, cancel_reason, cancelled_at) "
                + "VALUES (?, ?, ?, NOW()) "
                + "ON DUPLICATE KEY UPDATE cancel_reason = VALUES(cancel_reason), cancelled_at = NOW()";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String bookingCode;
                String mode;
                String status;
                Integer oldCgId;
                Timestamp startTs;
                Timestamp endTs;
                boolean hasReport;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "Không tìm thấy đơn đặt lịch.";
                        }
                        bookingCode = rs.getString("booking_code");
                        mode = rs.getString("booking_mode");
                        status = rs.getString("booking_status");
                        int cg = rs.getInt("caregiver_id");
                        oldCgId = rs.wasNull() ? null : cg;
                        startTs = rs.getTimestamp("start_time");
                        endTs = rs.getTimestamp("end_time");
                        hasReport = rs.getBoolean("has_report");
                    }
                }

                if (oldCgId == null) {
                    conn.rollback();
                    return "Đơn này hiện chưa có điều dưỡng để thu hồi.";
                }
                if (!"SCHEDULED".equalsIgnoreCase(mode)) {
                    conn.rollback();
                    return "Chỉ đơn Đặt trước (SCHEDULED) mới được thu hồi về chợ đơn. Với đơn Đặt ngay, vui lòng đổi điều dưỡng hoặc hủy đơn.";
                }
                if ("COMPLETED".equals(status) || "CANCELLED".equals(status)) {
                    conn.rollback();
                    return "Không thể thu hồi đơn đã hoàn thành hoặc đã hủy.";
                }
                if (hasReport || "PENDING_FINAL_PAYMENT".equals(status) || "READY_TO_CHECKOUT".equals(status)) {
                    conn.rollback();
                    return "Không thể thu hồi về chợ đơn vì ca đã có báo cáo sau ca.";
                }
                if (endTs != null && endTs.getTime() <= System.currentTimeMillis()) {
                    conn.rollback();
                    return "Không thể thu hồi về chợ đơn vì ca đã quá giờ kết thúc.";
                }

                String cleanReason = (reason != null && !reason.isBlank())
                        ? reason.trim()
                        : "Nhân viên báo sự cố / bỏ ca — Điều phối viên thu hồi về chợ đơn";

                if (excludeCurrent) {
                    try (PreparedStatement psEx = conn.prepareStatement(exclSql)) {
                        psEx.setInt(1, bookingId);
                        psEx.setInt(2, oldCgId);
                        psEx.setString(3, cleanReason);
                        psEx.executeUpdate();
                    }
                }
                if (recordViolation) {
                    new CaregiverViolationDAO().recordViolationInTx(
                            conn, oldCgId, bookingId, null,
                            normalizeViolationType(violationType, "LATE_CANCEL"),
                            "WARNING", null, cleanReason, handledByUserId);
                }

                boolean futureScheduled = "SCHEDULED".equals(mode)
                        && startTs != null && startTs.getTime() > System.currentTimeMillis();
                String nextStatus = futureScheduled ? "WAIT_CAREGIVER_ACCEPT" : "SEARCHING_CAREGIVER";
                String upSql = futureScheduled
                        ? "UPDATE Bookings SET caregiver_id = NULL, accepted_at = NULL, checkin_time = NULL, checkin_method = NULL, checkin_lat = NULL, checkin_lng = NULL, booking_status = 'WAIT_CAREGIVER_ACCEPT' WHERE booking_id = ?"
                        : "UPDATE Bookings SET caregiver_id = NULL, accepted_at = NULL, checkin_time = NULL, checkin_method = NULL, checkin_lat = NULL, checkin_lng = NULL, booking_status = 'SEARCHING_CAREGIVER', search_expires_at = DATE_ADD(NOW(), INTERVAL 15 MINUTE) WHERE booking_id = ?";

                try (PreparedStatement psUp = conn.prepareStatement(upSql)) {
                    psUp.setInt(1, bookingId);
                    psUp.executeUpdate();
                }

                insertNotification(conn, oldCgId, bookingId, "STAFF_DISPATCH_UNASSIGNED",
                        "Đã thu hồi phân công ca #" + bookingCode,
                        "Điều phối viên đã gỡ phân công ca #" + bookingCode + " (" + cleanReason + "). Đơn đã chuyển sang " + nextStatus + ".",
                        "/caregiver/shifts");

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
     * Hủy đơn đặt ngay (INSTANT) do điều dưỡng gặp sự cố trong Transaction:
     * chuyển CANCELLED, hoàn điểm Loyalty, đánh dấu REFUND_REQUIRED nếu đã thanh toán và gửi thông báo.
     */
    public String cancelInstantOrderByStaff(int bookingId, String reason, boolean excludeCurrent) throws SQLException {
        String lockSql = "SELECT booking_code, booking_mode, booking_status, payment_status, "
                + "creator_user_id, caregiver_id, "
                + "EXISTS (SELECT 1 FROM PostShiftReports psr WHERE psr.booking_id = Bookings.booking_id) AS has_report "
                + "FROM Bookings WHERE booking_id = ? FOR UPDATE";
        String exclSql = "INSERT INTO BookingExcludedCaregivers (booking_id, caregiver_id, cancel_reason, cancelled_at) "
                + "VALUES (?, ?, ?, NOW()) "
                + "ON DUPLICATE KEY UPDATE cancel_reason = VALUES(cancel_reason), cancelled_at = NOW()";
        String cancelSql = "UPDATE Bookings SET booking_status = 'CANCELLED', "
                + "payment_status = IF(payment_status='PAID' AND total_amount>0,'REFUND_REQUIRED','UNPAID'), "
                + "caregiver_id = NULL, cancel_reason = ?, cancelled_at = NOW() "
                + "WHERE booking_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String bookingCode;
                String mode;
                String status;
                String paymentStatus;
                int creatorUserId;
                Integer oldCgId;
                boolean hasReport;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "Không tìm thấy đơn đặt lịch.";
                        }
                        bookingCode = rs.getString("booking_code");
                        mode = rs.getString("booking_mode");
                        status = rs.getString("booking_status");
                        paymentStatus = rs.getString("payment_status");
                        creatorUserId = rs.getInt("creator_user_id");
                        int cg = rs.getInt("caregiver_id");
                        oldCgId = rs.wasNull() ? null : cg;
                        hasReport = rs.getBoolean("has_report");
                    }
                }

                if (!"INSTANT".equalsIgnoreCase(mode)) {
                    conn.rollback();
                    return "Thao tác hủy nhanh chỉ áp dụng cho đơn Đặt ngay (INSTANT).";
                }
                if ("COMPLETED".equals(status) || "CANCELLED".equals(status)) {
                    conn.rollback();
                    return "Đơn này đã hoàn thành hoặc đã hủy trước đó.";
                }
                if (hasReport || "PENDING_FINAL_PAYMENT".equals(status) || "READY_TO_CHECKOUT".equals(status)) {
                    conn.rollback();
                    return "Không thể hủy đơn vì điều dưỡng đã nộp báo cáo sau ca.";
                }

                String cleanReason = (reason != null && !reason.isBlank())
                        ? reason.trim()
                        : "Hủy đơn Đặt ngay do điều dưỡng báo sự cố";

                if (oldCgId != null && excludeCurrent) {
                    try (PreparedStatement psEx = conn.prepareStatement(exclSql)) {
                        psEx.setInt(1, bookingId);
                        psEx.setInt(2, oldCgId);
                        psEx.setString(3, cleanReason);
                        psEx.executeUpdate();
                    }
                }

                try (PreparedStatement psCancel = conn.prepareStatement(cancelSql)) {
                    psCancel.setString(1, cleanReason);
                    psCancel.setInt(2, bookingId);
                    psCancel.executeUpdate();
                }

                if (oldCgId != null) {
                    insertNotification(conn, oldCgId, bookingId, "STAFF_DISPATCH_CANCELLED",
                            "Đơn Đặt ngay #" + bookingCode + " đã được hủy",
                            "Điều phối viên đã hủy đơn #" + bookingCode + " do sự cố: " + cleanReason,
                            "/caregiver/shifts");
                }

                String custMsg = "PAID".equals(paymentStatus)
                        ? "Đơn Đặt ngay #" + bookingCode + " đã được hủy do sự cố (" + cleanReason + "). Bộ phận CSKH sẽ liên hệ hoàn tiền cho quý khách."
                        : "Đơn Đặt ngay #" + bookingCode + " đã được hủy do sự cố (" + cleanReason + "). Quý khách có thể đặt lại lịch mới.";
                insertNotification(conn, creatorUserId, bookingId, "STAFF_DISPATCH_CANCELLED_CUST",
                        "Đơn Đặt ngay #" + bookingCode + " đã hủy do sự cố",
                        custMsg,
                        "/customer/appointments");

                LoyaltyService.settle(conn, BOOKING, bookingId);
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
     * Force-closes an overdue IN_PROGRESS shift when caregiver forgot to check out.
     * - If already PAID or markPaidExternal=true: marks COMPLETED (and PAID) with checkout_time = end_time.
     * - If UNPAID and markPaidExternal=false: moves to PENDING_FINAL_PAYMENT with checkout_time = end_time.
     */
    /**
     * Đóng cưỡng bức ca làm việc IN_PROGRESS đã quá giờ end_time (ĐD quên Check-out) trong Transaction:
     * ghi checkout_time, chốt COMPLETED (tính thù lao & cộng điểm Loyalty) nếu đã thanh toán hoặc chuyển PENDING_FINAL_PAYMENT.
     */
    public String forceCloseOverdueShift(int bookingId, String reason, boolean markPaidExternal) throws SQLException {
        String lockSql = "SELECT booking_code, booking_status, payment_status, creator_user_id, caregiver_id, "
                + "CASE WHEN end_time <= NOW() THEN 1 ELSE 0 END AS is_past_end_time "
                + "FROM Bookings WHERE booking_id = ? FOR UPDATE";
        String completeSql = "UPDATE Bookings "
                + "SET booking_status = 'COMPLETED', "
                + "gateway_paid = CASE WHEN payment_status = 'PAID' THEN gateway_paid ELSE total_amount END, "
                + "payment_status = 'PAID', "
                + "caregiver_payout=ROUND((total_amount+points_discount)*(100-COALESCE((SELECT rule_value FROM SystemRules WHERE rule_key='CAREGIVER_COMMISSION_PCT'),20))/100,2), "
                + "checkout_time = COALESCE(end_time, NOW()) "
                + "WHERE booking_id = ?";
        String pendingPaySql = "UPDATE Bookings "
                + "SET booking_status = 'PENDING_FINAL_PAYMENT', "
                + "checkout_time = COALESCE(end_time, NOW()) "
                + "WHERE booking_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String bookingCode;
                String status;
                String paymentStatus;
                int creatorUserId;
                Integer caregiverId;
                boolean pastEndTime;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "Không tìm thấy đơn đặt lịch.";
                        }
                        bookingCode = rs.getString("booking_code");
                        status = rs.getString("booking_status");
                        paymentStatus = rs.getString("payment_status");
                        creatorUserId = rs.getInt("creator_user_id");
                        int cg = rs.getInt("caregiver_id");
                        caregiverId = rs.wasNull() ? null : cg;
                        pastEndTime = rs.getInt("is_past_end_time") == 1;
                    }
                }

                if (!"IN_PROGRESS".equals(status)) {
                    conn.rollback();
                    return "Chỉ có thể đóng ca quá hạn cho đơn đang ở trạng thái Đang thực hiện.";
                }
                if (!pastEndTime) {
                    conn.rollback();
                    return "Ca làm việc này chưa quá giờ kết thúc.";
                }

                String cleanReason = (reason != null && !reason.isBlank())
                        ? reason.trim()
                        : "Đã xác minh hoàn thành ca — Đóng ca quá hạn do điều dưỡng quên Check-out";

                if (markPaidExternal && !"PAID".equals(paymentStatus) && PaymentDAO.pendingUntil(conn, bookingId) != null) {
                    conn.rollback();
                    return "Đang có giao dịch chờ xử lý. Vui lòng đối soát trước khi xác nhận đã thu tiền.";
                }
                boolean willComplete = "PAID".equals(paymentStatus) || markPaidExternal;
                try (PreparedStatement psUp = conn.prepareStatement(willComplete ? completeSql : pendingPaySql)) {
                    psUp.setInt(1, bookingId);
                    psUp.executeUpdate();
                }

                if (caregiverId != null) {
                    String cgMsg = willComplete
                            ? "Điều phối viên đã đóng ca quá hạn #" + bookingCode + " sang Đã hoàn thành. Lý do: " + cleanReason
                            : "Điều phối viên đã đóng ca quá hạn #" + bookingCode + " sang Chờ thanh toán cuối. Lý do: " + cleanReason;
                    insertNotification(conn, caregiverId, bookingId, "STAFF_FORCE_CLOSE_CG",
                            "Ca quá hạn #" + bookingCode + " đã được đóng bởi điều phối viên",
                            cgMsg,
                            "/caregiver/shifts");
                }

                String custMsg = willComplete
                        ? "Ca chăm sóc #" + bookingCode + " đã được điều phối viên xác nhận hoàn thành (" + cleanReason + "). Quý khách có thể đánh giá chất lượng dịch vụ."
                        : "Ca chăm sóc #" + bookingCode + " đã được chốt hoàn tất (" + cleanReason + "). Vui lòng hoàn tất thanh toán cuối cho đơn đặt lịch.";
                insertNotification(conn, creatorUserId, bookingId, "STAFF_FORCE_CLOSE_CUST",
                        willComplete ? "Ca #" + bookingCode + " đã được xác nhận hoàn thành" : "Ca #" + bookingCode + " chờ thanh toán cuối",
                        custMsg,
                        "/customer/appointments");

                LoyaltyService.settle(conn, BOOKING, bookingId);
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
     * Cancels an overdue un-checked-in booking (No-show / expired past end_time) for both SCHEDULED and INSTANT modes.
     * Marks PAID orders as REFUND_REQUIRED and optionally logs assigned caregiver in BookingExcludedCaregivers.
     */
    /**
     * Hủy đơn quá hạn chưa Check-in (No-show) mà không ghi nhận vi phạm cho ĐD.
     */
    public String cancelOverdueNoShowOrder(int bookingId, String reason, boolean excludeCurrent) throws SQLException {
        return cancelOverdueNoShowOrder(bookingId, reason, excludeCurrent, false, null, null);
    }

    /**
     * Hủy đơn quá hạn chưa Check-in (No-show) trong Transaction:
     * chuyển CANCELLED, hoàn điểm Loyalty, đẩy hàng đợi hoàn tiền nếu đã thanh toán, ghi loại trừ & tùy chọn ghi vi phạm NO_SHOW.
     */
    public String cancelOverdueNoShowOrder(int bookingId, String reason, boolean excludeCurrent,
                                           boolean recordViolation, String violationType, Integer handledByUserId)
            throws SQLException {
        String lockSql = "SELECT booking_code, booking_status, payment_status, creator_user_id, caregiver_id, "
                + "CASE WHEN end_time <= NOW() THEN 1 ELSE 0 END AS is_past_end_time "
                + "FROM Bookings WHERE booking_id = ? FOR UPDATE";
        String exclSql = "INSERT INTO BookingExcludedCaregivers (booking_id, caregiver_id, cancel_reason, cancelled_at) "
                + "VALUES (?, ?, ?, NOW()) "
                + "ON DUPLICATE KEY UPDATE cancel_reason = VALUES(cancel_reason), cancelled_at = NOW()";
        String cancelSql = "UPDATE Bookings SET booking_status = 'CANCELLED', "
                + "payment_status = IF(payment_status='PAID' AND total_amount>0,'REFUND_REQUIRED','UNPAID'), "
                + "caregiver_id = NULL, cancel_reason = ?, cancelled_at = NOW() "
                + "WHERE booking_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String bookingCode;
                String status;
                String paymentStatus;
                int creatorUserId;
                Integer oldCgId;
                boolean pastEndTime;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "Không tìm thấy đơn đặt lịch.";
                        }
                        bookingCode = rs.getString("booking_code");
                        status = rs.getString("booking_status");
                        paymentStatus = rs.getString("payment_status");
                        creatorUserId = rs.getInt("creator_user_id");
                        int cg = rs.getInt("caregiver_id");
                        oldCgId = rs.wasNull() ? null : cg;
                        pastEndTime = rs.getInt("is_past_end_time") == 1;
                    }
                }

                boolean isUncheckedIn = "SEARCHING_CAREGIVER".equals(status)
                        || "WAIT_CAREGIVER_ACCEPT".equals(status)
                        || "CONFIRMED".equals(status)
                        || "WAIT_REPLACEMENT_CONFIRM".equals(status)
                        || "CHECKIN_PENDING_OVERRIDE".equals(status);
                if (!isUncheckedIn) {
                    conn.rollback();
                    return "Chỉ có thể hủy đơn quá hạn cho các ca chưa từng Check-in.";
                }
                if (!pastEndTime) {
                    conn.rollback();
                    return "Đơn này chưa quá giờ kết thúc ca.";
                }

                String cleanReason = (reason != null && !reason.isBlank())
                        ? reason.trim()
                        : "Hủy đơn quá hạn do không Check-in / bỏ ca (No-show)";

                if (oldCgId != null && excludeCurrent) {
                    try (PreparedStatement psEx = conn.prepareStatement(exclSql)) {
                        psEx.setInt(1, bookingId);
                        psEx.setInt(2, oldCgId);
                        psEx.setString(3, cleanReason);
                        psEx.executeUpdate();
                    }
                }
                if (oldCgId != null && recordViolation) {
                    new CaregiverViolationDAO().recordViolationInTx(
                            conn, oldCgId, bookingId, null,
                            normalizeViolationType(violationType, "NO_SHOW"),
                            "WARNING", null, cleanReason, handledByUserId);
                }

                try (PreparedStatement psCancel = conn.prepareStatement(cancelSql)) {
                    psCancel.setString(1, cleanReason);
                    psCancel.setInt(2, bookingId);
                    psCancel.executeUpdate();
                }

                if (oldCgId != null) {
                    insertNotification(conn, oldCgId, bookingId, "STAFF_OVERDUE_CANCEL_CG",
                            "Đơn quá hạn #" + bookingCode + " đã bị hủy",
                            "Điều phối viên đã hủy đơn #" + bookingCode + " do quá giờ thực hiện chưa Check-in: " + cleanReason,
                            "/caregiver/shifts");
                }

                String custMsg = "PAID".equals(paymentStatus)
                        ? "Đơn #" + bookingCode + " đã được hủy do quá giờ thực hiện chưa Check-in (" + cleanReason + "). Bộ phận CSKH sẽ tiến hành hoàn tiền cho quý khách."
                        : "Đơn #" + bookingCode + " đã được hủy do quá giờ thực hiện (" + cleanReason + "). Quý khách có thể đặt lại lịch mới.";
                insertNotification(conn, creatorUserId, bookingId, "STAFF_OVERDUE_CANCEL_CUST",
                        "Đơn #" + bookingCode + " đã hủy do quá hạn thực hiện",
                        custMsg,
                        "/customer/appointments");

                LoyaltyService.settle(conn, BOOKING, bookingId);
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
     * Đếm tổng số bản ghi nhật ký loại trừ (BookingExcludedCaregivers) khớp bộ lọc ngày và từ khóa.
     */
    public int countExclusionLogs(LocalDate dateFilter, String keyword) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildExclusionWhere(dateFilter, keyword, params);
        String sql = "SELECT COUNT(*) "
                + "FROM BookingExcludedCaregivers bec "
                + "JOIN Bookings b ON bec.booking_id = b.booking_id "
                + "JOIN Users cg ON bec.caregiver_id = cg.user_id "
                + where;
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Lấy danh sách nhật ký điều dưỡng bỏ ca / bị loại trừ có phân trang (tab Nhật ký loại trừ).
     */
    public List<Map<String, Object>> getExclusionLogs(
            LocalDate dateFilter, String keyword, int page, int pageSize) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildExclusionWhere(dateFilter, keyword, params);

        String sql = "SELECT bec.booking_id, bec.caregiver_id, bec.cancel_reason, bec.cancelled_at, "
                + "b.booking_code, b.booking_status, s.service_name, "
                + "cg.full_name AS caregiver_name, cg.phone AS caregiver_phone "
                + "FROM BookingExcludedCaregivers bec "
                + "JOIN Bookings b ON bec.booking_id = b.booking_id "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN Users cg ON bec.caregiver_id = cg.user_id "
                + where
                + "ORDER BY bec.cancelled_at DESC LIMIT ? OFFSET ?";

        params.add(pageSize);
        params.add((page - 1) * pageSize);

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("bookingId", rs.getInt("booking_id"));
                    row.put("caregiverId", rs.getInt("caregiver_id"));
                    row.put("bookingCode", rs.getString("booking_code"));
                    row.put("bookingStatus", rs.getString("booking_status"));
                    row.put("serviceName", rs.getString("service_name"));
                    row.put("caregiverName", rs.getString("caregiver_name"));
                    row.put("caregiverPhone", rs.getString("caregiver_phone"));
                    row.put("cancelReason", rs.getString("cancel_reason"));
                    row.put("cancelledAt", rs.getTimestamp("cancelled_at"));
                    list.add(row);
                }
            }
        }
        return list;
    }

    /**
     * Xóa bản ghi loại trừ theo cặp (booking_id, caregiver_id) để mở khóa nhận lại đơn cho điều dưỡng.
     */
    public boolean removeExclusion(int bookingId, int caregiverId) throws SQLException {
        String sql = "DELETE FROM BookingExcludedCaregivers WHERE booking_id = ? AND caregiver_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Xây dựng mệnh đề WHERE động cho danh sách đơn điều phối theo tab, chế độ đặt, tiến độ SLA, ngày và từ khóa.
     */
    private String buildDispatchWhere(
            String tabFilter, String modeFilter, String slaFilter, LocalDate dateFilter,
            String keyword, List<Object> params) {
        StringBuilder sb = new StringBuilder("WHERE 1=1 ");
        if ("UNASSIGNED".equals(tabFilter)) {
            sb.append("AND b.booking_status IN ('SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT') ");
        } else if ("ASSIGNED".equals(tabFilter)) {
            sb.append("AND b.booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS') ");
        } else if ("CG_CANCELLED".equals(tabFilter)) {
            sb.append("AND ").append(CG_INCIDENT_CANCELLED_EXPR).append(' ');
        } else {
            sb.append("AND (b.booking_status IN (").append(DISPATCHABLE_STATUSES).append(") OR ")
              .append(CG_INCIDENT_CANCELLED_EXPR).append(") ");
        }

        if ("INSTANT".equals(modeFilter) || "SCHEDULED".equals(modeFilter)) {
            sb.append("AND b.booking_mode = ? ");
            params.add(modeFilter);
        }

        if (dateFilter != null) {
            sb.append("AND DATE(b.start_time) = ? ");
            params.add(Date.valueOf(dateFilter));
        }

        if ("LATE".equals(slaFilter)) {
            sb.append("AND ").append(LATE_SERVICE_EXPR).append(' ');
        } else if ("URGENT_SOON".equals(slaFilter)) {
            sb.append("AND b.booking_status != 'CANCELLED' AND b.start_time BETWEEN NOW() AND DATE_ADD(NOW(), INTERVAL 60 MINUTE) ");
        } else if ("CG_INCIDENT".equals(slaFilter)) {
            sb.append("AND (EXISTS (SELECT 1 FROM BookingExcludedCaregivers bec WHERE bec.booking_id = b.booking_id) OR ")
              .append(CG_INCIDENT_CANCELLED_EXPR).append(") ");
        }

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            sb.append("AND (b.booking_code LIKE ? OR cr.full_name LIKE ? OR cust.full_name LIKE ? "
                    + "OR cust.phone LIKE ? OR COALESCE(cg.full_name, '') LIKE ? OR b.pickup_address LIKE ?) ");
            for (int i = 0; i < 6; i++) {
                params.add(like);
            }
        }
        return sb.toString();
    }

    /**
     * Xây dựng mệnh đề WHERE động cho tab Nhật ký loại trừ theo ngày và từ khóa.
     */
    private String buildExclusionWhere(LocalDate dateFilter, String keyword, List<Object> params) {
        StringBuilder sb = new StringBuilder("WHERE 1=1 ");
        if (dateFilter != null) {
            sb.append("AND DATE(bec.cancelled_at) = ? ");
            params.add(Date.valueOf(dateFilter));
        }
        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            sb.append("AND (b.booking_code LIKE ? OR cg.full_name LIKE ? OR COALESCE(bec.cancel_reason, '') LIKE ?) ");
            params.add(like);
            params.add(like);
            params.add(like);
        }
        return sb.toString();
    }

    /**
     * Gắn lần lượt danh sách tham số (Date, Integer, String) vào PreparedStatement.
     */
    private void bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object val = params.get(i);
            if (val instanceof Date d) {
                ps.setDate(i + 1, d);
            } else if (val instanceof Integer iv) {
                ps.setInt(i + 1, iv);
            } else {
                ps.setString(i + 1, String.valueOf(val));
            }
        }
    }

    /**
     * Chuẩn hóa mã loại vi phạm theo whitelist (trả về fallback nếu null hoặc không hợp lệ).
     */
    private String normalizeViolationType(String raw, String fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return switch (raw.trim().toUpperCase()) {
            case "NO_SHOW", "FAKE_EVV", "LATE_CANCEL", "CUSTOMER_COMPLAINT" -> raw.trim().toUpperCase();
            default -> fallback;
        };
    }

    /**
     * Chèn một bản ghi thông báo mới vào bảng Notifications trong cùng Connection Transaction.
     */
    private void insertNotification(Connection conn, int userId, int bookingId,
                                    String type, String title, String message, String actionUrl)
            throws SQLException {
        String sql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, bookingId);
            ps.setString(3, type);
            ps.setString(4, title.length() > 150 ? title.substring(0, 150) : title);
            ps.setString(5, message.length() > 500 ? message.substring(0, 500) : message);
            ps.setString(6, actionUrl);
            ps.executeUpdate();
        }
    }
}
