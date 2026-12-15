package com.carenest.health.dao;

import com.carenest.health.dto.EffectiveVitalThresholdsDTO;
import com.carenest.health.dto.SosAlertViewDTO;
import com.carenest.health.dto.TelemetryReadingDTO;
import com.carenest.health.service.VitalThresholdPolicy;
import com.carenest.management.dto.HealthMonitoringConfigDTO;
import java.sql.Timestamp;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory live telemetry buffer per {@code recipientId}.
 * <p>
 * Serves 3-second real-time heart-rate/SpO2 polling directly from RAM while throttling
 * normal periodic {@code DeviceTelemetry} database inserts to once every 30 seconds
 * (emergency SOS and out-of-range readings always bypass this throttle).
 */
public final class TelemetryLiveCache {

    public static final long DB_PERSIST_INTERVAL_MS = 30_000L;
    public static final int MAX_RECENT_SAMPLES = 20;
    public static final int MODERATE_ABNORMAL_TRIGGER_SAMPLES = 3;
    public static final int CRITICAL_ABNORMAL_TRIGGER_SAMPLES = 2;
    public static final int RECOVERY_SAFE_SAMPLES = 6;
    private static final long ONLINE_WINDOW_MS = 60_000L;
    private static final long STREAK_MAX_GAP_MS = 30_000L;

    private static final ConcurrentHashMap<Integer, Bucket> BUCKETS = new ConcurrentHashMap<>();

    private TelemetryLiveCache() {
    }

    public static boolean shouldPersistPeriodicSample(int recipientId, long nowMs) {
        Bucket bucket = BUCKETS.get(recipientId);
        if (bucket == null) {
            return true;
        }
        synchronized (bucket) {
            return bucket.lastDbPersistedAtMs == 0L
                    || (nowMs - bucket.lastDbPersistedAtMs) >= DB_PERSIST_INTERVAL_MS;
        }
    }

    public static boolean isAbnormalVital(int heartRate, Integer spo2, HealthMonitoringConfigDTO rules) {
        return isAbnormalVital(heartRate, spo2, VitalThresholdPolicy.fromSystemRules(rules));
    }

    public static boolean isAbnormalVital(int heartRate, Integer spo2, EffectiveVitalThresholdsDTO thresholds) {
        EffectiveVitalThresholdsDTO t = thresholds != null
                ? thresholds : VitalThresholdPolicy.fromSystemRules(null);
        boolean critical = isCriticalVital(heartRate, spo2);
        boolean lowSpo2 = spo2 != null && spo2 > 0 && spo2 < t.getMinSpo2();
        boolean abnormalHr = heartRate > 0
                && (heartRate < t.getMinHeartRate() || heartRate > t.getEffectiveMaxHeartRate());
        return critical || lowSpo2 || abnormalHr;
    }

    public static boolean isCriticalVital(int heartRate, Integer spo2) {
        boolean criticalSpo2 = spo2 != null && spo2 > 0 && spo2 < VitalThresholdPolicy.CRITICAL_MIN_SPO2;
        boolean criticalHr = heartRate > 0
                && (heartRate < VitalThresholdPolicy.CRITICAL_MIN_HR || heartRate > VitalThresholdPolicy.CRITICAL_MAX_HR);
        return criticalSpo2 || criticalHr;
    }

    public static int safeRecoveryMinHr(HealthMonitoringConfigDTO rules) {
        return VitalThresholdPolicy.fromSystemRules(rules).getSafeRecoveryMinHr();
    }

    public static int safeRecoveryMaxHr(HealthMonitoringConfigDTO rules) {
        return VitalThresholdPolicy.fromSystemRules(rules).getSafeRecoveryMaxHr();
    }

    public static boolean isSafeRecoveryVital(int heartRate, Integer spo2, HealthMonitoringConfigDTO rules) {
        return isSafeRecoveryVital(heartRate, spo2, VitalThresholdPolicy.fromSystemRules(rules));
    }

    public static boolean isSafeRecoveryVital(int heartRate, Integer spo2, EffectiveVitalThresholdsDTO thresholds) {
        if (heartRate <= 0) {
            return false;
        }
        EffectiveVitalThresholdsDTO t = thresholds != null
                ? thresholds : VitalThresholdPolicy.fromSystemRules(null);
        boolean hrSafe = heartRate >= t.getSafeRecoveryMinHr() && heartRate <= t.getSafeRecoveryMaxHr();
        boolean spo2Safe = spo2 == null || spo2 <= 0 || spo2 >= t.getSafeRecoveryMinSpo2();
        return hrSafe && spo2Safe;
    }

    public static boolean isEligibleForAutoResolve(SosAlertViewDTO alert) {
        return alert != null
                && "SMARTWATCH_HR".equals(alert.getAlertSource())
                && ("WAITING_ELDERLY".equals(alert.getStatus()) || "ESCALATED_FAMILY".equals(alert.getStatus()));
    }

    public static int previewAbnormalStreak(int recipientId, boolean abnormal, long nowMs) {
        if (!abnormal) {
            return 0;
        }
        Bucket bucket = BUCKETS.get(recipientId);
        if (bucket == null) {
            return 1;
        }
        synchronized (bucket) {
            if (bucket.lastStreakSampleAtMs == 0L || (nowMs - bucket.lastStreakSampleAtMs) > STREAK_MAX_GAP_MS) {
                return 1;
            }
            return bucket.consecutiveAbnormalCount + 1;
        }
    }

    public static int previewRecoveryStreak(int recipientId, SosAlertViewDTO activeAlert,
                                            boolean safeRecovery, long nowMs) {
        if (!safeRecovery || !isEligibleForAutoResolve(activeAlert)) {
            return 0;
        }
        Bucket bucket = BUCKETS.get(recipientId);
        if (bucket == null) {
            return 1;
        }
        synchronized (bucket) {
            if (bucket.recoveryAlertId != activeAlert.getAlertId()
                    || bucket.lastStreakSampleAtMs == 0L
                    || (nowMs - bucket.lastStreakSampleAtMs) > STREAK_MAX_GAP_MS) {
                return 1;
            }
            return bucket.consecutiveSafeRecoveryCount + 1;
        }
    }

    public static void recordSample(int recipientId, String deviceCode, int heartRate, Integer spo2,
                                    long nowMs, int telemetryId, boolean persistedToDb) {
        recordSample(recipientId, deviceCode, heartRate, spo2, nowMs, telemetryId, persistedToDb, false, null, false);
    }

    public static void recordSample(int recipientId, String deviceCode, int heartRate, Integer spo2,
                                    long nowMs, int telemetryId, boolean persistedToDb,
                                    boolean abnormal, SosAlertViewDTO activeAlert, boolean safeRecovery) {
        if (heartRate <= 0) {
            resetAlertStreaks(recipientId);
            return;
        }
        Bucket bucket = BUCKETS.computeIfAbsent(recipientId, k -> new Bucket());
        TelemetryReadingDTO sample = new TelemetryReadingDTO();
        sample.setTelemetryId(telemetryId);
        sample.setRecipientId(recipientId);
        sample.setDeviceCode(deviceCode);
        sample.setHeartRate(heartRate);
        sample.setSpo2(spo2 != null && spo2 > 0 ? spo2 : null);
        sample.setRecordedAt(new Timestamp(nowMs));

        synchronized (bucket) {
            boolean contiguous = bucket.lastStreakSampleAtMs != 0L
                    && (nowMs - bucket.lastStreakSampleAtMs) <= STREAK_MAX_GAP_MS;
            bucket.lastStreakSampleAtMs = nowMs;

            bucket.samples.addFirst(sample);
            while (bucket.samples.size() > MAX_RECENT_SAMPLES) {
                bucket.samples.removeLast();
            }
            if (persistedToDb) {
                bucket.lastDbPersistedAtMs = nowMs;
            }

            if (activeAlert != null) {
                bucket.consecutiveAbnormalCount = 0;
                if (isEligibleForAutoResolve(activeAlert) && safeRecovery) {
                    int alertId = activeAlert.getAlertId();
                    bucket.consecutiveSafeRecoveryCount = (contiguous && bucket.recoveryAlertId == alertId)
                            ? bucket.consecutiveSafeRecoveryCount + 1
                            : 1;
                    bucket.recoveryAlertId = alertId;
                } else {
                    bucket.recoveryAlertId = activeAlert.getAlertId();
                    bucket.consecutiveSafeRecoveryCount = 0;
                }
            } else {
                bucket.recoveryAlertId = 0;
                bucket.consecutiveSafeRecoveryCount = 0;
                bucket.consecutiveAbnormalCount = abnormal
                        ? (contiguous ? bucket.consecutiveAbnormalCount + 1 : 1)
                        : 0;
            }
        }
    }

    public static void resetAlertStreaks(int recipientId) {
        Bucket bucket = BUCKETS.get(recipientId);
        if (bucket == null) {
            return;
        }
        synchronized (bucket) {
            bucket.consecutiveAbnormalCount = 0;
            bucket.recoveryAlertId = 0;
            bucket.consecutiveSafeRecoveryCount = 0;
        }
    }

    public static TelemetryReadingDTO getLatestSample(int recipientId) {
        Bucket bucket = BUCKETS.get(recipientId);
        if (bucket == null) {
            return null;
        }
        synchronized (bucket) {
            return bucket.samples.peekFirst();
        }
    }

    public static boolean isRecentlyActive(int recipientId, long nowMs) {
        TelemetryReadingDTO latest = getLatestSample(recipientId);
        return latest != null && latest.getRecordedAt() != null
                && (nowMs - latest.getRecordedAt().getTime()) <= ONLINE_WINDOW_MS;
    }

    public static List<TelemetryReadingDTO> mergeRecent(int recipientId, List<TelemetryReadingDTO> dbSamples,
                                                        int limit) {
        Bucket bucket = BUCKETS.get(recipientId);
        if (bucket == null) {
            return dbSamples != null ? dbSamples : List.of();
        }
        List<TelemetryReadingDTO> ramSnapshot;
        synchronized (bucket) {
            if (bucket.samples.isEmpty()) {
                return dbSamples != null ? dbSamples : List.of();
            }
            ramSnapshot = new ArrayList<>(bucket.samples);
        }

        List<TelemetryReadingDTO> merged = new ArrayList<>(limit);
        Set<Integer> seenPersistedIds = new HashSet<>();
        for (TelemetryReadingDTO s : ramSnapshot) {
            merged.add(s);
            if (s.getTelemetryId() > 0) {
                seenPersistedIds.add(s.getTelemetryId());
            }
            if (merged.size() >= limit) {
                return merged;
            }
        }
        if (dbSamples != null) {
            for (TelemetryReadingDTO dbRow : dbSamples) {
                if (dbRow.getTelemetryId() > 0 && seenPersistedIds.contains(dbRow.getTelemetryId())) {
                    continue;
                }
                merged.add(dbRow);
                if (merged.size() >= limit) {
                    break;
                }
            }
        }
        return merged;
    }

    public static void evictRecipient(int recipientId) {
        BUCKETS.remove(recipientId);
    }

    public static void clearAll() {
        BUCKETS.clear();
    }

    private static final class Bucket {
        final Deque<TelemetryReadingDTO> samples = new ArrayDeque<>();
        long lastDbPersistedAtMs;
        long lastStreakSampleAtMs;
        int consecutiveAbnormalCount;
        int recoveryAlertId;
        int consecutiveSafeRecoveryCount;
    }
}
