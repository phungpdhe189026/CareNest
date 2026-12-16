package com.carenest.common.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.DbContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@WebServlet(name = "NotificationServlet", urlPatterns = {"/api/notifications", "/api/notifications/mark-read"})
public class NotificationServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (user == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"error\":\"unauthorized\"}");
            return;
        }

        String role = user.getRole();
        try (PrintWriter out = response.getWriter()) {
            if ("STAFF".equals(role)) {
                int pendingCount = countPendingIncidents();
                int pendingSosCount = countPendingStaffSos();
                out.write("{\"pendingIncidentsCount\":" + pendingCount + ",\"pendingSosCount\":" + pendingSosCount + "}");
                return;
            }

            if ("FAMILY".equals(role) || "ELDERLY".equals(role)) {
                LocalDateTime lastReadAt = (LocalDateTime) session.getAttribute("customerNotifReadAt");
                List<NotifItem> items = loadCustomerNotifications(user.getUserId(), lastReadAt);
                long unreadCount = items.stream().filter(i -> !i.read).count();

                StringBuilder sb = new StringBuilder();
                sb.append("{\"unreadCount\":").append(unreadCount).append(",\"items\":[");
                for (int i = 0; i < items.size(); i++) {
                    NotifItem it = items.get(i);
                    if (i > 0) sb.append(',');
                    sb.append("{\"message\":\"").append(escapeJson(it.message)).append("\",")
                      .append("\"timeLabel\":\"").append(escapeJson(it.timeLabel)).append("\",")
                      .append("\"group\":\"").append(escapeJson(it.group)).append("\",")
                      .append("\"url\":\"").append(escapeJson(it.url)).append("\",")
                      .append("\"read\":").append(it.read).append("}");
                }
                sb.append("]}");
                out.write(sb.toString());
                return;
            }

            out.write("{\"unreadCount\":0,\"items\":[]}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (user == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        session.setAttribute("customerNotifReadAt", LocalDateTime.now());
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE Notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0")) {
            ps.setInt(1, user.getUserId());
            ps.executeUpdate();
        } catch (Exception ignored) {
        }
        response.getWriter().write("{\"ok\":true}");
    }

    private int countPendingIncidents() {
        String sql = "SELECT COUNT(*) FROM Bookings WHERE booking_status = 'CANCELLED' AND payment_status = 'REFUND_REQUIRED'";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private int countPendingStaffSos() {
        String sql = "SELECT COUNT(*) FROM SOSAlerts WHERE status = 'ESCALATED_STAFF'";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private List<NotifItem> loadCustomerNotifications(int customerId, LocalDateTime lastReadAt) {
        List<NotifItem> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        String dbNotiSql = "SELECT title, message, action_url, is_read, created_at FROM Notifications "
                + "WHERE user_id = ? ORDER BY created_at DESC, notification_id DESC LIMIT 10";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(dbNotiSql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String title = rs.getString("title");
                    String body = rs.getString("message");
                    String msg = (title != null && !title.isBlank()) ? (title + ": " + body) : body;
                    Timestamp ts = rs.getTimestamp("created_at");
                    LocalDateTime dt = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
                    boolean isRead = rs.getBoolean("is_read");
                    String url = rs.getString("action_url");
                    String group = dt.toLocalDate().equals(today) ? "Hôm nay" : "Trước đó";
                    list.add(new NotifItem(msg, formatTimeLabel(dt), group, url != null ? url : "/notifications", isRead));
                }
            }
        } catch (Exception ignored) {
        }

        String sql = "SELECT b.booking_code, b.booking_status, b.cancel_reason, b.payment_status, b.start_time, "
                + "COALESCE(b.cancelled_at, b.accepted_at, b.created_at) AS event_time "
                + "FROM Bookings b "
                + "WHERE (b.creator_user_id = ? OR b.payer_user_id = ?) "
                + "  AND b.booking_status IN ('CANCELLED', 'CONFIRMED', 'IN_PROGRESS', 'CHECKIN_PENDING_OVERRIDE', 'COMPLETED') "
                + "ORDER BY event_time DESC LIMIT 10";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setInt(2, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String code = rs.getString("booking_code");
                    String status = rs.getString("booking_status");
                    String reason = rs.getString("cancel_reason");
                    String payStatus = rs.getString("payment_status");
                    Timestamp startTs = rs.getTimestamp("start_time");
                    LocalDateTime startLdt = startTs != null ? startTs.toLocalDateTime() : null;
                    Timestamp ts = rs.getTimestamp("event_time");
                    LocalDateTime dt = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

                    String msg;
                    if ("CANCELLED".equals(status)) {
                        String reasonText = "NO_CAREGIVER_AVAILABLE".equals(reason)
                                ? "do hiện tại không có Caregiver sẵn sàng cho dịch vụ này"
                                : "theo yêu cầu";
                        msg = "Đơn #" + code + " đã bị hủy " + reasonText + ".";
                    } else if ("CHECKIN_PENDING_OVERRIDE".equals(status)) {
                        LocalDateTime now = LocalDateTime.now();
                        if (startLdt != null && now.isBefore(startLdt.minusMinutes(30))) {
                            long earlyMin = Math.max(1L, Duration.between(now, startLdt).toMinutes());
                            msg = "Đơn #" + code + " có yêu cầu Check-in SỚM (trước " + earlyMin
                                    + " phút) từ Điều dưỡng — vui lòng vào Lịch hẹn để xác nhận nếu bạn đồng ý.";
                        } else {
                            msg = "Đơn #" + code + " phát sinh yêu cầu xác nhận Check-in từ xa của Điều dưỡng.";
                        }
                    } else if ("CONFIRMED".equals(status)) {
                        msg = "Đơn #" + code + " đã được gán Điều dưỡng thành công.";
                    } else if ("IN_PROGRESS".equals(status)) {
                        msg = "Điều dưỡng đã Check-in và bắt đầu ca chăm sóc cho đơn #" + code + ".";
                    } else {
                        msg = "Đơn #" + code + " đã hoàn tất. Bạn có thể gửi báo cáo và đánh giá dịch vụ.";
                    }
                    if ("REFUND_REQUIRED".equals(payStatus)) {
                        msg += " (Đang chờ hoàn tiền ngoài hệ thống)";
                    }

                    boolean isRead = lastReadAt != null && !dt.isAfter(lastReadAt);
                    String group = dt.toLocalDate().equals(today) ? "Hôm nay" : "Trước đó";
                    list.add(new NotifItem(msg, formatTimeLabel(dt), group, "/customer/appointments", isRead));
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private String formatTimeLabel(LocalDateTime dt) {
        long mins = Duration.between(dt, LocalDateTime.now()).toMinutes();
        if (mins < 1) return "Vừa xong";
        if (mins < 60) return mins + " phút trước";
        long hours = mins / 60;
        if (hours < 24 && dt.toLocalDate().equals(LocalDate.now())) return hours + " giờ trước";
        return dt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'lúc' HH:mm"));
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }

    private static class NotifItem {
        final String message;
        final String timeLabel;
        final String group;
        final String url;
        final boolean read;

        NotifItem(String message, String timeLabel, String group, String url, boolean read) {
            this.message = message;
            this.timeLabel = timeLabel;
            this.group = group;
            this.url = url;
            this.read = read;
        }
    }
}
