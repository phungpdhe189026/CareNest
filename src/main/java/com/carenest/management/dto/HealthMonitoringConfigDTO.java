package com.carenest.management.dto;

/** System-wide UC-25 values; timeouts are stored in seconds. */
public record HealthMonitoringConfigDTO(int minHeartRate, int maxHeartRate,
        int elderlyTimeoutSeconds, int familyTimeoutSeconds, int consecutiveAbnormalReports) {
    // Tomcat JSP EL resolves JavaBean getters, not record component methods.
    public int getMinHeartRate() { return minHeartRate; }
    public int getMaxHeartRate() { return maxHeartRate; }
    public int getElderlyTimeoutSeconds() { return elderlyTimeoutSeconds; }
    public int getFamilyTimeoutSeconds() { return familyTimeoutSeconds; }
    public int getConsecutiveAbnormalReports() { return consecutiveAbnormalReports; }
}
