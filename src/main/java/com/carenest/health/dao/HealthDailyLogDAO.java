package com.carenest.health.dao;

import com.carenest.common.DbContext;
import com.carenest.health.dto.CareRecipientOptionDTO;
import com.carenest.health.dto.HealthDailyLogDTO;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Truy van nhat ky va chi cho tai khoan so huu ho so duoc xem/sua. */
public class HealthDailyLogDAO {

    public List<CareRecipientOptionDTO> findAccessibleRecipients(int userId, String role) throws SQLException {
        String ownerColumn = ownerColumn(role);
        String sql = "SELECT recipient_id, full_name FROM CareRecipients WHERE " + ownerColumn + " = ? "
                + "ORDER BY full_name";
        List<CareRecipientOptionDTO> recipients = new ArrayList<>();
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, userId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    CareRecipientOptionDTO dto = new CareRecipientOptionDTO();
                    dto.setRecipientId(rs.getInt("recipient_id"));
                    dto.setFullName(rs.getString("full_name"));
                    recipients.add(dto);
                }
            }
        }
        return recipients;
    }

    public List<HealthDailyLogDTO> findLogs(int recipientId, int userId, String role) throws SQLException {
        String ownerColumn = ownerColumn(role);
        String sql = "SELECT d.log_id, d.recipient_id, c.full_name, d.log_date, d.sleep_quality, d.appetite, "
                + "d.activity_level, d.mood, d.symptoms, d.note, u.full_name AS logged_by_name, d.updated_at "
                + "FROM HealthDailyLogs d JOIN CareRecipients c ON c.recipient_id = d.recipient_id "
                + "JOIN Users u ON u.user_id = d.logged_by_user_id WHERE d.recipient_id = ? AND c."
                + ownerColumn + " = ? ORDER BY d.log_date DESC, d.updated_at DESC";
        List<HealthDailyLogDTO> logs = new ArrayList<>();
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, recipientId);
            p.setInt(2, userId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    HealthDailyLogDTO dto = new HealthDailyLogDTO();
                    dto.setLogId(rs.getInt("log_id"));
                    dto.setRecipientId(rs.getInt("recipient_id"));
                    dto.setRecipientName(rs.getString("full_name"));
                    Date date = rs.getDate("log_date");
                    dto.setLogDate(date == null ? null : date.toLocalDate());
                    dto.setSleepQuality(rs.getString("sleep_quality"));
                    dto.setAppetite(rs.getString("appetite"));
                    dto.setActivityLevel(rs.getString("activity_level"));
                    dto.setMood(rs.getString("mood"));
                    dto.setSymptoms(rs.getString("symptoms"));
                    dto.setNote(rs.getString("note"));
                    dto.setLoggedByName(rs.getString("logged_by_name"));
                    Timestamp updatedAt = rs.getTimestamp("updated_at");
                    dto.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
                    logs.add(dto);
                }
            }
        }
        return logs;
    }

    /** Luu hoac cap nhat mot dong theo ngay, voi dieu kien ho so thuoc dung tai khoan. */
    public boolean save(HealthDailyLogDTO log, int userId, String role) throws SQLException {
        String ownerColumn = ownerColumn(role);
        String sql = "INSERT INTO HealthDailyLogs (recipient_id, logged_by_user_id, log_date, sleep_quality, "
                + "appetite, activity_level, mood, symptoms, note) "
                + "SELECT c.recipient_id, ?, ?, ?, ?, ?, ?, ?, ? FROM CareRecipients c "
                + "WHERE c.recipient_id = ? AND c." + ownerColumn + " = ? "
                + "ON DUPLICATE KEY UPDATE logged_by_user_id = VALUES(logged_by_user_id), "
                + "sleep_quality = VALUES(sleep_quality), appetite = VALUES(appetite), "
                + "activity_level = VALUES(activity_level), mood = VALUES(mood), "
                + "symptoms = VALUES(symptoms), note = VALUES(note), updated_at = CURRENT_TIMESTAMP";
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, userId);
            p.setDate(2, Date.valueOf(log.getLogDate()));
            p.setString(3, log.getSleepQuality());
            p.setString(4, log.getAppetite());
            p.setString(5, log.getActivityLevel());
            p.setString(6, log.getMood());
            p.setString(7, log.getSymptoms());
            p.setString(8, log.getNote());
            p.setInt(9, log.getRecipientId());
            p.setInt(10, userId);
            return p.executeUpdate() > 0;
        }
    }

    private String ownerColumn(String role) {
        if ("ELDERLY".equalsIgnoreCase(role)) return "elderly_user_id";
        if ("FAMILY".equalsIgnoreCase(role)) return "guardian_user_id";
        throw new IllegalArgumentException("Health daily logs are only available to FAMILY and ELDERLY users.");
    }
}
