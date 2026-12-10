package com.carenest.shift.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.PostShiftReport;
import com.carenest.common.entity.Review;
import com.carenest.shift.dto.CaregiverShiftDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access object for Caregiver shift execution, Post-Shift Reports, and Customer Reviews.
 */
public class ShiftDAO {

    public List<CaregiverShiftDTO> getShiftsByCaregiverId(int caregiverId) throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.booking_status, b.payment_method, b.payment_status, "
                + "b.start_time, b.end_time, b.pickup_address, s.service_name AS service_name, "
                + "r.full_name AS recipient_name, r.gender AS recipient_gender, "
                + "TIMESTAMPDIFF(YEAR, r.dob, CURDATE()) AS recipient_age, "
                + "r.chronic_conditions, r.health_notes "
                + "FROM Bookings b "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "WHERE b.caregiver_id = ? "
                + "ORDER BY b.start_time DESC";
        List<CaregiverShiftDTO> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CaregiverShiftDTO dto = new CaregiverShiftDTO();
                    dto.setBookingId(rs.getInt("booking_id"));
                    dto.setBookingCode(rs.getString("booking_code"));
                    dto.setBookingStatus(rs.getString("booking_status"));
                    dto.setPaymentMethod(rs.getString("payment_method"));
                    dto.setPaymentStatus(rs.getString("payment_status"));
                    dto.setServiceName(rs.getString("service_name"));
                    dto.setStartTime(rs.getTimestamp("start_time"));
                    dto.setEndTime(rs.getTimestamp("end_time"));
                    dto.setPickupAddress(rs.getString("pickup_address"));
                    dto.setRecipientName(rs.getString("recipient_name"));
                    dto.setRecipientGender(rs.getString("recipient_gender"));
                    int age = rs.getInt("recipient_age");
                    dto.setRecipientAge(rs.wasNull() ? null : age);
                    dto.setChronicConditions(rs.getString("chronic_conditions"));
                    dto.setHealthNotes(rs.getString("health_notes"));
                    list.add(dto);
                }
            }
        }
        return list;
    }

    public List<CaregiverShiftDTO> getOpenFutureBookings() throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.booking_status, b.payment_method, b.payment_status, "
                + "b.start_time, b.end_time, b.pickup_address, s.service_name AS service_name, "
                + "r.full_name AS recipient_name, r.gender AS recipient_gender, "
                + "TIMESTAMPDIFF(YEAR, r.dob, CURDATE()) AS recipient_age, "
                + "r.chronic_conditions, r.health_notes "
                + "FROM Bookings b "
                + "JOIN CareRecipients r ON b.recipient_id = r.recipient_id "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "WHERE b.caregiver_id IS NULL "
                + "AND b.booking_status IN ('CONFIRMED', 'PENDING_PAYMENT') "
                + "AND b.start_time > NOW() "
                + "ORDER BY b.start_time ASC";
        List<CaregiverShiftDTO> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CaregiverShiftDTO dto = new CaregiverShiftDTO();
                dto.setBookingId(rs.getInt("booking_id"));
                dto.setBookingCode(rs.getString("booking_code"));
                dto.setBookingStatus(rs.getString("booking_status"));
                dto.setPaymentMethod(rs.getString("payment_method"));
                dto.setPaymentStatus(rs.getString("payment_status"));
                dto.setServiceName(rs.getString("service_name"));
                dto.setStartTime(rs.getTimestamp("start_time"));
                dto.setEndTime(rs.getTimestamp("end_time"));
                dto.setPickupAddress(rs.getString("pickup_address"));
                dto.setRecipientName(rs.getString("recipient_name"));
                dto.setRecipientGender(rs.getString("recipient_gender"));
                int age = rs.getInt("recipient_age");
                dto.setRecipientAge(rs.wasNull() ? null : age);
                dto.setChronicConditions(rs.getString("chronic_conditions"));
                dto.setHealthNotes(rs.getString("health_notes"));
                list.add(dto);
            }
        }
        return list;
    }

    public boolean claimFutureBooking(int bookingId, int caregiverId) throws SQLException {
        String timeSql = "SELECT start_time, end_time FROM Bookings WHERE booking_id = ? AND caregiver_id IS NULL AND booking_status IN ('CONFIRMED', 'PENDING_PAYMENT')";
        String conflictSql = "SELECT 1 FROM Bookings WHERE caregiver_id = ? "
                + "AND booking_status NOT IN ('CANCELLED', 'COMPLETED') "
                + "AND start_time < DATE_ADD(?, INTERVAL 60 MINUTE) "
                + "AND end_time > DATE_SUB(?, INTERVAL 60 MINUTE) LIMIT 1";
        String claimSql = "UPDATE Bookings SET caregiver_id = ? WHERE booking_id = ? AND caregiver_id IS NULL";
        try (Connection conn = DbContext.getConnection()) {
            Timestamp startTime;
            Timestamp endTime;
            try (PreparedStatement ps = conn.prepareStatement(timeSql)) {
                ps.setInt(1, bookingId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return false;
                    startTime = rs.getTimestamp("start_time");
                    endTime = rs.getTimestamp("end_time");
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(conflictSql)) {
                ps.setInt(1, caregiverId);
                ps.setTimestamp(2, endTime);
                ps.setTimestamp(3, startTime);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return false;
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(claimSql)) {
                ps.setInt(1, caregiverId);
                ps.setInt(2, bookingId);
                return ps.executeUpdate() > 0;
            }
        }
    }

    public boolean cancelShiftByCaregiver(int bookingId, int caregiverId, String reason) throws SQLException {
        String releaseFutureSql = "UPDATE Bookings SET caregiver_id = NULL "
                + "WHERE booking_id = ? AND caregiver_id = ? AND start_time > NOW() "
                + "AND booking_status IN ('CONFIRMED', 'PENDING_PAYMENT')";
        String cancelSql = "UPDATE Bookings SET booking_status = 'CANCELLED', cancel_reason = ?, cancelled_at = NOW() "
                + "WHERE booking_id = ? AND caregiver_id = ? "
                + "AND booking_status IN ('CONFIRMED', 'CHECKIN_PENDING_OVERRIDE', 'WAIT_REPLACEMENT_CONFIRM')";
        try (Connection conn = DbContext.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(releaseFutureSql)) {
                ps.setInt(1, bookingId);
                ps.setInt(2, caregiverId);
                if (ps.executeUpdate() > 0) {
                    return true;
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(cancelSql)) {
                ps.setString(1, (reason != null && !reason.isBlank()) ? reason.trim() : "Caregiver yêu cầu hủy ca");
                ps.setInt(2, bookingId);
                ps.setInt(3, caregiverId);
                return ps.executeUpdate() > 0;
            }
        }
    }

    public boolean startService(int bookingId, int caregiverId) throws SQLException {
        String sql = "UPDATE Bookings SET booking_status = 'IN_PROGRESS', checkin_time = NOW() "
                + "WHERE booking_id = ? AND caregiver_id = ? "
                + "AND start_time <= NOW() "
                + "AND booking_status IN ('CONFIRMED', 'CHECKIN_PENDING_OVERRIDE')";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Completes the care service. Transitions to {@code WAIT_REPORT} if already PAID,
     * otherwise transitions to {@code PENDING_FINAL_PAYMENT}.
     */
    public String completeService(int bookingId, int caregiverId) throws SQLException {
        String checkSql = "SELECT payment_status FROM Bookings WHERE booking_id = ? AND caregiver_id = ? AND booking_status = 'IN_PROGRESS'";
        try (Connection conn = DbContext.getConnection()) {
            String paymentStatus = null;
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setInt(1, bookingId);
                ps.setInt(2, caregiverId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        paymentStatus = rs.getString("payment_status");
                    }
                }
            }
            if (paymentStatus == null) {
                return null;
            }
            String nextStatus = "PAID".equals(paymentStatus) ? "WAIT_REPORT" : "PENDING_FINAL_PAYMENT";
            String updateSql = "UPDATE Bookings SET booking_status = ?, checkout_time = NOW() WHERE booking_id = ?";
            try (PreparedStatement psUp = conn.prepareStatement(updateSql)) {
                psUp.setString(1, nextStatus);
                psUp.setInt(2, bookingId);
                psUp.executeUpdate();
            }
            return nextStatus;
        }
    }

    public boolean submitPostShiftReport(PostShiftReport r) throws SQLException {
        String insertSql = "INSERT INTO PostShiftReports (booking_id, caregiver_id, systolic_bp, diastolic_bp, "
                + "heart_rate, temperature, minor_incidents, health_summary, has_abnormal_trend) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String updateBookingSql = "UPDATE Bookings SET booking_status = 'COMPLETED' "
                + "WHERE booking_id = ? AND booking_status = 'WAIT_REPORT'";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, r.getBookingId());
                    ps.setInt(2, r.getCaregiverId());
                    ps.setObject(3, r.getSystolicBp());
                    ps.setObject(4, r.getDiastolicBp());
                    ps.setObject(5, r.getHeartRate());
                    ps.setBigDecimal(6, r.getTemperature());
                    ps.setString(7, r.getMinorIncidents());
                    ps.setString(8, r.getHealthSummary());
                    ps.setBoolean(9, r.isAbnormalTrend());
                    ps.executeUpdate();
                }
                try (PreparedStatement psUp = conn.prepareStatement(updateBookingSql)) {
                    psUp.setInt(1, r.getBookingId());
                    psUp.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public PostShiftReport getReportByBookingId(int bookingId) throws SQLException {
        String sql = "SELECT * FROM PostShiftReports WHERE booking_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PostShiftReport r = new PostShiftReport();
                    r.setReportId(rs.getInt("report_id"));
                    r.setBookingId(rs.getInt("booking_id"));
                    r.setCaregiverId(rs.getInt("caregiver_id"));
                    r.setSystolicBp((Integer) rs.getObject("systolic_bp"));
                    r.setDiastolicBp((Integer) rs.getObject("diastolic_bp"));
                    r.setHeartRate((Integer) rs.getObject("heart_rate"));
                    r.setTemperature(rs.getBigDecimal("temperature"));
                    r.setMinorIncidents(rs.getString("minor_incidents"));
                    r.setHealthSummary(rs.getString("health_summary"));
                    r.setAbnormalTrend(rs.getBoolean("has_abnormal_trend"));
                    return r;
                }
            }
        }
        return null;
    }

    public boolean submitReview(Review review) throws SQLException {
        String insertSql = "INSERT INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment) "
                + "VALUES (?, ?, ?, ?, ?)";
        String updateCgSql = "UPDATE Caregivers SET "
                + "rating_avg = (SELECT COALESCE(AVG(rating), 5.00) FROM Reviews WHERE caregiver_id = ?), "
                + "total_reviews = (SELECT COUNT(*) FROM Reviews WHERE caregiver_id = ?) "
                + "WHERE caregiver_id = ?";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, review.getBookingId());
                    ps.setInt(2, review.getCustomerUserId());
                    ps.setInt(3, review.getCaregiverId());
                    ps.setInt(4, review.getRating());
                    ps.setString(5, review.getComment());
                    ps.executeUpdate();
                }
                try (PreparedStatement psCg = conn.prepareStatement(updateCgSql)) {
                    psCg.setInt(1, review.getCaregiverId());
                    psCg.setInt(2, review.getCaregiverId());
                    psCg.setInt(3, review.getCaregiverId());
                    psCg.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
