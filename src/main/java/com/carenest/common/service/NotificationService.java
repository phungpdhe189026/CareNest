package com.carenest.common.service;

import com.carenest.common.dao.NotificationDAO;
import com.carenest.common.dto.NotificationFeedItem;
import com.carenest.common.entity.Notification;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Business service for personal Notification Center management, top-bar feed presentation,
 * and reusable transactional notification dispatching.
 */
public class NotificationService {

    public static final int CENTER_PAGE_LIMIT = 50;
    public static final int DROPDOWN_FEED_LIMIT = 15;
    private static final DateTimeFormatter ABS_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'lúc' HH:mm");

    private final NotificationDAO notificationDAO;

    public NotificationService() {
        this(new NotificationDAO());
    }

    public NotificationService(NotificationDAO notificationDAO) {
        this.notificationDAO = notificationDAO;
    }

    public List<Notification> getNotificationsForUser(int userId) throws SQLException {
        return userId > 0 ? notificationDAO.findByUser(userId, CENTER_PAGE_LIMIT) : List.of();
    }

    public int countUnreadNotifications(int userId) throws SQLException {
        return userId > 0 ? notificationDAO.countUnread(userId) : 0;
    }

    /**
     * Loads and formats the customer top-bar notification dropdown from persistent {@code Notifications}.
     */
    public List<NotificationFeedItem> loadCustomerNotificationFeed(int customerId) throws SQLException {
        if (customerId <= 0) {
            return List.of();
        }
        return toFeedItems(notificationDAO.findByUser(customerId, DROPDOWN_FEED_LIMIT), LocalDateTime.now());
    }

    List<NotificationFeedItem> toFeedItems(List<Notification> rows, LocalDateTime referenceNow) {
        List<NotificationFeedItem> list = new ArrayList<>(rows.size());
        LocalDate today = referenceNow.toLocalDate();
        for (Notification row : rows) {
            String title = row.getTitle();
            String body = row.getMessage();
            String msg = (title != null && !title.isBlank()) ? (title + ": " + body) : body;
            LocalDateTime dt = row.getCreatedAt() != null ? row.getCreatedAt() : referenceNow;
            String group = dt.toLocalDate().equals(today) ? "Hôm nay" : "Trước đó";
            String url = row.getActionUrl() != null ? row.getActionUrl() : "/notifications";
            list.add(new NotificationFeedItem(msg, formatRelativeTime(dt, referenceNow), group, url, row.isRead()));
        }
        return list;
    }

    public boolean markNotificationRead(int notificationId, int userId) throws SQLException {
        return notificationId > 0 && userId > 0 && notificationDAO.markRead(notificationId, userId);
    }

    public int markAllNotificationsRead(int userId) throws SQLException {
        return userId > 0 ? notificationDAO.markAllRead(userId) : 0;
    }

    public boolean deleteNotification(int notificationId, int userId) throws SQLException {
        return notificationId > 0 && userId > 0 && notificationDAO.deleteOne(notificationId, userId);
    }

    public int deleteReadNotifications(int userId) throws SQLException {
        return userId > 0 ? notificationDAO.deleteRead(userId) : 0;
    }

    public void notifyUser(Connection conn, int userId, Integer bookingId, String notiType,
                           String title, String message, String actionUrl) throws SQLException {
        if (userId <= 0) {
            return;
        }
        notificationDAO.insert(conn, userId, bookingId, notiType, title, message, actionUrl);
    }

    public void notifyUsers(Connection conn, Collection<Integer> userIds, Integer bookingId, String notiType,
                            String title, String message, String actionUrl) throws SQLException {
        notificationDAO.insertBatch(conn, userIds, bookingId, notiType, title, message, actionUrl);
    }

    public void notifyActiveStaff(Connection conn, Integer bookingId, String notiType,
                                  String title, String message, String actionUrl) throws SQLException {
        List<Integer> staffIds = notificationDAO.findActiveStaffUserIds(conn);
        notificationDAO.insertBatch(conn, staffIds, bookingId, notiType, title, message, actionUrl);
    }

    static String formatRelativeTime(LocalDateTime dt, LocalDateTime now) {
        long mins = Math.max(0L, Duration.between(dt, now).toMinutes());
        if (mins < 1) {
            return "Vừa xong";
        }
        if (mins < 60) {
            return mins + " phút trước";
        }
        long hours = mins / 60;
        if (hours < 24 && dt.toLocalDate().equals(now.toLocalDate())) {
            return hours + " giờ trước";
        }
        return dt.format(ABS_TIME_FMT);
    }
}
