package com.carenest.health.dao;

import com.carenest.common.DbContext;
import com.carenest.health.dto.HealthDailyNoteDTO;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Truy van ghi chu chia se, doc trang thai quyen ngay tai SQL. */
public class HealthDailyNoteDAO {

    public List<HealthDailyNoteDTO> findForFamily(int recipientId, int familyUserId) throws SQLException {
        String sql = "SELECT n.*, NULL AS family_name FROM HealthDailyNotes n "
                + "JOIN CareRecipients c ON c.recipient_id = n.recipient_id "
                + "WHERE n.recipient_id = ? AND c.guardian_user_id = ? ORDER BY n.note_date DESC";
        return query(sql, recipientId, familyUserId);
    }

    public List<HealthDailyNoteDTO> findVisibleForElderly(int recipientId, int elderlyUserId) throws SQLException {
        String sql = "SELECT n.*, u.full_name AS family_name FROM HealthDailyNotes n "
                + "JOIN CareRecipients c ON c.recipient_id = n.recipient_id "
                + "JOIN Users u ON u.user_id = n.family_user_id "
                + "WHERE n.recipient_id = ? AND c.elderly_user_id = ? AND n.visible_to_elderly = 1 "
                + "ORDER BY n.note_date DESC";
        return query(sql, recipientId, elderlyUserId);
    }

    /** Luu ghi chu theo ngay, chi khi tai khoan Family duoc gan voi ho so nay. */
    public boolean saveForFamily(HealthDailyNoteDTO note, int familyUserId) throws SQLException {
        String sql = "INSERT INTO HealthDailyNotes (recipient_id, family_user_id, note_date, note_text, visible_to_elderly) "
                + "SELECT c.recipient_id, ?, ?, ?, ? FROM CareRecipients c "
                + "WHERE c.recipient_id = ? AND c.guardian_user_id = ? "
                + "ON DUPLICATE KEY UPDATE note_text = VALUES(note_text), "
                + "visible_to_elderly = VALUES(visible_to_elderly), updated_at = CURRENT_TIMESTAMP";
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, familyUserId);
            p.setDate(2, Date.valueOf(note.getNoteDate()));
            p.setString(3, note.getNoteText());
            p.setBoolean(4, note.isVisibleToElderly());
            p.setInt(5, note.getRecipientId());
            p.setInt(6, familyUserId);
            return p.executeUpdate() > 0;
        }
    }

    /** Bat/tat quyen xem note; khong cho Family sua note cua Family khac. */
    public boolean setVisibility(int noteId, int recipientId, int familyUserId, boolean visible) throws SQLException {
        String sql = "UPDATE HealthDailyNotes n JOIN CareRecipients c ON c.recipient_id = n.recipient_id "
                + "SET n.visible_to_elderly = ?, n.updated_at = CURRENT_TIMESTAMP "
                + "WHERE n.note_id = ? AND n.recipient_id = ? AND n.family_user_id = ? AND c.guardian_user_id = ?";
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setBoolean(1, visible);
            p.setInt(2, noteId);
            p.setInt(3, recipientId);
            p.setInt(4, familyUserId);
            p.setInt(5, familyUserId);
            return p.executeUpdate() == 1;
        }
    }

    private List<HealthDailyNoteDTO> query(String sql, int recipientId, int userId) throws SQLException {
        List<HealthDailyNoteDTO> notes = new ArrayList<>();
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, recipientId);
            p.setInt(2, userId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    HealthDailyNoteDTO note = new HealthDailyNoteDTO();
                    note.setNoteId(rs.getInt("note_id"));
                    note.setRecipientId(rs.getInt("recipient_id"));
                    note.setNoteDate(rs.getDate("note_date").toLocalDate());
                    note.setNoteText(rs.getString("note_text"));
                    note.setVisibleToElderly(rs.getBoolean("visible_to_elderly"));
                    note.setFamilyName(rs.getString("family_name"));
                    Timestamp updatedAt = rs.getTimestamp("updated_at");
                    note.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
                    notes.add(note);
                }
            }
        }
        return notes;
    }
}
