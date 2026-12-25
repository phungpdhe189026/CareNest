package com.carenest.management.service;

import com.carenest.management.dao.StaffDispatchDAO;
import com.google.gson.Gson;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service layer for Staff manual booking dispatch, service SLA timing calculation,
 * caregiver-incident cancelled order recovery, and BookingExcludedCaregivers management.
 */
public class StaffDispatchService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    private final StaffDispatchDAO dispatchDAO = new StaffDispatchDAO();
    private final Gson gson = new Gson();

    /**
     * Tải dữ liệu màn hình Điều phối ca làm việc của Staff (/staff/dispatch):
     * chuẩn hóa tab/chế độ đặt/tiến độ SLA/ngày/từ khóa, phân trang 20 bản ghi,
     * Việt hóa trạng thái đơn & thanh toán và gắn badge cảnh báo trễ giờ / sự cố.
     */
    public Map<String, Object> loadDashboard(
            String rawTab, String rawMode, String rawSlaFilter,
            String rawDate, String rawKeyword, String rawPage)
            throws SQLException {
        String tab = normalizeTab(rawTab);
        String mode = normalizeMode(rawMode);
        String slaFilter = normalizeSlaFilter(rawSlaFilter);
        LocalDate dateFilter = parseDateOrNull(rawDate);
        String keyword = rawKeyword != null ? rawKeyword.trim() : "";
        int page = Math.max(1, parseIntOrDefault(rawPage, 1));

        Map<String, Object> model = new HashMap<>();
        model.put("tab", tab);
        model.put("mode", mode);
        model.put("slaFilter", slaFilter);
        model.put("date", dateFilter != null ? dateFilter.toString() : "");
        model.put("q", keyword);
        model.put("kpis", dispatchDAO.getDispatchKpis());

        int totalRows;
        int totalPages;
        if ("EXCLUSIONS".equals(tab)) {
            totalRows = dispatchDAO.countExclusionLogs(dateFilter, keyword);
            totalPages = Math.max(1, (int) Math.ceil((double) totalRows / DEFAULT_PAGE_SIZE));
            if (page > totalPages) page = totalPages;
            List<Map<String, Object>> exclusions = dispatchDAO.getExclusionLogs(dateFilter, keyword, page, DEFAULT_PAGE_SIZE);
            for (Map<String, Object> row : exclusions) {
                row.put("bookingStatusLabel", toBookingStatusLabel((String) row.get("bookingStatus")));
            }
            model.put("bookings", Collections.emptyList());
            model.put("exclusions", exclusions);
        } else {
            totalRows = dispatchDAO.countDispatchBookings(tab, mode, slaFilter, dateFilter, keyword);
            totalPages = Math.max(1, (int) Math.ceil((double) totalRows / DEFAULT_PAGE_SIZE));
            if (page > totalPages) page = totalPages;
            List<Map<String, Object>> bookings = dispatchDAO.searchDispatchBookings(
                    tab, mode, slaFilter, dateFilter, keyword, page, DEFAULT_PAGE_SIZE);
            for (Map<String, Object> row : bookings) {
                row.put("bookingStatusLabel", toBookingStatusLabel((String) row.get("bookingStatus")));
                row.put("paymentStatusLabel", toPaymentStatusLabel((String) row.get("paymentStatus")));
                enrichServiceTimingBadge(row);
            }
            model.put("bookings", bookings);
            model.put("exclusions", Collections.emptyList());
        }

        int startItem = totalRows == 0 ? 0 : (page - 1) * DEFAULT_PAGE_SIZE + 1;
        int endItem = Math.min(totalRows, page * DEFAULT_PAGE_SIZE);
        model.put("page", page);
        model.put("pageSize", DEFAULT_PAGE_SIZE);
        model.put("totalRows", totalRows);
        model.put("totalPages", totalPages);
        model.put("startItem", startItem);
        model.put("endItem", endItem);
        return model;
    }

    /**
     * Trả về chuỗi JSON danh sách ứng viên điều dưỡng sẵn sàng (rảnh, không bị đình chỉ,
     * không đang trong ca, không trùng lịch) và lịch sử loại trừ cho modal Gán/Đổi điều dưỡng.
     */
    public String getCandidatesJson(int bookingId) throws SQLException {
        Map<String, Object> payload = dispatchDAO.getBookingCandidatesPayload(bookingId);
        return gson.toJson(payload);
    }

    /**
     * Gán mới hoặc đổi điều dưỡng cho đơn đặt lịch (kèm tùy chọn ghi nhận vi phạm cho điều dưỡng cũ).
     */
    public String assignOrReplaceCaregiver(int bookingId, int newCaregiverId, String rawReason,
                                           boolean recordViolation, String violationType, Integer handledByUserId)
            throws SQLException {
        if (bookingId <= 0 || newCaregiverId <= 0) {
            return "Thông tin đơn hoặc điều dưỡng không hợp lệ.";
        }
        String reason = trimMax(rawReason, 240);
        return dispatchDAO.assignOrReplaceCaregiver(
                bookingId, newCaregiverId, reason, recordViolation, violationType, handledByUserId);
    }

    /**
     * Thu hồi đơn đặt trước (SCHEDULED) về chợ đơn (WAIT_CAREGIVER_ACCEPT),
     * kèm tùy chọn loại trừ và ghi nhận vi phạm cho điều dưỡng hiện tại.
     */
    public String unassignBackToMarket(int bookingId, String rawReason, boolean excludeCurrent,
                                       boolean recordViolation, String violationType, Integer handledByUserId)
            throws SQLException {
        if (bookingId <= 0) {
            return "Mã đơn đặt lịch không hợp lệ.";
        }
        String reason = trimMax(rawReason, 240);
        return dispatchDAO.unassignBackToMarket(
                bookingId, reason, excludeCurrent, recordViolation, violationType, handledByUserId);
    }

    /**
     * Hủy đơn đặt ngay (INSTANT) khi điều dưỡng gặp sự cố không thể thực hiện.
     */
    public String cancelInstantOrder(int bookingId, String rawReason, boolean excludeCurrent)
            throws SQLException {
        if (bookingId <= 0) {
            return "Mã đơn đặt lịch không hợp lệ.";
        }
        String reason = trimMax(rawReason, 240);
        return dispatchDAO.cancelInstantOrderByStaff(bookingId, reason, excludeCurrent);
    }

    /**
     * Đóng cưỡng bức ca làm việc đã quá giờ kết thúc nhưng điều dưỡng quên Check-out (force_close).
     */
    public String forceCloseOverdueShift(int bookingId, String rawReason, boolean markPaidExternal)
            throws SQLException {
        if (bookingId <= 0) {
            return "Mã đơn đặt lịch không hợp lệ.";
        }
        String reason = trimMax(rawReason, 240);
        return dispatchDAO.forceCloseOverdueShift(bookingId, reason, markPaidExternal);
    }

    /**
     * Hủy đơn quá hạn mà điều dưỡng chưa Check-in (No-show), hoàn điểm/đẩy hàng đợi hoàn tiền
     * và tùy chọn ghi nhận vi phạm cho điều dưỡng.
     */
    public String cancelOverdueNoShowOrder(int bookingId, String rawReason, boolean excludeCurrent,
                                           boolean recordViolation, String violationType, Integer handledByUserId)
            throws SQLException {
        if (bookingId <= 0) {
            return "Mã đơn đặt lịch không hợp lệ.";
        }
        String reason = trimMax(rawReason, 240);
        return dispatchDAO.cancelOverdueNoShowOrder(
                bookingId, reason, excludeCurrent, recordViolation, violationType, handledByUserId);
    }

    /**
     * Gỡ bỏ bản ghi loại trừ (BookingExcludedCaregivers) để điều dưỡng có thể nhận lại đơn này.
     */
    public boolean removeExclusion(int bookingId, int caregiverId) throws SQLException {
        if (bookingId <= 0 || caregiverId <= 0) {
            return false;
        }
        return dispatchDAO.removeExclusion(bookingId, caregiverId);
    }

    /**
     * Tính toán nhãn & màu sắc badge tiến độ dịch vụ (trễ Check-in, sắp vào ca, quá giờ kết thúc,
     * đơn hủy do ĐD báo sự cố) để Staff dễ nhận biết ca khẩn cấp.
     */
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
            label = toBookingStatusLabel(status);
            tone = "INFO";
        }

        row.put("serviceTimingLabel", label);
        row.put("serviceTimingTone", tone);
    }

    /**
     * Chuyển đổi mã trạng thái đơn (booking_status) sang nhãn tiếng Việt hiển thị trên UI.
     */
    private String toBookingStatusLabel(String status) {
        if (status == null || status.isBlank()) {
            return "Không xác định";
        }
        return switch (status) {
            case "PENDING_PAYMENT" -> "Chờ thanh toán";
            case "SEARCHING_CAREGIVER" -> "Đang tìm điều dưỡng";
            case "WAIT_CAREGIVER_ACCEPT" -> "Chờ điều dưỡng nhận";
            case "CONFIRMED" -> "Đã xác nhận";
            case "WAIT_REPLACEMENT_CONFIRM" -> "Chờ xác nhận đổi người";
            case "CHECKIN_PENDING_OVERRIDE" -> "Chờ duyệt vào ca";
            case "IN_PROGRESS" -> "Đang thực hiện";
            case "WAIT_REPORT" -> "Chờ báo cáo sau ca";
            case "PENDING_FINAL_PAYMENT" -> "Chờ thanh toán cuối";
            case "READY_TO_CHECKOUT" -> "Sẵn sàng hoàn tất ca";
            case "COMPLETED" -> "Đã hoàn thành";
            case "CANCELLED" -> "Đã hủy";
            default -> status;
        };
    }

    /**
     * Chuyển đổi mã trạng thái thanh toán (payment_status) sang nhãn tiếng Việt hiển thị trên UI.
     */
    private String toPaymentStatusLabel(String paymentStatus) {
        if (paymentStatus == null || paymentStatus.isBlank()) {
            return "Chưa thanh toán";
        }
        return switch (paymentStatus) {
            case "PAID" -> "Đã thanh toán";
            case "UNPAID" -> "Chưa thanh toán";
            case "REFUND_REQUIRED" -> "Chờ hoàn tiền";
            case "REFUNDED_EXTERNAL" -> "Đã hoàn tiền";
            default -> paymentStatus;
        };
    }

    /**
     * Định dạng thời lượng (phút) sang chuỗi dễ đọc (VD: 15p, 2h 30p, 1 ngày 4h).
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
     * Chuẩn hóa tab lọc trên màn hình điều phối theo whitelist.
     */
    private String normalizeTab(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "UNASSIGNED", "ASSIGNED", "CG_CANCELLED", "ALL", "EXCLUSIONS" -> raw.trim();
            default -> "ALL";
        };
    }

    /**
     * Chuẩn hóa bộ lọc chế độ đặt lịch (INSTANT, SCHEDULED, ALL).
     */
    private String normalizeMode(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "INSTANT", "SCHEDULED", "ALL" -> raw.trim();
            default -> "ALL";
        };
    }

    /**
     * Chuẩn hóa bộ lọc tiến độ SLA (LATE, URGENT_SOON, CG_INCIDENT, ALL).
     */
    private String normalizeSlaFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "LATE", "URGENT_SOON", "CG_INCIDENT", "ALL" -> raw.trim();
            default -> "ALL";
        };
    }

    /**
     * Parse chuỗi ngày yyyy-MM-dd sang LocalDate; trả về null nếu rỗng hoặc sai định dạng.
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

    /**
     * Parse chuỗi sang int; trả về fallback nếu không hợp lệ.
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
     * Cắt khoảng trắng và giới hạn độ dài tối đa cho chuỗi lý do nhập từ người dùng.
     */
    private String trimMax(String raw, int maxLen) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String t = raw.trim();
        return t.length() > maxLen ? t.substring(0, maxLen) : t;
    }
}
