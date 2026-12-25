package com.carenest.management.dao;

import com.carenest.common.DbContext;
import com.carenest.common.util.ShiftTimeUtil;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO for Manager operational reports: filtered KPIs, period-over-period comparisons,
 * time-series & distribution charts, and paginated drill-down shift table.
 */
public class ManagerReportDAO {

    private static final String ABNORMAL_EXPR =
            "(psr.report_id IS NOT NULL AND (psr.has_abnormal_trend = 1 "
            + "OR COALESCE(psr.systolic_bp, 120) >= 140 "
            + "OR COALESCE(psr.heart_rate, 75) < 50 "
            + "OR COALESCE(psr.heart_rate, 75) > 110 "
            + "OR COALESCE(psr.temperature, 36.6) >= 37.8))";

    public static class FilterCriteria {
        public LocalDate fromDate;
        public LocalDate toDate;
        public String district;
        public String serviceType;
        public String shiftFilter;
        public Integer caregiverId;
        public String keyword;
        public String sortBy;
        public int page = 1;
        public int pageSize = 10;
    }

    /**
     * Lấy danh sách các nhóm dịch vụ (service_type) không trùng lặp để đổ vào dropdown lọc.
     */
    public List<String> getDistinctServiceTypes() throws SQLException {
        String sql = "SELECT DISTINCT service_type FROM Services ORDER BY service_type";
        List<String> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String val = rs.getString("service_type");
                if (val != null && !val.isBlank()) {
                    list.add(val);
                }
            }
        }
        return list;
    }

    /**
     * Lấy danh sách toàn bộ tài khoản điều dưỡng để đổ vào dropdown lọc theo Caregiver.
     */
    public List<Map<String, Object>> getActiveCaregiverOptions() throws SQLException {
        String sql = "SELECT u.user_id, u.full_name, u.phone "
                + "FROM Users u JOIN Caregivers c ON u.user_id = c.caregiver_id "
                + "WHERE u.role = 'CAREGIVER' ORDER BY u.full_name ASC";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> m = new HashMap<>();
                m.put("caregiverId", rs.getInt("user_id"));
                m.put("fullName", rs.getString("full_name"));
                m.put("phone", rs.getString("phone"));
                list.add(m);
            }
        }
        return list;
    }

    /**
     * Truy vấn tổng hợp các chỉ số KPI dịch vụ trong kỳ lọc: tổng ca, hoàn thành, đang chạy, hủy,
     * tỷ lệ đúng giờ, doanh thu dịch vụ (PAID & != CANCELLED), thù lao ĐD, hoa hồng ròng và điểm đánh giá.
     */
    public Map<String, Object> getPeriodKpis(FilterCriteria f) throws SQLException {
        Map<String, Object> kpi = new HashMap<>();
        kpi.put("totalBookings", 0);
        kpi.put("completedBookings", 0);
        kpi.put("activeBookings", 0);
        kpi.put("cancelledBookings", 0);
        kpi.put("checkedInCount", 0);
        kpi.put("onTimeCheckinCount", 0);
        kpi.put("grossRevenue", BigDecimal.ZERO);
        kpi.put("caregiverPayout", BigDecimal.ZERO);
        kpi.put("platformCommission", BigDecimal.ZERO);
        kpi.put("abnormalCount", 0);
        kpi.put("repeatAbnormalElderlyCount", 0);
        kpi.put("avgRating", new BigDecimal("5.00"));
        kpi.put("totalReviews", 0);
        kpi.put("lowRatingCount", 0);

        List<Object> params = new ArrayList<>();
        String where = buildWhereClause(f, params, false);

        String sql = "SELECT "
                + "COUNT(*) AS total_cnt, "
                + "COALESCE(SUM(CASE WHEN b.booking_status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS completed_cnt, "
                + "COALESCE(SUM(CASE WHEN b.booking_status IN ('CONFIRMED', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT', 'SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT') THEN 1 ELSE 0 END), 0) AS active_cnt, "
                + "COALESCE(SUM(CASE WHEN b.booking_status = 'CANCELLED' THEN 1 ELSE 0 END), 0) AS cancelled_cnt, "
                + "COALESCE(SUM(CASE WHEN b.checkin_time IS NOT NULL THEN 1 ELSE 0 END), 0) AS checked_in_cnt, "
                + "COALESCE(SUM(CASE WHEN b.checkin_time IS NOT NULL AND b.checkin_time <= DATE_ADD(b.start_time, INTERVAL 10 MINUTE) THEN 1 ELSE 0 END), 0) AS ontime_cnt, "
                + "COALESCE(SUM(CASE WHEN b.booking_status != 'CANCELLED' AND b.payment_status = 'PAID' THEN b.total_amount ELSE 0 END), 0) AS gross_rev, "
                + "COALESCE(SUM(CASE WHEN b.booking_status = 'COMPLETED' THEN b.caregiver_payout ELSE 0 END), 0) AS cg_payout, "
                + "COALESCE(SUM(CASE WHEN " + ABNORMAL_EXPR + " THEN 1 ELSE 0 END), 0) AS abnormal_cnt, "
                + "COALESCE(ROUND(AVG(rev.rating), 2), 5.00) AS avg_rating, "
                + "COUNT(rev.review_id) AS rev_cnt, "
                + "COALESCE(SUM(CASE WHEN rev.rating <= 3 THEN 1 ELSE 0 END), 0) AS low_rev_cnt "
                + baseFromJoins() + where;

        List<Object> repeatParams = new ArrayList<>();
        String repeatWhere = buildWhereClause(f, repeatParams, false);
        String repeatSql = "SELECT COUNT(*) AS repeat_elderly FROM ("
                + "SELECT b.recipient_id FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients cr ON b.recipient_id = cr.recipient_id "
                + "JOIN Users cust ON b.creator_user_id = cust.user_id "
                + "LEFT JOIN Users guard ON cr.guardian_user_id = guard.user_id "
                + "LEFT JOIN Users cg ON b.caregiver_id = cg.user_id "
                + "LEFT JOIN PostShiftReports psr ON b.booking_id = psr.booking_id "
                + "LEFT JOIN Reviews rev ON b.booking_id = rev.booking_id "
                + repeatWhere + " AND " + ABNORMAL_EXPR + " "
                + "GROUP BY b.recipient_id HAVING COUNT(*) >= 2"
                + ") AS sub";

        try (Connection conn = DbContext.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindParams(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        BigDecimal gross = rs.getBigDecimal("gross_rev");
                        BigDecimal payout = rs.getBigDecimal("cg_payout");
                        if (gross == null) gross = BigDecimal.ZERO;
                        if (payout == null) payout = BigDecimal.ZERO;
                        kpi.put("totalBookings", rs.getInt("total_cnt"));
                        kpi.put("completedBookings", rs.getInt("completed_cnt"));
                        kpi.put("activeBookings", rs.getInt("active_cnt"));
                        kpi.put("cancelledBookings", rs.getInt("cancelled_cnt"));
                        kpi.put("checkedInCount", rs.getInt("checked_in_cnt"));
                        kpi.put("onTimeCheckinCount", rs.getInt("ontime_cnt"));
                        kpi.put("grossRevenue", gross);
                        kpi.put("caregiverPayout", payout);
                        kpi.put("platformCommission", gross.subtract(payout).max(BigDecimal.ZERO));
                        kpi.put("abnormalCount", rs.getInt("abnormal_cnt"));
                        kpi.put("avgRating", rs.getBigDecimal("avg_rating"));
                        kpi.put("totalReviews", rs.getInt("rev_cnt"));
                        kpi.put("lowRatingCount", rs.getInt("low_rev_cnt"));
                    }
                }
            }
            try (PreparedStatement psRep = conn.prepareStatement(repeatSql)) {
                bindParams(psRep, repeatParams);
                try (ResultSet rs = psRep.executeQuery()) {
                    if (rs.next()) {
                        kpi.put("repeatAbnormalElderlyCount", rs.getInt("repeat_elderly"));
                    }
                }
            }
        }
        return kpi;
    }

    /**
     * Truy vấn dữ liệu chuỗi thời gian cho biểu đồ xu hướng (tự động gom nhóm theo ngày nếu <=31 ngày,
     * theo tuần nếu <=90 ngày, hoặc theo tháng nếu >90 ngày).
     */
    public List<Map<String, Object>> getTimeSeriesData(FilterCriteria f) throws SQLException {
        long days = ChronoUnit.DAYS.between(f.fromDate, f.toDate) + 1;
        String bucketLabelExpr;
        String bucketSortExpr;
        if (days <= 31) {
            bucketLabelExpr = "DATE_FORMAT(b.start_time, '%d/%m')";
            bucketSortExpr = "DATE(b.start_time)";
        } else if (days <= 90) {
            bucketLabelExpr = "CONCAT('Tuần ', LPAD(WEEK(b.start_time, 1), 2, '0'), '/', YEAR(b.start_time))";
            bucketSortExpr = "YEARWEEK(b.start_time, 1)";
        } else {
            bucketLabelExpr = "DATE_FORMAT(b.start_time, '%m/%Y')";
            bucketSortExpr = "DATE_FORMAT(b.start_time, '%Y-%m')";
        }

        List<Object> params = new ArrayList<>();
        String where = buildWhereClause(f, params, true);

        String sql = "SELECT " + bucketLabelExpr + " AS bucket_label, "
                + bucketSortExpr + " AS bucket_sort, "
                + "COALESCE(SUM(CASE WHEN b.booking_status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS completed_cnt, "
                + "COALESCE(SUM(CASE WHEN b.booking_status = 'CANCELLED' THEN 1 ELSE 0 END), 0) AS cancelled_cnt, "
                + "COALESCE(SUM(CASE WHEN b.booking_status != 'CANCELLED' AND b.payment_status = 'PAID' THEN b.total_amount ELSE 0 END), 0) AS revenue "
                + baseFromJoins() + where
                + " GROUP BY bucket_sort, bucket_label ORDER BY bucket_sort ASC";

        List<Map<String, Object>> series = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> pt = new LinkedHashMap<>();
                    pt.put("label", rs.getString("bucket_label"));
                    pt.put("completed", rs.getInt("completed_cnt"));
                    pt.put("cancelled", rs.getInt("cancelled_cnt"));
                    pt.put("revenue", rs.getBigDecimal("revenue"));
                    series.add(pt);
                }
            }
        }
        return series;
    }

    /**
     * Truy vấn cơ cấu số lượng ca và doanh thu theo từng nhóm dịch vụ (service_type) cho biểu đồ Doughnut.
     */
    public List<Map<String, Object>> getServiceDistribution(FilterCriteria f) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildWhereClause(f, params, true);

        String sql = "SELECT s.service_type, COUNT(b.booking_id) AS total_cnt, "
                + "COALESCE(SUM(CASE WHEN b.booking_status != 'CANCELLED' AND b.payment_status = 'PAID' THEN b.total_amount ELSE 0 END), 0) AS revenue "
                + baseFromJoins() + where
                + " GROUP BY s.service_type ORDER BY total_cnt DESC";

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("serviceType", rs.getString("service_type"));
                    row.put("count", rs.getInt("total_cnt"));
                    row.put("revenue", rs.getBigDecimal("revenue"));
                    list.add(row);
                }
            }
        }
        return list;
    }

    /**
     * Đếm tổng số ca chăm sóc khớp bộ lọc để phục vụ tính tổng số trang (phân trang phía server).
     */
    public int countDetailedBookings(FilterCriteria f) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildWhereClause(f, params, true);
        String sql = "SELECT COUNT(*) " + baseFromJoins() + where;
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Truy vấn bảng chi tiết đối soát từng ca chăm sóc (có thể bật/tắt LIMIT OFFSET khi xuất CSV).
     */
    public List<Map<String, Object>> getDetailedBookings(FilterCriteria f, boolean paginated) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildWhereClause(f, params, true);
        String orderBy = resolveOrderBy(f.sortBy);

        StringBuilder sql = new StringBuilder(
                "SELECT b.booking_id, b.booking_code, b.booking_mode, b.booking_status, "
                + "b.payment_method, b.payment_status, b.start_time, b.end_time, "
                + "b.checkin_method, b.checkin_time, b.checkout_time, b.pickup_address, "
                + "b.total_amount, b.caregiver_payout, b.cancel_reason, "
                + "TIMESTAMPDIFF(MINUTE, b.start_time, b.checkin_time) AS late_minutes, "
                + "s.service_name, s.service_type, "
                + "cr.recipient_id, cr.full_name AS recipient_name, "
                + "TIMESTAMPDIFF(YEAR, cr.dob, CURDATE()) AS recipient_age, "
                + "cr.chronic_conditions, "
                + "COALESCE(guard.full_name, cust.full_name) AS guardian_name, "
                + "COALESCE(guard.phone, cust.phone) AS guardian_phone, "
                + "b.caregiver_id, COALESCE(cg.full_name, 'Chưa phân công') AS caregiver_name, "
                + "cg.phone AS caregiver_phone, cgp.rating_avg AS caregiver_rating, "
                + "psr.report_id, psr.systolic_bp, psr.diastolic_bp, psr.heart_rate, "
                + "psr.temperature, psr.minor_incidents, psr.health_summary, psr.has_abnormal_trend, "
                + "CASE WHEN " + ABNORMAL_EXPR + " THEN 1 ELSE 0 END AS is_abnormal, "
                + "rev.review_id, rev.rating AS review_rating, rev.comment AS review_comment, rev.staff_reply "
                + baseFromJoins() + where + " " + orderBy);

        if (paginated) {
            sql.append(" LIMIT ? OFFSET ?");
            params.add(f.pageSize);
            params.add((f.page - 1) * f.pageSize);
        }

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal total = rs.getBigDecimal("total_amount");
                    BigDecimal payout = rs.getBigDecimal("caregiver_payout");
                    if (total == null) total = BigDecimal.ZERO;
                    if (payout == null) payout = BigDecimal.ZERO;

                    Map<String, Object> row = new HashMap<>();
                    row.put("bookingId", rs.getInt("booking_id"));
                    row.put("bookingCode", rs.getString("booking_code"));
                    row.put("bookingMode", rs.getString("booking_mode"));
                    row.put("bookingStatus", rs.getString("booking_status"));
                    row.put("paymentMethod", rs.getString("payment_method"));
                    row.put("paymentStatus", rs.getString("payment_status"));
                    Timestamp startTs = rs.getTimestamp("start_time");
                    Timestamp endTs = rs.getTimestamp("end_time");
                    Timestamp checkinTs = rs.getTimestamp("checkin_time");
                    Timestamp checkoutTs = rs.getTimestamp("checkout_time");
                    String checkinMethod = rs.getString("checkin_method");
                    row.put("startTime", startTs);
                    row.put("endTime", endTs);
                    row.put("checkinMethod", checkinMethod);
                    row.put("checkinMethodDisplay", ShiftTimeUtil.formatCheckinMethod(checkinMethod));
                    row.put("checkinTime", checkinTs);
                    row.put("checkoutTime", checkoutTs);
                    row.put("earlyCheckedInMinutes", ShiftTimeUtil.computeEarlyMinutes(
                            startTs, checkinTs, ShiftTimeUtil.DEFAULT_EARLY_LEAD_MINUTES));
                    row.put("actualDurationDisplay", ShiftTimeUtil.formatDuration(checkinTs, checkoutTs));
                    row.put("pickupAddress", rs.getString("pickup_address"));
                    row.put("totalAmount", total);
                    row.put("caregiverPayout", payout);
                    row.put("commission", total.subtract(payout).max(BigDecimal.ZERO));
                    row.put("cancelReason", rs.getString("cancel_reason"));
                    int lateMin = rs.getInt("late_minutes");
                    row.put("lateMinutes", rs.wasNull() ? null : lateMin);
                    row.put("serviceName", rs.getString("service_name"));
                    row.put("serviceType", rs.getString("service_type"));
                    row.put("recipientId", rs.getInt("recipient_id"));
                    row.put("recipientName", rs.getString("recipient_name"));
                    int age = rs.getInt("recipient_age");
                    row.put("recipientAge", rs.wasNull() ? null : age);
                    row.put("chronicConditions", rs.getString("chronic_conditions"));
                    row.put("guardianName", rs.getString("guardian_name"));
                    row.put("guardianPhone", rs.getString("guardian_phone"));
                    int cgId = rs.getInt("caregiver_id");
                    row.put("caregiverId", rs.wasNull() ? null : cgId);
                    row.put("caregiverName", rs.getString("caregiver_name"));
                    row.put("caregiverPhone", rs.getString("caregiver_phone"));
                    row.put("caregiverRating", rs.getBigDecimal("caregiver_rating"));

                    int repId = rs.getInt("report_id");
                    row.put("hasReport", !rs.wasNull());
                    row.put("systolicBp", rs.getObject("systolic_bp"));
                    row.put("diastolicBp", rs.getObject("diastolic_bp"));
                    row.put("heartRate", rs.getObject("heart_rate"));
                    row.put("temperature", rs.getBigDecimal("temperature"));
                    row.put("minorIncidents", rs.getString("minor_incidents"));
                    row.put("healthSummary", rs.getString("health_summary"));
                    row.put("abnormal", rs.getInt("is_abnormal") == 1);

                    int revRating = rs.getInt("review_rating");
                    row.put("reviewRating", rs.wasNull() ? null : revRating);
                    row.put("reviewComment", rs.getString("review_comment"));
                    row.put("staffReply", rs.getString("staff_reply"));
                    list.add(row);
                }
            }
        }
        return list;
    }

    /**
     * Trả về mệnh đề FROM + JOIN dùng chung giữa Bookings, Services, CareRecipients, Users, Caregivers, PostShiftReports và Reviews.
     */
    private String baseFromJoins() {
        return "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients cr ON b.recipient_id = cr.recipient_id "
                + "JOIN Users cust ON b.creator_user_id = cust.user_id "
                + "LEFT JOIN Users guard ON cr.guardian_user_id = guard.user_id "
                + "LEFT JOIN Users cg ON b.caregiver_id = cg.user_id "
                + "LEFT JOIN Caregivers cgp ON b.caregiver_id = cgp.caregiver_id "
                + "LEFT JOIN PostShiftReports psr ON b.booking_id = psr.booking_id "
                + "LEFT JOIN Reviews rev ON b.booking_id = rev.booking_id ";
    }

    /**
     * Xây dựng mệnh đề WHERE động theo bộ lọc ngày, quận, loại dịch vụ, điều dưỡng, trạng thái ca và từ khóa tìm kiếm.
     */
    private String buildWhereClause(FilterCriteria f, List<Object> params, boolean includeShiftAndKeyword) {
        StringBuilder sb = new StringBuilder("WHERE DATE(b.start_time) BETWEEN ? AND ? ");
        params.add(Date.valueOf(f.fromDate));
        params.add(Date.valueOf(f.toDate));

        if (f.district != null && !f.district.isBlank() && !"ALL".equals(f.district)) {
            sb.append("AND b.pickup_address LIKE ? ");
            params.add("%" + f.district.trim() + "%");
        }
        if (f.serviceType != null && !f.serviceType.isBlank() && !"ALL".equals(f.serviceType)) {
            sb.append("AND s.service_type = ? ");
            params.add(f.serviceType.trim());
        }
        if (f.caregiverId != null && f.caregiverId > 0) {
            sb.append("AND b.caregiver_id = ? ");
            params.add(f.caregiverId);
        }

        if (includeShiftAndKeyword) {
            if (f.shiftFilter != null) {
                switch (f.shiftFilter) {
                    case "COMPLETED" -> sb.append("AND b.booking_status = 'COMPLETED' ");
                    case "IN_PROGRESS" -> sb.append("AND b.booking_status IN ('CONFIRMED', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT') ");
                    case "CANCELLED" -> sb.append("AND b.booking_status = 'CANCELLED' ");
                    case "ABNORMAL_HEALTH" -> sb.append("AND ").append(ABNORMAL_EXPR).append(' ');
                    case "LOW_RATING" -> sb.append("AND rev.rating <= 3 ");
                    default -> { }
                }
            }
            if (f.keyword != null && !f.keyword.isBlank()) {
                String like = "%" + f.keyword.trim() + "%";
                sb.append("AND (b.booking_code LIKE ? OR cr.full_name LIKE ? "
                        + "OR COALESCE(guard.full_name, cust.full_name) LIKE ? "
                        + "OR COALESCE(guard.phone, cust.phone) LIKE ? "
                        + "OR COALESCE(cg.full_name, '') LIKE ?) ");
                for (int i = 0; i < 5; i++) {
                    params.add(like);
                }
            }
        }
        return sb.toString();
    }

    /**
     * Ánh xạ tiêu chí sắp xếp sang mệnh đề ORDER BY cố định (chống SQL injection).
     */
    private String resolveOrderBy(String sortBy) {
        if (sortBy == null) {
            return "ORDER BY b.start_time DESC";
        }
        return switch (sortBy) {
            case "start_asc" -> "ORDER BY b.start_time ASC";
            case "amount_desc" -> "ORDER BY b.total_amount DESC, b.start_time DESC";
            case "amount_asc" -> "ORDER BY b.total_amount ASC, b.start_time DESC";
            case "rating_asc" -> "ORDER BY CASE WHEN rev.rating IS NULL THEN 1 ELSE 0 END, rev.rating ASC, b.start_time DESC";
            case "rating_desc" -> "ORDER BY CASE WHEN rev.rating IS NULL THEN 1 ELSE 0 END, rev.rating DESC, b.start_time DESC";
            default -> "ORDER BY b.start_time DESC";
        };
    }

    /**
     * Tính KPI doanh thu bán thiết bị (tổng doanh thu, số đơn đã trả/giao, tổng số lượng máy) từ bảng DeviceOrders.
     */
    public Map<String, Object> getDevicePeriodKpis(LocalDate fromDate, LocalDate toDate, String district)
            throws SQLException {
        Map<String, Object> map = new HashMap<>();
        map.put("deviceRevenue", BigDecimal.ZERO);
        map.put("paidDeviceOrders", 0);
        map.put("soldDeviceQty", 0);
        map.put("totalDeviceOrders", 0);

        StringBuilder sql = new StringBuilder(
                "SELECT "
                + "COUNT(*) AS total_orders, "
                + "COALESCE(SUM(CASE WHEN order_status != 'CANCELLED' AND (payment_status = 'PAID' OR order_status = 'DELIVERED') THEN 1 ELSE 0 END), 0) AS paid_orders, "
                + "COALESCE(SUM(CASE WHEN order_status != 'CANCELLED' AND (payment_status = 'PAID' OR order_status = 'DELIVERED') THEN quantity ELSE 0 END), 0) AS sold_qty, "
                + "COALESCE(SUM(CASE WHEN order_status != 'CANCELLED' AND (payment_status = 'PAID' OR order_status = 'DELIVERED') THEN total_amount ELSE 0 END), 0) AS device_rev "
                + "FROM DeviceOrders "
                + "WHERE DATE(created_at) BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<>();
        params.add(Date.valueOf(fromDate));
        params.add(Date.valueOf(toDate));
        if (district != null && !district.isBlank() && !"ALL".equals(district)) {
            sql.append("AND delivery_address LIKE ? ");
            params.add("%" + district + "%");
        }

        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal rev = rs.getBigDecimal("device_rev");
                    map.put("deviceRevenue", rev != null ? rev : BigDecimal.ZERO);
                    map.put("paidDeviceOrders", rs.getInt("paid_orders"));
                    map.put("soldDeviceQty", rs.getInt("sold_qty"));
                    map.put("totalDeviceOrders", rs.getInt("total_orders"));
                }
            }
        }
        return map;
    }

    /**
     * Lấy danh sách các đơn thiết bị đã thanh toán/giao hàng trong kỳ lọc cho bảng đối soát doanh thu thiết bị.
     */
    public List<Map<String, Object>> getSoldDeviceOrders(LocalDate fromDate, LocalDate toDate, String district, int limit)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT device_order_id, order_code, device_name, model, quantity, total_amount, "
                + "receiver_name, receiver_phone, delivery_address, order_status, payment_method, payment_status, "
                + "created_at, delivered_at "
                + "FROM DeviceOrders "
                + "WHERE DATE(created_at) BETWEEN ? AND ? "
                + "  AND order_status != 'CANCELLED' "
                + "  AND (payment_status = 'PAID' OR order_status = 'DELIVERED') ");
        List<Object> params = new ArrayList<>();
        params.add(Date.valueOf(fromDate));
        params.add(Date.valueOf(toDate));
        if (district != null && !district.isBlank() && !"ALL".equals(district)) {
            sql.append("AND delivery_address LIKE ? ");
            params.add("%" + district + "%");
        }
        sql.append("ORDER BY created_at DESC LIMIT ?");
        params.add(Math.max(1, limit));

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("deviceOrderId", rs.getInt("device_order_id"));
                    row.put("orderCode", rs.getString("order_code"));
                    row.put("deviceName", rs.getString("device_name"));
                    row.put("model", rs.getString("model"));
                    row.put("quantity", rs.getInt("quantity"));
                    BigDecimal amt = rs.getBigDecimal("total_amount");
                    row.put("totalAmount", amt != null ? amt : BigDecimal.ZERO);
                    row.put("receiverName", rs.getString("receiver_name"));
                    row.put("receiverPhone", rs.getString("receiver_phone"));
                    row.put("deliveryAddress", rs.getString("delivery_address"));
                    row.put("orderStatus", rs.getString("order_status"));
                    row.put("paymentMethod", rs.getString("payment_method"));
                    row.put("paymentStatus", rs.getString("payment_status"));
                    row.put("createdAt", rs.getTimestamp("created_at"));
                    row.put("deliveredAt", rs.getTimestamp("delivered_at"));
                    list.add(row);
                }
            }
        }
        return list;
    }

    /**
     * Gắn lần lượt danh sách tham số (Date, Integer, String) vào PreparedStatement.
     */
    private void bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object val = params.get(i);
            if (val instanceof Date d) {
                ps.setDate(i + 1, d);
            } else if (val instanceof Integer iv) {
                ps.setInt(i + 1, iv);
            } else {
                ps.setString(i + 1, String.valueOf(val));
            }
        }
    }
}
