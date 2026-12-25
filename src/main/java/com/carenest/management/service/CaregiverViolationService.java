package com.carenest.management.service;

import com.carenest.management.dao.CaregiverViolationDAO;
import com.carenest.management.dao.CaregiverViolationDAO.ViolationOutcome;
import com.google.gson.Gson;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service layer for Caregiver violation tracking, tiered penalties, revocation, and suspension checks.
 */
public class CaregiverViolationService {

    private final CaregiverViolationDAO violationDAO = new CaregiverViolationDAO();
    private final Gson gson = new Gson();

    /**
     * Ghi nhận một vi phạm mới cho điều dưỡng sau khi chuẩn hóa loại vi phạm & mức xử lý,
     * đồng thời áp dụng quy tắc nâng bậc phạt tự động ở tầng DAO.
     */
    public ViolationOutcome recordViolation(
            int caregiverId,
            Integer bookingId,
            Integer ticketId,
            String rawViolationType,
            String rawAction,
            Integer suspendDays,
            String rawReason,
            Integer handledByUserId) throws SQLException {

        if (caregiverId <= 0) {
            return new ViolationOutcome(false, null, 0, null, 0, "Thiếu thông tin điều dưỡng để ghi nhận vi phạm.");
        }
        String violationType = normalizeViolationType(rawViolationType);
        String requestedAction = normalizeAction(rawAction);
        return violationDAO.recordViolation(
                caregiverId, bookingId, ticketId,
                violationType, requestedAction, suspendDays, rawReason, handledByUserId);
    }

    /**
     * Lấy danh sách lịch sử vi phạm của một điều dưỡng (sắp xếp mới nhất lên đầu).
     */
    public List<Map<String, Object>> listViolationsByCaregiver(int caregiverId) throws SQLException {
        if (caregiverId <= 0) {
            return List.of();
        }
        return violationDAO.listViolationsByCaregiver(caregiverId);
    }

    /**
     * Trả về chuỗi JSON gồm trạng thái kỷ luật hiện tại và danh sách lịch sử vi phạm
     * để hiển thị trên modal xem lịch sử của Manager (/manager/accounts?tab=caregiver).
     */
    public String getViolationsJson(int caregiverId) throws SQLException {
        Map<String, Object> payload = new HashMap<>();
        payload.put("status", violationDAO.getCaregiverPenaltyStatus(caregiverId));
        payload.put("violations", violationDAO.listViolationsByCaregiver(caregiverId));
        return gson.toJson(payload);
    }

    /**
     * Manager gỡ oan một bản ghi vi phạm (chuyển sang REVOKED), tính lại số lỗi và mở khóa nếu tụt dưới ngưỡng.
     */
    public boolean revokeViolation(int violationId, int managerUserId, String revokeNote) throws SQLException {
        if (violationId <= 0 || managerUserId <= 0) {
            return false;
        }
        return violationDAO.revokeViolation(violationId, managerUserId, revokeNote);
    }

    /**
     * Manager mở tạm đình chỉ sớm (xóa suspended_until) và gửi thông báo cho điều dưỡng.
     */
    public boolean liftSuspensionEarly(int caregiverId, int managerUserId, String note) throws SQLException {
        if (caregiverId <= 0 || managerUserId <= 0) {
            return false;
        }
        return violationDAO.liftSuspensionEarly(caregiverId, managerUserId, note);
    }

    /**
     * Lấy trạng thái kỷ luật hiện tại của điều dưỡng (số vi phạm active, thời hạn đình chỉ, lý do gần nhất).
     */
    public Map<String, Object> getCaregiverPenaltyStatus(int caregiverId) throws SQLException {
        return violationDAO.getCaregiverPenaltyStatus(caregiverId);
    }

    /**
     * Chuẩn hóa loại vi phạm theo whitelist (mặc định CUSTOMER_COMPLAINT).
     */
    private String normalizeViolationType(String raw) {
        if (raw == null || raw.isBlank()) {
            return "CUSTOMER_COMPLAINT";
        }
        return switch (raw.trim().toUpperCase()) {
            case "NO_SHOW", "FAKE_EVV", "LATE_CANCEL", "CUSTOMER_COMPLAINT" -> raw.trim().toUpperCase();
            default -> "CUSTOMER_COMPLAINT";
        };
    }

    /**
     * Chuẩn hóa mức xử lý vi phạm theo whitelist (mặc định WARNING).
     */
    private String normalizeAction(String raw) {
        if (raw == null || raw.isBlank()) {
            return "WARNING";
        }
        return switch (raw.trim().toUpperCase()) {
            case "WARNING", "TEMP_SUSPEND", "PERMANENT_BLOCK" -> raw.trim().toUpperCase();
            default -> "WARNING";
        };
    }
}
