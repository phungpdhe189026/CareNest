package com.carenest.health.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.CareRecipient;
import com.carenest.common.entity.Notification;
import com.carenest.common.util.GeoUtil;
import com.carenest.health.dto.EffectiveVitalThresholdsDTO;
import com.carenest.health.dto.NotificationFeedItem;
import com.carenest.health.dto.SmartwatchOverviewDTO;
import com.carenest.health.dto.SosAlertViewDTO;
import com.carenest.health.dto.TelemetryIngestResultDTO;
import com.carenest.health.dto.TelemetryReadingDTO;
import com.carenest.health.service.VitalThresholdPolicy;
import com.carenest.management.dto.HealthMonitoringConfigDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for Cluster 2: Smartwatch device pairing, {@code DeviceTelemetry} ingest,
 * 3-tier {@code SOSAlerts} escalation, and user {@code Notifications}.
 */
public class TelemetrySosDAO {

    private static final String ACTIVE_SOS_STATUSES = "('WAITING_ELDERLY', 'ESCALATED_FAMILY', 'ESCALATED_STAFF')";
    private static final String SOS_ALERT_SELECT_FROM = "SELECT sa.*, cr.full_name AS recipient_name, cr.home_phone, cr.address, "
            + "cr.nearest_hospital_name, cr.nearest_hospital_phone, "
            + "cr.chronic_conditions, cr.guardian_user_id, cr.is_dependent, cr.active_mode, "
            + "cr.vital_profile, cr.custom_min_hr, cr.custom_max_hr, cr.custom_min_spo2, "
            + "TIMESTAMPDIFF(SECOND, NOW(), sa.next_escalate_at) AS seconds_remaining, "
            + "b.booking_code, "
            + "(SELECT dt.heart_rate FROM DeviceTelemetry dt WHERE dt.recipient_id = cr.recipient_id ORDER BY dt.recorded_at DESC, dt.telemetry_id DESC LIMIT 1) AS latest_hr, "
            + "(SELECT dt.spo2 FROM DeviceTelemetry dt WHERE dt.recipient_id = cr.recipient_id ORDER BY dt.recorded_at DESC, dt.telemetry_id DESC LIMIT 1) AS latest_spo2 "
            + "FROM SOSAlerts sa "
            + "JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
            + "LEFT JOIN Bookings b ON b.booking_id = sa.booking_id ";

    public CareRecipient getRecipientForElderly(int elderlyUserId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            return findRecipientByElderlyUser(conn, elderlyUserId);
        }
    }

    public List<CareRecipient> findRecipientsForGuardian(int guardianUserId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE guardian_user_id = ? AND is_blocked = 0 "
                + "AND (is_dependent = 1 OR link_status = 'APPROVED') ORDER BY full_name ASC";
        List<CareRecipient> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, guardianUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRecipient(rs));
                }
            }
        }
        return list;
    }

    public String bindSmartwatchForElderly(int elderlyUserId, String deviceCode,
                                           boolean safetyMonitoringEnabled, boolean activeMode)
            throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CareRecipient recipient = ensureRecipientForElderly(conn, elderlyUserId);
                if (recipient == null) {
                    conn.rollback();
                    return "not_found";
                }
                if (isDeviceCodeTaken(conn, deviceCode, recipient.getRecipientId())) {
                    conn.rollback();
                    return "duplicate_device";
                }
                updateDeviceColumns(conn, recipient.getRecipientId(), deviceCode, safetyMonitoringEnabled, activeMode);
                conn.commit();
                TelemetryLiveCache.evictRecipient(recipient.getRecipientId());
                return "ok";
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public String bindSmartwatchForDependent(int recipientId, int guardianUserId, String deviceCode,
                                             boolean safetyMonitoringEnabled, boolean activeMode)
            throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String checkSql = "SELECT recipient_id FROM CareRecipients WHERE recipient_id = ? "
                        + "AND guardian_user_id = ? AND is_blocked = 0 FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                    ps.setInt(1, recipientId);
                    ps.setInt(2, guardianUserId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "not_found";
                        }
                    }
                }
                if (isDeviceCodeTaken(conn, deviceCode, recipientId)) {
                    conn.rollback();
                    return "duplicate_device";
                }
                updateDeviceColumns(conn, recipientId, deviceCode, safetyMonitoringEnabled, activeMode);
                conn.commit();
                TelemetryLiveCache.evictRecipient(recipientId);
                return "ok";
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean unbindSmartwatchForElderly(int elderlyUserId) throws SQLException {
        String sql = "UPDATE CareRecipients SET smartwatch_device_code = NULL, safety_monitoring_enabled = 0 "
                + "WHERE elderly_user_id = ?";
        try (Connection conn = DbContext.getConnection()) {
            CareRecipient existing = findRecipientByElderlyUser(conn, elderlyUserId);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, elderlyUserId);
                boolean updated = ps.executeUpdate() > 0;
                if (updated && existing != null) {
                    TelemetryLiveCache.evictRecipient(existing.getRecipientId());
                }
                return updated;
            }
        }
    }

    public boolean updateMonitoringSettingsForElderly(int elderlyUserId, boolean safetyMonitoringEnabled,
                                                      boolean activeMode) throws SQLException {
        String sql = "UPDATE CareRecipients SET safety_monitoring_enabled = ?, active_mode = ? "
                + "WHERE elderly_user_id = ?";
        try (Connection conn = DbContext.getConnection()) {
            CareRecipient existing = findRecipientByElderlyUser(conn, elderlyUserId);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setBoolean(1, safetyMonitoringEnabled);
                ps.setBoolean(2, activeMode);
                ps.setInt(3, elderlyUserId);
                boolean updated = ps.executeUpdate() > 0;
                if (updated && existing != null) {
                    TelemetryLiveCache.resetAlertStreaks(existing.getRecipientId());
                }
                return updated;
            }
        }
    }

    public String updateVitalThresholdsForElderly(int elderlyUserId, VitalThresholdPolicy.SelectionResult selection)
            throws SQLException {
        if (selection == null || !selection.ok()) {
            return selection != null ? selection.errorCode() : "invalid_profile";
        }
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CareRecipient recipient = ensureRecipientForElderly(conn, elderlyUserId);
                if (recipient == null) {
                    conn.rollback();
                    return "not_found";
                }
                CareRecipient locked = lockRecipientById(conn, recipient.getRecipientId());
                if (locked == null) {
                    conn.rollback();
                    return "not_found";
                }
                updateVitalThresholdColumns(conn, locked.getRecipientId(), selection);
                conn.commit();
                TelemetryLiveCache.resetAlertStreaks(locked.getRecipientId());
                return "ok";
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public String updateVitalThresholdsForFamily(int recipientId, int guardianUserId,
                                                 VitalThresholdPolicy.SelectionResult selection,
                                                 boolean safetyMonitoringEnabled, boolean activeMode)
            throws SQLException {
        if (selection == null || !selection.ok()) {
            return selection != null ? selection.errorCode() : "invalid_profile";
        }
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CareRecipient locked = lockRecipientForGuardian(conn, recipientId, guardianUserId);
                if (locked == null) {
                    conn.rollback();
                    return "not_found";
                }
                updateVitalThresholdColumns(conn, locked.getRecipientId(), selection);
                String flagSql = "UPDATE CareRecipients SET safety_monitoring_enabled = ?, active_mode = ? WHERE recipient_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(flagSql)) {
                    ps.setBoolean(1, safetyMonitoringEnabled);
                    ps.setBoolean(2, activeMode);
                    ps.setInt(3, locked.getRecipientId());
                    ps.executeUpdate();
                }
                conn.commit();
                TelemetryLiveCache.resetAlertStreaks(locked.getRecipientId());
                return "ok";
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public TelemetryIngestResultDTO ingestTelemetry(String deviceCode, int heartRate, Integer spo2,
                                                    boolean manualSos, Double lat, Double lng,
                                                    HealthMonitoringConfigDTO rules) throws SQLException {
        TelemetryIngestResultDTO out = new TelemetryIngestResultDTO();
        out.setHeartRate(heartRate);
        out.setSpo2(spo2);

        long nowMs = System.currentTimeMillis();
        try (Connection conn = DbContext.getConnection()) {
            CareRecipient precheck = findRecipientByDeviceCode(conn, deviceCode);
            if (precheck == null) {
                EffectiveVitalThresholdsDTO fallback = VitalThresholdPolicy.fromSystemRules(rules);
                out.setMinHeartRate(fallback.getMinHeartRate());
                out.setMaxHeartRate(fallback.getEffectiveMaxHeartRate());
                out.setMinSpo2(fallback.getMinSpo2());
                out.setOk(false);
                out.setHttpStatus(404);
                out.setMessage("Thiet bi chua duoc gan voi ho so nguoi cao tuoi nao.");
                out.setAlertStatus("UNBOUND");
                return out;
            }

            EffectiveVitalThresholdsDTO thresholds = VitalThresholdPolicy.resolve(precheck, rules);
            out.setMinHeartRate(thresholds.getMinHeartRate());
            out.setMaxHeartRate(thresholds.getEffectiveMaxHeartRate());
            out.setMinSpo2(thresholds.getMinSpo2());

            boolean abnormal = TelemetryLiveCache.isAbnormalVital(heartRate, spo2, thresholds);
            boolean critical = TelemetryLiveCache.isCriticalVital(heartRate, spo2);
            boolean safeRecovery = TelemetryLiveCache.isSafeRecoveryVital(heartRate, spo2, thresholds);
            out.setAbnormal(abnormal);

            SosAlertViewDTO existingAlert = findActiveAlert(conn, precheck.getRecipientId(), rules);
            int requiredTriggerSamples = critical
                    ? TelemetryLiveCache.CRITICAL_ABNORMAL_TRIGGER_SAMPLES
                    : TelemetryLiveCache.MODERATE_ABNORMAL_TRIGGER_SAMPLES;
            int nextAbnormalStreak = TelemetryLiveCache.previewAbnormalStreak(
                    precheck.getRecipientId(), abnormal, nowMs);
            boolean triggerAlertNeeded = existingAlert == null
                    && (manualSos || (precheck.isSafetyMonitoringEnabled()
                    && abnormal && nextAbnormalStreak >= requiredTriggerSamples));

            int nextRecoveryStreak = TelemetryLiveCache.previewRecoveryStreak(
                    precheck.getRecipientId(), existingAlert, safeRecovery, nowMs);
            boolean autoResolveNeeded = !manualSos
                    && nextRecoveryStreak >= TelemetryLiveCache.RECOVERY_SAFE_SAMPLES;

            boolean shouldPersistDb = triggerAlertNeeded || autoResolveNeeded || abnormal
                    || (heartRate > 0 && TelemetryLiveCache.shouldPersistPeriodicSample(precheck.getRecipientId(), nowMs));

            if (!shouldPersistDb) {
                if (heartRate > 0) {
                    TelemetryLiveCache.recordSample(precheck.getRecipientId(), deviceCode, heartRate, spo2,
                            nowMs, 0, false, abnormal, existingAlert, safeRecovery);
                }
                out.setOk(true);
                out.setHttpStatus(200);
                out.setRecipientId(precheck.getRecipientId());
                out.setPersistedToDb(false);
                out.setAlertActive(existingAlert != null);
                out.setAlertId(existingAlert != null ? existingAlert.getAlertId() : null);
                out.setAlertStatus(existingAlert != null ? existingAlert.getStatus() : "NONE");
                if (existingAlert != null && TelemetryLiveCache.isEligibleForAutoResolve(existingAlert) && safeRecovery) {
                    out.setMessage("Da cap nhat chi so live (on dinh " + nextRecoveryStreak + "/"
                            + TelemetryLiveCache.RECOVERY_SAFE_SAMPLES + " mau).");
                } else if (existingAlert != null) {
                    out.setMessage("Da cap nhat chi so live (canh bao SOS van dang mo).");
                } else {
                    out.setMessage("Da cap nhat chi so live (bo dem RAM).");
                }
                return out;
            }

            conn.setAutoCommit(false);
            try {
                CareRecipient recipient = lockRecipientByDeviceCode(conn, deviceCode);
                if (recipient == null) {
                    conn.rollback();
                    out.setOk(false);
                    out.setHttpStatus(404);
                    out.setMessage("Thiet bi chua duoc gan voi ho so nguoi cao tuoi nao.");
                    out.setAlertStatus("UNBOUND");
                    return out;
                }

                EffectiveVitalThresholdsDTO lockedThresholds = VitalThresholdPolicy.resolve(recipient, rules);
                out.setMinHeartRate(lockedThresholds.getMinHeartRate());
                out.setMaxHeartRate(lockedThresholds.getEffectiveMaxHeartRate());
                out.setMinSpo2(lockedThresholds.getMinSpo2());
                abnormal = TelemetryLiveCache.isAbnormalVital(heartRate, spo2, lockedThresholds);
                safeRecovery = TelemetryLiveCache.isSafeRecoveryVital(heartRate, spo2, lockedThresholds);
                out.setAbnormal(abnormal);
                nextAbnormalStreak = TelemetryLiveCache.previewAbnormalStreak(recipient.getRecipientId(), abnormal, nowMs);

                int insertedTelemetryId = 0;
                if (heartRate > 0) {
                    insertedTelemetryId = insertTelemetrySample(conn, recipient.getRecipientId(), deviceCode, heartRate, spo2);
                }

                SosAlertViewDTO activeAlert = findActiveAlert(conn, recipient.getRecipientId(), rules);
                boolean alertCreatedNow = false;
                boolean alertAutoResolvedNow = false;
                Integer resolvedAlertId = null;

                if (activeAlert == null && (manualSos || (recipient.isSafetyMonitoringEnabled()
                        && abnormal && nextAbnormalStreak >= requiredTriggerSamples))) {
                    String source = manualSos ? "MANUAL_ELDERLY" : "SMARTWATCH_HR";
                    Double alertLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : recipient.getLat();
                    Double alertLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : recipient.getLng();
                    activeAlert = createAlertWithNotification(conn, recipient, recipient.getElderlyUserId(),
                            source, alertLat, alertLng, rules, heartRate, spo2);
                    alertCreatedNow = true;
                } else if (!manualSos && activeAlert != null
                        && TelemetryLiveCache.isEligibleForAutoResolve(activeAlert)
                        && TelemetryLiveCache.previewRecoveryStreak(
                                recipient.getRecipientId(), activeAlert, safeRecovery, nowMs)
                        >= TelemetryLiveCache.RECOVERY_SAFE_SAMPLES) {
                    resolvedAlertId = activeAlert.getAlertId();
                    autoResolveSmartwatchAlert(conn, recipient, activeAlert);
                    activeAlert = null;
                    alertAutoResolvedNow = true;
                }

                conn.commit();

                if (heartRate > 0) {
                    TelemetryLiveCache.recordSample(recipient.getRecipientId(), deviceCode, heartRate, spo2,
                            nowMs, insertedTelemetryId, insertedTelemetryId > 0, abnormal, activeAlert, safeRecovery);
                } else if (alertCreatedNow || alertAutoResolvedNow) {
                    TelemetryLiveCache.resetAlertStreaks(recipient.getRecipientId());
                }

                out.setOk(true);
                out.setHttpStatus(200);
                out.setRecipientId(recipient.getRecipientId());
                out.setPersistedToDb(insertedTelemetryId > 0);
                if (alertAutoResolvedNow) {
                    out.setAlertActive(false);
                    out.setAlertId(resolvedAlertId);
                    out.setAlertStatus("RESOLVED");
                    out.setMessage("Chi so sinh ton da on dinh tro lai — canh bao tu dong dong.");
                } else if (activeAlert != null) {
                    out.setAlertActive(true);
                    out.setAlertId(activeAlert.getAlertId());
                    out.setAlertStatus(activeAlert.getStatus());
                    out.setMessage(alertCreatedNow
                            ? "Da ghi nhan & kich hoat canh bao SOS."
                            : "Da cap nhat chi so (canh bao SOS van dang mo).");
                } else {
                    out.setAlertActive(false);
                    out.setAlertId(null);
                    out.setAlertStatus("NONE");
                    out.setMessage(abnormal && recipient.isSafetyMonitoringEnabled()
                            ? "Chi so bat thuong (" + nextAbnormalStreak + "/" + requiredTriggerSamples
                                    + " mau) — dang theo doi xac nhan."
                            : "Da ghi nhan du lieu sinh ton.");
                }
                return out;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public SmartwatchOverviewDTO loadSmartwatchOverview(int elderlyUserId, HealthMonitoringConfigDTO rules)
            throws SQLException {
        SmartwatchOverviewDTO dto = new SmartwatchOverviewDTO();
        dto.setRules(rules);
        try (Connection conn = DbContext.getConnection()) {
            CareRecipient recipient = findRecipientByElderlyUser(conn, elderlyUserId);
            dto.setRecipient(recipient);
            dto.setThresholds(VitalThresholdPolicy.resolve(recipient, rules));
            if (recipient == null) {
                dto.setRecentTelemetry(List.of());
                dto.setAlertHistory(List.of());
                return dto;
            }
            populateRecipientDashboard(conn, dto, recipient);
        }
        return dto;
    }

    public List<SmartwatchOverviewDTO> loadFamilyMonitoringOverviews(int familyUserId, HealthMonitoringConfigDTO rules)
            throws SQLException {
        List<SmartwatchOverviewDTO> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection()) {
            String sql = "SELECT * FROM CareRecipients WHERE guardian_user_id = ? AND is_blocked = 0 "
                    + "AND (is_dependent = 1 OR link_status = 'APPROVED') ORDER BY full_name ASC";
            List<CareRecipient> recipients = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, familyUserId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        recipients.add(mapRecipient(rs));
                    }
                }
            }
            for (CareRecipient r : recipients) {
                SmartwatchOverviewDTO item = new SmartwatchOverviewDTO();
                item.setRules(rules);
                item.setRecipient(r);
                populateRecipientDashboard(conn, item, r);
                list.add(item);
            }
        }
        return list;
    }

    public SosAlertViewDTO triggerManualSosByElderly(int elderlyUserId, Double lat, Double lng,
                                                     HealthMonitoringConfigDTO rules) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CareRecipient recipient = ensureRecipientForElderly(conn, elderlyUserId);
                if (recipient == null) {
                    conn.rollback();
                    return null;
                }
                SosAlertViewDTO existing = findActiveAlert(conn, recipient.getRecipientId(), rules);
                if (existing != null) {
                    conn.commit();
                    return existing;
                }
                Double alertLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : recipient.getLat();
                Double alertLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : recipient.getLng();
                TelemetryReadingDTO latest = TelemetryLiveCache.getLatestSample(recipient.getRecipientId());
                if (latest == null) {
                    latest = findLatestTelemetry(conn, recipient.getRecipientId());
                }
                int hr = latest != null ? latest.getHeartRate() : 0;
                Integer spo2 = latest != null ? latest.getSpo2() : null;
                SosAlertViewDTO created = createAlertWithNotification(
                        conn, recipient, elderlyUserId, "MANUAL_ELDERLY", alertLat, alertLng, rules, hr, spo2);
                conn.commit();
                return created;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public SosAlertViewDTO triggerManualSosByFamily(int recipientId, int familyUserId,
                                                    HealthMonitoringConfigDTO rules) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CareRecipient recipient = lockRecipientForGuardian(conn, recipientId, familyUserId);
                if (recipient == null) {
                    conn.rollback();
                    return null;
                }
                SosAlertViewDTO existing = findActiveAlert(conn, recipient.getRecipientId(), rules);
                if (existing != null) {
                    conn.commit();
                    return existing;
                }
                TelemetryReadingDTO latest = TelemetryLiveCache.getLatestSample(recipient.getRecipientId());
                if (latest == null) {
                    latest = findLatestTelemetry(conn, recipient.getRecipientId());
                }
                int hr = latest != null ? latest.getHeartRate() : 0;
                Integer spo2 = latest != null ? latest.getSpo2() : null;
                SosAlertViewDTO created = insertSosAlert(conn, recipient, familyUserId,
                        "MANUAL_ELDERLY", "ESCALATED_FAMILY", recipient.getLat(), recipient.getLng(),
                        rules.familyTimeoutSeconds());
                insertNotification(conn, familyUserId, created.getBookingId(), "SOS_FAMILY",
                        "Cảnh báo SOS cho " + recipient.getFullName(),
                        buildVitalSummary("Gia đình kích hoạt SOS khẩn cấp", hr, spo2),
                        "/family/sos");
                conn.commit();
                return findAlertById(created.getAlertId());
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean confirmElderlySafe(int alertId, int elderlyUserId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT sa.alert_id, sa.booking_id, sa.status, cr.recipient_id, cr.full_name, cr.guardian_user_id "
                        + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                        + "WHERE sa.alert_id = ? AND cr.elderly_user_id = ? AND sa.status IN " + ACTIVE_SOS_STATUSES + " FOR UPDATE";
                String prevStatus;
                int recipientId;
                Integer bookingId;
                Integer guardianId;
                String recipientName;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, alertId);
                    ps.setInt(2, elderlyUserId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                        prevStatus = rs.getString("status");
                        recipientId = rs.getInt("recipient_id");
                        int bId = rs.getInt("booking_id");
                        bookingId = rs.wasNull() ? null : bId;
                        int gId = rs.getInt("guardian_user_id");
                        guardianId = rs.wasNull() ? null : gId;
                        recipientName = rs.getString("full_name");
                    }
                }

                String note = "ESCALATED_STAFF".equals(prevStatus)
                        ? "Người cao tuổi tự xác nhận Tôi đã an toàn (đóng cảnh báo Tầng 3)"
                        : "Người cao tuổi xác nhận Tôi ổn";
                markAlertResolvedInTx(conn, alertId, note);

                if (("ESCALATED_FAMILY".equals(prevStatus) || "ESCALATED_STAFF".equals(prevStatus)) && guardianId != null) {
                    insertNotification(conn, guardianId, bookingId, "SOS_RESOLVED",
                            "SOS đã đóng: " + recipientName + " xác nhận an toàn", note, "/family/sos");
                }
                if ("ESCALATED_STAFF".equals(prevStatus)) {
                    notifyActiveStaff(conn, bookingId,
                            "SOS Tầng 3 đã đóng: " + recipientName,
                            recipientName + " đã tự xác nhận an toàn trên ứng dụng.",
                            "/staff/sos");
                }
                conn.commit();
                TelemetryLiveCache.resetAlertStreaks(recipientId);
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public String escalateToFamilyByElderly(int alertId, int elderlyUserId, HealthMonitoringConfigDTO rules)
            throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT sa.alert_id, sa.booking_id, cr.recipient_id, cr.full_name, cr.guardian_user_id "
                        + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                        + "WHERE sa.alert_id = ? AND cr.elderly_user_id = ? AND sa.status = 'WAITING_ELDERLY' FOR UPDATE";
                Integer guardianId = null;
                Integer bookingId = null;
                String recipientName = null;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, alertId);
                    ps.setInt(2, elderlyUserId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "not_found";
                        }
                        int gId = rs.getInt("guardian_user_id");
                        guardianId = rs.wasNull() ? null : gId;
                        int bId = rs.getInt("booking_id");
                        bookingId = rs.wasNull() ? null : bId;
                        recipientName = rs.getString("full_name");
                    }
                }

                if (guardianId != null) {
                    String up = "UPDATE SOSAlerts SET status = 'ESCALATED_FAMILY', "
                            + "next_escalate_at = DATE_ADD(NOW(), INTERVAL ? SECOND) WHERE alert_id = ?";
                    try (PreparedStatement ps = conn.prepareStatement(up)) {
                        ps.setInt(1, rules.familyTimeoutSeconds());
                        ps.setInt(2, alertId);
                        ps.executeUpdate();
                    }
                    insertNotification(conn, guardianId, bookingId, "SOS_FAMILY",
                            "KHẨN CẤP: Cảnh báo SOS từ " + recipientName,
                            recipientName + " đã yêu cầu hỗ trợ khẩn cấp. Vui lòng kiểm tra và xác nhận ngay.",
                            "/family/sos");
                    conn.commit();
                    return "escalated_family";
                }

                String upStaff = "UPDATE SOSAlerts SET status = 'ESCALATED_STAFF', next_escalate_at = NULL WHERE alert_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(upStaff)) {
                    ps.setInt(1, alertId);
                    ps.executeUpdate();
                }
                notifyActiveStaff(conn, bookingId,
                        "KHẨN CẤP SOS Tầng 3: " + recipientName,
                        recipientName + " yêu cầu hỗ trợ khẩn cấp (chưa liên kết người thân).",
                        "/staff/sos");
                conn.commit();
                return "escalated_staff";
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean resolveAlertByFamily(int alertId, int familyUserId, String note)
            throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT sa.alert_id, sa.booking_id, sa.status, cr.recipient_id, cr.full_name, cr.elderly_user_id "
                        + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                        + "WHERE sa.alert_id = ? AND cr.guardian_user_id = ? "
                        + "AND sa.status IN " + ACTIVE_SOS_STATUSES + " FOR UPDATE";
                int recipientId;
                Integer bookingId = null;
                Integer elderlyUserId = null;
                String prevStatus;
                String recipientName = null;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, alertId);
                    ps.setInt(2, familyUserId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                        prevStatus = rs.getString("status");
                        recipientId = rs.getInt("recipient_id");
                        int bId = rs.getInt("booking_id");
                        bookingId = rs.wasNull() ? null : bId;
                        int eId = rs.getInt("elderly_user_id");
                        elderlyUserId = rs.wasNull() ? null : eId;
                        recipientName = rs.getString("full_name");
                    }
                }

                String cleanNote = sanitizeResolutionNote(note);
                String resolvedNote = cleanNote != null ? cleanNote : "Người thân xác nhận đã kiểm tra & an toàn";
                markAlertResolvedInTx(conn, alertId, resolvedNote);
                if (elderlyUserId != null) {
                    insertNotification(conn, elderlyUserId, bookingId, "SOS_RESOLVED",
                            "Cảnh báo SOS đã được người thân xác nhận an toàn",
                            resolvedNote, "/elderly/smartwatch");
                }
                if ("ESCALATED_STAFF".equals(prevStatus)) {
                    notifyActiveStaff(conn, bookingId,
                            "SOS Tầng 3 đã đóng: " + recipientName,
                            "Gia đình xác nhận đã kiểm tra & an toàn — " + resolvedNote,
                            "/staff/sos");
                }
                conn.commit();
                TelemetryLiveCache.resetAlertStreaks(recipientId);
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean resolveAlertByStaff(int alertId, int staffUserId, String note) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT sa.alert_id, sa.booking_id, cr.recipient_id, cr.full_name, "
                        + "cr.elderly_user_id, cr.guardian_user_id "
                        + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                        + "WHERE sa.alert_id = ? AND sa.status IN " + ACTIVE_SOS_STATUSES + " FOR UPDATE";
                int recipientId;
                Integer bookingId;
                Integer elderlyUserId;
                Integer guardianUserId;
                String recipientName;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, alertId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                        recipientId = rs.getInt("recipient_id");
                        int bId = rs.getInt("booking_id");
                        bookingId = rs.wasNull() ? null : bId;
                        int eId = rs.getInt("elderly_user_id");
                        elderlyUserId = rs.wasNull() ? null : eId;
                        int gId = rs.getInt("guardian_user_id");
                        guardianUserId = rs.wasNull() ? null : gId;
                        recipientName = rs.getString("full_name");
                    }
                }

                String cleanNote = sanitizeResolutionNote(note);
                String resolvedNote = cleanNote != null
                        ? cleanNote
                        : "CSKH (Staff #" + staffUserId + ") đã liên hệ xác minh và xử lý xong";
                markAlertResolvedInTx(conn, alertId, resolvedNote);

                if (elderlyUserId != null) {
                    insertNotification(conn, elderlyUserId, bookingId, "SOS_RESOLVED",
                            "Cảnh báo SOS đã được CSKH xử lý an toàn",
                            resolvedNote, "/elderly/smartwatch");
                }
                if (guardianUserId != null) {
                    insertNotification(conn, guardianUserId, bookingId, "SOS_RESOLVED",
                            "SOS của " + recipientName + " đã được CSKH xử lý",
                            resolvedNote, "/family/sos");
                }
                conn.commit();
                TelemetryLiveCache.resetAlertStreaks(recipientId);
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Advances expired {@code WAITING_ELDERLY} alerts to {@code ESCALATED_FAMILY} (or directly to
     * {@code ESCALATED_STAFF} when unlinked) and expired {@code ESCALATED_FAMILY} alerts to {@code ESCALATED_STAFF}.
     */
    public int processSosEscalationTick(HealthMonitoringConfigDTO rules) throws SQLException {
        int escalatedCount = 0;
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String dueTier1 = "SELECT sa.alert_id, sa.booking_id, cr.full_name, cr.guardian_user_id "
                        + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                        + "WHERE sa.status = 'WAITING_ELDERLY' AND sa.next_escalate_at IS NOT NULL "
                        + "AND sa.next_escalate_at <= NOW() FOR UPDATE";
                List<DueEscalationRow> tier1Rows = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(dueTier1);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int g = rs.getInt("guardian_user_id");
                        Integer guardianId = rs.wasNull() ? null : g;
                        int b = rs.getInt("booking_id");
                        Integer bookingId = rs.wasNull() ? null : b;
                        tier1Rows.add(new DueEscalationRow(
                                rs.getInt("alert_id"), bookingId, rs.getString("full_name"), guardianId));
                    }
                }
                for (DueEscalationRow row : tier1Rows) {
                    if (row.guardianUserId != null) {
                        String sql = "UPDATE SOSAlerts SET status = 'ESCALATED_FAMILY', "
                                + "next_escalate_at = DATE_ADD(NOW(), INTERVAL ? SECOND) "
                                + "WHERE alert_id = ? AND status = 'WAITING_ELDERLY'";
                        try (PreparedStatement ps = conn.prepareStatement(sql)) {
                            ps.setInt(1, rules.familyTimeoutSeconds());
                            ps.setInt(2, row.alertId);
                            if (ps.executeUpdate() == 1) {
                                escalatedCount++;
                                insertNotification(conn, row.guardianUserId, row.bookingId, "SOS_FAMILY",
                                        "Leo thang Tầng 2: Cảnh báo SOS của " + row.recipientName,
                                        row.recipientName + " chưa phản hồi Tôi ổn sau thời gian chờ. Vui lòng kiểm tra ngay!",
                                        "/family/sos");
                            }
                        }
                    } else {
                        String sql = "UPDATE SOSAlerts SET status = 'ESCALATED_STAFF', next_escalate_at = NULL "
                                + "WHERE alert_id = ? AND status = 'WAITING_ELDERLY'";
                        try (PreparedStatement ps = conn.prepareStatement(sql)) {
                            ps.setInt(1, row.alertId);
                            if (ps.executeUpdate() == 1) {
                                escalatedCount++;
                                notifyActiveStaff(conn, row.bookingId,
                                        "Leo thang Tầng 3: SOS chưa phản hồi - " + row.recipientName,
                                        row.recipientName + " quá hạn phản hồi Tôi ổn (không có người thân liên kết).",
                                        "/staff/sos");
                            }
                        }
                    }
                }

                String dueTier2 = "SELECT sa.alert_id, sa.booking_id, cr.full_name, cr.guardian_user_id "
                        + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                        + "WHERE sa.status = 'ESCALATED_FAMILY' AND sa.next_escalate_at IS NOT NULL "
                        + "AND sa.next_escalate_at <= NOW() FOR UPDATE";
                List<DueEscalationRow> tier2Rows = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(dueTier2);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int g = rs.getInt("guardian_user_id");
                        Integer guardianId = rs.wasNull() ? null : g;
                        int b = rs.getInt("booking_id");
                        Integer bookingId = rs.wasNull() ? null : b;
                        tier2Rows.add(new DueEscalationRow(
                                rs.getInt("alert_id"), bookingId, rs.getString("full_name"), guardianId));
                    }
                }
                for (DueEscalationRow row : tier2Rows) {
                    String sql = "UPDATE SOSAlerts SET status = 'ESCALATED_STAFF', next_escalate_at = NULL "
                            + "WHERE alert_id = ? AND status = 'ESCALATED_FAMILY'";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, row.alertId);
                        if (ps.executeUpdate() == 1) {
                            escalatedCount++;
                            notifyActiveStaff(conn, row.bookingId,
                                    "KHẨN CẤP Tầng 3: SOS quá hạn Gia đình - " + row.recipientName,
                                    "Cảnh báo SOS của " + row.recipientName + " đã quá thời gian chờ người thân, chuyển CSKH xử lý.",
                                    "/staff/sos");
                            if (row.guardianUserId != null) {
                                insertNotification(conn, row.guardianUserId, row.bookingId, "SOS_STAFF",
                                        "SOS đã đẩy lên CSKH (Staff) - " + row.recipientName,
                                        "Do quá thời gian xác nhận ở tầng Gia đình, cảnh báo đã chuyển CSKH can thiệp.",
                                        "/family/sos");
                            }
                        }
                    }
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return escalatedCount;
    }

    public List<SosAlertViewDTO> loadFamilyAlertHistory(int familyUserId, int limit, HealthMonitoringConfigDTO rules)
            throws SQLException {
        return loadAlertsWithFilter(
                "WHERE cr.guardian_user_id = ? "
                + "ORDER BY FIELD(sa.status, 'ESCALATED_FAMILY', 'WAITING_ELDERLY', 'ESCALATED_STAFF', 'RESOLVED'), sa.created_at DESC "
                + "LIMIT ?",
                familyUserId, limit, rules);
    }

    public List<SosAlertViewDTO> loadStaffSosAlerts(int limit, HealthMonitoringConfigDTO rules) throws SQLException {
        return loadAlertsWithFilter(
                "ORDER BY FIELD(sa.status, 'ESCALATED_STAFF', 'ESCALATED_FAMILY', 'WAITING_ELDERLY', 'RESOLVED'), sa.created_at DESC "
                + "LIMIT ?",
                null, limit, rules);
    }

    private List<SosAlertViewDTO> loadAlertsWithFilter(String filterAndOrderClause, Integer paramOne, int limit,
                                                       HealthMonitoringConfigDTO rules)
            throws SQLException {
        String sql = SOS_ALERT_SELECT_FROM + filterAndOrderClause;
        List<SosAlertViewDTO> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (paramOne != null) {
                ps.setInt(idx++, paramOne);
            }
            ps.setInt(idx, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SosAlertViewDTO alert = mapAlertView(rs, rules);
                    if (!"RESOLVED".equals(alert.getStatus())) {
                        applyLiveTelemetry(alert);
                    }
                    list.add(alert);
                }
            }
        }
        return list;
    }

    public List<Notification> findNotificationsByUser(int userId, int limit) throws SQLException {
        String sql = "SELECT notification_id, user_id, booking_id, noti_type, title, message, action_url, is_read, created_at "
                + "FROM Notifications WHERE user_id = ? ORDER BY is_read ASC, created_at DESC, notification_id DESC LIMIT ?";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setNotificationId(rs.getInt("notification_id"));
                    n.setUserId(rs.getInt("user_id"));
                    int bId = rs.getInt("booking_id");
                    n.setBookingId(rs.wasNull() ? null : bId);
                    n.setNotiType(rs.getString("noti_type"));
                    n.setTitle(rs.getString("title"));
                    n.setMessage(rs.getString("message"));
                    n.setActionUrl(rs.getString("action_url"));
                    n.setRead(rs.getBoolean("is_read"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    n.setCreatedAt(ts != null ? ts.toLocalDateTime() : null);
                    list.add(n);
                }
            }
        }
        return list;
    }

    public int countUnreadNotifications(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Notifications WHERE user_id = ? AND is_read = 0";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countPendingStaffSosAlerts() throws SQLException {
        String sql = "SELECT COUNT(*) FROM SOSAlerts WHERE status = 'ESCALATED_STAFF'";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Loads the top-bar dropdown notification feed combining persistent {@code Notifications}
     * with recent customer booking status events.
     */
    public List<NotificationFeedItem> loadCustomerNotificationFeed(int customerId, LocalDateTime lastReadAt)
            throws SQLException {
        List<NotificationFeedItem> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        String dbNotiSql = "SELECT title, message, action_url, is_read, created_at FROM Notifications "
                + "WHERE user_id = ? ORDER BY created_at DESC, notification_id DESC LIMIT 10";
        String bookingSql = "SELECT b.booking_code, b.booking_status, b.cancel_reason, b.payment_status, "
                + "COALESCE(b.cancelled_at, b.accepted_at, b.created_at) AS event_time "
                + "FROM Bookings b "
                + "WHERE (b.creator_user_id = ? OR b.payer_user_id = ?) "
                + "  AND b.booking_status IN ('CANCELLED', 'CONFIRMED', 'IN_PROGRESS', 'CHECKIN_PENDING_OVERRIDE', 'COMPLETED') "
                + "ORDER BY event_time DESC LIMIT 10";

        try (Connection conn = DbContext.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(dbNotiSql)) {
                ps.setInt(1, customerId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String title = rs.getString("title");
                        String body = rs.getString("message");
                        String msg = (title != null && !title.isBlank()) ? (title + ": " + body) : body;
                        Timestamp ts = rs.getTimestamp("created_at");
                        LocalDateTime dt = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
                        boolean isRead = rs.getBoolean("is_read");
                        String url = rs.getString("action_url");
                        String group = dt.toLocalDate().equals(today) ? "Hôm nay" : "Trước đó";
                        list.add(new NotificationFeedItem(
                                msg, formatRelativeTime(dt), group, url != null ? url : "/notifications", isRead));
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(bookingSql)) {
                ps.setInt(1, customerId);
                ps.setInt(2, customerId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String code = rs.getString("booking_code");
                        String status = rs.getString("booking_status");
                        String reason = rs.getString("cancel_reason");
                        String payStatus = rs.getString("payment_status");
                        Timestamp ts = rs.getTimestamp("event_time");
                        LocalDateTime dt = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

                        String msg;
                        if ("CANCELLED".equals(status)) {
                            String reasonText = "NO_CAREGIVER_AVAILABLE".equals(reason)
                                    ? "do hiện tại không có Caregiver sẵn sàng cho dịch vụ này"
                                    : "theo yêu cầu";
                            msg = "Đơn #" + code + " đã bị hủy " + reasonText + ".";
                        } else if ("CHECKIN_PENDING_OVERRIDE".equals(status)) {
                            msg = "Đơn #" + code + " đang sẵn sàng để Điều dưỡng Check-in.";
                        } else if ("CONFIRMED".equals(status)) {
                            msg = "Đơn #" + code + " đã được gán Điều dưỡng thành công.";
                        } else if ("IN_PROGRESS".equals(status)) {
                            msg = "Điều dưỡng đã Check-in và bắt đầu ca chăm sóc cho đơn #" + code + ".";
                        } else {
                            msg = "Đơn #" + code + " đã hoàn tất. Bạn có thể gửi báo cáo và đánh giá dịch vụ.";
                        }
                        if ("REFUND_REQUIRED".equals(payStatus)) {
                            msg += " (Đang chờ hoàn tiền ngoài hệ thống)";
                        }

                        boolean isRead = lastReadAt != null && !dt.isAfter(lastReadAt);
                        String group = dt.toLocalDate().equals(today) ? "Hôm nay" : "Trước đó";
                        list.add(new NotificationFeedItem(
                                msg, formatRelativeTime(dt), group, "/customer/appointments", isRead));
                    }
                }
            }
        }
        return list;
    }

    private static String formatRelativeTime(LocalDateTime dt) {
        long mins = Duration.between(dt, LocalDateTime.now()).toMinutes();
        if (mins < 1) {
            return "Vừa xong";
        }
        if (mins < 60) {
            return mins + " phút trước";
        }
        long hours = mins / 60;
        if (hours < 24 && dt.toLocalDate().equals(LocalDate.now())) {
            return hours + " giờ trước";
        }
        return dt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'lúc' HH:mm"));
    }

    public boolean markNotificationRead(int notificationId, int userId) throws SQLException {
        String sql = "UPDATE Notifications SET is_read = 1 WHERE notification_id = ? AND user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public int markAllNotificationsRead(int userId) throws SQLException {
        String sql = "UPDATE Notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        }
    }

    public boolean deleteNotification(int notificationId, int userId) throws SQLException {
        String sql = "DELETE FROM Notifications WHERE notification_id = ? AND user_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public int deleteReadNotifications(int userId) throws SQLException {
        String sql = "DELETE FROM Notifications WHERE user_id = ? AND is_read = 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        }
    }

    private void populateRecipientDashboard(Connection conn, SmartwatchOverviewDTO dto, CareRecipient recipient)
            throws SQLException {
        dto.setThresholds(VitalThresholdPolicy.resolve(recipient, dto.getRules()));
        List<TelemetryReadingDTO> dbRecent = loadRecentTelemetry(
                conn, recipient.getRecipientId(), TelemetryLiveCache.MAX_RECENT_SAMPLES);
        List<TelemetryReadingDTO> merged = TelemetryLiveCache.mergeRecent(
                recipient.getRecipientId(), dbRecent, TelemetryLiveCache.MAX_RECENT_SAMPLES);
        dto.setRecentTelemetry(merged);
        if (!merged.isEmpty()) {
            TelemetryReadingDTO latest = merged.get(0);
            dto.setLatestTelemetry(latest);
            boolean online = TelemetryLiveCache.isRecentlyActive(recipient.getRecipientId(), System.currentTimeMillis())
                    || (latest.getTelemetryId() > 0 && isTelemetryRecent(conn, latest.getTelemetryId()));
            dto.setDeviceOnline(online);
        }
        dto.setActiveAlert(findActiveAlert(conn, recipient.getRecipientId(), dto.getRules()));
        dto.setAlertHistory(loadAlertHistoryForRecipient(conn, recipient.getRecipientId(), 10, dto.getRules()));
    }

    public int deleteExpiredTelemetry(int retentionDays, int batchLimit) throws SQLException {
        String sql = "DELETE FROM DeviceTelemetry WHERE recorded_at < DATE_SUB(NOW(), INTERVAL ? DAY) LIMIT ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, retentionDays));
            ps.setInt(2, Math.max(1, batchLimit));
            return ps.executeUpdate();
        }
    }

    private boolean isTelemetryRecent(Connection conn, int telemetryId) throws SQLException {
        String sql = "SELECT TIMESTAMPDIFF(SECOND, recorded_at, NOW()) <= 60 FROM DeviceTelemetry WHERE telemetry_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, telemetryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private SosAlertViewDTO createAlertWithNotification(Connection conn, CareRecipient recipient,
                                                        Integer triggeredByUserId, String alertSource,
                                                        Double alertLat, Double alertLng,
                                                        HealthMonitoringConfigDTO rules,
                                                        int heartRate, Integer spo2) throws SQLException {
        // Dependent profiles without an Elderly login account escalate straight to Family.
        boolean hasElderlyLogin = recipient.getElderlyUserId() != null;
        String initialStatus = hasElderlyLogin ? "WAITING_ELDERLY" : "ESCALATED_FAMILY";
        int timeoutSec = hasElderlyLogin ? rules.elderlyTimeoutSeconds() : rules.familyTimeoutSeconds();
        SosAlertViewDTO created = insertSosAlert(conn, recipient, triggeredByUserId,
                alertSource, initialStatus, alertLat, alertLng, timeoutSec);

        String title = "MANUAL_ELDERLY".equals(alertSource)
                ? "Cảnh báo nút SOS khẩn cấp - " + recipient.getFullName()
                : "Cảnh báo chỉ số Smartwatch bất thường - " + recipient.getFullName();
        String msg = buildVitalSummary(
                "MANUAL_ELDERLY".equals(alertSource) ? "Đã bấm nút SOS" : "Chỉ số vượt ngưỡng an toàn",
                heartRate, spo2);

        if (hasElderlyLogin) {
            insertNotification(conn, recipient.getElderlyUserId(), created.getBookingId(), "SOS_ALERT",
                    title, msg + " — Hãy xác nhận 'Tôi ổn' nếu bạn an toàn.", "/elderly/smartwatch");
        } else if (recipient.getGuardianUserId() != null) {
            insertNotification(conn, recipient.getGuardianUserId(), created.getBookingId(), "SOS_FAMILY",
                    title, msg, "/family/sos");
        }
        return created;
    }

    private SosAlertViewDTO insertSosAlert(Connection conn, CareRecipient recipient, Integer triggeredByUserId,
                                           String alertSource, String status, Double alertLat, Double alertLng,
                                           int timeoutSeconds) throws SQLException {
        Integer activeBookingId = findActiveBookingId(conn, recipient.getRecipientId());
        String sql = "INSERT INTO SOSAlerts (recipient_id, booking_id, triggered_by_user_id, alert_source, status, "
                + "alert_lat, alert_lng, next_escalate_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, DATE_ADD(NOW(), INTERVAL ? SECOND))";
        int alertId;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, recipient.getRecipientId());
            if (activeBookingId != null) ps.setInt(2, activeBookingId);
            else ps.setNull(2, Types.INTEGER);
            if (triggeredByUserId != null) ps.setInt(3, triggeredByUserId);
            else ps.setNull(3, Types.INTEGER);
            ps.setString(4, alertSource);
            ps.setString(5, status);
            if (alertLat != null) ps.setDouble(6, alertLat);
            else ps.setNull(6, Types.DECIMAL);
            if (alertLng != null) ps.setDouble(7, alertLng);
            else ps.setNull(7, Types.DECIMAL);
            ps.setInt(8, timeoutSeconds);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                alertId = keys.getInt(1);
            }
        }
        return findAlertById(conn, alertId, null);
    }

    private Integer findActiveBookingId(Connection conn, int recipientId) throws SQLException {
        String sql = "SELECT booking_id FROM Bookings WHERE recipient_id = ? "
                + "AND booking_status IN ('IN_PROGRESS', 'CHECKIN_PENDING_OVERRIDE', 'CONFIRMED') "
                + "ORDER BY FIELD(booking_status, 'IN_PROGRESS', 'CHECKIN_PENDING_OVERRIDE', 'CONFIRMED'), start_time DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private int insertTelemetrySample(Connection conn, int recipientId, String deviceCode,
                                      int heartRate, Integer spo2) throws SQLException {
        String sql = "INSERT INTO DeviceTelemetry (recipient_id, device_code, heart_rate, spo2) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, recipientId);
            ps.setString(2, deviceCode);
            ps.setInt(3, heartRate);
            if (spo2 != null && spo2 > 0) ps.setInt(4, spo2);
            else ps.setNull(4, Types.INTEGER);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    private List<TelemetryReadingDTO> loadRecentTelemetry(Connection conn, int recipientId, int limit)
            throws SQLException {
        String sql = "SELECT telemetry_id, recipient_id, device_code, heart_rate, spo2, recorded_at "
                + "FROM DeviceTelemetry WHERE recipient_id = ? ORDER BY recorded_at DESC, telemetry_id DESC LIMIT ?";
        List<TelemetryReadingDTO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TelemetryReadingDTO dto = new TelemetryReadingDTO();
                    dto.setTelemetryId(rs.getInt("telemetry_id"));
                    dto.setRecipientId(rs.getInt("recipient_id"));
                    dto.setDeviceCode(rs.getString("device_code"));
                    dto.setHeartRate(rs.getInt("heart_rate"));
                    int s = rs.getInt("spo2");
                    dto.setSpo2(rs.wasNull() ? null : s);
                    dto.setRecordedAt(rs.getTimestamp("recorded_at"));
                    list.add(dto);
                }
            }
        }
        return list;
    }

    private TelemetryReadingDTO findLatestTelemetry(Connection conn, int recipientId) throws SQLException {
        List<TelemetryReadingDTO> items = loadRecentTelemetry(conn, recipientId, 1);
        return items.isEmpty() ? null : items.get(0);
    }

    private SosAlertViewDTO findActiveAlert(Connection conn, int recipientId, HealthMonitoringConfigDTO rules)
            throws SQLException {
        String sql = SOS_ALERT_SELECT_FROM
                + "WHERE sa.recipient_id = ? AND sa.status IN " + ACTIVE_SOS_STATUSES + " "
                + "ORDER BY sa.created_at DESC, sa.alert_id DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                SosAlertViewDTO alert = mapAlertView(rs, rules);
                applyLiveTelemetry(alert);
                return alert;
            }
        }
    }

    private List<SosAlertViewDTO> loadAlertHistoryForRecipient(Connection conn, int recipientId, int limit,
                                                               HealthMonitoringConfigDTO rules)
            throws SQLException {
        String sql = "SELECT sa.*, cr.full_name AS recipient_name, cr.home_phone, cr.address, "
                + "cr.nearest_hospital_name, cr.nearest_hospital_phone, "
                + "cr.chronic_conditions, cr.guardian_user_id, cr.is_dependent, cr.active_mode, "
                + "cr.vital_profile, cr.custom_min_hr, cr.custom_max_hr, cr.custom_min_spo2, "
                + "TIMESTAMPDIFF(SECOND, NOW(), sa.next_escalate_at) AS seconds_remaining, "
                + "b.booking_code, NULL AS latest_hr, NULL AS latest_spo2 "
                + "FROM SOSAlerts sa "
                + "JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                + "LEFT JOIN Bookings b ON b.booking_id = sa.booking_id "
                + "WHERE sa.recipient_id = ? ORDER BY sa.created_at DESC, sa.alert_id DESC LIMIT ?";
        List<SosAlertViewDTO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAlertView(rs, rules));
                }
            }
        }
        return list;
    }

    private SosAlertViewDTO findAlertById(int alertId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            return findAlertById(conn, alertId, null);
        }
    }

    private SosAlertViewDTO findAlertById(Connection conn, int alertId, HealthMonitoringConfigDTO rules)
            throws SQLException {
        String sql = SOS_ALERT_SELECT_FROM + "WHERE sa.alert_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alertId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapAlertView(rs, rules) : null;
            }
        }
    }

    private CareRecipient ensureRecipientForElderly(Connection conn, int elderlyUserId) throws SQLException {
        CareRecipient existing = findRecipientByElderlyUser(conn, elderlyUserId);
        if (existing != null) {
            return existing;
        }
        String insertSql = "INSERT INTO CareRecipients (elderly_user_id, is_dependent, link_status, full_name, "
                + "address, lat, lng, home_phone) "
                + "SELECT user_id, 0, 'NONE', full_name, 'Chưa cập nhật', 21.0285110, 105.8544440, phone "
                + "FROM Users WHERE user_id = ? AND role = 'ELDERLY' AND status = 'ACTIVE'";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            ps.setInt(1, elderlyUserId);
            if (ps.executeUpdate() == 0) {
                return null;
            }
        }
        return findRecipientByElderlyUser(conn, elderlyUserId);
    }

    private CareRecipient findRecipientByElderlyUser(Connection conn, int elderlyUserId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE elderly_user_id = ? AND is_blocked = 0 LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, elderlyUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRecipient(rs) : null;
            }
        }
    }

    private CareRecipient findRecipientByDeviceCode(Connection conn, String deviceCode) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE smartwatch_device_code = ? AND is_blocked = 0 LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deviceCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRecipient(rs) : null;
            }
        }
    }

    private CareRecipient lockRecipientByDeviceCode(Connection conn, String deviceCode) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE smartwatch_device_code = ? AND is_blocked = 0 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deviceCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRecipient(rs) : null;
            }
        }
    }

    private CareRecipient lockRecipientById(Connection conn, int recipientId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE recipient_id = ? AND is_blocked = 0 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRecipient(rs) : null;
            }
        }
    }

    private CareRecipient lockRecipientForGuardian(Connection conn, int recipientId, int guardianUserId)
            throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE recipient_id = ? AND guardian_user_id = ? "
                + "AND is_blocked = 0 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            ps.setInt(2, guardianUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRecipient(rs) : null;
            }
        }
    }

    private boolean isDeviceCodeTaken(Connection conn, String deviceCode, int excludeRecipientId) throws SQLException {
        String sql = "SELECT 1 FROM CareRecipients WHERE smartwatch_device_code = ? AND recipient_id <> ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deviceCode);
            ps.setInt(2, excludeRecipientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void updateVitalThresholdColumns(Connection conn, int recipientId,
                                             VitalThresholdPolicy.SelectionResult sel) throws SQLException {
        String sql = "UPDATE CareRecipients SET vital_profile = ?, custom_min_hr = ?, custom_max_hr = ?, "
                + "custom_min_spo2 = ? WHERE recipient_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sel.profileCode());
            setNullableInt(ps, 2, sel.customMinHr());
            setNullableInt(ps, 3, sel.customMaxHr());
            setNullableInt(ps, 4, sel.customMinSpo2());
            ps.setInt(5, recipientId);
            ps.executeUpdate();
        }
    }

    private void updateDeviceColumns(Connection conn, int recipientId, String deviceCode,
                                     boolean safetyMonitoringEnabled, boolean activeMode) throws SQLException {
        String sql = "UPDATE CareRecipients SET smartwatch_device_code = ?, "
                + "safety_monitoring_enabled = ?, active_mode = ? WHERE recipient_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deviceCode);
            ps.setBoolean(2, safetyMonitoringEnabled);
            ps.setBoolean(3, activeMode);
            ps.setInt(4, recipientId);
            ps.executeUpdate();
        }
    }

    private void notifyActiveStaff(Connection conn, Integer bookingId, String title, String message, String actionUrl)
            throws SQLException {
        String staffSql = "SELECT user_id FROM Users WHERE role = 'STAFF' AND status = 'ACTIVE' AND is_blocked = 0";
        List<Integer> staffIds = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(staffSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                staffIds.add(rs.getInt(1));
            }
        }
        for (int staffId : staffIds) {
            insertNotification(conn, staffId, bookingId, "SOS_STAFF", title, message, actionUrl);
        }
    }

    private void insertNotification(Connection conn, int userId, Integer bookingId, String type,
                                    String title, String message, String actionUrl) throws SQLException {
        String sql = "INSERT INTO Notifications (user_id, booking_id, noti_type, title, message, action_url) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            if (bookingId != null) ps.setInt(2, bookingId);
            else ps.setNull(2, Types.INTEGER);
            ps.setString(3, type);
            ps.setString(4, truncate(title, 150));
            ps.setString(5, truncate(message, 500));
            ps.setString(6, truncate(actionUrl, 255));
            ps.executeUpdate();
        }
    }

    private String buildVitalSummary(String prefix, int heartRate, Integer spo2) {
        StringBuilder sb = new StringBuilder(prefix);
        if (heartRate > 0) {
            sb.append(" (Nhịp tim: ").append(heartRate).append(" bpm");
            if (spo2 != null && spo2 > 0) {
                sb.append(", SpO2: ").append(spo2).append("%");
            }
            sb.append(")");
        }
        return sb.toString();
    }

    private CareRecipient mapRecipient(ResultSet rs) throws SQLException {
        CareRecipient r = new CareRecipient();
        r.setRecipientId(rs.getInt("recipient_id"));
        int eId = rs.getInt("elderly_user_id");
        r.setElderlyUserId(rs.wasNull() ? null : eId);
        int gId = rs.getInt("guardian_user_id");
        r.setGuardianUserId(rs.wasNull() ? null : gId);
        r.setDependent(rs.getBoolean("is_dependent"));
        r.setLinkStatus(rs.getString("link_status"));
        r.setFullName(rs.getString("full_name"));
        r.setAddress(rs.getString("address"));
        r.setLat(rs.getDouble("lat"));
        r.setLng(rs.getDouble("lng"));
        r.setHomePhone(rs.getString("home_phone"));
        r.setNearestHospitalName(rs.getString("nearest_hospital_name"));
        r.setNearestHospitalPhone(rs.getString("nearest_hospital_phone"));
        r.setChronicConditions(rs.getString("chronic_conditions"));
        r.setSmartwatchDeviceCode(rs.getString("smartwatch_device_code"));
        r.setSafetyMonitoringEnabled(rs.getBoolean("safety_monitoring_enabled"));
        r.setActiveMode(rs.getBoolean("active_mode"));
        r.setVitalProfile(rs.getString("vital_profile"));
        r.setCustomMinHr(getNullableInt(rs, "custom_min_hr"));
        r.setCustomMaxHr(getNullableInt(rs, "custom_max_hr"));
        r.setCustomMinSpo2(getNullableInt(rs, "custom_min_spo2"));
        Timestamp lastSafe = rs.getTimestamp("last_safety_confirmed_at");
        r.setLastSafetyConfirmedAt(lastSafe != null ? lastSafe.toLocalDateTime() : null);
        return r;
    }

    private SosAlertViewDTO mapAlertView(ResultSet rs, HealthMonitoringConfigDTO rules) throws SQLException {
        SosAlertViewDTO dto = new SosAlertViewDTO();
        dto.setAlertId(rs.getInt("alert_id"));
        dto.setRecipientId(rs.getInt("recipient_id"));
        dto.setRecipientName(rs.getString("recipient_name"));
        dto.setHomePhone(rs.getString("home_phone"));
        dto.setAddress(rs.getString("address"));
        dto.setNearestHospitalName(rs.getString("nearest_hospital_name"));
        dto.setNearestHospitalPhone(rs.getString("nearest_hospital_phone"));
        dto.setChronicConditions(rs.getString("chronic_conditions"));
        int bId = rs.getInt("booking_id");
        dto.setBookingId(rs.wasNull() ? null : bId);
        dto.setActiveBookingCode(rs.getString("booking_code"));
        dto.setAlertSource(rs.getString("alert_source"));
        dto.setStatus(rs.getString("status"));
        Object latObj = rs.getObject("alert_lat");
        Object lngObj = rs.getObject("alert_lng");
        dto.setAlertLat(latObj != null ? ((Number) latObj).doubleValue() : null);
        dto.setAlertLng(lngObj != null ? ((Number) lngObj).doubleValue() : null);
        dto.setNextEscalateAt(rs.getTimestamp("next_escalate_at"));
        dto.setCreatedAt(rs.getTimestamp("created_at"));
        dto.setResolvedAt(rs.getTimestamp("resolved_at"));
        dto.setResolutionNote(rs.getString("resolution_note"));
        Object hrObj = rs.getObject("latest_hr");
        Object spo2Obj = rs.getObject("latest_spo2");
        dto.setLatestHeartRate(hrObj != null ? ((Number) hrObj).intValue() : null);
        dto.setLatestSpo2(spo2Obj != null ? ((Number) spo2Obj).intValue() : null);
        long rem = rs.getLong("seconds_remaining");
        dto.setSecondsRemaining(rs.wasNull() ? 0 : Math.max(0, rem));

        CareRecipient thresholdOwner = new CareRecipient();
        thresholdOwner.setGuardianUserId(getNullableInt(rs, "guardian_user_id"));
        thresholdOwner.setDependent(rs.getBoolean("is_dependent"));
        thresholdOwner.setActiveMode(rs.getBoolean("active_mode"));
        thresholdOwner.setVitalProfile(rs.getString("vital_profile"));
        thresholdOwner.setCustomMinHr(getNullableInt(rs, "custom_min_hr"));
        thresholdOwner.setCustomMaxHr(getNullableInt(rs, "custom_max_hr"));
        thresholdOwner.setCustomMinSpo2(getNullableInt(rs, "custom_min_spo2"));
        dto.setThresholds(VitalThresholdPolicy.resolve(thresholdOwner, rules));
        return dto;
    }

    private static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int val = rs.getInt(column);
        return rs.wasNull() ? null : val;
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value != null) {
            ps.setInt(index, value);
        } else {
            ps.setNull(index, Types.INTEGER);
        }
    }

    private void autoResolveSmartwatchAlert(Connection conn, CareRecipient recipient, SosAlertViewDTO activeAlert)
            throws SQLException {
        String note = "Hệ thống tự động đóng: chỉ số sinh tồn đã ổn định trở lại ("
                + TelemetryLiveCache.RECOVERY_SAFE_SAMPLES + " mẫu liên tiếp an toàn)";
        markAlertResolvedInTx(conn, activeAlert.getAlertId(), note);
        if (recipient.getElderlyUserId() != null) {
            insertNotification(conn, recipient.getElderlyUserId(), activeAlert.getBookingId(), "SOS_RESOLVED",
                    "Cảnh báo Smartwatch đã tự động đóng", note, "/elderly/smartwatch");
        }
        if ("ESCALATED_FAMILY".equals(activeAlert.getStatus()) && recipient.getGuardianUserId() != null) {
            insertNotification(conn, recipient.getGuardianUserId(), activeAlert.getBookingId(), "SOS_RESOLVED",
                    "SOS của " + recipient.getFullName() + " đã tự động đóng", note, "/family/sos");
        }
    }

    private void markAlertResolvedInTx(Connection conn, int alertId, String resolutionNote) throws SQLException {
        String sql = "UPDATE SOSAlerts sa "
                + "JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                + "SET sa.status = 'RESOLVED', sa.next_escalate_at = NULL, sa.resolved_at = NOW(), "
                + "    sa.resolution_note = ?, cr.last_safety_confirmed_at = NOW() "
                + "WHERE sa.alert_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resolutionNote);
            ps.setInt(2, alertId);
            ps.executeUpdate();
        }
    }

    private String sanitizeResolutionNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        String trimmed = note.trim();
        return trimmed.length() > 450 ? trimmed.substring(0, 450) : trimmed;
    }

    private void applyLiveTelemetry(SosAlertViewDTO alert) {
        TelemetryReadingDTO live = TelemetryLiveCache.getLatestSample(alert.getRecipientId());
        if (live != null) {
            alert.setLatestHeartRate(live.getHeartRate());
            if (live.getSpo2() != null) {
                alert.setLatestSpo2(live.getSpo2());
            }
        }
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    private static final class DueEscalationRow {
        final int alertId;
        final Integer bookingId;
        final String recipientName;
        final Integer guardianUserId;

        DueEscalationRow(int alertId, Integer bookingId, String recipientName, Integer guardianUserId) {
            this.alertId = alertId;
            this.bookingId = bookingId;
            this.recipientName = recipientName;
            this.guardianUserId = guardianUserId;
        }
    }
}
