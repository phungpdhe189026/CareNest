package com.carenest.health.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.CareRecipient;
import com.carenest.common.util.JdbcHelper;
import com.carenest.health.dto.SosAlertViewDTO;
import com.carenest.health.dto.TelemetryReadingDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure JDBC data access object for Smartwatch device pairing, {@code DeviceTelemetry} persistence,
 * and {@code SOSAlerts} persistence/queries.
 * Threshold policy, live-cache evaluation, escalation rules, and notification orchestration live in
 * {@link com.carenest.health.service.TelemetrySosService}.
 */
public class TelemetrySosDAO {

    private static final String ACTIVE_SOS_STATUSES = "('WAITING_ELDERLY', 'ESCALATED_FAMILY', 'ESCALATED_STAFF')";
    private static final String SOS_ALERT_SELECT_FROM =
            "SELECT sa.*, cr.full_name AS recipient_name, cr.home_phone, cr.address, "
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

    /**
     * Raw SOS alert row paired with recipient threshold columns for hydration in the service layer.
     */
    public record SosAlertRecord(SosAlertViewDTO alert, CareRecipient thresholdOwner) {
    }

    /**
     * Locked SOS alert metadata used for state transitions and notification routing.
     */
    public record AlertTransitionSnapshot(
            int alertId,
            Integer bookingId,
            String status,
            int recipientId,
            String recipientName,
            Integer elderlyUserId,
            Integer guardianUserId) {
    }

    /**
     * Due SOS escalation candidate row locked for scheduler tier advancement.
     */
    public record DueEscalationRow(
            int alertId,
            Integer bookingId,
            String recipientName,
            Integer guardianUserId) {
    }

    // -------------------------------------------------------------------------
    // CareRecipient lookup / locking / watch settings
    // -------------------------------------------------------------------------

    public List<CareRecipient> findRecipientsForGuardian(int guardianUserId) throws SQLException {
        try (Connection conn = DbContext.getConnection()) {
            return findRecipientsForGuardian(conn, guardianUserId);
        }
    }

    public List<CareRecipient> findRecipientsForGuardian(Connection conn, int guardianUserId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE guardian_user_id = ? AND is_blocked = 0 "
                + "ORDER BY is_dependent ASC, full_name ASC";
        List<CareRecipient> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, guardianUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRecipient(rs));
                }
            }
        }
        return list;
    }

    public CareRecipient findRecipientByElderlyUser(Connection conn, int elderlyUserId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE elderly_user_id = ? AND is_blocked = 0 LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, elderlyUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRecipient(rs) : null;
            }
        }
    }

    public CareRecipient ensureRecipientForElderly(Connection conn, int elderlyUserId) throws SQLException {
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

    public CareRecipient findRecipientByDeviceCode(Connection conn, String deviceCode) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE smartwatch_device_code = ? AND is_blocked = 0 LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deviceCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRecipient(rs) : null;
            }
        }
    }

    public CareRecipient lockRecipientByDeviceCode(Connection conn, String deviceCode) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE smartwatch_device_code = ? AND is_blocked = 0 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deviceCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRecipient(rs) : null;
            }
        }
    }

    public CareRecipient lockRecipientById(Connection conn, int recipientId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE recipient_id = ? AND is_blocked = 0 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRecipient(rs) : null;
            }
        }
    }

    public CareRecipient lockRecipientForGuardian(Connection conn, int recipientId, int guardianUserId)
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

    public boolean isDeviceCodeTaken(Connection conn, String deviceCode, int excludeRecipientId) throws SQLException {
        String sql = "SELECT 1 FROM CareRecipients WHERE smartwatch_device_code = ? AND recipient_id <> ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deviceCode);
            ps.setInt(2, excludeRecipientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void updateDeviceColumns(Connection conn, int recipientId, String deviceCode,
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

    public boolean clearDeviceBindingByElderly(Connection conn, int elderlyUserId) throws SQLException {
        String sql = "UPDATE CareRecipients SET smartwatch_device_code = NULL, safety_monitoring_enabled = 0 "
                + "WHERE elderly_user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, elderlyUserId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateMonitoringFlagsByElderly(Connection conn, int elderlyUserId,
                                                  boolean safetyMonitoringEnabled, boolean activeMode)
            throws SQLException {
        String sql = "UPDATE CareRecipients SET safety_monitoring_enabled = ?, active_mode = ? "
                + "WHERE elderly_user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, safetyMonitoringEnabled);
            ps.setBoolean(2, activeMode);
            ps.setInt(3, elderlyUserId);
            return ps.executeUpdate() > 0;
        }
    }

    public void updateMonitoringFlags(Connection conn, int recipientId,
                                      boolean safetyMonitoringEnabled, boolean activeMode) throws SQLException {
        String sql = "UPDATE CareRecipients SET safety_monitoring_enabled = ?, active_mode = ? WHERE recipient_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, safetyMonitoringEnabled);
            ps.setBoolean(2, activeMode);
            ps.setInt(3, recipientId);
            ps.executeUpdate();
        }
    }

    public void updateVitalThresholdColumns(Connection conn, int recipientId, String profileCode,
                                            Integer customMinHr, Integer customMaxHr, Integer customMinSpo2)
            throws SQLException {
        String sql = "UPDATE CareRecipients SET vital_profile = ?, custom_min_hr = ?, custom_max_hr = ?, "
                + "custom_min_spo2 = ? WHERE recipient_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, profileCode);
            JdbcHelper.setNullableInt(ps, 2, customMinHr);
            JdbcHelper.setNullableInt(ps, 3, customMaxHr);
            JdbcHelper.setNullableInt(ps, 4, customMinSpo2);
            ps.setInt(5, recipientId);
            ps.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // DeviceTelemetry SQL
    // -------------------------------------------------------------------------

    public int insertTelemetrySample(Connection conn, int recipientId, String deviceCode,
                                     int heartRate, Integer spo2) throws SQLException {
        String sql = "INSERT INTO DeviceTelemetry (recipient_id, device_code, heart_rate, spo2) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, recipientId);
            ps.setString(2, deviceCode);
            ps.setInt(3, heartRate);
            JdbcHelper.setNullableInt(ps, 4, (spo2 != null && spo2 > 0) ? spo2 : null);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public List<TelemetryReadingDTO> loadRecentTelemetry(Connection conn, int recipientId, int limit)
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
                    dto.setSpo2(JdbcHelper.getNullableInt(rs, "spo2"));
                    dto.setRecordedAt(rs.getTimestamp("recorded_at"));
                    list.add(dto);
                }
            }
        }
        return list;
    }

    public TelemetryReadingDTO findLatestTelemetry(Connection conn, int recipientId) throws SQLException {
        List<TelemetryReadingDTO> items = loadRecentTelemetry(conn, recipientId, 1);
        return items.isEmpty() ? null : items.get(0);
    }

    public boolean isTelemetryRecent(Connection conn, int telemetryId, int onlineWindowSeconds) throws SQLException {
        String sql = "SELECT TIMESTAMPDIFF(SECOND, recorded_at, NOW()) <= ? FROM DeviceTelemetry WHERE telemetry_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, onlineWindowSeconds);
            ps.setInt(2, telemetryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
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

    // -------------------------------------------------------------------------
    // SOSAlerts SQL
    // -------------------------------------------------------------------------

    public SosAlertRecord findActiveAlert(Connection conn, int recipientId) throws SQLException {
        String sql = SOS_ALERT_SELECT_FROM
                + "WHERE sa.recipient_id = ? AND sa.status IN " + ACTIVE_SOS_STATUSES + " "
                + "ORDER BY sa.created_at DESC, sa.alert_id DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapAlertRecord(rs) : null;
            }
        }
    }

    public SosAlertRecord findAlertById(Connection conn, int alertId) throws SQLException {
        String sql = SOS_ALERT_SELECT_FROM + "WHERE sa.alert_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alertId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapAlertRecord(rs) : null;
            }
        }
    }

    public List<SosAlertRecord> loadAlertHistoryForRecipient(Connection conn, int recipientId, int limit)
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
        List<SosAlertRecord> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAlertRecord(rs));
                }
            }
        }
        return list;
    }

    public List<SosAlertRecord> loadFamilyAlerts(int familyUserId, int limit) throws SQLException {
        String clause = "WHERE cr.guardian_user_id = ? "
                + "ORDER BY FIELD(sa.status, 'ESCALATED_FAMILY', 'WAITING_ELDERLY', 'ESCALATED_STAFF', 'RESOLVED'), sa.created_at DESC "
                + "LIMIT ?";
        return loadAlertsWithFilter(clause, familyUserId, limit);
    }

    public List<SosAlertRecord> loadStaffAlerts(int limit) throws SQLException {
        String clause = "ORDER BY FIELD(sa.status, 'ESCALATED_STAFF', 'ESCALATED_FAMILY', 'WAITING_ELDERLY', 'RESOLVED'), sa.created_at DESC "
                + "LIMIT ?";
        return loadAlertsWithFilter(clause, null, limit);
    }

    public int countPendingStaffSosAlerts() throws SQLException {
        String sql = "SELECT COUNT(*) FROM SOSAlerts WHERE status = 'ESCALATED_STAFF'";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public Integer findActiveBookingId(Connection conn, int recipientId) throws SQLException {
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

    public int insertSosAlert(Connection conn, int recipientId, Integer activeBookingId,
                              Integer triggeredByUserId, String alertSource, String status,
                              Double alertLat, Double alertLng, int timeoutSeconds) throws SQLException {
        String sql = "INSERT INTO SOSAlerts (recipient_id, booking_id, triggered_by_user_id, alert_source, status, "
                + "alert_lat, alert_lng, next_escalate_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, DATE_ADD(NOW(), INTERVAL ? SECOND))";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, recipientId);
            JdbcHelper.setNullableInt(ps, 2, activeBookingId);
            JdbcHelper.setNullableInt(ps, 3, triggeredByUserId);
            ps.setString(4, alertSource);
            ps.setString(5, status);
            JdbcHelper.setNullableDouble(ps, 6, alertLat);
            JdbcHelper.setNullableDouble(ps, 7, alertLng);
            ps.setInt(8, timeoutSeconds);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public AlertTransitionSnapshot lockAlertForElderly(Connection conn, int alertId, int elderlyUserId, boolean waitingOnly)
            throws SQLException {
        String statusFilter = waitingOnly ? "sa.status = 'WAITING_ELDERLY'" : "sa.status IN " + ACTIVE_SOS_STATUSES;
        String sql = "SELECT sa.alert_id, sa.booking_id, sa.status, cr.recipient_id, cr.full_name, "
                + "cr.elderly_user_id, cr.guardian_user_id "
                + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                + "WHERE sa.alert_id = ? AND cr.elderly_user_id = ? AND " + statusFilter + " FOR UPDATE";
        return lockSingleAlert(conn, sql, alertId, elderlyUserId);
    }

    public AlertTransitionSnapshot lockAlertForFamily(Connection conn, int alertId, int familyUserId)
            throws SQLException {
        String sql = "SELECT sa.alert_id, sa.booking_id, sa.status, cr.recipient_id, cr.full_name, "
                + "cr.elderly_user_id, cr.guardian_user_id "
                + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                + "WHERE sa.alert_id = ? AND cr.guardian_user_id = ? AND sa.status IN " + ACTIVE_SOS_STATUSES + " FOR UPDATE";
        return lockSingleAlert(conn, sql, alertId, familyUserId);
    }

    public AlertTransitionSnapshot lockActiveAlertForStaff(Connection conn, int alertId) throws SQLException {
        String sql = "SELECT sa.alert_id, sa.booking_id, sa.status, cr.recipient_id, cr.full_name, "
                + "cr.elderly_user_id, cr.guardian_user_id "
                + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                + "WHERE sa.alert_id = ? AND sa.status IN " + ACTIVE_SOS_STATUSES + " FOR UPDATE";
        return lockSingleAlert(conn, sql, alertId, null);
    }

    public boolean updateAlertEscalation(Connection conn, int alertId, String fromStatus, String toStatus,
                                         Integer nextTimeoutSeconds) throws SQLException {
        String escalateExpr = nextTimeoutSeconds != null
                ? "DATE_ADD(NOW(), INTERVAL ? SECOND)"
                : "NULL";
        String sql = "UPDATE SOSAlerts SET status = ?, next_escalate_at = " + escalateExpr
                + " WHERE alert_id = ? AND status = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setString(idx++, toStatus);
            if (nextTimeoutSeconds != null) {
                ps.setInt(idx++, nextTimeoutSeconds);
            }
            ps.setInt(idx++, alertId);
            ps.setString(idx, fromStatus);
            return ps.executeUpdate() == 1;
        }
    }

    public void markAlertResolved(Connection conn, int alertId, String resolutionNote) throws SQLException {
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

    public List<DueEscalationRow> findDueEscalations(Connection conn, String status) throws SQLException {
        String sql = "SELECT sa.alert_id, sa.booking_id, cr.full_name, cr.guardian_user_id "
                + "FROM SOSAlerts sa JOIN CareRecipients cr ON cr.recipient_id = sa.recipient_id "
                + "WHERE sa.status = ? AND sa.next_escalate_at IS NOT NULL "
                + "AND sa.next_escalate_at <= NOW() FOR UPDATE";
        List<DueEscalationRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new DueEscalationRow(
                            rs.getInt("alert_id"),
                            JdbcHelper.getNullableInt(rs, "booking_id"),
                            rs.getString("full_name"),
                            JdbcHelper.getNullableInt(rs, "guardian_user_id")));
                }
            }
        }
        return rows;
    }

    // -------------------------------------------------------------------------
    // Pure JDBC mapping helpers
    // -------------------------------------------------------------------------

    private List<SosAlertRecord> loadAlertsWithFilter(String filterAndOrderClause, Integer paramOne, int limit)
            throws SQLException {
        String sql = SOS_ALERT_SELECT_FROM + filterAndOrderClause;
        List<SosAlertRecord> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (paramOne != null) {
                ps.setInt(idx++, paramOne);
            }
            ps.setInt(idx, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAlertRecord(rs));
                }
            }
        }
        return list;
    }

    private AlertTransitionSnapshot lockSingleAlert(Connection conn, String sql, int alertId, Integer secondParam)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alertId);
            if (secondParam != null) {
                ps.setInt(2, secondParam);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new AlertTransitionSnapshot(
                        rs.getInt("alert_id"),
                        JdbcHelper.getNullableInt(rs, "booking_id"),
                        rs.getString("status"),
                        rs.getInt("recipient_id"),
                        rs.getString("full_name"),
                        JdbcHelper.getNullableInt(rs, "elderly_user_id"),
                        JdbcHelper.getNullableInt(rs, "guardian_user_id"));
            }
        }
    }

    private CareRecipient mapRecipient(ResultSet rs) throws SQLException {
        CareRecipient r = new CareRecipient();
        r.setRecipientId(rs.getInt("recipient_id"));
        r.setElderlyUserId(JdbcHelper.getNullableInt(rs, "elderly_user_id"));
        r.setGuardianUserId(JdbcHelper.getNullableInt(rs, "guardian_user_id"));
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
        r.setCustomMinHr(JdbcHelper.getNullableInt(rs, "custom_min_hr"));
        r.setCustomMaxHr(JdbcHelper.getNullableInt(rs, "custom_max_hr"));
        r.setCustomMinSpo2(JdbcHelper.getNullableInt(rs, "custom_min_spo2"));
        Timestamp lastSafe = rs.getTimestamp("last_safety_confirmed_at");
        r.setLastSafetyConfirmedAt(lastSafe != null ? lastSafe.toLocalDateTime() : null);
        return r;
    }

    private SosAlertRecord mapAlertRecord(ResultSet rs) throws SQLException {
        SosAlertViewDTO dto = new SosAlertViewDTO();
        dto.setAlertId(rs.getInt("alert_id"));
        dto.setRecipientId(rs.getInt("recipient_id"));
        dto.setRecipientName(rs.getString("recipient_name"));
        dto.setHomePhone(rs.getString("home_phone"));
        dto.setAddress(rs.getString("address"));
        dto.setNearestHospitalName(rs.getString("nearest_hospital_name"));
        dto.setNearestHospitalPhone(rs.getString("nearest_hospital_phone"));
        dto.setChronicConditions(rs.getString("chronic_conditions"));
        dto.setBookingId(JdbcHelper.getNullableInt(rs, "booking_id"));
        dto.setActiveBookingCode(rs.getString("booking_code"));
        dto.setAlertSource(rs.getString("alert_source"));
        dto.setStatus(rs.getString("status"));
        dto.setAlertLat(JdbcHelper.getNullableDouble(rs, "alert_lat"));
        dto.setAlertLng(JdbcHelper.getNullableDouble(rs, "alert_lng"));
        dto.setNextEscalateAt(rs.getTimestamp("next_escalate_at"));
        dto.setCreatedAt(rs.getTimestamp("created_at"));
        dto.setResolvedAt(rs.getTimestamp("resolved_at"));
        dto.setResolutionNote(rs.getString("resolution_note"));
        dto.setLatestHeartRate(JdbcHelper.getNullableInt(rs, "latest_hr"));
        dto.setLatestSpo2(JdbcHelper.getNullableInt(rs, "latest_spo2"));
        long rem = rs.getLong("seconds_remaining");
        dto.setSecondsRemaining(rs.wasNull() ? 0 : Math.max(0, rem));

        CareRecipient thresholdOwner = new CareRecipient();
        thresholdOwner.setGuardianUserId(JdbcHelper.getNullableInt(rs, "guardian_user_id"));
        thresholdOwner.setDependent(rs.getBoolean("is_dependent"));
        thresholdOwner.setActiveMode(rs.getBoolean("active_mode"));
        thresholdOwner.setVitalProfile(rs.getString("vital_profile"));
        thresholdOwner.setCustomMinHr(JdbcHelper.getNullableInt(rs, "custom_min_hr"));
        thresholdOwner.setCustomMaxHr(JdbcHelper.getNullableInt(rs, "custom_max_hr"));
        thresholdOwner.setCustomMinSpo2(JdbcHelper.getNullableInt(rs, "custom_min_spo2"));
        return new SosAlertRecord(dto, thresholdOwner);
    }
}
