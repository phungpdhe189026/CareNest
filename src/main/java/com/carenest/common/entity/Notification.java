package com.carenest.common.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Entity mapped to table {@code Notifications}.
 */
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private int notificationId;
    private int userId;
    private Integer bookingId;
    private String notiType;
    private String title;
    private String message;
    private String actionUrl;
    /** Maps to column {@code is_read}. */
    private boolean read;
    private LocalDateTime createdAt;

    public Notification() {
    }

    public int getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(int notificationId) {
        this.notificationId = notificationId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public Integer getBookingId() {
        return bookingId;
    }

    public void setBookingId(Integer bookingId) {
        this.bookingId = bookingId;
    }

    public String getNotiType() {
        return notiType;
    }

    public void setNotiType(String notiType) {
        this.notiType = notiType;
    }

    public String getNotiTypeDisplay() {
        if (notiType == null || notiType.isBlank()) {
            return "Thông báo";
        }
        if (notiType.equals("SOS_RESOLVED")) {
            return "Đã an toàn";
        }
        if (notiType.startsWith("SOS")) {
            return "Cảnh báo khẩn";
        }
        if (notiType.equals("SHIFT_CHECKED_IN")) {
            return "Điều dưỡng đã đến";
        }
        if (notiType.equals("SHIFT_COMPLETED")) {
            return "Xong ca chăm sóc";
        }
        if (notiType.equals("TICKET_RESOLVED")) {
            return "Phản hồi hỗ trợ";
        }
        if (notiType.equals("EVV_INCIDENT_REPORTED")) {
            return "Báo cáo sự cố";
        }
        if (notiType.equals("PAYMENT_REFUND_REQUIRED")) {
            return "Chờ hoàn tiền";
        }
        if (notiType.equals("BOOKING_CANCELLED")) {
            return "Đơn đã hủy";
        }
        if (notiType.startsWith("BOOKING_") || notiType.startsWith("STAFF_")) {
            return "Cập nhật lịch";
        }
        return "Thông báo";
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getActionUrl() {
        return actionUrl;
    }

    public void setActionUrl(String actionUrl) {
        this.actionUrl = actionUrl;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedAtDisplay() {
        return createdAt != null ? createdAt.format(DISPLAY_FMT) : "";
    }
}
