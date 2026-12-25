package com.carenest.management.service;

import com.carenest.management.dao.ManagerLiveShiftDAO;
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

    public static final int DEFAULT_PAGE_SIZE = 20;

    private final ManagerLiveShiftDAO liveShiftDAO = new ManagerLiveShiftDAO();

    /**
     * Tải toàn bộ dữ liệu cho màn hình Giám sát ca làm việc trực tiếp của Manager (/manager/shifts):
     * chuẩn hóa bộ lọc, lấy KPI nhân sự, phân trang 20 bản ghi và gắn badge cảnh báo trễ/treo ca.
     */
    public Map<String, Object> loadLiveShiftDashboard(
            String rawKeyword,
            String rawStatus,
            String rawServiceType,
            String rawAvailability,
            String rawDate,
            String rawSort,
            String rawPage) throws SQLException {

        String keyword = trimOrNull(rawKeyword);
        String status = normalizeStatus(rawStatus);
        String serviceType = trimOrDefault(rawServiceType, "ALL");
        String availability = normalizeAvailability(rawAvailability);
        LocalDate dateFilter = parseDateOrNull(rawDate);
        String sortBy = normalizeSort(rawSort);
        int page = Math.max(1, parseIntOrDefault(rawPage, 1));

        Map<String, Integer> kpis = liveShiftDAO.getLiveShiftKpis(LocalDate.now());
        List<String> serviceTypes = liveShiftDAO.getDistinctServiceTypes();
        int totalRows = liveShiftDAO.countLiveShifts(keyword, status, serviceType, availability, dateFilter);
        int totalPages = Math.max(1, (int) Math.ceil((double) totalRows / DEFAULT_PAGE_SIZE));
        if (page > totalPages) {
            page = totalPages;
        }
        List<Map<String, Object>> shifts = liveShiftDAO.searchLiveShifts(
                keyword, status, serviceType, availability, dateFilter, sortBy, page, DEFAULT_PAGE_SIZE);
        for (Map<String, Object> row : shifts) {
            enrichAlertBadge(row);
        }

        int startItem = totalRows == 0 ? 0 : (page - 1) * DEFAULT_PAGE_SIZE + 1;
        int endItem = Math.min(totalRows, page * DEFAULT_PAGE_SIZE);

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
        model.put("page", page);
        model.put("pageSize", DEFAULT_PAGE_SIZE);
        model.put("totalRows", totalRows);
        model.put("totalPages", totalPages);
        model.put("startItem", startItem);
        model.put("endItem", endItem);
        return model;
    }

    /**
     * Bật/tắt trạng thái sẵn sàng nhận ca (is_available) của một điều dưỡng.
     */
    public boolean toggleCaregiverAvailability(int caregiverId) throws SQLException {
        return liveShiftDAO.toggleCaregiverAvailability(caregiverId);
    }

    /**
     * Gắn badge cảnh báo vận hành cho từng dòng ca làm việc:
     * Trễ Check-in (quá start_time chưa vào ca), Treo Check-out (quá end_time chưa kết thúc), hoặc Vào trễ (> 10 phút).
     */
    private void enrichAlertBadge(Map<String, Object> row) {
        String st = (String) row.get("bookingStatus");
        int minsSinceStart = ((Number) row.getOrDefault("minsSinceStart", 0)).intValue();
        int minsSinceEnd = ((Number) row.getOrDefault("minsSinceEnd", 0)).intValue();
        Integer checkinLateMins = (Integer) row.get("checkinLateMins");

        String alertTone = null;
        String alertLabel = null;
        if (("CONFIRMED".equals(st) || "CHECKIN_PENDING_OVERRIDE".equals(st)) && minsSinceStart > 0) {
            alertTone = minsSinceStart >= 15 ? "DANGER" : "WARN";
            alertLabel = "Trễ Check-in " + formatDuration(minsSinceStart);
        } else if ("IN_PROGRESS".equals(st) && minsSinceEnd > 0) {
            alertTone = "DANGER";
            alertLabel = "Treo Check-out quá " + formatDuration(minsSinceEnd);
        } else if ("IN_PROGRESS".equals(st) && checkinLateMins != null && checkinLateMins > 10) {
            alertTone = "WARN";
            alertLabel = "Vào trễ " + formatDuration(checkinLateMins);
        }
        row.put("alertTone", alertTone);
        row.put("alertLabel", alertLabel);
    }

    /**
     * Định dạng thời lượng từ tổng số phút sang chuỗi dễ đọc (VD: 25p, 2h 15p, 1 ngày 3h).
     */
    private String formatDuration(int totalMinutes) {
        int mins = Math.max(1, totalMinutes);
        if (mins < 60) {
            return mins + "p";
        }
        int hours = mins / 60;
        int rem = mins % 60;
        if (hours < 24) {
            return rem > 0 ? (hours + "h " + rem + "p") : (hours + " giờ");
        }
        int days = hours / 24;
        int remHours = hours % 24;
        return remHours > 0 ? (days + " ngày " + remHours + "h") : (days + " ngày");
    }

    /**
     * Chuẩn hóa tab trạng thái ca theo whitelist (mặc định IN_PROGRESS).
     */
    private String normalizeStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return "IN_PROGRESS";
        }
        return switch (raw.trim()) {
            case "IN_PROGRESS", "UPCOMING", "WAIT_REPORT", "COMPLETED", "ALL" -> raw.trim();
            default -> "IN_PROGRESS";
        };
    }

    /**
     * Chuẩn hóa bộ lọc trạng thái sẵn sàng của điều dưỡng (AVAILABLE, UNAVAILABLE, ALL).
     */
    private String normalizeAvailability(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "AVAILABLE", "UNAVAILABLE", "ALL" -> raw.trim();
            default -> "ALL";
        };
    }

    /**
     * Chuẩn hóa tiêu chí sắp xếp danh sách ca theo whitelist.
     */
    private String normalizeSort(String raw) {
        if (raw == null || raw.isBlank()) {
            return "checkin_desc";
        }
        return switch (raw.trim()) {
            case "checkin_desc", "name_asc", "rating_desc", "start_asc" -> raw.trim();
            default -> "checkin_desc";
        };
    }

    /**
     * Cắt khoảng trắng chuỗi tìm kiếm; trả về null nếu chuỗi rỗng.
     */
    private String trimOrNull(String val) {
        return (val != null && !val.isBlank()) ? val.trim() : null;
    }

    /**
     * Cắt khoảng trắng chuỗi; trả về giá trị mặc định nếu null hoặc rỗng.
     */
    private String trimOrDefault(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    /**
     * Parse chuỗi sang số nguyên; trả về fallback nếu sai định dạng.
     */
    private int parseIntOrDefault(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /**
     * Parse chuỗi ngày yyyy-MM-dd sang LocalDate; trả về null nếu rỗng hoặc không hợp lệ.
     */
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
