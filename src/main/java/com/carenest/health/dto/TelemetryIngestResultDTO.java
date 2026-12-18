package com.carenest.health.dto;

/**
 * Outcome returned to ESP32 hardware after ingesting telemetry into {@code /api/iot-telemetry}.
 */
public class TelemetryIngestResultDTO {

    private boolean ok;
    private int httpStatus;
    private String message;
    private Integer recipientId;
    private int heartRate;
    private Integer spo2;
    private boolean abnormal;
    private boolean alertActive;
    private boolean persistedToDb;
    private Integer alertId;
    private String alertStatus;
    private int minHeartRate;
    private int maxHeartRate;
    private int minSpo2;

    public boolean isOk() {
        return ok;
    }

    public void setOk(boolean ok) {
        this.ok = ok;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public void setHttpStatus(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(Integer recipientId) {
        this.recipientId = recipientId;
    }

    public int getHeartRate() {
        return heartRate;
    }

    public void setHeartRate(int heartRate) {
        this.heartRate = heartRate;
    }

    public Integer getSpo2() {
        return spo2;
    }

    public void setSpo2(Integer spo2) {
        this.spo2 = spo2;
    }

    public boolean isAbnormal() {
        return abnormal;
    }

    public void setAbnormal(boolean abnormal) {
        this.abnormal = abnormal;
    }

    public boolean isAlertActive() {
        return alertActive;
    }

    public void setAlertActive(boolean alertActive) {
        this.alertActive = alertActive;
    }

    public boolean isPersistedToDb() {
        return persistedToDb;
    }

    public void setPersistedToDb(boolean persistedToDb) {
        this.persistedToDb = persistedToDb;
    }

    public Integer getAlertId() {
        return alertId;
    }

    public void setAlertId(Integer alertId) {
        this.alertId = alertId;
    }

    public String getAlertStatus() {
        return alertStatus;
    }

    public void setAlertStatus(String alertStatus) {
        this.alertStatus = alertStatus;
    }

    public int getMinHeartRate() {
        return minHeartRate;
    }

    public void setMinHeartRate(int minHeartRate) {
        this.minHeartRate = minHeartRate;
    }

    public int getMaxHeartRate() {
        return maxHeartRate;
    }

    public void setMaxHeartRate(int maxHeartRate) {
        this.maxHeartRate = maxHeartRate;
    }

    public int getMinSpo2() {
        return minSpo2;
    }

    public void setMinSpo2(int minSpo2) {
        this.minSpo2 = minSpo2;
    }
}
