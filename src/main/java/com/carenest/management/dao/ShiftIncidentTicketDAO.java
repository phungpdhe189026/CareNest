package com.carenest.management.dao;

import com.carenest.common.DbContext;
import com.carenest.common.util.JdbcHelper;
import com.carenest.common.util.ShiftTimeUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure JDBC data access for customer-reported check-in/check-out &amp; attendance incidents
 * stored in {@code SupportTickets} ({@code EVV_MISMATCH} / {@code SHIFT_INCIDENT}).
 * Validation, transaction orchestration, violation coordination, and notifications live in
 * {@link com.carenest.management.service.IncidentService}.
 */
public class ShiftIncidentTicketDAO {

    private static final String ALLOWED_TICKET_TYPES_SQL = "'EVV_MISMATCH', 'SHIFT_INCIDENT'";
    private static final String REPORTABLE_BOOKING_STATUSES_SQL =
            "'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT', 'COMPLETED'";

    /**
     * Locked support ticket snapshot returned before staff resolution.
     */
    public record TicketLockSnapshot(
            int customerUserId,
            Integer bookingId,
            Integer caregiverId,
            String status,
            String bookingCode) {
    }

    /**
     * Khóa dòng (FOR UPDATE) đơn đặt lịch thuộc quyền sở hữu của khách hàng nếu đủ điều kiện báo sự cố
     * (đã check-in/đang chạy hoặc COMPLETED chưa quá 24 giờ), trả về booking_code hoặc null nếu không hợp lệ.
     */
    public String lockEligibleBookingCode(Connection conn, int bookingId, int customerUserId) throws SQLException {
        String verifySql = "SELECT b.booking_code "
                + "FROM Bookings b "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE b.booking_id = ? "
                + "  AND (b.creator_user_id = ? OR b.payer_user_id = ? OR r.elderly_user_id = ? OR r.guardian_user_id = ?) "
                + "  AND (b.booking_status IN (" + REPORTABLE_BOOKING_STATUSES_SQL + ") OR b.checkin_time IS NOT NULL) "
                + "  AND NOT (b.booking_status = 'COMPLETED' AND COALESCE(b.checkout_time, b.end_time) < DATE_SUB(NOW(), INTERVAL 24 HOUR)) "
                + "FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(verifySql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, customerUserId);
            ps.setInt(3, customerUserId);
            ps.setInt(4, customerUserId);
            ps.setInt(5, customerUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("booking_code") : null;
            }
        }
    }

    /**
     * Kiểm tra đơn đặt lịch đã có phiếu khiếu nại EVV/sự cố nào đang mở (OPEN/IN_PROGRESS) hay chưa để chặn gửi trùng.
     */
    public boolean hasOpenIncidentTicket(Connection conn, int bookingId) throws SQLException {
        String sql = "SELECT 1 FROM SupportTickets t "
                + "WHERE t.booking_id = ? "
                + "  AND " + ticketTypesPredicate() + " "
                + "  AND t.status IN ('OPEN', 'IN_PROGRESS') LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Tạo mới một bản ghi phiếu khiếu nại trạng thái OPEN trong bảng SupportTickets.
     */
    public void insertTicket(Connection conn, int bookingId, int customerUserId,
                             String ticketType, String description) throws SQLException {
        String sql = "INSERT INTO SupportTickets (booking_id, customer_user_id, ticket_type, description, status) "
                + "VALUES (?, ?, ?, ?, 'OPEN')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, customerUserId);
            ps.setString(3, ticketType);
            ps.setString(4, description);
            ps.executeUpdate();
        }
    }

    /**
     * Lấy danh sách phiếu khiếu nại sự cố ca làm việc của khách hàng (ưu tiên OPEN/IN_PROGRESS lên đầu) cho màn Staff.
     */
    public List<Map<String, Object>> listShiftIncidentTickets() throws SQLException {
        String sql = "SELECT t.ticket_id, t.booking_id, t.customer_user_id, t.ticket_type, t.description, "
                + "t.status, t.assigned_staff_id, t.staff_reply, t.created_at, t.resolved_at, "
                + "b.booking_code, b.booking_status, b.caregiver_id, b.start_time, b.end_time, b.checkin_time, "
                + "b.checkout_time, b.checkin_method, b.early_checkin_reason, b.pickup_address, "
                + "s.service_name, r.full_name AS recipient_name, "
                + "cu.full_name AS customer_name, cu.phone AS customer_phone, "
                + "cg.full_name AS caregiver_name, cg.phone AS caregiver_phone, "
                + "stf.full_name AS staff_name, "
                + "(SELECT cv.action_taken FROM CaregiverViolations cv WHERE cv.ticket_id = t.ticket_id AND cv.status = 'ACTIVE' ORDER BY cv.violation_id DESC LIMIT 1) AS violation_action "
                + "FROM SupportTickets t "
                + "LEFT JOIN Bookings b ON t.booking_id = b.booking_id "
                + "LEFT JOIN Services s ON b.service_id = s.service_id "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "LEFT JOIN Users cu ON t.customer_user_id = cu.user_id "
                + "LEFT JOIN Users cg ON b.caregiver_id = cg.user_id "
                + "LEFT JOIN Users stf ON t.assigned_staff_id = stf.user_id "
                + "WHERE " + ticketTypesPredicate() + " "
                + "ORDER BY FIELD(t.status, 'OPEN', 'IN_PROGRESS', 'RESOLVED'), t.created_at DESC";

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapTicketRow(rs));
            }
        }
        return list;
    }

    /**
     * Khóa dòng (FOR UPDATE) phiếu khiếu nại trong Transaction trước khi Staff đánh dấu xử lý.
     */
    public TicketLockSnapshot lockTicketForResolve(Connection conn, int ticketId) throws SQLException {
        String lockSql = "SELECT t.customer_user_id, t.booking_id, t.status, b.booking_code, b.caregiver_id "
                + "FROM SupportTickets t "
                + "LEFT JOIN Bookings b ON t.booking_id = b.booking_id "
                + "WHERE t.ticket_id = ? AND " + ticketTypesPredicate() + " FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
            ps.setInt(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new TicketLockSnapshot(
                        rs.getInt("customer_user_id"),
                        JdbcHelper.getNullableInt(rs, "booking_id"),
                        JdbcHelper.getNullableInt(rs, "caregiver_id"),
                        rs.getString("status"),
                        rs.getString("booking_code"));
            }
        }
    }

    /**
     * Cập nhật phiếu khiếu nại từ OPEN/IN_PROGRESS sang RESOLVED kèm nhân viên xử lý, phản hồi và thời gian đóng.
     */
    public boolean markTicketResolved(Connection conn, int ticketId, int staffId, String staffReply)
            throws SQLException {
        String updateSql = "UPDATE SupportTickets "
                + "SET status = 'RESOLVED', assigned_staff_id = ?, staff_reply = ?, resolved_at = NOW() "
                + "WHERE ticket_id = ? AND status IN ('OPEN', 'IN_PROGRESS')";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setInt(1, staffId);
            ps.setString(2, staffReply);
            ps.setInt(3, ticketId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Đếm tổng số đơn hủy cần hoàn tiền cộng với số phiếu khiếu nại chưa xử lý để hiển thị badge trên thanh menu Staff.
     */
    public int countPendingStaffIncidents() throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM Bookings WHERE booking_status = 'CANCELLED' AND payment_status IN ('PAID', 'REFUND_REQUIRED')) "
                + "+ (SELECT COUNT(*) FROM SupportTickets t WHERE " + ticketTypesPredicate()
                + " AND t.status IN ('OPEN', 'IN_PROGRESS'))";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Ánh xạ một dòng ResultSet truy vấn SupportTickets (JOIN Bookings/Users/Services) sang Map trả về cho tầng View.
     */
    private Map<String, Object> mapTicketRow(ResultSet rs) throws SQLException {
        Map<String, Object> row = new HashMap<>();
        row.put("ticketId", rs.getInt("ticket_id"));
        row.put("bookingId", JdbcHelper.getNullableInt(rs, "booking_id"));
        row.put("customerUserId", rs.getInt("customer_user_id"));
        row.put("ticketType", rs.getString("ticket_type"));
        row.put("description", rs.getString("description"));
        row.put("status", rs.getString("status"));
        row.put("staffReply", rs.getString("staff_reply"));
        row.put("createdAt", rs.getTimestamp("created_at"));
        row.put("resolvedAt", rs.getTimestamp("resolved_at"));
        row.put("bookingCode", rs.getString("booking_code"));
        row.put("caregiverId", JdbcHelper.getNullableInt(rs, "caregiver_id"));
        String vAction = rs.getString("violation_action");
        row.put("violationAction", vAction);
        row.put("violationActionLabel", vAction != null ? CaregiverViolationDAO.toActionLabel(vAction) : null);
        String bookingStatus = rs.getString("booking_status");
        row.put("bookingStatus", bookingStatus);
        row.put("bookingStatusDisplay", ShiftTimeUtil.formatBookingStatus(bookingStatus));
        row.put("startTime", rs.getTimestamp("start_time"));
        row.put("endTime", rs.getTimestamp("end_time"));
        Timestamp ci = rs.getTimestamp("checkin_time");
        Timestamp co = rs.getTimestamp("checkout_time");
        row.put("checkinTime", ci);
        row.put("checkoutTime", co);
        row.put("checkinMethodDisplay", ShiftTimeUtil.formatCheckinMethod(rs.getString("checkin_method")));
        row.put("earlyCheckinReason", rs.getString("early_checkin_reason"));
        row.put("pickupAddress", rs.getString("pickup_address"));
        row.put("serviceName", rs.getString("service_name"));
        row.put("recipientName", rs.getString("recipient_name"));
        row.put("customerName", rs.getString("customer_name"));
        row.put("customerPhone", rs.getString("customer_phone"));
        row.put("caregiverName", rs.getString("caregiver_name"));
        row.put("caregiverPhone", rs.getString("caregiver_phone"));
        row.put("staffName", rs.getString("staff_name"));
        return row;
    }

    /**
     * Trả về điều kiện SQL lọc đúng các loại phiếu sự cố ca làm (EVV_MISMATCH, SHIFT_INCIDENT).
     */
    private static String ticketTypesPredicate() {
        return "t.ticket_type IN (" + ALLOWED_TICKET_TYPES_SQL + ")";
    }
}
