package com.carenest.shift.dto;

import java.sql.Timestamp;

/**
 * Caregiver GPS and registered base-address coordinates for map display.
 */
public class CaregiverLocationDTO {

    private String baseAddress;
    private double baseLat;
    private double baseLng;
    private Double currentLat;
    private Double currentLng;
    private double effectiveLat;
    private double effectiveLng;
    private boolean liveGps;
    private Timestamp locationUpdatedAt;

    public String getBaseAddress() {
        return baseAddress;
    }

    public void setBaseAddress(String baseAddress) {
        this.baseAddress = baseAddress;
    }

    public double getBaseLat() {
        return baseLat;
    }

    public void setBaseLat(double baseLat) {
        this.baseLat = baseLat;
    }

    public double getBaseLng() {
        return baseLng;
    }

    public void setBaseLng(double baseLng) {
        this.baseLng = baseLng;
    }

    public Double getCurrentLat() {
        return currentLat;
    }

    public void setCurrentLat(Double currentLat) {
        this.currentLat = currentLat;
    }

    public Double getCurrentLng() {
        return currentLng;
    }

    public void setCurrentLng(Double currentLng) {
        this.currentLng = currentLng;
    }

    public double getEffectiveLat() {
        return effectiveLat;
    }

    public void setEffectiveLat(double effectiveLat) {
        this.effectiveLat = effectiveLat;
    }

    public double getEffectiveLng() {
        return effectiveLng;
    }

    public void setEffectiveLng(double effectiveLng) {
        this.effectiveLng = effectiveLng;
    }

    public boolean isLiveGps() {
        return liveGps;
    }

    public void setLiveGps(boolean liveGps) {
        this.liveGps = liveGps;
    }

    public Timestamp getLocationUpdatedAt() {
        return locationUpdatedAt;
    }

    public void setLocationUpdatedAt(Timestamp locationUpdatedAt) {
        this.locationUpdatedAt = locationUpdatedAt;
    }
}
