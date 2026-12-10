package com.carenest.health.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Du lieu nhat ky sinh hoat theo ngay, khong chua truong y khoa nhay cam ngoai ghi chu can thiet. */
public class HealthDailyLogDTO {
    private int logId;
    private int recipientId;
    private String recipientName;
    private LocalDate logDate;
    private String sleepQuality;
    private String appetite;
    private String activityLevel;
    private String mood;
    private String symptoms;
    private String note;
    private String loggedByName;
    private LocalDateTime updatedAt;

    public int getLogId() { return logId; }
    public void setLogId(int logId) { this.logId = logId; }
    public int getRecipientId() { return recipientId; }
    public void setRecipientId(int recipientId) { this.recipientId = recipientId; }
    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public LocalDate getLogDate() { return logDate; }
    public void setLogDate(LocalDate logDate) { this.logDate = logDate; }
    public String getSleepQuality() { return sleepQuality; }
    public void setSleepQuality(String sleepQuality) { this.sleepQuality = sleepQuality; }
    public String getAppetite() { return appetite; }
    public void setAppetite(String appetite) { this.appetite = appetite; }
    public String getActivityLevel() { return activityLevel; }
    public void setActivityLevel(String activityLevel) { this.activityLevel = activityLevel; }
    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood; }
    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getLoggedByName() { return loggedByName; }
    public void setLoggedByName(String loggedByName) { this.loggedByName = loggedByName; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
