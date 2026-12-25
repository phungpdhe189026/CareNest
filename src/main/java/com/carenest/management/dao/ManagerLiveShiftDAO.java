package com.carenest.management.dao;

import com.carenest.common.DbContext;
import com.carenest.common.util.ShiftTimeUtil;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO for Manager live monitoring of caregivers currently in active shifts (online),
 * with full search, filtering, and sorting support.
 */
public class ManagerLiveShiftDAO {

    /**
     * Tính các chỉ số KPI giám sát ca trực tiếp: số ca đang chạy, chờ check-in hôm nay, chờ báo cáo,
     * tổng số ĐD, số ĐD sẵn sàng và số ĐD đang bật nhận đơn (đều loại trừ ĐD đang Check-in trong ca bằng NOT EXISTS).
     */
    public Map<String, Integer> getLiveShiftKpis(LocalDate date) throws SQLException {
        Map<String, Integer> kpis = new HashMap<>();
        kpis.put("onlineCount", 0);
        kpis.put("upcomingCount", 0);
        kpis.put("waitReportCount", 0);
        kpis.put("availableCaregivers", 0);
        kpis.put("onlineReadyCaregivers", 0);
        kpis.put("totalCaregivers", 0);

        String bookingKpiSql = "SELECT "
                + "SUM(CASE WHEN booking_status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS online_cnt, "
                + "SUM(CASE WHEN booking_status IN ('CONFIRMED', 'CHECKIN_PENDING_OVERRIDE') AND DATE(start_time) = ? THEN 1 ELSE 0 END) AS upcoming_cnt, "
                + "SUM(CASE WHEN booking_status IN ('WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT') THEN 1 ELSE 0 END) AS wait_report_cnt "
                + "FROM Bookings WHERE caregiver_id IS NOT NULL";

        String notBusyExpr = "NOT EXISTS ("
                + "SELECT 1 FROM Bookings bAct "
                + "WHERE bAct.caregiver_id = c.caregiver_id "
                + "  AND (bAct.booking_status IN ('IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT') "
                + "       OR (bAct.checkin_time IS NOT NULL AND bAct.checkout_time IS NULL "
                + "           AND bAct.booking_status NOT IN ('COMPLETED', 'CANCELLED')))"
                + ")";

        String caregiverKpiSql = "SELECT "
                + "COUNT(*) AS total_cg, "
                + "COALESCE(SUM(CASE WHEN c.is_available = 1 AND u.is_blocked = 0 "
                + "  AND (c.suspended_until IS NULL OR c.suspended_until <= NOW()) "
                + "  AND " + notBusyExpr + " THEN 1 ELSE 0 END), 0) AS avail_cg, "
                + "COALESCE(SUM(CASE WHEN c.is_online = 1 AND c.is_available = 1 AND u.is_blocked = 0 "
                + "  AND (c.suspended_until IS NULL OR c.suspended_until <= NOW()) "
                + "  AND " + notBusyExpr + " THEN 1 ELSE 0 END), 0) AS online_ready_cg "
                + "FROM Caregivers c "
                + "JOIN Users u ON c.caregiver_id = u.user_id "
                + "WHERE u.role = 'CAREGIVER' AND u.status = 'ACTIVE'";

        try (Connection conn = DbContext.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(bookingKpiSql)) {
                ps.setDate(1, Date.valueOf(date));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        kpis.put("onlineCount", rs.getInt("online_cnt"));
                        kpis.put("upcomingCount", rs.getInt("upcoming_cnt"));
                        kpis.put("waitReportCount", rs.getInt("wait_report_cnt"));
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(caregiverKpiSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    kpis.put("totalCaregivers", rs.getInt("total_cg"));
                    kpis.put("availableCaregivers", rs.getInt("avail_cg"));
                    kpis.put("onlineReadyCaregivers", rs.getInt("online_ready_cg"));
                }
            }
        }
        return kpis;
    }

    /**
     * Lấy danh sách nhóm dịch vụ đang hoạt động (is_active = 1) để đổ dropdown lọc.
     */
    public List<String> getDistinctServiceTypes() throws SQLException {
        String sql = "SELECT DISTINCT service_type FROM Services WHERE is_active = 1 ORDER BY service_type";
        List<String> types = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                types.add(rs.getString("service_type"));
            }
        }
        return types;
    }

    /**
     * Đếm tổng số ca khớp bộ lọc để tính phân trang (20 bản ghi/trang).
     */
    public int countLiveShifts(
            String keyword,
            String statusFilter,
            String serviceType,
            String availabilityFilter,
            LocalDate dateFilter) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildLiveShiftWhere(keyword, statusFilter, serviceType, availabilityFilter, dateFilter, params);
        String sql = "SELECT COUNT(*) "
                + "FROM Bookings b "
                + "JOIN Users u ON b.caregiver_id = u.user_id "
                + "JOIN Caregivers c ON u.user_id = c.caregiver_id "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + where;
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Tìm kiếm, sắp xếp và phân trang danh sách ca làm việc của điều dưỡng, kèm tính số phút trễ check-in / quá giờ kết thúc.
     */
    public List<Map<String, Object>> searchLiveShifts(
            String keyword,
            String statusFilter,
            String serviceType,
            String availabilityFilter,
            LocalDate dateFilter,
            String sortBy,
            int page,
            int pageSize) throws SQLException {

        List<Object> params = new ArrayList<>();
        String where = buildLiveShiftWhere(keyword, statusFilter, serviceType, availabilityFilter, dateFilter, params);

        StringBuilder sql = new StringBuilder(
                "SELECT b.booking_id, b.booking_code, b.booking_status, b.start_time, b.end_time, "
                + "b.checkin_time, b.checkin_method, b.checkout_time, b.pickup_address, "
                + "TIMESTAMPDIFF(MINUTE, b.start_time, NOW()) AS mins_since_start, "
                + "TIMESTAMPDIFF(MINUTE, b.end_time, NOW()) AS mins_since_end, "
                + "TIMESTAMPDIFF(MINUTE, b.start_time, b.checkin_time) AS checkin_late_mins, "
                + "u.user_id AS caregiver_id, u.full_name AS caregiver_name, u.phone AS caregiver_phone, "
                + "c.is_available, c.rating_avg, c.experience_years, "
                + "s.service_name, s.service_type, "
                + "r.full_name AS recipient_name, r.home_phone AS recipient_phone "
                + "FROM Bookings b "
                + "JOIN Users u ON b.caregiver_id = u.user_id "
                + "JOIN Caregivers c ON u.user_id = c.caregiver_id "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id ");
        sql.append(where);

        String orderClause = switch (sortBy != null ? sortBy : "") {
            case "name_asc" -> "ORDER BY u.full_name ASC, b.start_time DESC ";
            case "rating_desc" -> "ORDER BY c.rating_avg DESC, b.start_time DESC ";
            case "start_asc" -> "ORDER BY b.start_time ASC ";
            default -> "ORDER BY CASE WHEN b.booking_status = 'IN_PROGRESS' THEN 0 ELSE 1 END, "
                    + "COALESCE(b.checkin_time, b.start_time) DESC ";
        };
        sql.append(orderClause).append("LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("bookingId", rs.getInt("booking_id"));
                    row.put("bookingCode", rs.getString("booking_code"));
                    row.put("bookingStatus", rs.getString("booking_status"));
                    Timestamp startTs = rs.getTimestamp("start_time");
                    Timestamp endTs = rs.getTimestamp("end_time");
                    Timestamp checkinTs = rs.getTimestamp("checkin_time");
                    String checkinMethod = rs.getString("checkin_method");
                    Timestamp checkoutTs = rs.getTimestamp("checkout_time");
                    row.put("startTime", startTs);
                    row.put("endTime", endTs);
                    row.put("checkinTime", checkinTs);
                    row.put("checkinMethod", checkinMethod);
                    row.put("checkinMethodDisplay", ShiftTimeUtil.formatCheckinMethod(checkinMethod));
                    row.put("checkoutTime", checkoutTs);
                    row.put("minsSinceStart", rs.getInt("mins_since_start"));
                    row.put("minsSinceEnd", rs.getInt("mins_since_end"));
                    int chkLate = rs.getInt("checkin_late_mins");
                    row.put("checkinLateMins", rs.wasNull() ? null : chkLate);
                    row.put("earlyCheckedInMinutes", ShiftTimeUtil.computeEarlyMinutes(
                            startTs, checkinTs, ShiftTimeUtil.DEFAULT_EARLY_LEAD_MINUTES));
                    row.put("actualDurationDisplay", ShiftTimeUtil.formatDuration(checkinTs, checkoutTs));
                    row.put("pickupAddress", rs.getString("pickup_address"));
                    row.put("caregiverId", rs.getInt("caregiver_id"));
                    row.put("caregiverName", rs.getString("caregiver_name"));
                    row.put("caregiverPhone", rs.getString("caregiver_phone"));
                    row.put("available", rs.getBoolean("is_available"));
                    row.put("ratingAvg", rs.getBigDecimal("rating_avg"));
                    row.put("experienceYears", rs.getInt("experience_years"));
                    row.put("serviceName", rs.getString("service_name"));
                    row.put("serviceType", rs.getString("service_type"));
                    row.put("recipientName", rs.getString("recipient_name"));
                    row.put("recipientPhone", rs.getString("recipient_phone"));
                    list.add(row);
                }
            }
        }
        return list;
    }

    /**
     * Đảo trạng thái sẵn sàng (is_available) của một điều dưỡng trong bảng Caregivers.
     */
    public boolean toggleCaregiverAvailability(int caregiverId) throws SQLException {
        String sql = "UPDATE Caregivers SET is_available = NOT is_available WHERE caregiver_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Xây dựng mệnh đề WHERE động theo tab trạng thái ca, ngày làm việc, loại dịch vụ, trạng thái sẵn sàng và từ khóa.
     */
    private String buildLiveShiftWhere(
            String keyword,
            String statusFilter,
            String serviceType,
            String availabilityFilter,
            LocalDate dateFilter,
            List<Object> params) {
        StringBuilder sql = new StringBuilder(
                "WHERE b.caregiver_id IS NOT NULL "
                + "AND u.role = 'CAREGIVER' "
                + "AND b.booking_status != 'CANCELLED' ");

        if ("IN_PROGRESS".equals(statusFilter)) {
            sql.append("AND b.booking_status = 'IN_PROGRESS' ");
        } else if ("UPCOMING".equals(statusFilter)) {
            sql.append("AND b.booking_status IN ('CONFIRMED', 'CHECKIN_PENDING_OVERRIDE') ");
        } else if ("WAIT_REPORT".equals(statusFilter)) {
            sql.append("AND b.booking_status IN ('WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT') ");
        } else if ("COMPLETED".equals(statusFilter)) {
            sql.append("AND b.booking_status = 'COMPLETED' ");
        } else {
            sql.append("AND b.booking_status IN ('IN_PROGRESS', 'CONFIRMED', 'CHECKIN_PENDING_OVERRIDE', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT', 'COMPLETED') ");
        }

        if (dateFilter != null) {
            if ("IN_PROGRESS".equals(statusFilter)) {
                sql.append("AND (DATE(b.start_time) = ? OR DATE(b.checkin_time) = ?) ");
                params.add(Date.valueOf(dateFilter));
                params.add(Date.valueOf(dateFilter));
            } else {
                sql.append("AND DATE(b.start_time) = ? ");
                params.add(Date.valueOf(dateFilter));
            }
        }

        if (serviceType != null && !serviceType.isBlank() && !"ALL".equals(serviceType)) {
            sql.append("AND s.service_type = ? ");
            params.add(serviceType.trim());
        }

        if ("AVAILABLE".equals(availabilityFilter)) {
            sql.append("AND c.is_available = 1 ");
        } else if ("UNAVAILABLE".equals(availabilityFilter)) {
            sql.append("AND c.is_available = 0 ");
        }

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            sql.append("AND (u.full_name LIKE ? OR u.phone LIKE ? OR b.booking_code LIKE ? "
                    + "OR r.full_name LIKE ? OR b.pickup_address LIKE ? OR s.service_name LIKE ?) ");
            for (int i = 0; i < 6; i++) {
                params.add(like);
            }
        }
        return sql.toString();
    }

    /**
     * Gắn lần lượt danh sách tham số vào PreparedStatement.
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
