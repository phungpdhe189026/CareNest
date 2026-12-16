package com.carenest.health.service;

import com.carenest.common.entity.CareRecipient;
import com.carenest.health.dto.EffectiveVitalThresholdsDTO;
import com.carenest.management.dto.HealthMonitoringConfigDTO;

/**
 * Single source of truth for per-recipient vital threshold resolution, Active Mode scaling,
 * clinical preset definitions, and non-bypassable hard safety bounds.
 */
public final class VitalThresholdPolicy {

    public static final String PROFILE_DEFAULT = "DEFAULT";
    public static final String PROFILE_BRADYCARDIA = "BRADYCARDIA";
    public static final String PROFILE_COPD = "COPD";
    public static final String PROFILE_CUSTOM = "CUSTOM";

    public static final int DEFAULT_MIN_HR = 50;
    public static final int DEFAULT_MAX_HR = 110;
    public static final int DEFAULT_MIN_SPO2 = 90;

    public static final int CRITICAL_MIN_HR = 40;
    public static final int CRITICAL_MAX_HR = 140;
    public static final int CRITICAL_MIN_SPO2 = 85;

    public static final int ACTIVE_MODE_HR_BONUS = 20;

    public static final int ALLOWED_MIN_HR_MIN = 40;
    public static final int ALLOWED_MIN_HR_MAX = 80;
    public static final int ALLOWED_MAX_HR_MIN = 85;
    public static final int ALLOWED_MAX_HR_MAX = 140;
    public static final int MIN_HR_BAND_WIDTH = 15;
    public static final int ALLOWED_MIN_SPO2_MIN = 86;
    public static final int ALLOWED_MIN_SPO2_MAX = 94;

    private VitalThresholdPolicy() {
    }

    public static EffectiveVitalThresholdsDTO fromSystemRules(HealthMonitoringConfigDTO systemRules) {
        return resolve(null, systemRules);
    }

    public static EffectiveVitalThresholdsDTO resolve(CareRecipient recipient, HealthMonitoringConfigDTO systemRules) {
        int sysMinHr = systemRules != null && systemRules.minHeartRate() > 0
                ? systemRules.minHeartRate() : DEFAULT_MIN_HR;
        int sysMaxHr = systemRules != null && systemRules.maxHeartRate() > sysMinHr
                ? systemRules.maxHeartRate() : DEFAULT_MAX_HR;

        String rawProfile = recipient != null && recipient.getVitalProfile() != null
                ? recipient.getVitalProfile().trim().toUpperCase()
                : PROFILE_DEFAULT;

        String profileCode = PROFILE_DEFAULT;
        String profileLabel = "Chuẩn hệ thống";
        int baseMinHr = sysMinHr;
        int baseMaxHr = sysMaxHr;
        int minSpo2 = DEFAULT_MIN_SPO2;

        switch (rawProfile) {
            case PROFILE_BRADYCARDIA -> {
                profileCode = PROFILE_BRADYCARDIA;
                profileLabel = "Nhịp chậm / Dùng thuốc tim mạch";
                baseMinHr = 45;
                baseMaxHr = 105;
                minSpo2 = 90;
            }
            case PROFILE_COPD -> {
                profileCode = PROFILE_COPD;
                profileLabel = "Hô hấp mạn tính (COPD)";
                baseMinHr = 50;
                baseMaxHr = 115;
                minSpo2 = 88;
            }
            case PROFILE_CUSTOM -> {
                if (recipient != null && isValidCustomValues(
                        recipient.getCustomMinHr(), recipient.getCustomMaxHr(), recipient.getCustomMinSpo2())) {
                    profileCode = PROFILE_CUSTOM;
                    profileLabel = "Tùy chỉnh theo bác sĩ";
                    baseMinHr = recipient.getCustomMinHr();
                    baseMaxHr = recipient.getCustomMaxHr();
                    minSpo2 = recipient.getCustomMinSpo2();
                }
            }
            default -> {
                // Inherit Manager SystemRules defaults.
            }
        }

        boolean activeMode = recipient != null && recipient.isActiveMode();
        int effectiveMaxHr = activeMode
                ? Math.min(CRITICAL_MAX_HR, baseMaxHr + ACTIVE_MODE_HR_BONUS)
                : baseMaxHr;

        int hrMargin = Math.max(0, Math.min(5, (effectiveMaxHr - baseMinHr) / 4));
        int recoveryMinHr = baseMinHr + hrMargin;
        int recoveryMaxHr = effectiveMaxHr - hrMargin;
        int recoveryMinSpo2 = Math.min(95, minSpo2 + 4);

        boolean hasGuardian = recipient != null && recipient.getGuardianUserId() != null;
        boolean dependent = recipient != null && recipient.isDependent();

        EffectiveVitalThresholdsDTO dto = new EffectiveVitalThresholdsDTO();
        dto.setProfileCode(profileCode);
        dto.setProfileLabel(profileLabel);
        dto.setMinHeartRate(baseMinHr);
        dto.setBaseMaxHeartRate(baseMaxHr);
        dto.setEffectiveMaxHeartRate(effectiveMaxHr);
        dto.setMinSpo2(minSpo2);
        dto.setActiveMode(activeMode);
        dto.setPersonalized(!PROFILE_DEFAULT.equals(profileCode));
        dto.setEditableByFamily(hasGuardian);
        dto.setEditableByElderly(recipient != null && !hasGuardian && !dependent);
        dto.setSafeRecoveryMinHr(recoveryMinHr);
        dto.setSafeRecoveryMaxHr(recoveryMaxHr);
        dto.setSafeRecoveryMinSpo2(recoveryMinSpo2);
        dto.setSummaryText(formatSummary(baseMinHr, effectiveMaxHr, minSpo2, profileLabel, activeMode));
        return dto;
    }

    public static SelectionResult validateSelection(String rawProfile, Integer minHr, Integer maxHr, Integer minSpo2) {
        String code = rawProfile == null || rawProfile.isBlank()
                ? PROFILE_DEFAULT
                : rawProfile.trim().toUpperCase();
        return switch (code) {
            case PROFILE_DEFAULT, PROFILE_BRADYCARDIA, PROFILE_COPD ->
                    new SelectionResult(true, null, code, null, null, null);
            case PROFILE_CUSTOM -> {
                if (minHr == null || maxHr == null || minSpo2 == null) {
                    yield new SelectionResult(false, "invalid_threshold_range", null, null, null, null);
                }
                if (minHr < ALLOWED_MIN_HR_MIN || minHr > ALLOWED_MIN_HR_MAX
                        || maxHr < ALLOWED_MAX_HR_MIN || maxHr > ALLOWED_MAX_HR_MAX) {
                    yield new SelectionResult(false, "invalid_threshold_range", null, null, null, null);
                }
                if (maxHr - minHr < MIN_HR_BAND_WIDTH) {
                    yield new SelectionResult(false, "threshold_too_narrow", null, null, null, null);
                }
                if (minSpo2 < ALLOWED_MIN_SPO2_MIN || minSpo2 > ALLOWED_MIN_SPO2_MAX) {
                    yield new SelectionResult(false, "invalid_spo2_threshold", null, null, null, null);
                }
                yield new SelectionResult(true, null, PROFILE_CUSTOM, minHr, maxHr, minSpo2);
            }
            default -> new SelectionResult(false, "invalid_profile", null, null, null, null);
        };
    }

    public static boolean isValidCustomValues(Integer minHr, Integer maxHr, Integer minSpo2) {
        return validateSelection(PROFILE_CUSTOM, minHr, maxHr, minSpo2).ok();
    }

    public static Integer parseNullableInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String formatSummary(int minHr, int effectiveMaxHr, int minSpo2,
                                        String profileLabel, boolean activeMode) {
        StringBuilder sb = new StringBuilder();
        sb.append(minHr).append("–").append(effectiveMaxHr).append(" bpm");
        if (activeMode) {
            sb.append(" (Vận động +").append(ACTIVE_MODE_HR_BONUS).append(")");
        }
        sb.append(" • SpO2 ≥ ").append(minSpo2).append("% • ").append(profileLabel);
        return sb.toString();
    }

    public record SelectionResult(
            boolean ok,
            String errorCode,
            String profileCode,
            Integer customMinHr,
            Integer customMaxHr,
            Integer customMinSpo2) {
    }
}
