package com.carenest.loyalty.dao;

import java.sql.*;
import java.util.*;

/**
 * All calls use the caller's transaction. SQL fragments are fixed by the
 * application.
 */
public final class LoyaltyDAO {

    private LoyaltyDAO() {
    }

    private static PreparedStatement prepare(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        try {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        } catch (SQLException e) {
            ps.close();
            throw e;
        }
    }

    public static int update(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = prepare(c, sql, args)) {
            return ps.executeUpdate();
        }
    }

    public static List<Map<String, Object>> rows(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = prepare(c, sql, args); var rs = ps.executeQuery()) {
            var result = new ArrayList<Map<String, Object>>();
            var meta = rs.getMetaData();
            while (rs.next()) {
                var row = new HashMap<String, Object>();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    row.put(meta.getColumnLabel(i), rs.getObject(i));
                }
                result.add(row);
            }
            return result;
        }
    }

    public static int scalar(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = prepare(c, sql, args); var rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("Missing loyalty record");
            }
            return rs.getInt(1);
        }
    }

    public static int balance(Connection c, int user, boolean lock) throws SQLException {
        return scalar(c, "SELECT loyalty_points FROM Users WHERE user_id=? AND role IN ('ELDERLY','FAMILY')"
                + (lock ? " FOR UPDATE" : ""), user);
    }
}
