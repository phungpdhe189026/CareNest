package com.carenest.management.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.Service;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access object for {@code Services} (categories & service catalog).
 */
public class ServiceDAO {

    public List<Service> getAllActiveServices() throws SQLException {
        return queryServices("SELECT * FROM Services WHERE is_active = 1 ORDER BY service_type, service_name", null);
    }

    public List<Service> getAllServices() throws SQLException {
        return queryServices("SELECT * FROM Services ORDER BY service_type ASC, service_id ASC", null);
    }

    public List<Service> getServicesByType(String serviceType) throws SQLException {
        return queryServices("SELECT * FROM Services WHERE is_active = 1 AND service_type = ? ORDER BY service_name",
                serviceType);
    }

    public List<String> getDistinctCategories() throws SQLException {
        List<String> categories = new ArrayList<>();
        String sql = "SELECT DISTINCT service_type FROM Services ORDER BY service_type";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(rs.getString("service_type"));
            }
        }
        return categories;
    }

    public Service getServiceById(int serviceId) throws SQLException {
        String sql = "SELECT * FROM Services WHERE service_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, serviceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public int createService(Service s) throws SQLException {
        try {
            return insertService(s);
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("chk_service_type")) {
                dropServiceTypeCheckConstraint();
                return insertService(s);
            }
            throw e;
        }
    }

    private int insertService(Service s) throws SQLException {
        String sql = "INSERT INTO Services (service_name, service_type, description, base_price, duration_hours, target_conditions, late_cancel_fee_pct, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getServiceName());
            ps.setString(2, s.getServiceType());
            ps.setString(3, s.getDescription());
            ps.setBigDecimal(4, s.getBasePrice());
            ps.setDouble(5, s.getDurationHours());
            ps.setString(6, s.getTargetConditions());
            ps.setInt(7, s.getLateCancelFeePct());
            ps.setBoolean(8, s.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return -1;
    }

    public boolean updateService(Service s) throws SQLException {
        String sql = "UPDATE Services SET service_name = ?, service_type = ?, description = ?, "
                + "base_price = ?, duration_hours = ?, target_conditions = ?, late_cancel_fee_pct = ?, is_active = ? "
                + "WHERE service_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getServiceName());
            ps.setString(2, s.getServiceType());
            ps.setString(3, s.getDescription());
            ps.setBigDecimal(4, s.getBasePrice());
            ps.setDouble(5, s.getDurationHours());
            ps.setString(6, s.getTargetConditions());
            ps.setInt(7, s.getLateCancelFeePct());
            ps.setBoolean(8, s.isActive());
            ps.setInt(9, s.getServiceId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteService(int serviceId) throws SQLException {
        String sql = "DELETE FROM Services WHERE service_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, serviceId);
            return ps.executeUpdate() > 0;
        }
    }

    private void dropServiceTypeCheckConstraint() throws SQLException {
        try (Connection conn = DbContext.getConnection();
             Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE Services DROP CHECK chk_service_type");
        }
    }

    private List<Service> queryServices(String sql, String param) throws SQLException {
        List<Service> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setString(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private Service mapRow(ResultSet rs) throws SQLException {
        Service s = new Service();
        s.setServiceId(rs.getInt("service_id"));
        s.setServiceName(rs.getString("service_name"));
        s.setServiceType(rs.getString("service_type"));
        s.setDescription(rs.getString("description"));
        s.setBasePrice(rs.getBigDecimal("base_price"));
        s.setDurationHours(rs.getDouble("duration_hours"));
        s.setTargetConditions(rs.getString("target_conditions"));
        s.setLateCancelFeePct(rs.getInt("late_cancel_fee_pct"));
        s.setActive(rs.getBoolean("is_active"));
        return s;
    }

    public int renameCategory(String oldName, String newName) throws SQLException {
        String sql = "UPDATE Services SET service_type = ? WHERE service_type = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newName);
            ps.setString(2, oldName);
            return ps.executeUpdate();
        }
    }

    public int countServicesByCategory(String category) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Services WHERE service_type = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
