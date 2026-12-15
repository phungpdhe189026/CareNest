package com.carenest.health.dao;

import com.carenest.health.dto.TelemetryReadingDTO;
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
    private static final long ONLINE_WINDOW_MS = 60_000L;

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

    public static void recordSample(int recipientId, String deviceCode, int heartRate, Integer spo2,
                                    long nowMs, int telemetryId, boolean persistedToDb) {
        if (heartRate <= 0) {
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
            bucket.samples.addFirst(sample);
            while (bucket.samples.size() > MAX_RECENT_SAMPLES) {
                bucket.samples.removeLast();
            }
            if (persistedToDb) {
                bucket.lastDbPersistedAtMs = nowMs;
            }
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
    }
}
