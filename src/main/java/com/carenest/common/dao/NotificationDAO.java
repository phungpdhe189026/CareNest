package com.carenest.common.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.Notification;
import com.carenest.common.util.JdbcHelper;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Pure JDBC data access object for the {@code Notifications} table.
 */
public class NotificationDAO {

    private static final int MAX_TITLE_LEN = 150;
    private static final int MAX_MESSAGE_LEN = 500;
    private static final int MAX_ACTION_URL_LEN = 255;

    public List<Notification> findByUser(int userId, int limit) throws SQLException {
        String sql = "SELECT notification_id, user_id, booking_id, noti_type, title, message, action_url, is_read, created_at "
                + "FROM Notifications WHERE user_id = ? ORDER BY is_read ASC, created_at DESC, notification_id DESC LIMIT ?";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapNotification(rs));
                }
            }
        }
        return list;
    }

    public int countUnread(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Notifications WHERE user_id = ? AND is_read = 0";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean markRead(int notificationId, int userId) throws SQLException {
        String sql = "UPDATE Notifications SET is_read = 1 WHERE notification_id = ? AND user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public int markAllRead(int userId) throws SQLException {
        String sql = "UPDATE Notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        }
    }

    public boolean deleteOne(int notificationId, int userId) throws SQLException {
        String sql = "DELETE FROM Notifications WHERE notification_id = ? AND user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public int deleteRead(int userId) throws SQLException {
        String sql = "DELETE FROM Notifications WHERE user_id = ? AND is_read = 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        }
    }

    public void insert(Connection conn, int userId, Integer bookingId, String notiType,
                       String title, String message, String actionUrl) throws SQLException {
        insertBatch(conn, List.of(userId), bookingId, notiType, title, message, actionUrl);
    }

    public void insertBatch(Connection conn, Collection<Integer> userIds, Integer bookingId, String notiType,
                            String title, String message, String actionUrl) throws SQLException {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String safeTitle = truncate(title, MAX_TITLE_LEN);
            String safeMsg = truncate(message, MAX_MESSAGE_LEN);
            String safeUrl = truncate(actionUrl, MAX_ACTION_URL_LEN);
            for (Integer userId : userIds) {
                if (userId == null || userId <= 0) {
                    continue;
                }
                ps.setInt(1, userId);
                JdbcHelper.setNullableInt(ps, 2, bookingId);
                ps.setString(3, notiType);
                ps.setString(4, safeTitle);
                ps.setString(5, safeMsg);
                ps.setString(6, safeUrl);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<Integer> findActiveStaffUserIds(Connection conn) throws SQLException {
        String sql = "SELECT user_id FROM Users WHERE role = 'STAFF' AND status = 'ACTIVE' AND is_blocked = 0";
        List<Integer> staffIds = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                staffIds.add(rs.getInt(1));
            }
        }
        return staffIds;
    }

    private Notification mapNotification(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setNotificationId(rs.getInt("notification_id"));
        n.setUserId(rs.getInt("user_id"));
        n.setBookingId(JdbcHelper.getNullableInt(rs, "booking_id"));
        n.setNotiType(rs.getString("noti_type"));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        n.setActionUrl(rs.getString("action_url"));
        n.setRead(rs.getBoolean("is_read"));
        Timestamp ts = rs.getTimestamp("created_at");
        n.setCreatedAt(ts != null ? ts.toLocalDateTime() : null);
        return n;
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
