package com.carenest.health.service;

import com.carenest.common.entity.CareRecipient;
import com.carenest.common.entity.Notification;
import com.carenest.health.dao.TelemetrySosDAO;
import com.carenest.health.dto.NotificationFeedItem;
import com.carenest.health.dto.SmartwatchOverviewDTO;
import com.carenest.health.dto.SosAlertViewDTO;
import com.carenest.health.dto.TelemetryIngestResultDTO;
import com.carenest.management.dto.HealthMonitoringConfigDTO;
import com.carenest.management.service.SystemRuleService;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Coordinates Smartwatch ESP32 telemetry validation, {@code SystemRules} threshold detection,
 * 3-tier SOS escalation, and Family/Elderly safety confirmations.
 */
public class TelemetrySosService {

    private static final Pattern DEVICE_CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{4,50}$");
    private static final long RULES_CACHE_TTL_MS = 5_000L;
    private static final int TELEMETRY_RETENTION_DAYS = 7;
    private static final long TELEMETRY_CLEANUP_INTERVAL_MS = 3_600_000L;
    private static final HealthMonitoringConfigDTO FALLBACK_RULES =
            new HealthMonitoringConfigDTO(50, 110, 300, 180, 3);

    private final TelemetrySosDAO dao;
    private final SystemRuleService ruleService;
    private volatile HealthMonitoringConfigDTO cachedRules;
    private volatile long cachedRulesAtMs;
    private volatile long lastTelemetryCleanupAtMs;

    public TelemetrySosService() {
        this(new TelemetrySosDAO(), new SystemRuleService());
    }

    TelemetrySosService(TelemetrySosDAO dao, SystemRuleService ruleService) {
        this.dao = dao;
        this.ruleService = ruleService;
    }

    public String normalizeDeviceCode(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toUpperCase();
    }

    public boolean isValidDeviceCode(String code) {
        return code != null && DEVICE_CODE_PATTERN.matcher(code).matches();
    }

    public HealthMonitoringConfigDTO loadHealthRules() {
        long now = System.currentTimeMillis();
        HealthMonitoringConfigDTO snapshot = cachedRules;
        if (snapshot != null && (now - cachedRulesAtMs) < RULES_CACHE_TTL_MS) {
            return snapshot;
        }
        try {
            HealthMonitoringConfigDTO loaded = ruleService.getHealthMonitoringConfig();
            cachedRules = loaded;
            cachedRulesAtMs = now;
            return loaded;
        } catch (Exception ignored) {
            return snapshot != null ? snapshot : FALLBACK_RULES;
        }
    }

    public String bindSmartwatchForElderly(int elderlyUserId, String rawDeviceCode,
                                           boolean safetyMonitoringEnabled, boolean activeMode)
            throws SQLException {
        String code = normalizeDeviceCode(rawDeviceCode);
        if (!isValidDeviceCode(code)) {
            return "invalid_code";
        }
        return dao.bindSmartwatchForElderly(elderlyUserId, code, safetyMonitoringEnabled, activeMode);
    }

    public String bindSmartwatchForDependent(int recipientId, int guardianUserId, String rawDeviceCode,
                                             boolean safetyMonitoringEnabled, boolean activeMode)
            throws SQLException {
        String code = normalizeDeviceCode(rawDeviceCode);
        if (!isValidDeviceCode(code)) {
            return "invalid_code";
        }
        return dao.bindSmartwatchForDependent(recipientId, guardianUserId, code, safetyMonitoringEnabled, activeMode);
    }

    public boolean unbindSmartwatchForElderly(int elderlyUserId) throws SQLException {
        return dao.unbindSmartwatchForElderly(elderlyUserId);
    }

    public boolean updateMonitoringSettingsForElderly(int elderlyUserId, boolean safetyMonitoringEnabled,
                                                      boolean activeMode) throws SQLException {
        return dao.updateMonitoringSettingsForElderly(elderlyUserId, safetyMonitoringEnabled, activeMode);
    }

    public String updateVitalThresholdsForElderly(int elderlyUserId, String profileCode,
                                                  Integer minHr, Integer maxHr, Integer minSpo2) throws SQLException {
        VitalThresholdPolicy.SelectionResult sel =
                VitalThresholdPolicy.validateSelection(profileCode, minHr, maxHr, minSpo2);
        if (!sel.ok()) {
            return sel.errorCode();
        }
        return dao.updateVitalThresholdsForElderly(elderlyUserId, sel);
    }

    public String updateVitalThresholdsForFamily(int recipientId, int guardianUserId, String profileCode,
                                                 Integer minHr, Integer maxHr, Integer minSpo2,
                                                 boolean safetyMonitoringEnabled, boolean activeMode)
            throws SQLException {
        VitalThresholdPolicy.SelectionResult sel =
                VitalThresholdPolicy.validateSelection(profileCode, minHr, maxHr, minSpo2);
        if (!sel.ok()) {
            return sel.errorCode();
        }
        return dao.updateVitalThresholdsForFamily(recipientId, guardianUserId, sel, safetyMonitoringEnabled, activeMode);
    }

    public TelemetryIngestResultDTO ingestTelemetry(String rawDeviceCode, Integer heartRate, Integer spo2,
                                                    boolean manualSos, Double lat, Double lng)
            throws SQLException {
        String code = normalizeDeviceCode(rawDeviceCode);
        if (!isValidDeviceCode(code)) {
            return errorResult(400, "Ma thiet bi (deviceCode) khong hop le (4-50 ky tu A-Z, 0-9, -, _).");
        }
        int hr = heartRate != null ? heartRate : 0;
        if (hr < 0 || hr > 250) {
            return errorResult(400, "Gia tri nhip tim (heartRate) ngoai pham vi hop le (0-250 bpm).");
        }
        if (spo2 != null && (spo2 < 0 || spo2 > 100)) {
            return errorResult(400, "Gia tri SpO2 ngoai pham vi hop le (0-100%).");
        }
        if (hr == 0 && !manualSos) {
            return errorResult(400, "Can it nhat chi so heartRate > 0 hoac tin hieu sos=true.");
        }
        HealthMonitoringConfigDTO rules = loadHealthRules();
        return dao.ingestTelemetry(code, hr, spo2, manualSos, lat, lng, rules);
    }

    public SmartwatchOverviewDTO loadSmartwatchOverview(int elderlyUserId) throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        dao.processSosEscalationTick(rules);
        return dao.loadSmartwatchOverview(elderlyUserId, rules);
    }

    public List<SmartwatchOverviewDTO> loadFamilyMonitoringOverviews(int familyUserId) throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        dao.processSosEscalationTick(rules);
        return dao.loadFamilyMonitoringOverviews(familyUserId, rules);
    }

    public List<SosAlertViewDTO> loadFamilyAlertHistory(int familyUserId) throws SQLException {
        return dao.loadFamilyAlertHistory(familyUserId, 20, loadHealthRules());
    }

    public List<CareRecipient> findRecipientsForGuardian(int familyUserId) throws SQLException {
        return dao.findRecipientsForGuardian(familyUserId);
    }

    public SosAlertViewDTO triggerManualSosByElderly(int elderlyUserId, Double lat, Double lng) throws SQLException {
        return dao.triggerManualSosByElderly(elderlyUserId, lat, lng, loadHealthRules());
    }

    public SosAlertViewDTO triggerManualSosByFamily(int recipientId, int familyUserId) throws SQLException {
        return dao.triggerManualSosByFamily(recipientId, familyUserId, loadHealthRules());
    }

    public boolean confirmElderlySafe(int alertId, int elderlyUserId) throws SQLException {
        return dao.confirmElderlySafe(alertId, elderlyUserId);
    }

    public String escalateToFamilyByElderly(int alertId, int elderlyUserId) throws SQLException {
        return dao.escalateToFamilyByElderly(alertId, elderlyUserId, loadHealthRules());
    }

    public boolean resolveAlertByFamily(int alertId, int familyUserId, String note) throws SQLException {
        return dao.resolveAlertByFamily(alertId, familyUserId, note);
    }

    public List<SosAlertViewDTO> loadStaffSosAlerts() throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        dao.processSosEscalationTick(rules);
        return dao.loadStaffSosAlerts(50, rules);
    }

    public boolean resolveAlertByStaff(int alertId, int staffUserId, String note) throws SQLException {
        return dao.resolveAlertByStaff(alertId, staffUserId, note);
    }

    public int runEscalationTick() throws SQLException {
        return dao.processSosEscalationTick(loadHealthRules());
    }

    public int cleanupExpiredTelemetryIfDue() throws SQLException {
        long now = System.currentTimeMillis();
        if (lastTelemetryCleanupAtMs != 0L && (now - lastTelemetryCleanupAtMs) < TELEMETRY_CLEANUP_INTERVAL_MS) {
            return 0;
        }
        lastTelemetryCleanupAtMs = now;
        return dao.deleteExpiredTelemetry(TELEMETRY_RETENTION_DAYS, 5000);
    }

    public List<Notification> getNotificationsForUser(int userId) throws SQLException {
        return dao.findNotificationsByUser(userId, 50);
    }

    public int countUnreadNotifications(int userId) throws SQLException {
        return dao.countUnreadNotifications(userId);
    }

    public int countPendingStaffSosAlerts() throws SQLException {
        return dao.countPendingStaffSosAlerts();
    }

    public List<NotificationFeedItem> loadCustomerNotificationFeed(int customerId, LocalDateTime lastReadAt)
            throws SQLException {
        return dao.loadCustomerNotificationFeed(customerId, lastReadAt);
    }

    public boolean markNotificationRead(int notificationId, int userId) throws SQLException {
        return dao.markNotificationRead(notificationId, userId);
    }

    public int markAllNotificationsRead(int userId) throws SQLException {
        return dao.markAllNotificationsRead(userId);
    }

    public boolean deleteNotification(int notificationId, int userId) throws SQLException {
        return dao.deleteNotification(notificationId, userId);
    }

    public int deleteReadNotifications(int userId) throws SQLException {
        return dao.deleteReadNotifications(userId);
    }

    private TelemetryIngestResultDTO errorResult(int httpStatus, String message) {
        TelemetryIngestResultDTO out = new TelemetryIngestResultDTO();
        out.setOk(false);
        out.setHttpStatus(httpStatus);
        out.setMessage(message);
        out.setAlertStatus("ERROR");
        return out;
    }
}
