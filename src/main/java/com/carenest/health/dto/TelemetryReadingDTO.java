package com.carenest.health.dto;

import java.sql.Timestamp;

/**
 * Single vital-sign telemetry sample recorded by an ESP32 smartwatch in {@code DeviceTelemetry}.
 */
public class TelemetryReadingDTO {

    private int telemetryId;
    private int recipientId;
    private String deviceCode;
    private int heartRate;
    private Integer spo2;
    private Timestamp recordedAt;

    public int getTelemetryId() {
        return telemetryId;
    }

    public void setTelemetryId(int telemetryId) {
        this.telemetryId = telemetryId;
    }

    public int getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(int recipientId) {
        this.recipientId = recipientId;
    }

    public String getDeviceCode() {
        return deviceCode;
    }

    public void setDeviceCode(String deviceCode) {
        this.deviceCode = deviceCode;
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

    public Timestamp getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Timestamp recordedAt) {
        this.recordedAt = recordedAt;
    }
}
