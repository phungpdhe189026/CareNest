package com.carenest.management.service;

import com.carenest.common.DbContext;
import com.carenest.common.entity.SystemRule;
import com.carenest.management.dao.SystemRuleDAO;
import com.carenest.management.dto.HealthMonitoringConfigDTO;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Uncached configuration service for Manager and future monitoring consumers. */
public class SystemRuleService {
    private final SystemRuleDAO dao = new SystemRuleDAO();

    public SystemRule getRuleByKey(String key) throws SQLException {
        if (!SystemRuleDAO.UC25_KEYS.contains(key)) throw new IllegalArgumentException("Rule key outside UC-25");
        try (Connection connection = DbContext.getConnection()) {
            return required(dao.findHealthRules(connection), key);
        }
    }

    public int getIntValue(String key) throws SQLException {
        return positiveValue(getRuleByKey(key));
    }

    public HealthMonitoringConfigDTO getHealthMonitoringConfig() throws SQLException {
        try (Connection connection = DbContext.getConnection()) {
            Map<String, SystemRule> rules = dao.findHealthRules(connection);
            HealthMonitoringConfigDTO config = new HealthMonitoringConfigDTO(
                    positiveValue(required(rules, "MIN_HEART_RATE")),
                    positiveValue(required(rules, "MAX_HEART_RATE")),
                    positiveValue(required(rules, "SOS_ELDERLY_TIMEOUT_SEC")),
                    positiveValue(required(rules, "SOS_FAMILY_TIMEOUT_SEC")),
                    positiveValue(required(rules, "TREND_CONSECUTIVE_REPORTS")));
            validate(config);
            return config;
        }
    }

    public void updateHealthMonitoringConfig(HealthMonitoringConfigDTO config) throws SQLException {
        validate(config);
        Map<String, Integer> values = new LinkedHashMap<>();
        values.put("MIN_HEART_RATE", config.minHeartRate());
        values.put("MAX_HEART_RATE", config.maxHeartRate());
        values.put("SOS_ELDERLY_TIMEOUT_SEC", config.elderlyTimeoutSeconds());
        values.put("SOS_FAMILY_TIMEOUT_SEC", config.familyTimeoutSeconds());
        values.put("TREND_CONSECUTIVE_REPORTS", config.consecutiveAbnormalReports());
        try (Connection connection = DbContext.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Map<String, SystemRule> existing = dao.findHealthRules(connection);
                for (String key : values.keySet()) required(existing, key);
                for (Map.Entry<String, Integer> entry : values.entrySet()) {
                    if (dao.updateValue(connection, entry.getKey(), entry.getValue()) != 1) {
                        throw new IllegalStateException("Không thể cập nhật cấu hình: " + entry.getKey());
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private static SystemRule required(Map<String, SystemRule> rules, String key) {
        SystemRule rule = rules.get(key);
        if (rule == null) throw new IllegalStateException("Thiếu cấu hình: " + key);
        return rule;
    }

    private static int positiveValue(SystemRule rule) {
        try {
            int value = Integer.parseInt(rule.getRuleValue());
            if (value > 0) return value;
        } catch (NumberFormatException ignored) { }
        throw new IllegalStateException("Giá trị cấu hình không hợp lệ: " + rule.getRuleKey());
    }

    public static void validate(HealthMonitoringConfigDTO config) {
        if (config == null || config.minHeartRate() <= 0 || config.maxHeartRate() <= 0
                || config.elderlyTimeoutSeconds() <= 0 || config.familyTimeoutSeconds() <= 0
                || config.consecutiveAbnormalReports() <= 0 || config.minHeartRate() >= config.maxHeartRate()) {
            throw new IllegalArgumentException("Các giá trị phải là số nguyên dương và Min phải nhỏ hơn Max.");
        }
    }
}
