package com.carenest.health.dto;

import com.carenest.common.entity.CareRecipient;
import com.carenest.management.dto.HealthMonitoringConfigDTO;
import java.util.List;

/**
 * Dashboard snapshot for {@code /elderly/smartwatch} and {@code /family/sos} monitoring cards.
 */
public class SmartwatchOverviewDTO {

    private CareRecipient recipient;
    private TelemetryReadingDTO latestTelemetry;
    private boolean deviceOnline;
    private SosAlertViewDTO activeAlert;
    private List<TelemetryReadingDTO> recentTelemetry;
    private List<SosAlertViewDTO> alertHistory;
    private HealthMonitoringConfigDTO rules;
    private EffectiveVitalThresholdsDTO thresholds;

    public CareRecipient getRecipient() {
        return recipient;
    }

    public void setRecipient(CareRecipient recipient) {
        this.recipient = recipient;
    }

    public TelemetryReadingDTO getLatestTelemetry() {
        return latestTelemetry;
    }

    public void setLatestTelemetry(TelemetryReadingDTO latestTelemetry) {
        this.latestTelemetry = latestTelemetry;
    }

    public boolean isDeviceOnline() {
        return deviceOnline;
    }

    public void setDeviceOnline(boolean deviceOnline) {
        this.deviceOnline = deviceOnline;
    }

    public SosAlertViewDTO getActiveAlert() {
        return activeAlert;
    }

    public void setActiveAlert(SosAlertViewDTO activeAlert) {
        this.activeAlert = activeAlert;
    }

    public List<TelemetryReadingDTO> getRecentTelemetry() {
        return recentTelemetry;
    }

    public void setRecentTelemetry(List<TelemetryReadingDTO> recentTelemetry) {
        this.recentTelemetry = recentTelemetry;
    }

    public List<SosAlertViewDTO> getAlertHistory() {
        return alertHistory;
    }

    public void setAlertHistory(List<SosAlertViewDTO> alertHistory) {
        this.alertHistory = alertHistory;
    }

    public HealthMonitoringConfigDTO getRules() {
        return rules;
    }

    public void setRules(HealthMonitoringConfigDTO rules) {
        this.rules = rules;
    }

    public EffectiveVitalThresholdsDTO getThresholds() {
        return thresholds;
    }

    public void setThresholds(EffectiveVitalThresholdsDTO thresholds) {
        this.thresholds = thresholds;
    }
}
