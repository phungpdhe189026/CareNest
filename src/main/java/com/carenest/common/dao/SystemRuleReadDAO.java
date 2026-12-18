package com.carenest.common.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Read-only JDBC lookup for integer configuration values in {@code SystemRules}.
 */
public class SystemRuleReadDAO {

    /**
     * Reads a positive integer rule from {@code SystemRules}, returning {@code defaultValue}
     * if missing, invalid, or non-positive.
     */
    public int readPositiveInt(Connection conn, String key, int defaultValue) {
        String sql = "SELECT rule_value FROM SystemRules WHERE rule_key = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int parsed = Integer.parseInt(rs.getString("rule_value").trim());
                    if (parsed > 0) {
                        return parsed;
                    }
                }
            }
        } catch (SQLException | NumberFormatException ignored) {
            // Fall back to default operational rule when row is absent or unparseable.
        }
        return defaultValue;
    }
}
