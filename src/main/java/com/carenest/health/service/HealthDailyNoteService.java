package com.carenest.health.service;

import com.carenest.health.dao.HealthDailyNoteDAO;
import com.carenest.health.dto.HealthDailyNoteDTO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Kiem tra quyen va du lieu khi FAMILY tao note, nguoi cao tuoi chi doc note da chia se. */
public class HealthDailyNoteService {
    private final HealthDailyNoteDAO dao = new HealthDailyNoteDAO();

    public List<HealthDailyNoteDTO> findForFamily(int recipientId, int userId, String role) throws SQLException {
        requireRole(role, "FAMILY");
        return dao.findForFamily(recipientId, userId);
    }

    public List<HealthDailyNoteDTO> findVisibleForElderly(int recipientId, int userId, String role)
            throws SQLException {
        requireRole(role, "ELDERLY");
        return dao.findVisibleForElderly(recipientId, userId);
    }

    public boolean saveForFamily(HealthDailyNoteDTO note, int userId, String role) throws SQLException {
        requireRole(role, "FAMILY");
        if (note.getRecipientId() < 1 || note.getNoteDate() == null || note.getNoteDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Hồ sơ hoặc ngày ghi chú không hợp lệ.");
        }
        if (note.getNoteText() == null || note.getNoteText().isBlank() || note.getNoteText().length() > 2000) {
            throw new IllegalArgumentException("Ghi chú bắt buộc và tối đa 2000 ký tự.");
        }
        return dao.saveForFamily(note, userId);
    }

    public boolean setVisibility(int noteId, int recipientId, int userId, String role, boolean visible)
            throws SQLException {
        requireRole(role, "FAMILY");
        if (noteId < 1 || recipientId < 1) return false;
        return dao.setVisibility(noteId, recipientId, userId, visible);
    }

    private void requireRole(String actualRole, String requiredRole) {
        if (!requiredRole.equalsIgnoreCase(actualRole)) {
            throw new IllegalArgumentException("Tài khoản không có quyền thực hiện thao tác này.");
        }
    }
}
