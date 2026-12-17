package com.carenest.health.dto;

/**
 * Lightweight notification feed item rendered in the top-bar notification dropdown.
 */
public class NotificationFeedItem {

    private String message;
    private String timeLabel;
    private String group;
    private String url;
    private boolean read;

    public NotificationFeedItem() {
    }

    public NotificationFeedItem(String message, String timeLabel, String group, String url, boolean read) {
        this.message = message;
        this.timeLabel = timeLabel;
        this.group = group;
        this.url = url;
        this.read = read;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTimeLabel() {
        return timeLabel;
    }

    public void setTimeLabel(String timeLabel) {
        this.timeLabel = timeLabel;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }
}
