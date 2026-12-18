package com.carenest.management.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.Caregiver;
import com.carenest.common.entity.User;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO for Manager operations on Caregiver accounts and their assigned services.
 */
public class CaregiverManagementDAO {

    public int createCaregiverAccount(User user, Caregiver caregiver, List<Integer> serviceIds) throws SQLException {
        return createCaregiverAccount(user, caregiver, serviceIds, null);
    }

    /**
     * Creates a new Caregiver account (Users + Caregivers + CaregiverServices + CaregiverCertificates) in a single transaction.
     */
    public int createCaregiverAccount(User user, Caregiver caregiver, List<Integer> serviceIds, List<String[]> certificates) throws SQLException {
        String insertUserSql = "INSERT INTO Users (phone, email, password_hash, full_name, role, status) "
                + "VALUES (?, ?, ?, ?, 'CAREGIVER', 'ACTIVE')";
        String insertCaregiverSql = "INSERT INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_file_url, "
                + "license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)";
        String insertCsSql = "INSERT INTO CaregiverServices (caregiver_id, service_id) VALUES (?, ?)";
        String insertCertSql = "INSERT INTO CaregiverCertificates (caregiver_id, file_url, expiry_date) VALUES (?, ?, ?)";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int userId;
                try (PreparedStatement psUser = conn.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                    psUser.setString(1, user.getPhone());
                    psUser.setString(2, user.getEmail());
                    psUser.setString(3, user.getPasswordHash());
                    psUser.setString(4, user.getFullName());
                    psUser.executeUpdate();
                    try (ResultSet keys = psUser.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to obtain generated user_id");
                        }
                        userId = keys.getInt(1);
                    }
                }

                try (PreparedStatement psCg = conn.prepareStatement(insertCaregiverSql)) {
                    psCg.setInt(1, userId);
                    psCg.setString(2, caregiver.getGender());
                    if (caregiver.getAge() != null) {
                        psCg.setInt(3, caregiver.getAge());
                    } else {
                        psCg.setNull(3, Types.INTEGER);
                    }
                    psCg.setString(4, caregiver.getBio());
                    psCg.setInt(5, caregiver.getExperienceYears());
                    psCg.setString(6, caregiver.getLicenseNumber());
                    psCg.setString(7, caregiver.getLicenseFileUrl());
                    psCg.setDate(8, Date.valueOf(caregiver.getLicenseExpiryDate()));
                    psCg.setString(9, caregiver.getContractType() != null ? caregiver.getContractType() : "LABOR_CONTRACT");
                    psCg.setString(10, caregiver.getBaseAddress());
                    psCg.setDouble(11, caregiver.getBaseLat());
                    psCg.setDouble(12, caregiver.getBaseLng());
                    psCg.executeUpdate();
                }

                if (certificates != null && !certificates.isEmpty()) {
                    try (PreparedStatement psCert = conn.prepareStatement(insertCertSql)) {
                        for (String[] cert : certificates) {
                            psCert.setInt(1, userId);
                            psCert.setString(2, cert[0]);
                            psCert.setDate(3, Date.valueOf(cert[1]));
                            psCert.addBatch();
                        }
                        psCert.executeBatch();
                    }
                }

                if (serviceIds != null && !serviceIds.isEmpty()) {
                    try (PreparedStatement psCs = conn.prepareStatement(insertCsSql)) {
                        for (Integer sid : serviceIds) {
                            psCs.setInt(1, userId);
                            psCs.setInt(2, sid);
                            psCs.addBatch();
                        }
                        psCs.executeBatch();
                    }
                }

                conn.commit();
                return userId;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void updateCaregiverServices(int caregiverId, List<Integer> serviceIds) throws SQLException {
        String deleteSql = "DELETE FROM CaregiverServices WHERE caregiver_id = ?";
        String insertSql = "INSERT INTO CaregiverServices (caregiver_id, service_id) VALUES (?, ?)";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psDel = conn.prepareStatement(deleteSql)) {
                    psDel.setInt(1, caregiverId);
                    psDel.executeUpdate();
                }
                if (serviceIds != null && !serviceIds.isEmpty()) {
                    try (PreparedStatement psIns = conn.prepareStatement(insertSql)) {
                        for (Integer sid : serviceIds) {
                            psIns.setInt(1, caregiverId);
                            psIns.setInt(2, sid);
                            psIns.addBatch();
                        }
                        psIns.executeBatch();
                    }
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void updateCaregiverAccount(User user, Caregiver caregiver, List<Integer> serviceIds, boolean updatePassword)
            throws SQLException {
        updateCaregiverAccount(user, caregiver, serviceIds, updatePassword, null);
    }

    public void updateCaregiverAccount(User user, Caregiver caregiver, List<Integer> serviceIds, boolean updatePassword, List<String[]> certificates)
            throws SQLException {
        String updateUserSql = updatePassword
                ? "UPDATE Users SET full_name = ?, phone = ?, email = ?, password_hash = ? WHERE user_id = ?"
                : "UPDATE Users SET full_name = ?, phone = ?, email = ? WHERE user_id = ?";
        String updateCgSql = "UPDATE Caregivers SET gender = ?, age = ?, bio = ?, experience_years = ?, "
                + "license_number = ?, license_file_url = ?, license_expiry_date = ?, contract_type = ?, base_address = ? WHERE caregiver_id = ?";
        String deleteCsSql = "DELETE FROM CaregiverServices WHERE caregiver_id = ?";
        String insertCsSql = "INSERT INTO CaregiverServices (caregiver_id, service_id) VALUES (?, ?)";
        String deleteCertSql = "DELETE FROM CaregiverCertificates WHERE caregiver_id = ?";
        String insertCertSql = "INSERT INTO CaregiverCertificates (caregiver_id, file_url, expiry_date) VALUES (?, ?, ?)";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psUser = conn.prepareStatement(updateUserSql)) {
                    psUser.setString(1, user.getFullName());
                    psUser.setString(2, user.getPhone());
                    psUser.setString(3, user.getEmail());
                    if (updatePassword) {
                        psUser.setString(4, user.getPasswordHash());
                        psUser.setInt(5, user.getUserId());
                    } else {
                        psUser.setInt(4, user.getUserId());
                    }
                    psUser.executeUpdate();
                }

                try (PreparedStatement psCg = conn.prepareStatement(updateCgSql)) {
                    psCg.setString(1, caregiver.getGender());
                    if (caregiver.getAge() != null) {
                        psCg.setInt(2, caregiver.getAge());
                    } else {
                        psCg.setNull(2, Types.INTEGER);
                    }
                    psCg.setString(3, caregiver.getBio());
                    psCg.setInt(4, caregiver.getExperienceYears());
                    psCg.setString(5, caregiver.getLicenseNumber());
                    psCg.setString(6, caregiver.getLicenseFileUrl());
                    psCg.setDate(7, Date.valueOf(caregiver.getLicenseExpiryDate()));
                    psCg.setString(8, caregiver.getContractType() != null ? caregiver.getContractType() : "LABOR_CONTRACT");
                    psCg.setString(9, caregiver.getBaseAddress());
                    psCg.setInt(10, user.getUserId());
                    psCg.executeUpdate();
                }

                try (PreparedStatement psDelCert = conn.prepareStatement(deleteCertSql)) {
                    psDelCert.setInt(1, user.getUserId());
                    psDelCert.executeUpdate();
                }
                if (certificates != null && !certificates.isEmpty()) {
                    try (PreparedStatement psInsCert = conn.prepareStatement(insertCertSql)) {
                        for (String[] cert : certificates) {
                            psInsCert.setInt(1, user.getUserId());
                            psInsCert.setString(2, cert[0]);
                            psInsCert.setDate(3, Date.valueOf(cert[1]));
                            psInsCert.addBatch();
                        }
                        psInsCert.executeBatch();
                    }
                }

                try (PreparedStatement psDel = conn.prepareStatement(deleteCsSql)) {
                    psDel.setInt(1, user.getUserId());
                    psDel.executeUpdate();
                }

                if (serviceIds != null && !serviceIds.isEmpty()) {
                    try (PreparedStatement psIns = conn.prepareStatement(insertCsSql)) {
                        for (Integer sid : serviceIds) {
                            psIns.setInt(1, user.getUserId());
                            psIns.setInt(2, sid);
                            psIns.addBatch();
                        }
                        psIns.executeBatch();
                    }
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean hasActiveShifts(int caregiverId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Bookings WHERE caregiver_id = ? AND booking_status IN ("
                + "'CONFIRMED','IN_PROGRESS','WAIT_REPORT','PENDING_FINAL_PAYMENT',"
                + "'READY_TO_CHECKOUT','CHECKIN_PENDING_OVERRIDE','WAIT_REPLACEMENT_CONFIRM')";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void deleteCaregiverAccount(int caregiverId) throws SQLException {
        String[] cleanupSqls = {
            "UPDATE Bookings SET caregiver_id = NULL WHERE caregiver_id = ?",
            "DELETE FROM BookingExcludedCaregivers WHERE caregiver_id = ?",
            "DELETE FROM PostShiftReports WHERE caregiver_id = ?",
            "DELETE FROM CaregiverShiftNotes WHERE caregiver_id = ?",
            "DELETE FROM Reviews WHERE caregiver_id = ?",
            "DELETE FROM CaregiverViolations WHERE caregiver_id = ?",
            "DELETE FROM CaregiverCertificates WHERE caregiver_id = ?",
            "DELETE FROM CaregiverServices WHERE caregiver_id = ?",
            "DELETE FROM Notifications WHERE user_id = ?",
            "DELETE FROM Caregivers WHERE caregiver_id = ?",
            "DELETE FROM Users WHERE user_id = ? AND role = 'CAREGIVER'"
        };
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (String sql : cleanupSqls) {
                    if (sql.contains("CaregiverShiftNotes") && !tableExists(conn, "CaregiverShiftNotes")) {
                        continue;
                    }
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, caregiverId);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(conn.getCatalog(), null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    public List<Map<String, Object>> getAllCaregiversSummary() throws SQLException {
        return searchCaregivers(null, null, null, null);
    }

    public List<Map<String, Object>> searchCaregivers(String keyword, String status, String contractType, Integer serviceId)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT u.user_id, u.full_name, u.phone, u.email, u.status AS account_status, c.gender, c.age, c.bio, "
                + "c.experience_years, c.license_number, c.license_file_url, c.license_expiry_date, c.contract_type, c.base_address, "
                + "c.is_available, c.rating_avg, c.total_reviews, c.violation_count, c.suspended_until, "
                + "GROUP_CONCAT(s.service_name SEPARATOR ', ') AS services, "
                + "GROUP_CONCAT(cs.service_id SEPARATOR ',') AS service_ids "
                + "FROM Users u "
                + "JOIN Caregivers c ON u.user_id = c.caregiver_id "
                + "LEFT JOIN CaregiverServices cs ON c.caregiver_id = cs.caregiver_id "
                + "LEFT JOIN Services s ON cs.service_id = s.service_id "
                + "WHERE u.role = 'CAREGIVER' ");

        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (u.full_name LIKE ? OR u.phone LIKE ? OR u.email LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (status != null && !status.isBlank()) {
            sql.append("AND u.status = ? ");
            params.add(status.trim());
        }
        if (contractType != null && !contractType.isBlank()) {
            sql.append("AND c.contract_type = ? ");
            params.add(contractType.trim());
        }
        if (serviceId != null) {
            sql.append("AND EXISTS (SELECT 1 FROM CaregiverServices cs2 WHERE cs2.caregiver_id = c.caregiver_id AND cs2.service_id = ?) ");
            params.add(serviceId);
        }

        sql.append("GROUP BY u.user_id, u.full_name, u.phone, u.email, u.status, c.gender, c.age, c.bio, "
                + "c.experience_years, c.license_number, c.license_file_url, c.license_expiry_date, c.contract_type, c.base_address, "
                + "c.is_available, c.rating_avg, c.total_reviews, c.violation_count, c.suspended_until "
                + "ORDER BY u.user_id DESC");

        List<Map<String, Object>> list = new ArrayList<>();
        Map<Integer, Map<String, Object>> byId = new HashMap<>();
        try (Connection conn = DbContext.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> row = new HashMap<>();
                        int cgId = rs.getInt("user_id");
                        row.put("caregiverId", cgId);
                        row.put("fullName", rs.getString("full_name"));
                        row.put("phone", rs.getString("phone"));
                        row.put("email", rs.getString("email"));
                        row.put("accountStatus", rs.getString("account_status"));
                        row.put("gender", rs.getString("gender"));
                        row.put("age", rs.getObject("age"));
                        row.put("bio", rs.getString("bio"));
                        row.put("experienceYears", rs.getInt("experience_years"));
                        row.put("licenseNumber", rs.getString("license_number"));
                        row.put("licenseFileUrl", rs.getString("license_file_url"));
                        Date expiry = rs.getDate("license_expiry_date");
                        row.put("licenseExpiryDate", expiry != null ? expiry.toString() : "");
                        row.put("contractType", rs.getString("contract_type"));
                        row.put("baseAddress", rs.getString("base_address"));
                        row.put("available", rs.getBoolean("is_available"));
                        row.put("ratingAvg", rs.getBigDecimal("rating_avg"));
                        row.put("totalReviews", rs.getInt("total_reviews"));
                        row.put("violationCount", rs.getInt("violation_count"));
                        Timestamp suspTs = rs.getTimestamp("suspended_until");
                        boolean isSusp = suspTs != null && suspTs.getTime() > System.currentTimeMillis();
                        row.put("suspended", isSusp);
                        row.put("suspendedUntilStr", isSusp
                                ? suspTs.toLocalDateTime().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"))
                                : "");
                        row.put("services", rs.getString("services"));
                        row.put("serviceIds", rs.getString("service_ids"));
                        row.put("certificateEntries", "");
                        list.add(row);
                        byId.put(cgId, row);
                    }
                }
            }

            if (!byId.isEmpty()) {
                String certSql = "SELECT caregiver_id, file_url, expiry_date FROM CaregiverCertificates ORDER BY certificate_id ASC";
                Map<Integer, List<String>> certMap = new HashMap<>();
                try (PreparedStatement psCert = conn.prepareStatement(certSql);
                     ResultSet rsCert = psCert.executeQuery()) {
                    while (rsCert.next()) {
                        int cgId = rsCert.getInt("caregiver_id");
                        if (!byId.containsKey(cgId)) continue;
                        String url = rsCert.getString("file_url");
                        Date exp = rsCert.getDate("expiry_date");
                        certMap.computeIfAbsent(cgId, k -> new ArrayList<>())
                               .add(url + "::" + (exp != null ? exp.toString() : ""));
                    }
                }
                for (Map.Entry<Integer, List<String>> e : certMap.entrySet()) {
                    byId.get(e.getKey()).put("certificateEntries", String.join("|", e.getValue()));
                }
            }
        }
        return list;
    }

    public boolean hasActiveShift(int caregiverId) throws SQLException {
        String sql = "SELECT 1 FROM Bookings WHERE caregiver_id = ? AND booking_status IN ('IN_PROGRESS', 'WAIT_REPORT') LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void toggleCaregiverStatus(int caregiverId, String status) throws SQLException {
        boolean isBlock = "BLOCKED".equalsIgnoreCase(status);
        String userSql = "UPDATE Users SET status = ?, is_blocked = ? WHERE user_id = ? AND role = 'CAREGIVER'";
        String cgSql = isBlock
                ? "UPDATE Caregivers SET is_available = 0, is_online = 0 WHERE caregiver_id = ?"
                : "UPDATE Caregivers SET is_available = 1 WHERE caregiver_id = ?";

        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psUser = conn.prepareStatement(userSql)) {
                    psUser.setString(1, isBlock ? "BLOCKED" : "ACTIVE");
                    psUser.setInt(2, isBlock ? 1 : 0);
                    psUser.setInt(3, caregiverId);
                    psUser.executeUpdate();
                }
                try (PreparedStatement psCg = conn.prepareStatement(cgSql)) {
                    psCg.setInt(1, caregiverId);
                    psCg.executeUpdate();
                }
                if (isBlock) {
                    new CaregiverViolationDAO().releaseUpcomingConfirmedShifts(
                            conn, caregiverId, "Tài khoản điều dưỡng đã bị Quản lý khóa");
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
