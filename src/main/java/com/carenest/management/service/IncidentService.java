package com.carenest.management.service;

import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.service.NotificationService;
import com.carenest.common.util.DbTransaction;
import com.carenest.management.dao.CaregiverViolationDAO;
import com.carenest.management.dao.ShiftIncidentTicketDAO;
import com.carenest.management.dao.ShiftIncidentTicketDAO.TicketLockSnapshot;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Service layer for Staff Payment Incidents &amp; Customer EVV/Shift Incident Tickets
 * ({@code /staff/incidents}, {@code /customer/report-incident}).
 */
public class IncidentService {

    public static final int MIN_OTHER_INCIDENT_DETAIL_LENGTH = 5;
    private static final int MAX_TICKET_DESCRIPTION_LEN = 1000;
    private static final int MAX_STAFF_REPLY_LEN = 1000;
    private static final String DEFAULT_STAFF_REPLY =
            "CSKH đã tiếp nhận, kiểm tra và xử lý sự cố với điều dưỡng.";

    @FunctionalInterface
    interface ViolationRecorder {
        void recordInTx(Connection conn, int caregiverId, Integer bookingId, int ticketId,
                        String violationType, String actionTaken, Integer suspendDays,
                        String reason, int staffId) throws SQLException;
    }

    private final BookingDAO bookingDAO;
    private final ShiftIncidentTicketDAO ticketDAO;
    private final NotificationService notificationService;
    private final ViolationRecorder violationRecorder;
    private final DbTransaction tx;

    public IncidentService() {
        this(
                new BookingDAO(),
                new ShiftIncidentTicketDAO(),
                new NotificationService(),
                new CaregiverViolationDAO()::recordViolationInTx,
                new DbTransaction());
    }

    IncidentService(BookingDAO bookingDAO, ShiftIncidentTicketDAO ticketDAO,
                    NotificationService notificationService, ViolationRecorder violationRecorder) {
        this(bookingDAO, ticketDAO, notificationService, violationRecorder, new DbTransaction());
    }

    IncidentService(BookingDAO bookingDAO, ShiftIncidentTicketDAO ticketDAO,
                    NotificationService notificationService, ViolationRecorder violationRecorder,
                    DbTransaction tx) {
        this.bookingDAO = bookingDAO;
        this.ticketDAO = ticketDAO;
        this.notificationService = notificationService;
        this.violationRecorder = violationRecorder;
        this.tx = tx;
    }

    /**
     * Lấy danh sách các đơn đã hủy nhưng có phát sinh thanh toán cần Staff đối soát hoàn tiền.
     */
    public List<Map<String, Object>> getCancelledPaidIncidents() throws SQLException {
        return bookingDAO.getCancelledPaidBookings();
    }

    /**
     * Đánh dấu một đơn hủy đã hoàn tiền ngoài hệ thống (REFUNDED_EXTERNAL).
     */
    public boolean resolveIncident(int bookingId) throws SQLException {
        return bookingId > 0 && bookingDAO.markIncidentResolved(bookingId);
    }

    /**
     * Lấy toàn bộ danh sách phiếu khiếu nại / sự cố ca làm việc của khách hàng.
     */
    public List<Map<String, Object>> listShiftIncidentTickets() throws SQLException {
        return ticketDAO.listShiftIncidentTickets();
    }

    /**
     * Đóng phiếu khiếu nại (RESOLVED) mà không ghi nhận vi phạm cho điều dưỡng.
     */
    public boolean resolveShiftIncidentTicket(int ticketId, int staffId, String reply) throws SQLException {
        return resolveShiftIncidentTicketWithPenalty(ticketId, staffId, reply, false, null, null, null, null);
    }

    /**
     * Xử lý và đóng phiếu khiếu nại trong cùng một Transaction: khóa dòng ticket, đánh dấu RESOLVED,
     * tùy chọn ghi nhận vi phạm bậc thang cho điều dưỡng và gửi thông báo kết quả về cho khách hàng.
     */
    public boolean resolveShiftIncidentTicketWithPenalty(
            int ticketId,
            int staffId,
            String reply,
            boolean recordViolation,
            String rawViolationType,
            String rawActionTaken,
            String rawSuspendDays,
            String violationReason) throws SQLException {
        if (ticketId <= 0 || staffId <= 0) {
            return false;
        }
        String cleanReply = normalizeReply(reply);
        String violationType = normalizeViolationType(rawViolationType);
        String actionTaken = normalizeActionTaken(rawActionTaken);
        Integer suspendDays = parsePositiveIntOrNull(rawSuspendDays);

        return tx.run(conn -> {
            TicketLockSnapshot snap = ticketDAO.lockTicketForResolve(conn, ticketId);
            if (snap == null || (!"OPEN".equals(snap.status()) && !"IN_PROGRESS".equals(snap.status()))) {
                conn.rollback();
                return false;
            }
            if (!ticketDAO.markTicketResolved(conn, ticketId, staffId, cleanReply)) {
                conn.rollback();
                return false;
            }
            if (recordViolation && snap.caregiverId() != null && snap.caregiverId() > 0) {
                String finalReason = (violationReason != null && !violationReason.isBlank())
                        ? violationReason.trim()
                        : cleanReply;
                violationRecorder.recordInTx(
                        conn, snap.caregiverId(), snap.bookingId(), ticketId,
                        violationType, actionTaken, suspendDays, finalReason, staffId);
            }
            String codeLabel = snap.bookingCode() != null ? ("#" + snap.bookingCode()) : "";
            notificationService.notifyUser(
                    conn, snap.customerUserId(), snap.bookingId(), "TICKET_RESOLVED",
                    "CSKH đã xử lý sự cố đơn " + codeLabel,
                    truncate(cleanReply, 450), "/customer/appointments");
            return true;
        });
    }

    /**
     * Đếm tổng số sự cố/khiếu nại đang chờ Staff xử lý (dùng hiển thị badge đỏ trên menu).
     */
    public int countPendingStaffIncidents() throws SQLException {
        return ticketDAO.countPendingStaffIncidents();
    }

    /**
     * Validate và tiếp nhận khiếu nại sự cố ca làm từ khách hàng (/customer/report-incident):
     * kiểm tra loại sự cố, độ dài chi tiết, quyền sở hữu & hạn 24h sau COMPLETED, chặn gửi trùng
     * ticket đang mở, lưu SupportTickets và gửi thông báo tới các Staff đang hoạt động.
     */
    public CustomerIncidentResult submitCustomerIncident(Integer bookingId, int customerUserId,
                                                       String category, String details) throws SQLException {
        if (bookingId == null || bookingId <= 0 || customerUserId <= 0) {
            return new CustomerIncidentResult(false, "invalid");
        }
        String cleanDetails = details != null ? details.trim() : "";

        String ticketType;
        String baseSummary;
        if ("NOT_ARRIVED_CHECKIN".equals(category)) {
            ticketType = "EVV_MISMATCH";
            baseSummary = "Điều dưỡng báo đã đến nhưng thực tế chưa thấy tới nơi";
        } else if ("NOT_ARRIVED_CHECKOUT".equals(category)) {
            ticketType = "EVV_MISMATCH";
            baseSummary = "Điều dưỡng báo đã xong ca nhưng chưa tới / chưa làm xong";
        } else if ("OTHER".equals(category)) {
            ticketType = "SHIFT_INCIDENT";
            baseSummary = "Sự cố dịch vụ trong ca chăm sóc";
        } else {
            return new CustomerIncidentResult(false, "invalid");
        }

        if ("OTHER".equals(category) && cleanDetails.length() < MIN_OTHER_INCIDENT_DETAIL_LENGTH) {
            return new CustomerIncidentResult(false, "missing_details");
        }

        String rawDesc = cleanDetails.isEmpty() ? baseSummary : (baseSummary + " — " + cleanDetails);
        String cleanDesc = truncate(rawDesc, MAX_TICKET_DESCRIPTION_LEN);
        String resolvedType = "SHIFT_INCIDENT".equals(ticketType) ? "SHIFT_INCIDENT" : "EVV_MISMATCH";

        return tx.run(conn -> {
            String bookingCode = ticketDAO.lockEligibleBookingCode(conn, bookingId, customerUserId);
            if (bookingCode == null) {
                conn.rollback();
                return new CustomerIncidentResult(false, "not_eligible");
            }
            if (ticketDAO.hasOpenIncidentTicket(conn, bookingId)) {
                conn.rollback();
                return new CustomerIncidentResult(false, "already_open");
            }
            ticketDAO.insertTicket(conn, bookingId, customerUserId, resolvedType, cleanDesc);
            notificationService.notifyActiveStaff(
                    conn, bookingId, "EVV_INCIDENT_REPORTED",
                    "Sự cố mới ở đơn #" + bookingCode,
                    "Khách hàng báo cáo sự cố Check-in/Check-out: " + truncate(cleanDesc, 220),
                    "/staff/incidents?tab=tickets");
            return new CustomerIncidentResult(true, null);
        });
    }

    /**
     * Chuẩn hóa nội dung phản hồi của Staff (dùng câu mặc định nếu bỏ trống, giới hạn tối đa 1000 ký tự).
     */
    private String normalizeReply(String reply) {
        String clean = (reply != null && !reply.isBlank()) ? reply.trim() : DEFAULT_STAFF_REPLY;
        return truncate(clean, MAX_STAFF_REPLY_LEN);
    }

    /**
     * Chuẩn hóa mã loại vi phạm theo whitelist (NO_SHOW, FAKE_EVV, LATE_CANCEL, CUSTOMER_COMPLAINT).
     */
    private String normalizeViolationType(String rawViolationType) {
        if (rawViolationType == null) {
            return "CUSTOMER_COMPLAINT";
        }
        String upper = rawViolationType.trim().toUpperCase();
        return switch (upper) {
            case "NO_SHOW", "FAKE_EVV", "LATE_CANCEL", "CUSTOMER_COMPLAINT" -> upper;
            default -> "CUSTOMER_COMPLAINT";
        };
    }

    /**
     * Chuẩn hóa mức xử lý vi phạm theo whitelist (WARNING, TEMP_SUSPEND, PERMANENT_BLOCK).
     */
    private String normalizeActionTaken(String rawActionTaken) {
        if (rawActionTaken == null) {
            return "WARNING";
        }
        String upper = rawActionTaken.trim().toUpperCase();
        return switch (upper) {
            case "WARNING", "TEMP_SUSPEND", "PERMANENT_BLOCK" -> upper;
            default -> "WARNING";
        };
    }

    /**
     * Parse số ngày tạm đình chỉ sang số nguyên dương; trả về null nếu rỗng hoặc không hợp lệ.
     */
    private Integer parsePositiveIntOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /**
     * Cắt chuỗi an toàn không vượt quá độ dài tối đa maxLen.
     */
    private static String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLen ? text : text.substring(0, maxLen);
    }

    public record CustomerIncidentResult(boolean created, String errorCode) {
    }
}
