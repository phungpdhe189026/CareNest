package com.carenest.management.service;

import com.carenest.management.dao.ManagerLiveShiftDAO;
import com.carenest.shift.dao.ShiftRegistrationDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service layer for Manager live shift monitoring (online caregivers in active shifts),
 * encapsulating filter normalization, validation, and DAO orchestration.
 */
public class ManagerLiveShiftService {

    private final ManagerLiveShiftDAO liveShiftDAO = new ManagerLiveShiftDAO();
    private final ShiftRegistrationDAO shiftRegDAO = new ShiftRegistrationDAO();

    public Map<String, Object> loadLiveShiftDashboard(
            String rawKeyword,
            String rawStatus,
            String rawServiceType,
            String rawAvailability,
            String rawDate,
            String rawSort) throws SQLException {

        String keyword = trimOrNull(rawKeyword);
        String status = normalizeStatus(rawStatus);
        String serviceType = trimOrDefault(rawServiceType, "ALL");
        String availability = normalizeAvailability(rawAvailability);
        LocalDate dateFilter = parseDateOrNull(rawDate);
        String sortBy = normalizeSort(rawSort);

        Map<String, Integer> kpis = liveShiftDAO.getLiveShiftKpis(LocalDate.now());
        List<String> serviceTypes = liveShiftDAO.getDistinctServiceTypes();
        List<Map<String, Object>> shifts = liveShiftDAO.searchLiveShifts(
                keyword, status, serviceType, availability, dateFilter, sortBy);

        Map<String, Object> model = new HashMap<>();
        model.put("kpis", kpis);
        model.put("serviceTypes", serviceTypes);
        model.put("shifts", shifts);
        model.put("q", keyword != null ? keyword : "");
        model.put("status", status);
        model.put("serviceType", serviceType);
        model.put("availability", availability);
        model.put("date", dateFilter != null ? dateFilter.toString() : "");
        model.put("sort", sortBy);
        return model;
    }

    public boolean toggleCaregiverAvailability(int caregiverId) throws SQLException {
        return shiftRegDAO.toggleCaregiverAvailability(caregiverId);
    }

    private String normalizeStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return "IN_PROGRESS";
        }
        return switch (raw.trim()) {
            case "IN_PROGRESS", "UPCOMING", "WAIT_REPORT", "COMPLETED", "ALL" -> raw.trim();
            default -> "IN_PROGRESS";
        };
    }

    private String normalizeAvailability(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "AVAILABLE", "UNAVAILABLE", "ALL" -> raw.trim();
            default -> "ALL";
        };
    }

    private String normalizeSort(String raw) {
        if (raw == null || raw.isBlank()) {
            return "checkin_desc";
        }
        return switch (raw.trim()) {
            case "checkin_desc", "name_asc", "rating_desc", "start_asc" -> raw.trim();
            default -> "checkin_desc";
        };
    }

    private String trimOrNull(String val) {
        return (val != null && !val.isBlank()) ? val.trim() : null;
    }

    private String trimOrDefault(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    private LocalDate parseDateOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
