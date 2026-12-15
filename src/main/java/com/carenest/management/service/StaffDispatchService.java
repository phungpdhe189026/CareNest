package com.carenest.management.service;

import com.carenest.management.dao.StaffDispatchDAO;
import com.google.gson.Gson;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service layer for Staff manual booking dispatch, service SLA timing calculation,
 * caregiver-incident cancelled order recovery, and BookingExcludedCaregivers management.
 */
public class StaffDispatchService {

    private final StaffDispatchDAO dispatchDAO = new StaffDispatchDAO();
    private final Gson gson = new Gson();

    public Map<String, Object> loadDashboard(
            String rawTab, String rawMode, String rawSlaFilter, String rawKeyword)
            throws SQLException {
        String tab = normalizeTab(rawTab);
        String mode = normalizeMode(rawMode);
        String slaFilter = normalizeSlaFilter(rawSlaFilter);
        String keyword = rawKeyword != null ? rawKeyword.trim() : "";

        Map<String, Object> model = new HashMap<>();
        model.put("tab", tab);
        model.put("mode", mode);
        model.put("slaFilter", slaFilter);
        model.put("q", keyword);
        model.put("kpis", dispatchDAO.getDispatchKpis());

        if ("EXCLUSIONS".equals(tab)) {
            model.put("bookings", Collections.emptyList());
            model.put("exclusions", dispatchDAO.getExclusionLogs(keyword));
        } else {
            List<Map<String, Object>> bookings = dispatchDAO.searchDispatchBookings(tab, mode, slaFilter, keyword);
            for (Map<String, Object> row : bookings) {
                enrichServiceTimingBadge(row);
            }
            model.put("bookings", bookings);
            model.put("exclusions", Collections.emptyList());
        }
        return model;
    }

    public String getCandidatesJson(int bookingId) throws SQLException {
        Map<String, Object> payload = dispatchDAO.getBookingCandidatesPayload(bookingId);
        return gson.toJson(payload);
    }

    public String assignOrReplaceCaregiver(int bookingId, int newCaregiverId, String rawReason)
            throws SQLException {
        if (bookingId <= 0 || newCaregiverId <= 0) {
            return "Thông tin đơn hoặc điều dưỡng không hợp lệ.";
        }
        String reason = trimMax(rawReason, 240);
        return dispatchDAO.assignOrReplaceCaregiver(bookingId, newCaregiverId, reason);
    }

    public String unassignBackToMarket(int bookingId, String rawReason, boolean excludeCurrent)
            throws SQLException {
        if (bookingId <= 0) {
            return "Mã đơn đặt lịch không hợp lệ.";
        }
        String reason = trimMax(rawReason, 240);
        return dispatchDAO.unassignBackToMarket(bookingId, reason, excludeCurrent);
    }

    public boolean removeExclusion(int bookingId, int caregiverId) throws SQLException {
        if (bookingId <= 0 || caregiverId <= 0) {
            return false;
        }
        return dispatchDAO.removeExclusion(bookingId, caregiverId);
    }

    private void enrichServiceTimingBadge(Map<String, Object> row) {
        String status = (String) row.get("bookingStatus");
        boolean cgCancelled = Boolean.TRUE.equals(row.get("cgCancelled"));
        int minsSinceStart = ((Number) row.get("minsSinceStart")).intValue();
        int minsSinceEnd = ((Number) row.get("minsSinceEnd")).intValue();
        Integer checkinLateMins = (Integer) row.get("checkinLateMins");

        String label;
        String tone;

        if (cgCancelled || "CANCELLED".equals(status)) {
            label = "Đơn bị hủy do ĐD báo sự cố";
            tone = "DANGER";
        } else if ("SEARCHING_CAREGIVER".equals(status) || "WAIT_CAREGIVER_ACCEPT".equals(status)) {
            if (minsSinceStart > 0) {
                label = "Trễ " + formatDuration(minsSinceStart) + " • Chưa có ĐD";
                tone = "DANGER";
            } else if (minsSinceStart >= -60) {
                label = "Sắp vào ca (còn " + formatDuration(-minsSinceStart) + ")";
                tone = "WARN";
            } else {
                label = "Chờ nhận ca (còn " + formatDuration(-minsSinceStart) + ")";
                tone = "INFO";
            }
        } else if ("CONFIRMED".equals(status) || "WAIT_REPLACEMENT_CONFIRM".equals(status)
                || "CHECKIN_PENDING_OVERRIDE".equals(status)) {
            if (minsSinceStart > 0) {
                label = "Trễ " + formatDuration(minsSinceStart) + " chưa Check-in";
                tone = minsSinceStart >= 15 ? "DANGER" : "WARN";
            } else if (minsSinceStart >= -30) {
                label = "Sắp đến giờ Check-in (còn " + formatDuration(-minsSinceStart) + ")";
                tone = "WARN";
            } else {
                label = "Đúng tiến độ (còn " + formatDuration(-minsSinceStart) + ")";
                tone = "OK";
            }
        } else if ("IN_PROGRESS".equals(status)) {
            if (minsSinceEnd > 0) {
                label = "Quá giờ kết thúc " + formatDuration(minsSinceEnd);
                tone = "WARN";
            } else if (checkinLateMins != null && checkinLateMins > 10) {
                label = "Đang phục vụ (Vào trễ " + formatDuration(checkinLateMins) + ")";
                tone = "WARN";
            } else {
                label = "Đang phục vụ đúng giờ (còn " + formatDuration(Math.max(0, -minsSinceEnd)) + ")";
                tone = "OK";
            }
        } else {
            label = status;
            tone = "INFO";
        }

        row.put("serviceTimingLabel", label);
        row.put("serviceTimingTone", tone);
    }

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

    private String normalizeTab(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "UNASSIGNED", "ASSIGNED", "CG_CANCELLED", "ALL", "EXCLUSIONS" -> raw.trim();
            default -> "ALL";
        };
    }

    private String normalizeMode(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "INSTANT", "SCHEDULED", "ALL" -> raw.trim();
            default -> "ALL";
        };
    }

    private String normalizeSlaFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "LATE", "URGENT_SOON", "CG_INCIDENT", "ALL" -> raw.trim();
            default -> "ALL";
        };
    }

    private String trimMax(String raw, int maxLen) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String t = raw.trim();
        return t.length() > maxLen ? t.substring(0, maxLen) : t;
    }
}
