package com.carenest.management.dao;

import com.carenest.common.entity.SystemRule;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Only reads and updates the five rules belonging to UC-25. */
public class SystemRuleDAO {
    public static final Set<String> UC25_KEYS = Set.of("MIN_HEART_RATE", "MAX_HEART_RATE",
            "SOS_ELDERLY_TIMEOUT_SEC", "SOS_FAMILY_TIMEOUT_SEC", "TREND_CONSECUTIVE_REPORTS");

    public Map<String, SystemRule> findHealthRules(Connection connection) throws SQLException {
        String sql = "SELECT rule_id, rule_key, rule_value, description FROM SystemRules WHERE rule_key IN "
                + "('MIN_HEART_RATE', 'MAX_HEART_RATE', 'SOS_ELDERLY_TIMEOUT_SEC', "
                + "'SOS_FAMILY_TIMEOUT_SEC', 'TREND_CONSECUTIVE_REPORTS')";
        Map<String, SystemRule> rules = new HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                SystemRule rule = new SystemRule(result.getInt("rule_id"), result.getString("rule_key"),
                        result.getString("rule_value"), result.getString("description"));
                rules.put(rule.getRuleKey(), rule);
            }
        }
        return rules;
    }

    public int updateValue(Connection connection, String key, int value) throws SQLException {
        if (!UC25_KEYS.contains(key)) throw new IllegalArgumentException("Rule key outside UC-25");
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE SystemRules SET rule_value = ? WHERE rule_key = ?")) {
            statement.setString(1, Integer.toString(value));
            statement.setString(2, key);
            return statement.executeUpdate();
        }
    }
}
