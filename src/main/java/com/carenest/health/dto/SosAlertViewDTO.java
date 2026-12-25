package com.carenest.health.dto;

import java.sql.Timestamp;

/**
 * Enriched SOS alert view DTO combining {@code SOSAlerts}, recipient identity, and latest vitals.
 */
public class SosAlertViewDTO {

    private int alertId;
    private int recipientId;
    private String recipientName;
    private String homePhone;
    private String address;
    private String nearestHospitalName;
    private String nearestHospitalPhone;
    private Integer bookingId;
    private String activeBookingCode;
    private String alertSource;
    private String status;
    private Double alertLat;
    private Double alertLng;
    private Timestamp nextEscalateAt;
    private Timestamp createdAt;
    private Timestamp resolvedAt;
    private String resolutionNote;
    private Integer latestHeartRate;
    private Integer latestSpo2;
    private long secondsRemaining;
    private String chronicConditions;
    private EffectiveVitalThresholdsDTO thresholds;

    public int getAlertId() {
        return alertId;
    }

    public void setAlertId(int alertId) {
        this.alertId = alertId;
    }

    public int getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(int recipientId) {
        this.recipientId = recipientId;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getHomePhone() {
        return homePhone;
    }

    public void setHomePhone(String homePhone) {
        this.homePhone = homePhone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getNearestHospitalName() {
        return nearestHospitalName;
    }

    public void setNearestHospitalName(String nearestHospitalName) {
        this.nearestHospitalName = nearestHospitalName;
    }

    public String getNearestHospitalPhone() {
        return nearestHospitalPhone;
    }

    public void setNearestHospitalPhone(String nearestHospitalPhone) {
        this.nearestHospitalPhone = nearestHospitalPhone;
    }

    public Integer getBookingId() {
        return bookingId;
    }

    public void setBookingId(Integer bookingId) {
        this.bookingId = bookingId;
    }

    public String getActiveBookingCode() {
        return activeBookingCode;
    }

    public void setActiveBookingCode(String activeBookingCode) {
        this.activeBookingCode = activeBookingCode;
    }

    public String getAlertSource() {
        return alertSource;
    }

    public void setAlertSource(String alertSource) {
        this.alertSource = alertSource;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Double getAlertLat() {
        return alertLat;
    }

    public void setAlertLat(Double alertLat) {
        this.alertLat = alertLat;
    }

    public Double getAlertLng() {
        return alertLng;
    }

    public void setAlertLng(Double alertLng) {
        this.alertLng = alertLng;
    }

    public Timestamp getNextEscalateAt() {
        return nextEscalateAt;
    }

    public void setNextEscalateAt(Timestamp nextEscalateAt) {
        this.nextEscalateAt = nextEscalateAt;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Timestamp resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public void setResolutionNote(String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }

    public Integer getLatestHeartRate() {
        return latestHeartRate;
    }

    public void setLatestHeartRate(Integer latestHeartRate) {
        this.latestHeartRate = latestHeartRate;
    }

    public Integer getLatestSpo2() {
        return latestSpo2;
    }

    public void setLatestSpo2(Integer latestSpo2) {
        this.latestSpo2 = latestSpo2;
    }

    public long getSecondsRemaining() {
        return secondsRemaining;
    }

    public void setSecondsRemaining(long secondsRemaining) {
        this.secondsRemaining = secondsRemaining;
    }

    public String getChronicConditions() {
        return chronicConditions;
    }

    public void setChronicConditions(String chronicConditions) {
        this.chronicConditions = chronicConditions;
    }

    public EffectiveVitalThresholdsDTO getThresholds() {
        return thresholds;
    }

    public void setThresholds(EffectiveVitalThresholdsDTO thresholds) {
        this.thresholds = thresholds;
    }

    public String getSourceDisplay() {
        if ("SMARTWATCH_HR".equals(alertSource)) {
            return "Nhịp tim / SpO2 bất thường";
        }
        if ("MANUAL_ELDERLY".equals(alertSource)) {
            return "Nút SOS khẩn cấp";
        }
        if ("SAFETY_TIMER_5M".equals(alertSource)) {
            return "Hẹn giờ an toàn";
        }
        if ("CAREGIVER_SOP".equals(alertSource)) {
            return "Điều dưỡng báo khẩn";
        }
        return alertSource != null ? alertSource : "Cảnh báo SOS";
    }

    public String getStatusDisplay() {
        if ("WAITING_ELDERLY".equals(status)) {
            return "Tầng 1: Chờ Người cao tuổi xác nhận";
        }
        if ("ESCALATED_FAMILY".equals(status)) {
            return "Tầng 2: Đã báo Người thân kiểm tra";
        }
        if ("ESCALATED_STAFF".equals(status)) {
            return "Tầng 3: Đã chuyển CSKH (Staff) xử lý";
        }
        if ("RESOLVED".equals(status)) {
            return "Đã xử lý / An toàn";
        }
        return status != null ? status : "";
    }

    public String getElderlyStatusDisplay() {
        if ("WAITING_ELDERLY".equals(status)) {
            return "Đang hỏi thăm bạn";
        }
        if ("ESCALATED_FAMILY".equals(status)) {
            return "Đã báo Người thân";
        }
        if ("ESCALATED_STAFF".equals(status)) {
            return "Đã báo Tổng đài hỗ trợ";
        }
        if ("RESOLVED".equals(status)) {
            return "Đã an toàn";
        }
        return getStatusDisplay();
    }
}
