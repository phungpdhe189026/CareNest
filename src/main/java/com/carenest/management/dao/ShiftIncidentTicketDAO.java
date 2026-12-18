package com.carenest.management.dao;

import com.carenest.common.DbContext;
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
 * JDBC data access for customer-reported check-in/check-out &amp; attendance incidents
 * stored in {@code SupportTickets} ({@code EVV_MISMATCH} / {@code SHIFT_INCIDENT}).
 */
public class ShiftIncidentTicketDAO {

    private static final String ALLOWED_TICKET_TYPES_SQL = "'EVV_MISMATCH', 'SHIFT_INCIDENT'";
    private static final String REPORTABLE_BOOKING_STATUSES_SQL =
            "'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT', 'COMPLETED'";

    public enum SubmitOutcome {
        CREATED,
        ALREADY_OPEN,
        NOT_ELIGIBLE
    }

    /**
     * Creates an incident ticket in {@code SupportTickets} for a booking that has already been
     * checked in or checked out, notifying active {@code STAFF} users.
     */
    public SubmitOutcome submitCustomerIncident(int bookingId, int customerUserId,
                                                String ticketType, String description) throws SQLException {
        String resolvedType = "SHIFT_INCIDENT".equals(ticketType) ? "SHIFT_INCIDENT" : "EVV_MISMATCH";
        String cleanDesc = description != null ? description.trim() : "";
        if (cleanDesc.length() > 1000) {
            cleanDesc = cleanDesc.substring(0, 1000);
        }

        String verifySql = "SELECT b.booking_code, b.booking_status "
                + "FROM Bookings b "
                + "LEFT JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "WHERE b.booking_id = ? "
                + "  AND (b.creator_user_id = ? OR b.payer_user_id = ? OR r.elderly_user_id = ? OR r.guardian_user_id = ?) "
                + "  AND (b.booking_status IN (" + REPORTABLE_BOOKING_STATUSES_SQL + ") OR b.checkin_time IS NOT NULL) "
                + "FOR UPDATE";
        String openCheckSql = "SELECT 1 FROM SupportTickets t "
                + "WHERE t.booking_id = ? "
                + "  AND " + ticketTypesPredicate() + " "
                + "  AND t.status IN ('OPEN', 'IN_PROGRESS') LIMIT 1";
        String insertSql = "INSERT INTO SupportTickets (booking_id, customer_user_id, ticket_type, description, status) "
                + "VALUES (?, ?, ?, ?, 'OPEN')";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String bookingCode = null;
                try (PreparedStatement ps = conn.prepareStatement(verifySql)) {
                    ps.setInt(1, bookingId);
                    ps.setInt(2, customerUserId);
                    ps.setInt(3, customerUserId);
                    ps.setInt(4, customerUserId);
                    ps.setInt(5, customerUserId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            bookingCode = rs.getString("booking_code");
                        }
                    }
                }
                if (bookingCode == null) {
                    conn.rollback();
                    return SubmitOutcome.NOT_ELIGIBLE;
                }

                try (PreparedStatement psOpen = conn.prepareStatement(openCheckSql)) {
                    psOpen.setInt(1, bookingId);
                    try (ResultSet rs = psOpen.executeQuery()) {
                        if (rs.next()) {
                            conn.rollback();
                            return SubmitOutcome.ALREADY_OPEN;
                        }
                    }
                }

                try (PreparedStatement psIns = conn.prepareStatement(insertSql)) {
                    psIns.setInt(1, bookingId);
                    psIns.setInt(2, customerUserId);
                    psIns.setString(3, resolvedType);
                    psIns.setString(4, cleanDesc);
                    psIns.executeUpdate();
                }

                notifyActiveStaff(conn, bookingId,
                        "Sự cố mới ở đơn #" + bookingCode,
                        "Khách hàng báo cáo sự cố Check-in/Check-out: " + truncate(cleanDesc, 220),
                        "/staff/incidents?tab=tickets");

                conn.commit();
                return SubmitOutcome.CREATED;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Lists customer-reported check-in/check-out &amp; attendance tickets for Staff review.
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
                Map<String, Object> row = new HashMap<>();
                row.put("ticketId", rs.getInt("ticket_id"));
                int bId = rs.getInt("booking_id");
                row.put("bookingId", rs.wasNull() ? null : bId);
                row.put("customerUserId", rs.getInt("customer_user_id"));
                row.put("ticketType", rs.getString("ticket_type"));
                row.put("description", rs.getString("description"));
                row.put("status", rs.getString("status"));
                row.put("staffReply", rs.getString("staff_reply"));
                row.put("createdAt", rs.getTimestamp("created_at"));
                row.put("resolvedAt", rs.getTimestamp("resolved_at"));
                row.put("bookingCode", rs.getString("booking_code"));
                int cgId = rs.getInt("caregiver_id");
                row.put("caregiverId", rs.wasNull() ? null : cgId);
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
                list.add(row);
            }
        }
        return list;
    }

    /**
     * Marks a ticket as {@code RESOLVED} with Staff response and notifies the reporting customer.
     */
    public boolean resolveTicket(int ticketId, int staffId, String staffReply) throws SQLException {
        return resolveTicketWithOptionalPenalty(ticketId, staffId, staffReply, false, null, null, null, null);
    }

    /**
     * Marks a ticket as {@code RESOLVED} and optionally records a verified caregiver violation
     * in {@code CaregiverViolations} within the same database transaction.
     */
    public boolean resolveTicketWithOptionalPenalty(
            int ticketId,
            int staffId,
            String staffReply,
            boolean recordViolation,
            String violationType,
            String actionTaken,
            Integer suspendDays,
            String violationReason) throws SQLException {
        String cleanReply = (staffReply != null && !staffReply.isBlank())
                ? staffReply.trim()
                : "CSKH đã tiếp nhận, kiểm tra và xử lý sự cố với điều dưỡng.";
        if (cleanReply.length() > 1000) {
            cleanReply = cleanReply.substring(0, 1000);
        }

        String lockSql = "SELECT t.customer_user_id, t.booking_id, t.status, b.booking_code, b.caregiver_id "
                + "FROM SupportTickets t "
                + "LEFT JOIN Bookings b ON t.booking_id = b.booking_id "
                + "WHERE t.ticket_id = ? AND " + ticketTypesPredicate() + " FOR UPDATE";
        String updateSql = "UPDATE SupportTickets "
                + "SET status = 'RESOLVED', assigned_staff_id = ?, staff_reply = ?, resolved_at = NOW() "
                + "WHERE ticket_id = ? AND status IN ('OPEN', 'IN_PROGRESS')";
        String notifySql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, 'TICKET_RESOLVED', ?, ?, '/customer/appointments')";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer customerId = null;
                Integer bookingId = null;
                Integer caregiverId = null;
                String status = null;
                String bookingCode = null;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, ticketId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            customerId = rs.getInt("customer_user_id");
                            int bid = rs.getInt("booking_id");
                            bookingId = rs.wasNull() ? null : bid;
                            int cid = rs.getInt("caregiver_id");
                            caregiverId = rs.wasNull() ? null : cid;
                            status = rs.getString("status");
                            bookingCode = rs.getString("booking_code");
                        }
                    }
                }
                if (customerId == null || (!"OPEN".equals(status) && !"IN_PROGRESS".equals(status))) {
                    conn.rollback();
                    return false;
                }

                try (PreparedStatement psUp = conn.prepareStatement(updateSql)) {
                    psUp.setInt(1, staffId);
                    psUp.setString(2, cleanReply);
                    psUp.setInt(3, ticketId);
                    if (psUp.executeUpdate() <= 0) {
                        conn.rollback();
                        return false;
                    }
                }

                if (recordViolation && caregiverId != null && caregiverId > 0) {
                    String finalReason = (violationReason != null && !violationReason.isBlank())
                            ? violationReason.trim()
                            : cleanReply;
                    CaregiverViolationDAO violationDAO = new CaregiverViolationDAO();
                    violationDAO.recordViolationInTx(
                            conn, caregiverId, bookingId, ticketId,
                            violationType, actionTaken, suspendDays, finalReason, staffId);
                }

                try (PreparedStatement psNoti = conn.prepareStatement(notifySql)) {
                    psNoti.setInt(1, customerId);
                    if (bookingId != null) {
                        psNoti.setInt(2, bookingId);
                    } else {
                        psNoti.setNull(2, java.sql.Types.INTEGER);
                    }
                    String codeLabel = bookingCode != null ? ("#" + bookingCode) : "";
                    psNoti.setString(3, "CSKH đã xử lý sự cố đơn " + codeLabel);
                    psNoti.setString(4, truncate(cleanReply, 450));
                    psNoti.executeUpdate();
                }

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

    private void notifyActiveStaff(Connection conn, Integer bookingId, String title,
                                   String message, String actionUrl) throws SQLException {
        List<Integer> staffIds = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT user_id FROM Users WHERE role = 'STAFF' AND status = 'ACTIVE'");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                staffIds.add(rs.getInt("user_id"));
            }
        }
        if (staffIds.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, 'EVV_INCIDENT_REPORTED', ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int staffId : staffIds) {
                ps.setInt(1, staffId);
                if (bookingId != null) {
                    ps.setInt(2, bookingId);
                } else {
                    ps.setNull(2, java.sql.Types.INTEGER);
                }
                ps.setString(3, truncate(title, 150));
                ps.setString(4, truncate(message, 500));
                ps.setString(5, actionUrl);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /**
     * Counts pending Staff refund bookings plus open/in-progress shift incident tickets.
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

    private static String ticketTypesPredicate() {
        return "t.ticket_type IN (" + ALLOWED_TICKET_TYPES_SQL + ")";
    }

    private static String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLen ? text : text.substring(0, maxLen);
    }
}
