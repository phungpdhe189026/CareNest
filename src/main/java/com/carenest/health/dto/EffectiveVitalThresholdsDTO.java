package com.carenest.health.dto;

/**
 * Effective vital-sign alert thresholds resolved for a specific {@code CareRecipient}
 * after applying profile presets/overrides, Active Mode adjustment, and clinical safety bounds.
 */
public class EffectiveVitalThresholdsDTO {

    private String profileCode;
    private String profileLabel;
    private int minHeartRate;
    private int baseMaxHeartRate;
    private int effectiveMaxHeartRate;
    private int minSpo2;
    private boolean activeMode;
    private boolean personalized;
    private boolean editableByFamily;
    private boolean editableByElderly;
    private int safeRecoveryMinHr;
    private int safeRecoveryMaxHr;
    private int safeRecoveryMinSpo2;
    private String summaryText;

    public String getProfileCode() {
        return profileCode;
    }

    public void setProfileCode(String profileCode) {
        this.profileCode = profileCode;
    }

    public String getProfileLabel() {
        return profileLabel;
    }

    public void setProfileLabel(String profileLabel) {
        this.profileLabel = profileLabel;
    }

    public int getMinHeartRate() {
        return minHeartRate;
    }

    public void setMinHeartRate(int minHeartRate) {
        this.minHeartRate = minHeartRate;
    }

    public int getBaseMaxHeartRate() {
        return baseMaxHeartRate;
    }

    public void setBaseMaxHeartRate(int baseMaxHeartRate) {
        this.baseMaxHeartRate = baseMaxHeartRate;
    }

    public int getEffectiveMaxHeartRate() {
        return effectiveMaxHeartRate;
    }

    public void setEffectiveMaxHeartRate(int effectiveMaxHeartRate) {
        this.effectiveMaxHeartRate = effectiveMaxHeartRate;
    }

    public int getMinSpo2() {
        return minSpo2;
    }

    public void setMinSpo2(int minSpo2) {
        this.minSpo2 = minSpo2;
    }

    public boolean isActiveMode() {
        return activeMode;
    }

    public void setActiveMode(boolean activeMode) {
        this.activeMode = activeMode;
    }

    public boolean isPersonalized() {
        return personalized;
    }

    public void setPersonalized(boolean personalized) {
        this.personalized = personalized;
    }

    public boolean isEditableByFamily() {
        return editableByFamily;
    }

    public void setEditableByFamily(boolean editableByFamily) {
        this.editableByFamily = editableByFamily;
    }

    public boolean isEditableByElderly() {
        return editableByElderly;
    }

    public void setEditableByElderly(boolean editableByElderly) {
        this.editableByElderly = editableByElderly;
    }

    public int getSafeRecoveryMinHr() {
        return safeRecoveryMinHr;
    }

    public void setSafeRecoveryMinHr(int safeRecoveryMinHr) {
        this.safeRecoveryMinHr = safeRecoveryMinHr;
    }

    public int getSafeRecoveryMaxHr() {
        return safeRecoveryMaxHr;
    }

    public void setSafeRecoveryMaxHr(int safeRecoveryMaxHr) {
        this.safeRecoveryMaxHr = safeRecoveryMaxHr;
    }

    public int getSafeRecoveryMinSpo2() {
        return safeRecoveryMinSpo2;
    }

    public void setSafeRecoveryMinSpo2(int safeRecoveryMinSpo2) {
        this.safeRecoveryMinSpo2 = safeRecoveryMinSpo2;
    }

    public String getSummaryText() {
        return summaryText;
    }

    public void setSummaryText(String summaryText) {
        this.summaryText = summaryText;
    }
}
