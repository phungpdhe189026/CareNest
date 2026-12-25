package com.carenest.health.service;

import com.carenest.common.entity.CareRecipient;
import com.carenest.common.service.NotificationService;
import com.carenest.common.util.DbTransaction;
import com.carenest.common.util.GeoUtil;
import com.carenest.health.dao.TelemetryLiveCache;
import com.carenest.health.dao.TelemetrySosDAO;
import com.carenest.health.dao.TelemetrySosDAO.AlertTransitionSnapshot;
import com.carenest.health.dao.TelemetrySosDAO.DueEscalationRow;
import com.carenest.health.dao.TelemetrySosDAO.SosAlertRecord;
import com.carenest.health.dto.EffectiveVitalThresholdsDTO;
import com.carenest.health.dto.SmartwatchOverviewDTO;
import com.carenest.health.dto.SosAlertViewDTO;
import com.carenest.health.dto.TelemetryIngestResultDTO;
import com.carenest.health.dto.TelemetryReadingDTO;
import com.carenest.management.dto.HealthMonitoringConfigDTO;
import com.carenest.management.service.SystemRuleService;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Coordinates Smartwatch ESP32 telemetry validation, {@code SystemRules} threshold detection,
 * live-cache evaluation, 3-tier SOS escalation, and notification dispatching.
 */
public class TelemetrySosService {

    private static final Pattern DEVICE_CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{4,50}$");
    private static final long RULES_CACHE_TTL_MS = 5_000L;
    private static final int TELEMETRY_RETENTION_DAYS = 7;
    private static final long TELEMETRY_CLEANUP_INTERVAL_MS = 3_600_000L;
    private static final int ONLINE_WINDOW_SECONDS = 60;
    private static final HealthMonitoringConfigDTO FALLBACK_RULES =
            new HealthMonitoringConfigDTO(50, 110, 300, 180, 3);

    private final TelemetrySosDAO dao;
    private final SystemRuleService ruleService;
    private final NotificationService notificationService;
    private final DbTransaction tx;
    private volatile HealthMonitoringConfigDTO cachedRules;
    private volatile long cachedRulesAtMs;
    private volatile long lastTelemetryCleanupAtMs;

    public TelemetrySosService() {
        this(new TelemetrySosDAO(), new SystemRuleService(), new NotificationService(), new DbTransaction());
    }

    TelemetrySosService(TelemetrySosDAO dao, SystemRuleService ruleService, NotificationService notificationService) {
        this(dao, ruleService, notificationService, new DbTransaction());
    }

    TelemetrySosService(TelemetrySosDAO dao, SystemRuleService ruleService,
                        NotificationService notificationService, DbTransaction tx) {
        this.dao = dao;
        this.ruleService = ruleService;
        this.notificationService = notificationService;
        this.tx = tx;
    }

    public String normalizeDeviceCode(String raw) {
        return raw == null ? "" : raw.trim().toUpperCase();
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

    // -------------------------------------------------------------------------
    // Device pairing & threshold configuration
    // -------------------------------------------------------------------------

    public String bindSmartwatchForElderly(int elderlyUserId, String rawDeviceCode,
                                           boolean safetyMonitoringEnabled, boolean activeMode)
            throws SQLException {
        String code = normalizeDeviceCode(rawDeviceCode);
        if (!isValidDeviceCode(code)) {
            return "invalid_code";
        }
        BindOutcome outcome = tx.run(conn -> {
            CareRecipient recipient = dao.ensureRecipientForElderly(conn, elderlyUserId);
            if (recipient == null) {
                conn.rollback();
                return new BindOutcome("not_found", null);
            }
            if (dao.isDeviceCodeTaken(conn, code, recipient.getRecipientId())) {
                conn.rollback();
                return new BindOutcome("duplicate_device", null);
            }
            dao.updateDeviceColumns(conn, recipient.getRecipientId(), code, safetyMonitoringEnabled, activeMode);
            return new BindOutcome("ok", recipient.getRecipientId());
        });
        if ("ok".equals(outcome.status()) && outcome.recipientId() != null) {
            TelemetryLiveCache.evictRecipient(outcome.recipientId());
        }
        return outcome.status();
    }

    public String bindSmartwatchForDependent(int recipientId, int guardianUserId, String rawDeviceCode,
                                             boolean safetyMonitoringEnabled, boolean activeMode)
            throws SQLException {
        String code = normalizeDeviceCode(rawDeviceCode);
        if (!isValidDeviceCode(code)) {
            return "invalid_code";
        }
        String status = tx.run(conn -> {
            CareRecipient locked = dao.lockRecipientForGuardian(conn, recipientId, guardianUserId);
            if (locked == null) {
                conn.rollback();
                return "not_found";
            }
            if (dao.isDeviceCodeTaken(conn, code, recipientId)) {
                conn.rollback();
                return "duplicate_device";
            }
            dao.updateDeviceColumns(conn, recipientId, code, safetyMonitoringEnabled, activeMode);
            return "ok";
        });
        if ("ok".equals(status)) {
            TelemetryLiveCache.evictRecipient(recipientId);
        }
        return status;
    }

    public boolean unbindSmartwatchForElderly(int elderlyUserId) throws SQLException {
        try (Connection conn = tx.openConnection()) {
            CareRecipient existing = dao.findRecipientByElderlyUser(conn, elderlyUserId);
            boolean updated = dao.clearDeviceBindingByElderly(conn, elderlyUserId);
            if (updated && existing != null) {
                TelemetryLiveCache.evictRecipient(existing.getRecipientId());
            }
            return updated;
        }
    }

    public boolean updateMonitoringSettingsForElderly(int elderlyUserId, boolean safetyMonitoringEnabled,
                                                      boolean activeMode) throws SQLException {
        try (Connection conn = tx.openConnection()) {
            CareRecipient existing = dao.findRecipientByElderlyUser(conn, elderlyUserId);
            boolean updated = dao.updateMonitoringFlagsByElderly(conn, elderlyUserId, safetyMonitoringEnabled, activeMode);
            if (updated && existing != null) {
                TelemetryLiveCache.resetAlertStreaks(existing.getRecipientId());
            }
            return updated;
        }
    }

    public String updateVitalThresholdsForElderly(int elderlyUserId, String profileCode,
                                                  Integer minHr, Integer maxHr, Integer minSpo2) throws SQLException {
        VitalThresholdPolicy.SelectionResult sel =
                VitalThresholdPolicy.validateSelection(profileCode, minHr, maxHr, minSpo2);
        if (!sel.ok()) {
            return sel.errorCode();
        }
        BindOutcome outcome = tx.run(conn -> {
            CareRecipient recipient = dao.ensureRecipientForElderly(conn, elderlyUserId);
            if (recipient == null) {
                conn.rollback();
                return new BindOutcome("not_found", null);
            }
            CareRecipient locked = dao.lockRecipientById(conn, recipient.getRecipientId());
            if (locked == null) {
                conn.rollback();
                return new BindOutcome("not_found", null);
            }
            dao.updateVitalThresholdColumns(
                    conn, locked.getRecipientId(), sel.profileCode(),
                    sel.customMinHr(), sel.customMaxHr(), sel.customMinSpo2());
            return new BindOutcome("ok", locked.getRecipientId());
        });
        if ("ok".equals(outcome.status()) && outcome.recipientId() != null) {
            TelemetryLiveCache.resetAlertStreaks(outcome.recipientId());
        }
        return outcome.status();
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
        String status = tx.run(conn -> {
            CareRecipient locked = dao.lockRecipientForGuardian(conn, recipientId, guardianUserId);
            if (locked == null) {
                conn.rollback();
                return "not_found";
            }
            dao.updateVitalThresholdColumns(
                    conn, locked.getRecipientId(), sel.profileCode(),
                    sel.customMinHr(), sel.customMaxHr(), sel.customMinSpo2());
            dao.updateMonitoringFlags(conn, locked.getRecipientId(), safetyMonitoringEnabled, activeMode);
            return "ok";
        });
        if ("ok".equals(status)) {
            TelemetryLiveCache.resetAlertStreaks(recipientId);
        }
        return status;
    }

    // -------------------------------------------------------------------------
    // Telemetry ingest & threshold evaluation
    // -------------------------------------------------------------------------

    /**
     * Validates ESP32 watch telemetry, updates live RAM streaks, throttles periodic MySQL writes,
     * and opens or auto-resolves {@code SMARTWATCH_HR} / {@code MANUAL_ELDERLY} alerts.
     */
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
        long nowMs = System.currentTimeMillis();

        CareRecipient precheck;
        SosAlertRecord existingRecord;
        try (Connection conn = tx.openConnection()) {
            precheck = dao.findRecipientByDeviceCode(conn, code);
            if (precheck == null) {
                return unboundResult(hr, spo2, rules);
            }
            existingRecord = dao.findActiveAlert(conn, precheck.getRecipientId());
        }

        EffectiveVitalThresholdsDTO thresholds = VitalThresholdPolicy.resolve(precheck, rules);
        SosAlertViewDTO existingAlert = existingRecord != null ? hydrateAlert(existingRecord, rules) : null;
        TelemetryEval evaluation = evaluateSample(precheck, thresholds, existingAlert, hr, spo2, manualSos, nowMs);

        boolean shouldPersistDb = evaluation.triggerAlertNeeded()
                || evaluation.autoResolveNeeded()
                || evaluation.abnormal()
                || (hr > 0 && TelemetryLiveCache.shouldPersistPeriodicSample(precheck.getRecipientId(), nowMs));

        if (!shouldPersistDb) {
            return handleRamOnlyTelemetry(precheck.getRecipientId(), code, hr, spo2, nowMs,
                    thresholds, existingAlert, evaluation);
        }

        return persistTelemetryAndEvaluateAlert(code, hr, spo2, manualSos, lat, lng, rules, nowMs);
    }

    private TelemetryEval evaluateSample(CareRecipient recipient, EffectiveVitalThresholdsDTO thresholds,
                                         SosAlertViewDTO existingAlert, int hr, Integer spo2,
                                         boolean manualSos, long nowMs) {
        boolean abnormal = TelemetryLiveCache.isAbnormalVital(hr, spo2, thresholds);
        boolean critical = TelemetryLiveCache.isCriticalVital(hr, spo2);
        boolean safeRecovery = TelemetryLiveCache.isSafeRecoveryVital(hr, spo2, thresholds);
        int requiredSamples = critical
                ? TelemetryLiveCache.CRITICAL_ABNORMAL_TRIGGER_SAMPLES
                : TelemetryLiveCache.MODERATE_ABNORMAL_TRIGGER_SAMPLES;
        int nextAbnormalStreak = TelemetryLiveCache.previewAbnormalStreak(recipient.getRecipientId(), abnormal, nowMs);
        int nextRecoveryStreak = TelemetryLiveCache.previewRecoveryStreak(
                recipient.getRecipientId(), existingAlert, safeRecovery, nowMs);

        boolean triggerNeeded = existingAlert == null
                && (manualSos || (recipient.isSafetyMonitoringEnabled()
                && abnormal && nextAbnormalStreak >= requiredSamples));
        boolean autoResolveNeeded = !manualSos
                && nextRecoveryStreak >= TelemetryLiveCache.RECOVERY_SAFE_SAMPLES;

        return new TelemetryEval(
                abnormal, safeRecovery, requiredSamples, nextAbnormalStreak,
                nextRecoveryStreak, triggerNeeded, autoResolveNeeded);
    }

    private TelemetryIngestResultDTO handleRamOnlyTelemetry(int recipientId, String code, int hr, Integer spo2,
                                                            long nowMs, EffectiveVitalThresholdsDTO thresholds,
                                                            SosAlertViewDTO existingAlert, TelemetryEval eval) {
        if (hr > 0) {
            TelemetryLiveCache.recordSample(recipientId, code, hr, spo2,
                    nowMs, 0, false, eval.abnormal(), existingAlert, eval.safeRecovery());
        }
        TelemetryIngestResultDTO out = baseIngestResult(hr, spo2, thresholds);
        out.setOk(true);
        out.setHttpStatus(200);
        out.setRecipientId(recipientId);
        out.setPersistedToDb(false);
        out.setAbnormal(eval.abnormal());
        out.setAlertActive(existingAlert != null);
        out.setAlertId(existingAlert != null ? existingAlert.getAlertId() : null);
        out.setAlertStatus(existingAlert != null ? existingAlert.getStatus() : "NONE");
        if (existingAlert != null && TelemetryLiveCache.isEligibleForAutoResolve(existingAlert) && eval.safeRecovery()) {
            out.setMessage("Da cap nhat chi so live (on dinh " + eval.nextRecoveryStreak() + "/"
                    + TelemetryLiveCache.RECOVERY_SAFE_SAMPLES + " mau).");
        } else if (existingAlert != null) {
            out.setMessage("Da cap nhat chi so live (canh bao SOS van dang mo).");
        } else {
            out.setMessage("Da cap nhat chi so live (bo dem RAM).");
        }
        return out;
    }

    private TelemetryIngestResultDTO persistTelemetryAndEvaluateAlert(
            String code, int hr, Integer spo2, boolean manualSos,
            Double lat, Double lng, HealthMonitoringConfigDTO rules, long nowMs) throws SQLException {

        PersistOutcome persisted = tx.run(conn -> {
            CareRecipient recipient = dao.lockRecipientByDeviceCode(conn, code);
            if (recipient == null) {
                conn.rollback();
                return PersistOutcome.ofUnbound();
            }

            EffectiveVitalThresholdsDTO lockedThresholds = VitalThresholdPolicy.resolve(recipient, rules);
            int insertedTelemetryId = hr > 0
                    ? dao.insertTelemetrySample(conn, recipient.getRecipientId(), code, hr, spo2)
                    : 0;

            SosAlertRecord activeRecord = dao.findActiveAlert(conn, recipient.getRecipientId());
            SosAlertViewDTO activeAlert = activeRecord != null ? hydrateAlert(activeRecord, rules) : null;
            TelemetryEval eval = evaluateSample(recipient, lockedThresholds, activeAlert, hr, spo2, manualSos, nowMs);

            boolean alertCreatedNow = false;
            boolean alertAutoResolvedNow = false;
            Integer resolvedAlertId = null;

            if (eval.triggerAlertNeeded()) {
                String source = manualSos ? "MANUAL_ELDERLY" : "SMARTWATCH_HR";
                Double alertLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : recipient.getLat();
                Double alertLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : recipient.getLng();
                activeAlert = createAlertWithNotificationInTx(
                        conn, recipient, recipient.getElderlyUserId(),
                        source, alertLat, alertLng, rules, hr, spo2);
                alertCreatedNow = true;
            } else if (activeAlert != null && eval.autoResolveNeeded()) {
                resolvedAlertId = activeAlert.getAlertId();
                autoResolveSmartwatchAlertInTx(conn, recipient, activeAlert);
                activeAlert = null;
                alertAutoResolvedNow = true;
            }

            return new PersistOutcome(
                    false, recipient, lockedThresholds, insertedTelemetryId,
                    activeAlert, eval, alertCreatedNow, alertAutoResolvedNow, resolvedAlertId);
        });

        if (persisted.unbound()) {
            return unboundResult(hr, spo2, rules);
        }

        if (hr > 0) {
            TelemetryLiveCache.recordSample(
                    persisted.recipient().getRecipientId(), code, hr, spo2,
                    nowMs, persisted.insertedTelemetryId(), persisted.insertedTelemetryId() > 0,
                    persisted.eval().abnormal(), persisted.activeAlert(), persisted.eval().safeRecovery());
        } else if (persisted.alertCreatedNow() || persisted.alertAutoResolvedNow()) {
            TelemetryLiveCache.resetAlertStreaks(persisted.recipient().getRecipientId());
        }

        return buildPersistedIngestResult(hr, spo2, persisted);
    }

    private TelemetryIngestResultDTO buildPersistedIngestResult(int hr, Integer spo2, PersistOutcome p) {
        TelemetryIngestResultDTO out = baseIngestResult(hr, spo2, p.thresholds());
        out.setOk(true);
        out.setHttpStatus(200);
        out.setRecipientId(p.recipient().getRecipientId());
        out.setPersistedToDb(p.insertedTelemetryId() > 0);
        out.setAbnormal(p.eval().abnormal());

        if (p.alertAutoResolvedNow()) {
            out.setAlertActive(false);
            out.setAlertId(p.resolvedAlertId());
            out.setAlertStatus("RESOLVED");
            out.setMessage("Chi so sinh ton da on dinh tro lai — canh bao tu dong dong.");
        } else if (p.activeAlert() != null) {
            out.setAlertActive(true);
            out.setAlertId(p.activeAlert().getAlertId());
            out.setAlertStatus(p.activeAlert().getStatus());
            out.setMessage(p.alertCreatedNow()
                    ? "Da ghi nhan & kich hoat canh bao SOS."
                    : "Da cap nhat chi so (canh bao SOS van dang mo).");
        } else {
            out.setAlertActive(false);
            out.setAlertId(null);
            out.setAlertStatus("NONE");
            out.setMessage(p.eval().abnormal() && p.recipient().isSafetyMonitoringEnabled()
                    ? "Chi so bat thuong (" + p.eval().nextAbnormalStreak() + "/"
                            + p.eval().requiredTriggerSamples() + " mau) — dang theo doi xac nhan."
                    : "Da ghi nhan du lieu sinh ton.");
        }
        return out;
    }

    // -------------------------------------------------------------------------
    // Dashboards & history queries
    // -------------------------------------------------------------------------

    public SmartwatchOverviewDTO loadSmartwatchOverview(int elderlyUserId) throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        runEscalationTick(rules);
        SmartwatchOverviewDTO dto = new SmartwatchOverviewDTO();
        dto.setRules(rules);
        try (Connection conn = tx.openConnection()) {
            CareRecipient recipient = dao.findRecipientByElderlyUser(conn, elderlyUserId);
            dto.setRecipient(recipient);
            if (recipient != null) {
                populateRecipientDashboard(conn, dto, recipient, rules);
            } else {
                dto.setThresholds(VitalThresholdPolicy.fromSystemRules(rules));
            }
        }
        return dto;
    }

    public List<SmartwatchOverviewDTO> loadFamilyMonitoringOverviews(int familyUserId) throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        runEscalationTick(rules);
        List<SmartwatchOverviewDTO> list = new ArrayList<>();
        try (Connection conn = tx.openConnection()) {
            for (CareRecipient r : dao.findRecipientsForGuardian(conn, familyUserId)) {
                SmartwatchOverviewDTO item = new SmartwatchOverviewDTO();
                item.setRules(rules);
                item.setRecipient(r);
                populateRecipientDashboard(conn, item, r, rules);
                list.add(item);
            }
        }
        return list;
    }

    public List<SosAlertViewDTO> loadFamilyAlertHistory(int familyUserId) throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        return hydrateAlerts(dao.loadFamilyAlerts(familyUserId, 20), rules, true);
    }

    public List<CareRecipient> findRecipientsForGuardian(int familyUserId) throws SQLException {
        return dao.findRecipientsForGuardian(familyUserId);
    }

    public List<SosAlertViewDTO> loadStaffSosAlerts() throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        runEscalationTick(rules);
        return hydrateAlerts(dao.loadStaffAlerts(50), rules, true);
    }

    public int countPendingStaffSosAlerts() throws SQLException {
        return dao.countPendingStaffSosAlerts();
    }

    // -------------------------------------------------------------------------
    // Manual SOS, safety confirmations & 3-tier escalations
    // -------------------------------------------------------------------------

    public SosAlertViewDTO triggerManualSosByElderly(int elderlyUserId, Double lat, Double lng) throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        return tx.run(conn -> {
            CareRecipient recipient = dao.ensureRecipientForElderly(conn, elderlyUserId);
            if (recipient == null) {
                conn.rollback();
                return null;
            }
            SosAlertRecord existing = dao.findActiveAlert(conn, recipient.getRecipientId());
            if (existing != null) {
                return hydrateAlert(existing, rules);
            }
            Double alertLat = GeoUtil.isValidCoordinates(lat, lng) ? lat : recipient.getLat();
            Double alertLng = GeoUtil.isValidCoordinates(lat, lng) ? lng : recipient.getLng();
            TelemetryReadingDTO latest = resolveLatestVitals(conn, recipient.getRecipientId());
            int hr = latest != null ? latest.getHeartRate() : 0;
            Integer spo2 = latest != null ? latest.getSpo2() : null;
            return createAlertWithNotificationInTx(
                    conn, recipient, elderlyUserId, "MANUAL_ELDERLY", alertLat, alertLng, rules, hr, spo2);
        });
    }

    public SosAlertViewDTO triggerManualSosByFamily(int recipientId, int familyUserId) throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        return tx.run(conn -> {
            CareRecipient recipient = dao.lockRecipientForGuardian(conn, recipientId, familyUserId);
            if (recipient == null) {
                conn.rollback();
                return null;
            }
            SosAlertRecord existing = dao.findActiveAlert(conn, recipient.getRecipientId());
            if (existing != null) {
                return hydrateAlert(existing, rules);
            }
            TelemetryReadingDTO latest = resolveLatestVitals(conn, recipient.getRecipientId());
            int hr = latest != null ? latest.getHeartRate() : 0;
            Integer spo2 = latest != null ? latest.getSpo2() : null;

            Integer bookingId = dao.findActiveBookingId(conn, recipient.getRecipientId());
            int alertId = dao.insertSosAlert(
                    conn, recipient.getRecipientId(), bookingId, familyUserId,
                    "MANUAL_ELDERLY", "ESCALATED_FAMILY",
                    recipient.getLat(), recipient.getLng(), rules.familyTimeoutSeconds());
            notificationService.notifyUser(
                    conn, familyUserId, bookingId, "SOS_FAMILY",
                    "Cảnh báo SOS cho " + recipient.getFullName(),
                    buildVitalSummary("Gia đình kích hoạt SOS khẩn cấp", hr, spo2),
                    "/family/sos");
            SosAlertRecord created = dao.findAlertById(conn, alertId);
            return created != null ? hydrateAlert(created, rules) : null;
        });
    }

    public boolean confirmElderlySafe(int alertId, int elderlyUserId) throws SQLException {
        ResolutionOutcome outcome = tx.run(conn -> {
            AlertTransitionSnapshot snap = dao.lockAlertForElderly(conn, alertId, elderlyUserId, false);
            if (snap == null) {
                conn.rollback();
                return ResolutionOutcome.notResolved();
            }
            String note = "ESCALATED_STAFF".equals(snap.status())
                    ? "Người cao tuổi tự xác nhận Tôi đã an toàn (đóng cảnh báo Tầng 3)"
                    : "Người cao tuổi xác nhận Tôi ổn";
            dao.markAlertResolved(conn, alertId, note);

            if (("ESCALATED_FAMILY".equals(snap.status()) || "ESCALATED_STAFF".equals(snap.status()))
                    && snap.guardianUserId() != null) {
                notificationService.notifyUser(
                        conn, snap.guardianUserId(), snap.bookingId(), "SOS_RESOLVED",
                        "SOS đã đóng: " + snap.recipientName() + " xác nhận an toàn",
                        note, "/family/sos");
            }
            if ("ESCALATED_STAFF".equals(snap.status())) {
                notificationService.notifyActiveStaff(
                        conn, snap.bookingId(), "SOS_STAFF",
                        "SOS Tầng 3 đã đóng: " + snap.recipientName(),
                        snap.recipientName() + " đã tự xác nhận an toàn trên ứng dụng.",
                        "/staff/sos");
            }
            return new ResolutionOutcome(true, snap.recipientId());
        });
        if (outcome.resolved() && outcome.recipientId() != null) {
            TelemetryLiveCache.resetAlertStreaks(outcome.recipientId());
        }
        return outcome.resolved();
    }

    public String escalateToFamilyByElderly(int alertId, int elderlyUserId) throws SQLException {
        HealthMonitoringConfigDTO rules = loadHealthRules();
        return tx.run(conn -> {
            AlertTransitionSnapshot snap = dao.lockAlertForElderly(conn, alertId, elderlyUserId, true);
            if (snap == null) {
                conn.rollback();
                return "not_found";
            }
            if (snap.guardianUserId() != null) {
                dao.updateAlertEscalation(
                        conn, alertId, "WAITING_ELDERLY", "ESCALATED_FAMILY", rules.familyTimeoutSeconds());
                notificationService.notifyUser(
                        conn, snap.guardianUserId(), snap.bookingId(), "SOS_FAMILY",
                        "KHẨN CẤP: Cảnh báo SOS từ " + snap.recipientName(),
                        snap.recipientName() + " đã yêu cầu hỗ trợ khẩn cấp. Vui lòng kiểm tra và xác nhận ngay.",
                        "/family/sos");
                return "escalated_family";
            }
            dao.updateAlertEscalation(conn, alertId, "WAITING_ELDERLY", "ESCALATED_STAFF", null);
            notificationService.notifyActiveStaff(
                    conn, snap.bookingId(), "SOS_STAFF",
                    "KHẨN CẤP SOS Tầng 3: " + snap.recipientName(),
                    snap.recipientName() + " yêu cầu hỗ trợ khẩn cấp (chưa liên kết người thân).",
                    "/staff/sos");
            return "escalated_staff";
        });
    }

    public boolean resolveAlertByFamily(int alertId, int familyUserId, String note) throws SQLException {
        ResolutionOutcome outcome = tx.run(conn -> {
            AlertTransitionSnapshot snap = dao.lockAlertForFamily(conn, alertId, familyUserId);
            if (snap == null) {
                conn.rollback();
                return ResolutionOutcome.notResolved();
            }
            String cleanNote = sanitizeResolutionNote(note);
            String resolvedNote = cleanNote != null ? cleanNote : "Người thân xác nhận đã kiểm tra & an toàn";
            dao.markAlertResolved(conn, alertId, resolvedNote);

            if (snap.elderlyUserId() != null) {
                notificationService.notifyUser(
                        conn, snap.elderlyUserId(), snap.bookingId(), "SOS_RESOLVED",
                        "Cảnh báo SOS đã được người thân xác nhận an toàn",
                        resolvedNote, "/elderly/smartwatch");
            }
            if ("ESCALATED_STAFF".equals(snap.status())) {
                notificationService.notifyActiveStaff(
                        conn, snap.bookingId(), "SOS_STAFF",
                        "SOS Tầng 3 đã đóng: " + snap.recipientName(),
                        "Gia đình xác nhận đã kiểm tra & an toàn — " + resolvedNote,
                        "/staff/sos");
            }
            return new ResolutionOutcome(true, snap.recipientId());
        });
        if (outcome.resolved() && outcome.recipientId() != null) {
            TelemetryLiveCache.resetAlertStreaks(outcome.recipientId());
        }
        return outcome.resolved();
    }

    public boolean resolveAlertByStaff(int alertId, int staffUserId, String note) throws SQLException {
        ResolutionOutcome outcome = tx.run(conn -> {
            AlertTransitionSnapshot snap = dao.lockActiveAlertForStaff(conn, alertId);
            if (snap == null) {
                conn.rollback();
                return ResolutionOutcome.notResolved();
            }
            String cleanNote = sanitizeResolutionNote(note);
            String resolvedNote = cleanNote != null
                    ? cleanNote
                    : "Nhân viên tổng đài AnTâmCare (#" + staffUserId + ") đã liên hệ xác minh và xử lý xong";
            dao.markAlertResolved(conn, alertId, resolvedNote);

            if (snap.elderlyUserId() != null) {
                notificationService.notifyUser(
                        conn, snap.elderlyUserId(), snap.bookingId(), "SOS_RESOLVED",
                        "Cảnh báo SOS đã được CSKH xử lý an toàn",
                        resolvedNote, "/elderly/smartwatch");
            }
            if (snap.guardianUserId() != null) {
                notificationService.notifyUser(
                        conn, snap.guardianUserId(), snap.bookingId(), "SOS_RESOLVED",
                        "SOS của " + snap.recipientName() + " đã được CSKH xử lý",
                        resolvedNote, "/family/sos");
            }
            return new ResolutionOutcome(true, snap.recipientId());
        });
        if (outcome.resolved() && outcome.recipientId() != null) {
            TelemetryLiveCache.resetAlertStreaks(outcome.recipientId());
        }
        return outcome.resolved();
    }

    public int runEscalationTick() throws SQLException {
        return runEscalationTick(loadHealthRules());
    }

    private int runEscalationTick(HealthMonitoringConfigDTO rules) throws SQLException {
        return tx.run(conn -> {
            int escalatedCount = 0;
            for (DueEscalationRow row : dao.findDueEscalations(conn, "WAITING_ELDERLY")) {
                if (escalateDueTier1Row(conn, row, rules)) {
                    escalatedCount++;
                }
            }
            for (DueEscalationRow row : dao.findDueEscalations(conn, "ESCALATED_FAMILY")) {
                if (escalateDueTier2Row(conn, row)) {
                    escalatedCount++;
                }
            }
            return escalatedCount;
        });
    }

    public int cleanupExpiredTelemetryIfDue() throws SQLException {
        long now = System.currentTimeMillis();
        if (lastTelemetryCleanupAtMs != 0L && (now - lastTelemetryCleanupAtMs) < TELEMETRY_CLEANUP_INTERVAL_MS) {
            return 0;
        }
        lastTelemetryCleanupAtMs = now;
        return dao.deleteExpiredTelemetry(TELEMETRY_RETENTION_DAYS, 5000);
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private boolean escalateDueTier1Row(Connection conn, DueEscalationRow row, HealthMonitoringConfigDTO rules)
            throws SQLException {
        if (row.guardianUserId() != null) {
            if (!dao.updateAlertEscalation(
                    conn, row.alertId(), "WAITING_ELDERLY", "ESCALATED_FAMILY", rules.familyTimeoutSeconds())) {
                return false;
            }
            notificationService.notifyUser(
                    conn, row.guardianUserId(), row.bookingId(), "SOS_FAMILY",
                    "Leo thang Tầng 2: Cảnh báo SOS của " + row.recipientName(),
                    row.recipientName() + " chưa phản hồi Tôi ổn sau thời gian chờ. Vui lòng kiểm tra ngay!",
                    "/family/sos");
            return true;
        }
        if (!dao.updateAlertEscalation(conn, row.alertId(), "WAITING_ELDERLY", "ESCALATED_STAFF", null)) {
            return false;
        }
        notificationService.notifyActiveStaff(
                conn, row.bookingId(), "SOS_STAFF",
                "Leo thang Tầng 3: SOS chưa phản hồi - " + row.recipientName(),
                row.recipientName() + " quá hạn phản hồi Tôi ổn (không có người thân liên kết).",
                "/staff/sos");
        return true;
    }

    private boolean escalateDueTier2Row(Connection conn, DueEscalationRow row) throws SQLException {
        if (!dao.updateAlertEscalation(conn, row.alertId(), "ESCALATED_FAMILY", "ESCALATED_STAFF", null)) {
            return false;
        }
        notificationService.notifyActiveStaff(
                conn, row.bookingId(), "SOS_STAFF",
                "KHẨN CẤP Tầng 3: SOS quá hạn Gia đình - " + row.recipientName(),
                "Cảnh báo SOS của " + row.recipientName()
                        + " đã quá thời gian chờ người thân, chuyển CSKH xử lý.",
                "/staff/sos");
        if (row.guardianUserId() != null) {
            notificationService.notifyUser(
                    conn, row.guardianUserId(), row.bookingId(), "SOS_STAFF",
                    "SOS đã đẩy lên CSKH (Staff) - " + row.recipientName(),
                    "Do quá thời gian xác nhận ở tầng Gia đình, cảnh báo đã chuyển CSKH can thiệp.",
                    "/family/sos");
        }
        return true;
    }

    private SosAlertViewDTO createAlertWithNotificationInTx(
            Connection conn, CareRecipient recipient, Integer triggeredByUserId,
            String alertSource, Double alertLat, Double alertLng,
            HealthMonitoringConfigDTO rules, int heartRate, Integer spo2) throws SQLException {
        boolean hasElderlyLogin = recipient.getElderlyUserId() != null;
        String initialStatus = hasElderlyLogin ? "WAITING_ELDERLY" : "ESCALATED_FAMILY";
        int timeoutSec = hasElderlyLogin ? rules.elderlyTimeoutSeconds() : rules.familyTimeoutSeconds();
        Integer activeBookingId = dao.findActiveBookingId(conn, recipient.getRecipientId());

        int alertId = dao.insertSosAlert(
                conn, recipient.getRecipientId(), activeBookingId, triggeredByUserId,
                alertSource, initialStatus, alertLat, alertLng, timeoutSec);

        String title = "MANUAL_ELDERLY".equals(alertSource)
                ? "Cảnh báo nút SOS khẩn cấp - " + recipient.getFullName()
                : "Cảnh báo chỉ số Smartwatch bất thường - " + recipient.getFullName();
        String msg = buildVitalSummary(
                "MANUAL_ELDERLY".equals(alertSource) ? "Đã bấm nút SOS" : "Chỉ số vượt ngưỡng an toàn",
                heartRate, spo2);

        if (hasElderlyLogin) {
            notificationService.notifyUser(
                    conn, recipient.getElderlyUserId(), activeBookingId, "SOS_ALERT",
                    title, msg + " — Hãy xác nhận 'Tôi ổn' nếu bạn an toàn.", "/elderly/smartwatch");
        } else if (recipient.getGuardianUserId() != null) {
            notificationService.notifyUser(
                    conn, recipient.getGuardianUserId(), activeBookingId, "SOS_FAMILY",
                    title, msg, "/family/sos");
        }
        SosAlertRecord created = dao.findAlertById(conn, alertId);
        return created != null ? hydrateAlert(created, rules) : null;
    }

    private void autoResolveSmartwatchAlertInTx(Connection conn, CareRecipient recipient, SosAlertViewDTO activeAlert)
            throws SQLException {
        String note = "Hệ thống tự động tắt cảnh báo: chỉ số sức khỏe của bạn đã ổn định trở lại.";
        dao.markAlertResolved(conn, activeAlert.getAlertId(), note);
        if (recipient.getElderlyUserId() != null) {
            notificationService.notifyUser(
                    conn, recipient.getElderlyUserId(), activeAlert.getBookingId(), "SOS_RESOLVED",
                    "Cảnh báo Smartwatch đã tự động đóng", note, "/elderly/smartwatch");
        }
        if ("ESCALATED_FAMILY".equals(activeAlert.getStatus()) && recipient.getGuardianUserId() != null) {
            notificationService.notifyUser(
                    conn, recipient.getGuardianUserId(), activeAlert.getBookingId(), "SOS_RESOLVED",
                    "SOS của " + recipient.getFullName() + " đã tự động đóng", note, "/family/sos");
        }
    }

    private void populateRecipientDashboard(Connection conn, SmartwatchOverviewDTO dto,
                                            CareRecipient recipient, HealthMonitoringConfigDTO rules)
            throws SQLException {
        dto.setThresholds(VitalThresholdPolicy.resolve(recipient, rules));
        List<TelemetryReadingDTO> dbRecent = dao.loadRecentTelemetry(
                conn, recipient.getRecipientId(), TelemetryLiveCache.MAX_RECENT_SAMPLES);
        List<TelemetryReadingDTO> merged = TelemetryLiveCache.mergeRecent(
                recipient.getRecipientId(), dbRecent, TelemetryLiveCache.MAX_RECENT_SAMPLES);
        dto.setRecentTelemetry(merged);
        if (!merged.isEmpty()) {
            TelemetryReadingDTO latest = merged.get(0);
            dto.setLatestTelemetry(latest);
            boolean online = TelemetryLiveCache.isRecentlyActive(recipient.getRecipientId(), System.currentTimeMillis())
                    || (latest.getTelemetryId() > 0 && dao.isTelemetryRecent(conn, latest.getTelemetryId(), ONLINE_WINDOW_SECONDS));
            dto.setDeviceOnline(online);
        }
        SosAlertRecord active = dao.findActiveAlert(conn, recipient.getRecipientId());
        dto.setActiveAlert(active != null ? hydrateAlert(active, rules) : null);
        dto.setAlertHistory(hydrateAlerts(
                dao.loadAlertHistoryForRecipient(conn, recipient.getRecipientId(), 10), rules, false));
    }

    private TelemetryReadingDTO resolveLatestVitals(Connection conn, int recipientId) throws SQLException {
        TelemetryReadingDTO latest = TelemetryLiveCache.getLatestSample(recipientId);
        return latest != null ? latest : dao.findLatestTelemetry(conn, recipientId);
    }

    private List<SosAlertViewDTO> hydrateAlerts(List<SosAlertRecord> records, HealthMonitoringConfigDTO rules,
                                                boolean applyLiveForActiveOnly) {
        List<SosAlertViewDTO> list = new ArrayList<>(records.size());
        for (SosAlertRecord record : records) {
            SosAlertViewDTO alert = record.alert();
            alert.setThresholds(VitalThresholdPolicy.resolve(record.thresholdOwner(), rules));
            if (!applyLiveForActiveOnly || !"RESOLVED".equals(alert.getStatus())) {
                applyLiveTelemetry(alert);
            }
            list.add(alert);
        }
        return list;
    }

    private SosAlertViewDTO hydrateAlert(SosAlertRecord record, HealthMonitoringConfigDTO rules) {
        SosAlertViewDTO alert = record.alert();
        alert.setThresholds(VitalThresholdPolicy.resolve(record.thresholdOwner(), rules));
        applyLiveTelemetry(alert);
        return alert;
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

    private TelemetryIngestResultDTO unboundResult(int heartRate, Integer spo2, HealthMonitoringConfigDTO rules) {
        EffectiveVitalThresholdsDTO fallback = VitalThresholdPolicy.fromSystemRules(rules);
        TelemetryIngestResultDTO out = baseIngestResult(heartRate, spo2, fallback);
        out.setOk(false);
        out.setHttpStatus(404);
        out.setMessage("Thiet bi chua duoc gan voi ho so nguoi cao tuoi nao.");
        out.setAlertStatus("UNBOUND");
        return out;
    }

    private TelemetryIngestResultDTO baseIngestResult(int heartRate, Integer spo2, EffectiveVitalThresholdsDTO thresholds) {
        TelemetryIngestResultDTO out = new TelemetryIngestResultDTO();
        out.setHeartRate(heartRate);
        out.setSpo2(spo2);
        out.setMinHeartRate(thresholds.getMinHeartRate());
        out.setMaxHeartRate(thresholds.getEffectiveMaxHeartRate());
        out.setMinSpo2(thresholds.getMinSpo2());
        return out;
    }

    private TelemetryIngestResultDTO errorResult(int httpStatus, String message) {
        TelemetryIngestResultDTO out = new TelemetryIngestResultDTO();
        out.setOk(false);
        out.setHttpStatus(httpStatus);
        out.setMessage(message);
        out.setAlertStatus("ERROR");
        return out;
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

    private String sanitizeResolutionNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        String trimmed = note.trim();
        return trimmed.length() > 450 ? trimmed.substring(0, 450) : trimmed;
    }

    private record BindOutcome(String status, Integer recipientId) {
    }

    private record ResolutionOutcome(boolean resolved, Integer recipientId) {
        static ResolutionOutcome notResolved() {
            return new ResolutionOutcome(false, null);
        }
    }

    private record TelemetryEval(
            boolean abnormal,
            boolean safeRecovery,
            int requiredTriggerSamples,
            int nextAbnormalStreak,
            int nextRecoveryStreak,
            boolean triggerAlertNeeded,
            boolean autoResolveNeeded) {
    }

    private record PersistOutcome(
            boolean unbound,
            CareRecipient recipient,
            EffectiveVitalThresholdsDTO thresholds,
            int insertedTelemetryId,
            SosAlertViewDTO activeAlert,
            TelemetryEval eval,
            boolean alertCreatedNow,
            boolean alertAutoResolvedNow,
            Integer resolvedAlertId) {
        static PersistOutcome ofUnbound() {
            return new PersistOutcome(true, null, null, 0, null, null, false, false, null);
        }
    }
}
