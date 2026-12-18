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

    public List<Map<String, Object>> listViolationsByCaregiver(int caregiverId) throws SQLException {
        if (caregiverId <= 0) {
            return List.of();
        }
        return violationDAO.listViolationsByCaregiver(caregiverId);
    }

    public String getViolationsJson(int caregiverId) throws SQLException {
        Map<String, Object> payload = new HashMap<>();
        payload.put("status", violationDAO.getCaregiverPenaltyStatus(caregiverId));
        payload.put("violations", violationDAO.listViolationsByCaregiver(caregiverId));
        return gson.toJson(payload);
    }

    public boolean revokeViolation(int violationId, int managerUserId, String revokeNote) throws SQLException {
        if (violationId <= 0 || managerUserId <= 0) {
            return false;
        }
        return violationDAO.revokeViolation(violationId, managerUserId, revokeNote);
    }

    public boolean liftSuspensionEarly(int caregiverId, int managerUserId, String note) throws SQLException {
        if (caregiverId <= 0 || managerUserId <= 0) {
            return false;
        }
        return violationDAO.liftSuspensionEarly(caregiverId, managerUserId, note);
    }

    public Map<String, Object> getCaregiverPenaltyStatus(int caregiverId) throws SQLException {
        return violationDAO.getCaregiverPenaltyStatus(caregiverId);
    }

    private String normalizeViolationType(String raw) {
        if (raw == null || raw.isBlank()) {
            return "CUSTOMER_COMPLAINT";
        }
        return switch (raw.trim().toUpperCase()) {
            case "NO_SHOW", "FAKE_EVV", "LATE_CANCEL", "CUSTOMER_COMPLAINT" -> raw.trim().toUpperCase();
            default -> "CUSTOMER_COMPLAINT";
        };
    }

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
