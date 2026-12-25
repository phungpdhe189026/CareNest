package com.carenest.management.dao;

import com.carenest.common.DbContext;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC DAO for {@code CaregiverViolations}, tiered caregiver penalties
 * (WARNING -> TEMP_SUSPEND -> PERMANENT_BLOCK), manager revocation / early lift,
 * and automatic release of upcoming confirmed shifts when a caregiver is suspended or blocked.
 */
public class CaregiverViolationDAO {

    private static final int DEFAULT_SUSPEND_THRESHOLD = 2;
    private static final int DEFAULT_SUSPEND_DAYS = 7;
    private static final int DEFAULT_BLOCK_THRESHOLD = 3;
    private static final DateTimeFormatter VN_DT_FMT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    public record ViolationOutcome(
            boolean ok,
            String effectiveAction,
            int newViolationCount,
            Timestamp suspendUntil,
            int releasedShifts,
            String message) {
    }

    /**
     * Ghi nhận vi phạm điều dưỡng trong một Transaction độc lập (commit/rollback an toàn),
     * áp dụng nâng bậc phạt tự động theo SystemRules, nhả ca sắp tới và gửi thông báo.
     */
    public ViolationOutcome recordViolation(
            int caregiverId,
            Integer bookingId,
            Integer ticketId,
            String violationType,
            String requestedAction,
            Integer suspendDays,
            String reason,
            Integer handledByUserId) throws SQLException {

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                ViolationOutcome outcome = recordViolationInTx(
                        conn, caregiverId, bookingId, ticketId,
                        violationType, requestedAction, suspendDays, reason, handledByUserId);
                if (!outcome.ok()) {
                    conn.rollback();
                    return outcome;
                }
                conn.commit();
                return outcome;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Hàm lõi ghi nhận vi phạm trong Transaction hiện có (dùng chung cho IncidentService, StaffDispatchDAO và ShiftDAO):
     * khóa dòng Caregiver, đọc ngưỡng từ SystemRules, nâng bậc WARNING -> TEMP_SUSPEND -> PERMANENT_BLOCK,
     * đồng bộ Users/Caregivers, nhả các ca CONFIRMED sắp tới và tạo thông báo.
     */
    public ViolationOutcome recordViolationInTx(
            Connection conn,
            int caregiverId,
            Integer bookingId,
            Integer ticketId,
            String violationType,
            String requestedAction,
            Integer suspendDays,
            String reason,
            Integer handledByUserId) throws SQLException {

        String lockCgSql = "SELECT u.full_name, u.status, c.violation_count, c.suspended_until "
                + "FROM Caregivers c JOIN Users u ON c.caregiver_id = u.user_id "
                + "WHERE c.caregiver_id = ? FOR UPDATE";

        String cgName;
        int currentCount;
        Timestamp currentSuspendedUntil;
        try (PreparedStatement ps = conn.prepareStatement(lockCgSql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new ViolationOutcome(false, null, 0, null, 0, "Không tìm thấy điều dưỡng.");
                }
                cgName = rs.getString("full_name");
                currentCount = rs.getInt("violation_count");
                currentSuspendedUntil = rs.getTimestamp("suspended_until");
            }
        }

        int suspendThreshold = getRuleInt(conn, "CAREGIVER_SUSPEND_THRESHOLD", DEFAULT_SUSPEND_THRESHOLD);
        int defaultSuspendDays = getRuleInt(conn, "CAREGIVER_SUSPEND_DAYS", DEFAULT_SUSPEND_DAYS);
        int blockThreshold = getRuleInt(conn, "CAREGIVER_BLOCK_THRESHOLD", DEFAULT_BLOCK_THRESHOLD);

        int newCount = currentCount + 1;
        String effectiveAction;
        if ("PERMANENT_BLOCK".equals(requestedAction) || newCount >= blockThreshold) {
            effectiveAction = "PERMANENT_BLOCK";
        } else if ("TEMP_SUSPEND".equals(requestedAction) || newCount >= suspendThreshold) {
            effectiveAction = "TEMP_SUSPEND";
        } else {
            effectiveAction = "WARNING";
        }

        Timestamp newSuspendUntil = null;
        if ("TEMP_SUSPEND".equals(effectiveAction)) {
            int days = (suspendDays != null && suspendDays > 0) ? Math.min(suspendDays, 365) : defaultSuspendDays;
            LocalDateTime base = LocalDateTime.now();
            if (currentSuspendedUntil != null && currentSuspendedUntil.toLocalDateTime().isAfter(base)) {
                LocalDateTime candidate = LocalDateTime.now().plusDays(days);
                newSuspendUntil = Timestamp.valueOf(candidate.isAfter(currentSuspendedUntil.toLocalDateTime())
                        ? candidate : currentSuspendedUntil.toLocalDateTime());
            } else {
                newSuspendUntil = Timestamp.valueOf(base.plusDays(days));
            }
        }

        String cleanReason = (reason != null && !reason.isBlank())
                ? truncate(reason.trim(), 500)
                : "Ghi nhận vi phạm quy trình chăm sóc (" + toViolationTypeLabel(violationType) + ")";

        String insertSql = "INSERT INTO CaregiverViolations "
                + "(caregiver_id, booking_id, ticket_id, violation_type, action_taken, suspend_until, reason, handled_by_user_id, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE')";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            ps.setInt(1, caregiverId);
            setNullableInt(ps, 2, bookingId);
            setNullableInt(ps, 3, ticketId);
            ps.setString(4, violationType);
            ps.setString(5, effectiveAction);
            if (newSuspendUntil != null) {
                ps.setTimestamp(6, newSuspendUntil);
            } else {
                ps.setNull(6, Types.TIMESTAMP);
            }
            ps.setString(7, cleanReason);
            setNullableInt(ps, 8, handledByUserId);
            ps.executeUpdate();
        }

        if ("PERMANENT_BLOCK".equals(effectiveAction)) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE Users SET status = 'BLOCKED', is_blocked = 1 WHERE user_id = ? AND role = 'CAREGIVER'")) {
                ps.setInt(1, caregiverId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE Caregivers SET violation_count = ?, is_available = 0, is_online = 0 WHERE caregiver_id = ?")) {
                ps.setInt(1, newCount);
                ps.setInt(2, caregiverId);
                ps.executeUpdate();
            }
        } else if ("TEMP_SUSPEND".equals(effectiveAction)) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE Caregivers SET violation_count = ?, suspended_until = ?, is_online = 0 WHERE caregiver_id = ?")) {
                ps.setInt(1, newCount);
                ps.setTimestamp(2, newSuspendUntil);
                ps.setInt(3, caregiverId);
                ps.executeUpdate();
            }
        } else {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE Caregivers SET violation_count = ? WHERE caregiver_id = ?")) {
                ps.setInt(1, newCount);
                ps.setInt(2, caregiverId);
                ps.executeUpdate();
            }
        }

        int releasedShifts = 0;
        if ("TEMP_SUSPEND".equals(effectiveAction) || "PERMANENT_BLOCK".equals(effectiveAction)) {
            String releaseMsg = "PERMANENT_BLOCK".equals(effectiveAction)
                    ? "Điều dưỡng " + cgName + " đã bị khóa tài khoản do vi phạm (" + cleanReason + ")"
                    : "Điều dưỡng " + cgName + " bị tạm đình chỉ nhận ca (" + cleanReason + ")";
            releasedShifts = releaseUpcomingConfirmedShifts(conn, caregiverId, releaseMsg);
        }

        String notiTitle;
        String notiMsg;
        if ("PERMANENT_BLOCK".equals(effectiveAction)) {
            notiTitle = "Tài khoản của bạn đã bị khóa do vi phạm (" + newCount + " lần)";
            notiMsg = "Lỗi: " + toViolationTypeLabel(violationType) + ". Lý do: " + cleanReason
                    + ". Nếu có khiếu nại, vui lòng liên hệ Quản lý.";
        } else if ("TEMP_SUSPEND".equals(effectiveAction)) {
            String untilStr = newSuspendUntil != null ? newSuspendUntil.toLocalDateTime().format(VN_DT_FMT) : "";
            notiTitle = "Tạm đình chỉ nhận ca mới đến " + untilStr;
            notiMsg = "Ghi nhận vi phạm lần " + newCount + " (" + toViolationTypeLabel(violationType)
                    + "). Lý do: " + cleanReason + ". Bạn không thể bật Online hoặc nhận ca mới trong thời gian đình chỉ.";
        } else {
            notiTitle = "Cảnh cáo vi phạm lần " + newCount + " (" + toViolationTypeLabel(violationType) + ")";
            notiMsg = "Lý do: " + cleanReason + ". Lưu ý: chạm ngưỡng " + suspendThreshold
                    + " lần sẽ bị tạm đình chỉ nhận ca và " + blockThreshold + " lần sẽ bị khóa tài khoản.";
        }
        insertNotification(conn, caregiverId, bookingId, "CAREGIVER_VIOLATION_RECORDED",
                notiTitle, notiMsg, "/caregiver/shifts");

        return new ViolationOutcome(true, effectiveAction, newCount, newSuspendUntil, releasedShifts, "OK");
    }

    /**
     * Tự động gỡ toàn bộ các ca CONFIRMED/chờ duyệt sắp tới (start_time > NOW()) của điều dưỡng
     * bị tạm đình chỉ/khóa tài khoản về chợ đơn/tìm người mới, đồng thời báo cho Staff và khách hàng.
     */
    public int releaseUpcomingConfirmedShifts(Connection conn, int caregiverId, String releaseReason)
            throws SQLException {
        String findSql = "SELECT booking_id, booking_code, booking_mode, creator_user_id "
                + "FROM Bookings "
                + "WHERE caregiver_id = ? "
                + "  AND booking_status IN ('CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE') "
                + "  AND start_time > NOW() "
                + "FOR UPDATE";
        String exclSql = "INSERT INTO BookingExcludedCaregivers (booking_id, caregiver_id, cancel_reason, cancelled_at) "
                + "VALUES (?, ?, ?, NOW()) "
                + "ON DUPLICATE KEY UPDATE cancel_reason = VALUES(cancel_reason), cancelled_at = NOW()";
        String releaseScheduledSql = "UPDATE Bookings SET caregiver_id = NULL, booking_status = 'WAIT_CAREGIVER_ACCEPT', "
                + "accepted_at = NULL, checkin_time = NULL, checkin_method = NULL, checkin_lat = NULL, checkin_lng = NULL "
                + "WHERE booking_id = ?";
        String releaseInstantSql = "UPDATE Bookings SET caregiver_id = NULL, booking_status = 'SEARCHING_CAREGIVER', "
                + "accepted_at = NULL, checkin_time = NULL, checkin_method = NULL, checkin_lat = NULL, checkin_lng = NULL "
                + "WHERE booking_id = ?";

        List<Map<String, Object>> toRelease = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("bookingId", rs.getInt("booking_id"));
                    row.put("bookingCode", rs.getString("booking_code"));
                    row.put("bookingMode", rs.getString("booking_mode"));
                    row.put("creatorUserId", rs.getInt("creator_user_id"));
                    toRelease.add(row);
                }
            }
        }

        if (toRelease.isEmpty()) {
            return 0;
        }

        String safeReason = truncate(releaseReason != null ? releaseReason : "Điều dưỡng bị tạm đình chỉ / khóa tài khoản", 240);
        for (Map<String, Object> b : toRelease) {
            int bId = (Integer) b.get("bookingId");
            String bCode = (String) b.get("bookingCode");
            String bMode = (String) b.get("bookingMode");
            int custId = (Integer) b.get("creatorUserId");

            try (PreparedStatement psEx = conn.prepareStatement(exclSql)) {
                psEx.setInt(1, bId);
                psEx.setInt(2, caregiverId);
                psEx.setString(3, safeReason);
                psEx.executeUpdate();
            }
            try (PreparedStatement psRel = conn.prepareStatement(
                    "INSTANT".equalsIgnoreCase(bMode) ? releaseInstantSql : releaseScheduledSql)) {
                psRel.setInt(1, bId);
                psRel.executeUpdate();
            }

            notifyActiveStaff(conn, bId,
                    "Cần điều phối lại đơn #" + bCode,
                    safeReason + " — Đơn đã được gỡ về chợ đơn, vui lòng kiểm tra và gán điều dưỡng thay thế.",
                    "/staff/dispatch?q=" + bCode);

            insertNotification(conn, custId, bId, "CAREGIVER_REPLACING",
                    "Đang sắp xếp điều dưỡng mới cho đơn #" + bCode,
                    "Điều dưỡng cũ tạm ngưng phục vụ. AnTâmCare đang ưu tiên điều phối điều dưỡng thay thế cho ca của quý khách.",
                    "/customer/appointments");
        }
        return toRelease.size();
    }

    /**
     * Lấy toàn bộ lịch sử vi phạm (cả ACTIVE và REVOKED) của một điều dưỡng, sắp xếp mới nhất lên đầu.
     */
    public List<Map<String, Object>> listViolationsByCaregiver(int caregiverId) throws SQLException {
        String sql = "SELECT v.violation_id, v.caregiver_id, v.booking_id, v.ticket_id, "
                + "v.violation_type, v.action_taken, v.suspend_until, v.reason, "
                + "v.handled_by_user_id, v.status, v.created_at, "
                + "b.booking_code, h.full_name AS handler_name "
                + "FROM CaregiverViolations v "
                + "LEFT JOIN Bookings b ON v.booking_id = b.booking_id "
                + "LEFT JOIN Users h ON v.handled_by_user_id = h.user_id "
                + "WHERE v.caregiver_id = ? "
                + "ORDER BY v.created_at DESC, v.violation_id DESC";

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("violationId", rs.getInt("violation_id"));
                    row.put("caregiverId", rs.getInt("caregiver_id"));
                    int bId = rs.getInt("booking_id");
                    row.put("bookingId", rs.wasNull() ? null : bId);
                    row.put("bookingCode", rs.getString("booking_code"));
                    int tId = rs.getInt("ticket_id");
                    row.put("ticketId", rs.wasNull() ? null : tId);
                    String vType = rs.getString("violation_type");
                    String action = rs.getString("action_taken");
                    String st = rs.getString("status");
                    row.put("violationType", vType);
                    row.put("violationTypeLabel", toViolationTypeLabel(vType));
                    row.put("actionTaken", action);
                    row.put("actionTakenLabel", toActionLabel(action));
                    row.put("status", st);
                    row.put("statusLabel", "REVOKED".equals(st) ? "Đã gỡ oan" : "Đang hiệu lực");
                    row.put("reason", rs.getString("reason"));
                    String handlerName = rs.getString("handler_name");
                    row.put("handlerName", handlerName != null ? handlerName : "Hệ thống tự động");
                    Timestamp createdAt = rs.getTimestamp("created_at");
                    row.put("createdAtStr", createdAt != null ? createdAt.toLocalDateTime().format(VN_DT_FMT) : "");
                    Timestamp suspUntil = rs.getTimestamp("suspend_until");
                    row.put("suspendUntilStr", suspUntil != null ? suspUntil.toLocalDateTime().format(VN_DT_FMT) : "");
                    list.add(row);
                }
            }
        }
        return list;
    }

    /**
     * Gỡ oan một bản ghi vi phạm (chuyển status sang REVOKED) trong Transaction:
     * đếm lại violation_count, xóa suspended_until hoặc mở khóa Users/Caregivers nếu tụt dưới ngưỡng, và báo cho ĐD.
     */
    public boolean revokeViolation(int violationId, int managerUserId, String revokeNote) throws SQLException {
        String lockSql = "SELECT caregiver_id, booking_id, action_taken, status, reason "
                + "FROM CaregiverViolations WHERE violation_id = ? FOR UPDATE";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer caregiverId = null;
                Integer bookingId = null;
                String actionTaken = null;
                String status = null;
                String oldReason = null;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, violationId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            caregiverId = rs.getInt("caregiver_id");
                            int bid = rs.getInt("booking_id");
                            bookingId = rs.wasNull() ? null : bid;
                            actionTaken = rs.getString("action_taken");
                            status = rs.getString("status");
                            oldReason = rs.getString("reason");
                        }
                    }
                }
                if (caregiverId == null || !"ACTIVE".equals(status)) {
                    conn.rollback();
                    return false;
                }

                String updatedReason = oldReason != null ? oldReason : "";
                if (revokeNote != null && !revokeNote.isBlank()) {
                    updatedReason = truncate(updatedReason + " [Manager gỡ oan: " + revokeNote.trim() + "]", 500);
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE CaregiverViolations SET status = 'REVOKED', reason = ? WHERE violation_id = ?")) {
                    ps.setString(1, updatedReason);
                    ps.setInt(2, violationId);
                    ps.executeUpdate();
                }

                int activeCount = 0;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM CaregiverViolations WHERE caregiver_id = ? AND status = 'ACTIVE'")) {
                    ps.setInt(1, caregiverId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            activeCount = rs.getInt(1);
                        }
                    }
                }

                Timestamp maxActiveSuspend = null;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT MAX(suspend_until) FROM CaregiverViolations "
                        + "WHERE caregiver_id = ? AND status = 'ACTIVE' "
                        + "AND action_taken = 'TEMP_SUSPEND' AND suspend_until > NOW()")) {
                    ps.setInt(1, caregiverId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            maxActiveSuspend = rs.getTimestamp(1);
                        }
                    }
                }

                int suspendThreshold = getRuleInt(conn, "CAREGIVER_SUSPEND_THRESHOLD", DEFAULT_SUSPEND_THRESHOLD);
                int blockThreshold = getRuleInt(conn, "CAREGIVER_BLOCK_THRESHOLD", DEFAULT_BLOCK_THRESHOLD);

                // Clear suspended_until if no active TEMP_SUSPEND remains or count dropped below threshold
                Timestamp finalSuspend = (activeCount >= suspendThreshold || maxActiveSuspend != null)
                        ? maxActiveSuspend : null;

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE Caregivers SET violation_count = ?, suspended_until = ? WHERE caregiver_id = ?")) {
                    ps.setInt(1, activeCount);
                    if (finalSuspend != null) {
                        ps.setTimestamp(2, finalSuspend);
                    } else {
                        ps.setNull(2, Types.TIMESTAMP);
                    }
                    ps.setInt(3, caregiverId);
                    ps.executeUpdate();
                }

                if ("PERMANENT_BLOCK".equals(actionTaken) && activeCount < blockThreshold) {
                    boolean hasOtherActiveBlock = false;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT 1 FROM CaregiverViolations WHERE caregiver_id = ? "
                            + "AND status = 'ACTIVE' AND action_taken = 'PERMANENT_BLOCK' LIMIT 1")) {
                        ps.setInt(1, caregiverId);
                        try (ResultSet rs = ps.executeQuery()) {
                            hasOtherActiveBlock = rs.next();
                        }
                    }
                    if (!hasOtherActiveBlock) {
                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE Users SET status = 'ACTIVE', is_blocked = 0 WHERE user_id = ? AND role = 'CAREGIVER'")) {
                            ps.setInt(1, caregiverId);
                            ps.executeUpdate();
                        }
                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE Caregivers SET is_available = 1 WHERE caregiver_id = ?")) {
                            ps.setInt(1, caregiverId);
                            ps.executeUpdate();
                        }
                    }
                }

                insertNotification(conn, caregiverId, bookingId, "CAREGIVER_VIOLATION_REVOKED",
                        "Quản lý đã gỡ bỏ 1 bản ghi vi phạm cho bạn",
                        "Số lần vi phạm hiệu lực hiện tại của bạn được cập nhật còn " + activeCount
                                + (revokeNote != null && !revokeNote.isBlank() ? (". Ghi chú: " + revokeNote.trim()) : "."),
                        "/caregiver/shifts");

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

    /**
     * Mở tạm đình chỉ sớm (xóa Caregivers.suspended_until = NULL) để điều dưỡng có thể bật Online và nhận ca lại ngay.
     */
    public boolean liftSuspensionEarly(int caregiverId, int managerUserId, String note) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE Caregivers SET suspended_until = NULL WHERE caregiver_id = ? AND suspended_until IS NOT NULL")) {
                    ps.setInt(1, caregiverId);
                    updated = ps.executeUpdate();
                }
                if (updated <= 0) {
                    conn.rollback();
                    return false;
                }
                String msg = "Quản lý đã mở tạm đình chỉ nhận đơn sớm cho bạn. Bạn có thể bật Online và nhận ca mới ngay bây giờ."
                        + (note != null && !note.isBlank() ? (" Ghi chú: " + note.trim()) : "");
                insertNotification(conn, caregiverId, null, "CAREGIVER_SUSPENSION_LIFTED",
                        "Đã mở tạm đình chỉ nhận ca sớm",
                        msg,
                        "/caregiver/shifts");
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

    /**
     * Lấy trạng thái kỷ luật hiện tại của điều dưỡng (số lỗi active, đang đình chỉ đến bao giờ, lý do gần nhất)
     * để hiển thị banner cảnh báo đỏ trên trang /caregiver/shifts.
     */
    public Map<String, Object> getCaregiverPenaltyStatus(int caregiverId) throws SQLException {
        Map<String, Object> map = new HashMap<>();
        map.put("violationCount", 0);
        map.put("suspended", false);
        map.put("suspendedUntilStr", "");
        map.put("latestViolationReason", "");
        map.put("latestViolationTypeLabel", "");

        String sql = "SELECT c.violation_count, c.suspended_until, "
                + "(SELECT v.reason FROM CaregiverViolations v WHERE v.caregiver_id = c.caregiver_id AND v.status = 'ACTIVE' ORDER BY v.created_at DESC LIMIT 1) AS latest_reason, "
                + "(SELECT v.violation_type FROM CaregiverViolations v WHERE v.caregiver_id = c.caregiver_id AND v.status = 'ACTIVE' ORDER BY v.created_at DESC LIMIT 1) AS latest_type "
                + "FROM Caregivers c WHERE c.caregiver_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    map.put("violationCount", rs.getInt("violation_count"));
                    Timestamp susp = rs.getTimestamp("suspended_until");
                    boolean isSusp = susp != null && susp.toLocalDateTime().isAfter(LocalDateTime.now());
                    map.put("suspended", isSusp);
                    map.put("suspendedUntil", susp);
                    map.put("suspendedUntilStr", isSusp ? susp.toLocalDateTime().format(VN_DT_FMT) : "");
                    map.put("latestViolationReason", rs.getString("latest_reason"));
                    String lt = rs.getString("latest_type");
                    map.put("latestViolationTypeLabel", lt != null ? toViolationTypeLabel(lt) : "");
                }
            }
        }
        return map;
    }

    /**
     * Chuyển đổi mã loại vi phạm (NO_SHOW, FAKE_EVV, LATE_CANCEL, CUSTOMER_COMPLAINT) sang nhãn tiếng Việt.
     */
    public static String toViolationTypeLabel(String type) {
        if (type == null) return "Vi phạm khác";
        return switch (type) {
            case "NO_SHOW" -> "Bỏ ca / Không đến (No-show)";
            case "FAKE_EVV" -> "Gian lận Check-in / Check-out";
            case "LATE_CANCEL" -> "Hủy ca sát giờ";
            case "CUSTOMER_COMPLAINT" -> "Phản ánh thái độ / quy trình";
            default -> type;
        };
    }

    /**
     * Chuyển đổi mã mức xử lý (WARNING, TEMP_SUSPEND, PERMANENT_BLOCK) sang nhãn tiếng Việt.
     */
    public static String toActionLabel(String action) {
        if (action == null) return "Cảnh cáo";
        return switch (action) {
            case "WARNING" -> "Cảnh cáo";
            case "TEMP_SUSPEND" -> "Tạm đình chỉ nhận ca";
            case "PERMANENT_BLOCK" -> "Khóa tài khoản vĩnh viễn";
            default -> action;
        };
    }

    /**
     * Gửi thông báo điều phối lại đơn tới toàn bộ tài khoản STAFF đang hoạt động.
     */
    private void notifyActiveStaff(Connection conn, Integer bookingId, String title, String message, String actionUrl)
            throws SQLException {
        String staffSql = "SELECT user_id FROM Users WHERE role = 'STAFF' AND status = 'ACTIVE' AND is_blocked = 0";
        try (PreparedStatement ps = conn.prepareStatement(staffSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                insertNotification(conn, rs.getInt("user_id"), bookingId,
                        "STAFF_CAREGIVER_PENALIZED_REASSIGN", title, message, actionUrl);
            }
        }
    }

    /**
     * Chèn một bản ghi thông báo mới vào bảng Notifications trong cùng Connection Transaction.
     */
    private void insertNotification(Connection conn, int userId, Integer bookingId,
                                    String type, String title, String message, String actionUrl)
            throws SQLException {
        String sql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            setNullableInt(ps, 2, bookingId);
            ps.setString(3, type);
            ps.setString(4, truncate(title, 150));
            ps.setString(5, truncate(message, 500));
            ps.setString(6, actionUrl);
            ps.executeUpdate();
        }
    }

    /**
     * Đọc giá trị cấu hình kiểu số nguyên từ bảng SystemRules theo rule_key (trả về defaultValue nếu không có).
     */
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
        }
        return defaultValue;
    }

    /**
     * Gắn giá trị Integer có thể null (hoặc <= 0 -> SQL NULL) vào PreparedStatement.
     */
    private void setNullableInt(PreparedStatement ps, int idx, Integer val) throws SQLException {
        if (val != null && val > 0) {
            ps.setInt(idx, val);
        } else {
            ps.setNull(idx, Types.INTEGER);
        }
    }

    /**
     * Cắt chuỗi an toàn không vượt quá độ dài max.
     */
    private String truncate(String raw, int max) {
        if (raw == null) return "";
        return raw.length() > max ? raw.substring(0, max) : raw;
    }
}
