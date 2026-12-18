package com.carenest.management.service;

import com.carenest.management.dao.ManagerReportDAO;
import com.carenest.management.dao.ManagerReportDAO.FilterCriteria;
import com.google.gson.Gson;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service layer for Manager operational reports: filter normalization, Period-over-Period (PoP) KPI deltas,
 * Chart.js dataset preparation, server-side pagination, and CSV settlement export.
 */
public class ManagerReportService {

    private static final List<String> HANOI_DISTRICTS = List.of(
            "Hoàn Kiếm", "Ba Đình", "Đống Đa", "Hai Bà Trưng", "Cầu Giấy",
            "Thanh Xuân", "Tây Hồ", "Long Biên", "Hoàng Mai", "Hà Đông",
            "Nam Từ Liêm", "Bắc Từ Liêm"
    );

    private final ManagerReportDAO reportDAO = new ManagerReportDAO();
    private final Gson gson = new Gson();

    public Map<String, Object> loadReportDashboard(Map<String, String> rawParams) throws SQLException {
        FilterCriteria f = buildCriteria(rawParams);
        String preset = resolvePresetLabel(rawParams.get("preset"), f.fromDate, f.toDate);

        // Current & Previous Period KPIs (Services + Device Sales)
        Map<String, Object> summary = reportDAO.getPeriodKpis(f);
        enrichDerivedRates(summary);
        Map<String, Object> curDeviceKpis = reportDAO.getDevicePeriodKpis(f.fromDate, f.toDate, f.district);
        summary.putAll(curDeviceKpis);
        BigDecimal curServiceRev = (BigDecimal) summary.getOrDefault("grossRevenue", BigDecimal.ZERO);
        BigDecimal curDeviceRev = (BigDecimal) curDeviceKpis.getOrDefault("deviceRevenue", BigDecimal.ZERO);
        summary.put("totalCombinedRevenue", curServiceRev.add(curDeviceRev));

        long spanDays = Math.max(1, ChronoUnit.DAYS.between(f.fromDate, f.toDate) + 1);
        FilterCriteria prevFilter = new FilterCriteria();
        prevFilter.fromDate = f.fromDate.minusDays(spanDays);
        prevFilter.toDate = f.fromDate.minusDays(1);
        prevFilter.district = f.district;
        prevFilter.serviceType = f.serviceType;
        prevFilter.caregiverId = f.caregiverId;

        Map<String, Object> prevSummary = reportDAO.getPeriodKpis(prevFilter);
        enrichDerivedRates(prevSummary);
        Map<String, Object> prevDeviceKpis = reportDAO.getDevicePeriodKpis(prevFilter.fromDate, prevFilter.toDate, prevFilter.district);
        prevSummary.putAll(prevDeviceKpis);
        BigDecimal prevServiceRev = (BigDecimal) prevSummary.getOrDefault("grossRevenue", BigDecimal.ZERO);
        BigDecimal prevDeviceRev = (BigDecimal) prevDeviceKpis.getOrDefault("deviceRevenue", BigDecimal.ZERO);
        prevSummary.put("totalCombinedRevenue", prevServiceRev.add(prevDeviceRev));

        computePopDeltas(summary, prevSummary);

        List<Map<String, Object>> deviceOrders = reportDAO.getSoldDeviceOrders(f.fromDate, f.toDate, f.district, 50);

        // Charts
        List<Map<String, Object>> timeSeries = reportDAO.getTimeSeriesData(f);
        List<String> trendLabels = new ArrayList<>();
        List<Integer> trendCompleted = new ArrayList<>();
        List<Integer> trendCancelled = new ArrayList<>();
        List<BigDecimal> trendRevenue = new ArrayList<>();
        for (Map<String, Object> pt : timeSeries) {
            trendLabels.add((String) pt.get("label"));
            trendCompleted.add((Integer) pt.get("completed"));
            trendCancelled.add((Integer) pt.get("cancelled"));
            trendRevenue.add((BigDecimal) pt.get("revenue"));
        }

        List<String> statusLabels = List.of("Hoàn thành", "Đang xử lý", "Đã hủy", "Đánh giá thấp (≤3★)");
        List<Integer> statusValues = List.of(
                (Integer) summary.get("completedBookings"),
                (Integer) summary.get("activeBookings"),
                (Integer) summary.get("cancelledBookings"),
                (Integer) summary.get("lowRatingCount")
        );

        List<Map<String, Object>> serviceDist = reportDAO.getServiceDistribution(f);
        List<String> serviceLabels = new ArrayList<>();
        List<Integer> serviceCounts = new ArrayList<>();
        for (Map<String, Object> sv : serviceDist) {
            serviceLabels.add((String) sv.get("serviceType"));
            serviceCounts.add((Integer) sv.get("count"));
        }

        // Paginated table
        int totalRows = reportDAO.countDetailedBookings(f);
        int totalPages = Math.max(1, (int) Math.ceil((double) totalRows / f.pageSize));
        if (f.page > totalPages) {
            f.page = totalPages;
        }
        List<Map<String, Object>> rows = reportDAO.getDetailedBookings(f, true);
        int startItem = totalRows == 0 ? 0 : (f.page - 1) * f.pageSize + 1;
        int endItem = Math.min(totalRows, f.page * f.pageSize);

        Map<String, Object> model = new HashMap<>();
        model.put("preset", preset);
        model.put("fromDate", f.fromDate.toString());
        model.put("toDate", f.toDate.toString());
        model.put("district", f.district);
        model.put("serviceType", f.serviceType);
        model.put("shiftFilter", f.shiftFilter);
        model.put("caregiverId", f.caregiverId != null ? String.valueOf(f.caregiverId) : "");
        model.put("q", f.keyword);
        model.put("sortBy", f.sortBy);
        model.put("page", f.page);
        model.put("pageSize", f.pageSize);
        model.put("totalRows", totalRows);
        model.put("totalPages", totalPages);
        model.put("startItem", startItem);
        model.put("endItem", endItem);

        model.put("districts", HANOI_DISTRICTS);
        model.put("serviceTypes", reportDAO.getDistinctServiceTypes());
        model.put("caregiverOptions", reportDAO.getActiveCaregiverOptions());
        model.put("summary", summary);
        model.put("rows", rows);
        model.put("deviceOrders", deviceOrders);

        model.put("trendLabelsJson", gson.toJson(trendLabels));
        model.put("trendCompletedJson", gson.toJson(trendCompleted));
        model.put("trendCancelledJson", gson.toJson(trendCancelled));
        model.put("trendRevenueJson", gson.toJson(trendRevenue));
        model.put("statusLabelsJson", gson.toJson(statusLabels));
        model.put("statusValuesJson", gson.toJson(statusValues));
        model.put("serviceLabelsJson", gson.toJson(serviceLabels));
        model.put("serviceCountsJson", gson.toJson(serviceCounts));
        return model;
    }

    public String buildSettlementCsv(Map<String, String> rawParams) throws SQLException {
        FilterCriteria f = buildCriteria(rawParams);
        List<Map<String, Object>> rows = reportDAO.getDetailedBookings(f, false);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");

        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // UTF-8 BOM for Excel
        sb.append("MaCa,CheDo,ThoiGianBatDau,ThoiGianKetThucDuKien,CheckinThucTe,CheckoutThucTe,NguoiCaoTuoi,NguoiGiamHo,SDTLienHe,Caregiver,GoiDichVu,TrangThaiCa,TongTien,ThuLaoCaregiver,HoaHong,TTThanhToan,DanhGiaSao\n");
        for (Map<String, Object> r : rows) {
            Timestamp startTs = (Timestamp) r.get("startTime");
            Timestamp endTs = (Timestamp) r.get("endTime");
            Timestamp checkinTs = (Timestamp) r.get("checkinTime");
            Timestamp checkoutTs = (Timestamp) r.get("checkoutTime");
            Object rating = r.get("reviewRating");

            sb.append(csvCell(r.get("bookingCode"))).append(',')
              .append(csvCell(r.get("bookingMode"))).append(',')
              .append(csvCell(startTs != null ? sdf.format(startTs) : "")).append(',')
              .append(csvCell(endTs != null ? sdf.format(endTs) : "")).append(',')
              .append(csvCell(checkinTs != null ? sdf.format(checkinTs) : "")).append(',')
              .append(csvCell(checkoutTs != null ? sdf.format(checkoutTs) : "")).append(',')
              .append(csvCell(r.get("recipientName"))).append(',')
              .append(csvCell(r.get("guardianName"))).append(',')
              .append(csvCell(r.get("guardianPhone"))).append(',')
              .append(csvCell(r.get("caregiverName"))).append(',')
              .append(csvCell(r.get("serviceName"))).append(',')
              .append(csvCell(r.get("bookingStatus"))).append(',')
              .append(csvCell(r.get("totalAmount"))).append(',')
              .append(csvCell(r.get("caregiverPayout"))).append(',')
              .append(csvCell(r.get("commission"))).append(',')
              .append(csvCell(r.get("paymentStatus"))).append(',')
              .append(csvCell(rating != null ? rating : "")).append('\n');
        }
        return sb.toString();
    }

    private FilterCriteria buildCriteria(Map<String, String> p) {
        FilterCriteria f = new FilterCriteria();
        LocalDate today = LocalDate.now();
        String preset = normalizePreset(p.get("preset"));
        String rawFrom = p.get("fromDate");
        String rawTo = p.get("toDate");

        if ("TODAY".equals(preset)) {
            f.fromDate = today;
            f.toDate = today;
        } else if ("LAST_7_DAYS".equals(preset)) {
            f.fromDate = today.minusDays(6);
            f.toDate = today;
        } else if ("THIS_MONTH".equals(preset) && (rawFrom == null || rawFrom.isBlank())) {
            f.fromDate = today.withDayOfMonth(1);
            f.toDate = today;
        } else {
            f.fromDate = parseDateOrDefault(rawFrom, today.withDayOfMonth(1));
            f.toDate = parseDateOrDefault(rawTo, today);
        }

        if (f.fromDate.isAfter(f.toDate)) {
            LocalDate tmp = f.fromDate;
            f.fromDate = f.toDate;
            f.toDate = tmp;
        }
        if (ChronoUnit.DAYS.between(f.fromDate, f.toDate) > 365) {
            f.fromDate = f.toDate.minusDays(365);
        }

        f.district = trimLimitOrDefault(p.get("district"), "ALL", 100);
        f.serviceType = trimLimitOrDefault(p.get("serviceType"), "ALL", 100);
        f.shiftFilter = normalizeShiftFilter(p.get("shiftFilter"));
        f.caregiverId = parseOptionalPositiveInt(p.get("caregiverId"));
        f.keyword = trimLimitOrDefault(p.get("q"), "", 100);
        f.sortBy = normalizeSort(p.get("sortBy"));
        f.pageSize = normalizePageSize(p.get("pageSize"));
        f.page = Math.min(100_000, Math.max(1, parseIntOrDefault(p.get("page"), 1)));
        return f;
    }

    private String normalizePreset(String raw) {
        if (raw == null) return "CUSTOM";
        return switch (raw.trim()) {
            case "TODAY", "LAST_7_DAYS", "THIS_MONTH", "CUSTOM" -> raw.trim();
            default -> "CUSTOM";
        };
    }

    private String resolvePresetLabel(String rawPreset, LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now();
        if (from.equals(today) && to.equals(today)) {
            return "TODAY";
        }
        if (from.equals(today.minusDays(6)) && to.equals(today)) {
            return "LAST_7_DAYS";
        }
        if (from.equals(today.withDayOfMonth(1)) && to.equals(today)) {
            return "THIS_MONTH";
        }
        return normalizePreset(rawPreset);
    }

    private void enrichDerivedRates(Map<String, Object> kpi) {
        int total = (Integer) kpi.getOrDefault("totalBookings", 0);
        int completed = (Integer) kpi.getOrDefault("completedBookings", 0);
        int checkedIn = (Integer) kpi.getOrDefault("checkedInCount", 0);
        int onTime = (Integer) kpi.getOrDefault("onTimeCheckinCount", 0);
        int lowRev = (Integer) kpi.getOrDefault("lowRatingCount", 0);

        double completionRate = total > 0 ? round1((completed * 100.0) / total) : 0.0;
        double onTimeRate = checkedIn > 0 ? round1((onTime * 100.0) / checkedIn) : 100.0;
        double lowRatingRate = completed > 0 ? round1((lowRev * 100.0) / completed) : 0.0;

        kpi.put("completionRate", completionRate);
        kpi.put("onTimeRate", onTimeRate);
        kpi.put("lowRatingRate", lowRatingRate);
    }

    private void computePopDeltas(Map<String, Object> cur, Map<String, Object> prev) {
        cur.put("popTotalPct", pctChange(
                ((Number) cur.get("totalBookings")).doubleValue(),
                ((Number) prev.get("totalBookings")).doubleValue()));
        cur.put("popCompletionDiff", round1(
                ((Number) cur.get("completionRate")).doubleValue()
                - ((Number) prev.get("completionRate")).doubleValue()));
        cur.put("popRevenuePct", pctChange(
                ((BigDecimal) cur.get("grossRevenue")).doubleValue(),
                ((BigDecimal) prev.get("grossRevenue")).doubleValue()));
        cur.put("popDeviceRevenuePct", pctChange(
                ((BigDecimal) cur.get("deviceRevenue")).doubleValue(),
                ((BigDecimal) prev.get("deviceRevenue")).doubleValue()));
        cur.put("popCombinedRevenuePct", pctChange(
                ((BigDecimal) cur.get("totalCombinedRevenue")).doubleValue(),
                ((BigDecimal) prev.get("totalCombinedRevenue")).doubleValue()));
        cur.put("popRatingDiff", round1(
                ((BigDecimal) cur.get("avgRating")).doubleValue()
                - ((BigDecimal) prev.get("avgRating")).doubleValue()));
    }

    private double pctChange(double current, double previous) {
        if (previous <= 0.0) {
            return current > 0.0 ? 100.0 : 0.0;
        }
        return round1(((current - previous) * 100.0) / previous);
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private String normalizeShiftFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ALL";
        }
        return switch (raw.trim()) {
            case "COMPLETED", "IN_PROGRESS", "CANCELLED", "LOW_RATING", "ALL" -> raw.trim();
            default -> "ALL";
        };
    }

    private String normalizeSort(String raw) {
        if (raw == null || raw.isBlank()) {
            return "start_desc";
        }
        return switch (raw.trim()) {
            case "start_desc", "start_asc", "amount_desc", "amount_asc", "rating_asc", "rating_desc" -> raw.trim();
            default -> "start_desc";
        };
    }

    private int normalizePageSize(String raw) {
        int val = parseIntOrDefault(raw, 10);
        return (val == 25 || val == 50) ? val : 10;
    }

    private LocalDate parseDateOrDefault(String raw, LocalDate fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }

    private Integer parseOptionalPositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int v = Integer.parseInt(raw.trim());
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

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

    private String trimLimitOrDefault(String raw, String fallback, int maxLength) {
        if (raw == null || raw.isBlank()) return fallback;
        String value = raw.trim();
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private String csvCell(Object val) {
        String s = val != null ? String.valueOf(val) : "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
