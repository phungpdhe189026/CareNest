package com.carenest.booking.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.CareRecipient;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data access object for Booking creation, random Caregiver matching,
 * exclusion on Change Caregiver, and status transitions.
 */
public class BookingDAO {

    public CareRecipient getRecipientByElderlyUser(int elderlyUserId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE elderly_user_id = ? LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, elderlyUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRecipient(rs);
                }
            }
        }
        return null;
    }

    public List<CareRecipient> getRecipientsByGuardian(int guardianUserId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE guardian_user_id = ? ORDER BY full_name";
        List<CareRecipient> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, guardianUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRecipient(rs));
                }
            }
        }
        return list;
    }

    public CareRecipient getRecipientById(int recipientId) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE recipient_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRecipient(rs);
                }
            }
        }
        return null;
    }

    public CareRecipient createDefaultRecipientForElderly(int elderlyUserId, String fullName, String phone, String address)
            throws SQLException {
        String sql = "INSERT INTO CareRecipients (elderly_user_id, full_name, home_phone, address, lat, lng) "
                + "VALUES (?, ?, ?, ?, 10.762622, 106.660172)";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, elderlyUserId);
            ps.setString(2, fullName);
            ps.setString(3, phone);
            ps.setString(4, (address != null && !address.isBlank()) ? address.trim() : "TP. Hồ Chí Minh");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return getRecipientById(keys.getInt(1));
                }
            }
        }
        return null;
    }

    /**
     * Randomly selects an available Caregiver who supports {@code serviceId},
     * has no overlapping active bookings in [startTime, endTime],
     * and is not excluded for {@code bookingId}.
     */
    public Map<String, Object> findRandomAvailableCaregiver(int serviceId, Timestamp startTime,
                                                            Timestamp endTime, Integer bookingId) throws SQLException {
        String sql = "SELECT u.user_id, u.full_name, u.phone, u.email, c.bio, c.experience_years, "
                + "c.license_number, c.rating_avg, c.total_reviews "
                + "FROM Caregivers c "
                + "JOIN Users u ON c.caregiver_id = u.user_id "
                + "JOIN CaregiverServices cs ON c.caregiver_id = cs.caregiver_id "
                + "WHERE cs.service_id = ? "
                + "  AND c.is_available = 1 "
                + "  AND u.status = 'ACTIVE' "
                + "  AND c.caregiver_id NOT IN ( "
                + "      SELECT b.caregiver_id FROM Bookings b "
                + "      WHERE b.caregiver_id IS NOT NULL "
                + "        AND b.booking_status IN ('CONFIRMED', 'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT') "
                + "        AND b.start_time < ? AND b.end_time > ? "
                + "  ) "
                + (bookingId != null
                    ? "  AND c.caregiver_id NOT IN (SELECT caregiver_id FROM BookingExcludedCaregivers WHERE booking_id = ?) "
                    : "")
                + "ORDER BY RAND() LIMIT 1";

        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setInt(idx++, serviceId);
            ps.setTimestamp(idx++, endTime);
            ps.setTimestamp(idx++, startTime);
            if (bookingId != null) {
                ps.setInt(idx, bookingId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> cg = new HashMap<>();
                    cg.put("caregiverId", rs.getInt("user_id"));
                    cg.put("fullName", rs.getString("full_name"));
                    cg.put("phone", rs.getString("phone"));
                    cg.put("email", rs.getString("email"));
                    cg.put("bio", rs.getString("bio"));
                    cg.put("experienceYears", rs.getInt("experience_years"));
                    cg.put("licenseNumber", rs.getString("license_number"));
                    cg.put("ratingAvg", rs.getBigDecimal("rating_avg"));
                    cg.put("totalReviews", rs.getInt("total_reviews"));
                    return cg;
                }
            }
        }
        return null;
    }

    public Map<String, Object> getCaregiverInfoById(int caregiverId) throws SQLException {
        String sql = "SELECT u.user_id, u.full_name, u.phone, u.email, c.bio, c.experience_years, "
                + "c.license_number, c.rating_avg, c.total_reviews "
                + "FROM Caregivers c "
                + "JOIN Users u ON c.caregiver_id = u.user_id "
                + "WHERE c.caregiver_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, caregiverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> cg = new HashMap<>();
                    cg.put("caregiverId", rs.getInt("user_id"));
                    cg.put("fullName", rs.getString("full_name"));
                    cg.put("phone", rs.getString("phone"));
                    cg.put("email", rs.getString("email"));
                    cg.put("bio", rs.getString("bio"));
                    cg.put("experienceYears", rs.getInt("experience_years"));
                    cg.put("licenseNumber", rs.getString("license_number"));
                    cg.put("ratingAvg", rs.getBigDecimal("rating_avg"));
                    cg.put("totalReviews", rs.getInt("total_reviews"));
                    return cg;
                }
            }
        }
        return null;
    }

    public int createBooking(Booking b) throws SQLException {
        String sql = "INSERT INTO Bookings (booking_code, creator_user_id, payer_user_id, recipient_id, service_id, "
                + "caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, "
                + "total_amount, payment_method, payment_status, booking_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'UNPAID', 'PENDING_PAYMENT')";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, b.getBookingCode());
            ps.setInt(2, b.getCreatorUserId());
            ps.setInt(3, b.getPayerUserId());
            ps.setInt(4, b.getRecipientId());
            ps.setInt(5, b.getServiceId());
            if (b.getCaregiverId() != null) {
                ps.setInt(6, b.getCaregiverId());
            } else {
                ps.setNull(6, java.sql.Types.INTEGER);
            }
            ps.setTimestamp(7, Timestamp.valueOf(b.getStartTime()));
            ps.setTimestamp(8, Timestamp.valueOf(b.getEndTime()));
            ps.setString(9, b.getPickupAddress());
            ps.setDouble(10, b.getPickupLat());
            ps.setDouble(11, b.getPickupLng());
            ps.setBigDecimal(12, b.getTotalAmount());
            ps.setString(13, b.getPaymentMethod());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return -1;
    }

    public void excludeAndAssignNewCaregiver(int bookingId, int oldCaregiverId, int newCaregiverId) throws SQLException {
        String excludeSql = "INSERT IGNORE INTO BookingExcludedCaregivers (booking_id, caregiver_id, cancel_reason) VALUES (?, ?, 'CUSTOMER_CHANGED')";
        String updateSql = "UPDATE Bookings SET caregiver_id = ? WHERE booking_id = ?";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psEx = conn.prepareStatement(excludeSql)) {
                    psEx.setInt(1, bookingId);
                    psEx.setInt(2, oldCaregiverId);
                    psEx.executeUpdate();
                }
                try (PreparedStatement psUp = conn.prepareStatement(updateSql)) {
                    psUp.setInt(1, newCaregiverId);
                    psUp.setInt(2, bookingId);
                    psUp.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean cancelBooking(int bookingId, String reason) throws SQLException {
        String sql = "UPDATE Bookings SET booking_status = 'CANCELLED', cancel_reason = ?, cancelled_at = NOW() "
                + "WHERE booking_id = ? AND booking_status IN ('PENDING_PAYMENT', 'CONFIRMED')";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reason);
            ps.setInt(2, bookingId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean confirmPayLater(int bookingId) throws SQLException {
        String sql = "UPDATE Bookings SET payment_method = 'PAY_LATER', payment_status = 'UNPAID', booking_status = 'CONFIRMED' "
                + "WHERE booking_id = ? AND booking_status = 'PENDING_PAYMENT'";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            return ps.executeUpdate() > 0;
        }
    }

    public Booking getBookingById(int bookingId) throws SQLException {
        String sql = "SELECT * FROM Bookings WHERE booking_id = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapBooking(rs);
                }
            }
        }
        return null;
    }

    private CareRecipient mapRecipient(ResultSet rs) throws SQLException {
        CareRecipient r = new CareRecipient();
        r.setRecipientId(rs.getInt("recipient_id"));
        int elderlyId = rs.getInt("elderly_user_id");
        r.setElderlyUserId(rs.wasNull() ? null : elderlyId);
        int guardianId = rs.getInt("guardian_user_id");
        r.setGuardianUserId(rs.wasNull() ? null : guardianId);
        r.setFullName(rs.getString("full_name"));
        r.setAddress(rs.getString("address"));
        r.setLat(rs.getDouble("lat"));
        r.setLng(rs.getDouble("lng"));
        r.setHomePhone(rs.getString("home_phone"));
        return r;
    }

    private Booking mapBooking(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setBookingId(rs.getInt("booking_id"));
        b.setBookingCode(rs.getString("booking_code"));
        b.setCreatorUserId(rs.getInt("creator_user_id"));
        b.setPayerUserId(rs.getInt("payer_user_id"));
        b.setRecipientId(rs.getInt("recipient_id"));
        b.setServiceId(rs.getInt("service_id"));
        int cgId = rs.getInt("caregiver_id");
        b.setCaregiverId(rs.wasNull() ? null : cgId);
        b.setStartTime(rs.getTimestamp("start_time").toLocalDateTime());
        b.setEndTime(rs.getTimestamp("end_time").toLocalDateTime());
        b.setPickupAddress(rs.getString("pickup_address"));
        b.setPickupLat(rs.getDouble("pickup_lat"));
        b.setPickupLng(rs.getDouble("pickup_lng"));
        b.setTotalAmount(rs.getBigDecimal("total_amount"));
        b.setPaymentMethod(rs.getString("payment_method"));
        b.setPaymentStatus(rs.getString("payment_status"));
        b.setBookingStatus(rs.getString("booking_status"));
        return b;
    }

    public List<Map<String, Object>> getBookingsByUser(int userId) throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.booking_status, b.payment_method, b.payment_status, "
                + "b.start_time, b.end_time, b.pickup_address, b.total_amount, "
                + "s.service_name, u.full_name AS caregiver_name, u.phone AS caregiver_phone, "
                + "c.rating_avg AS caregiver_rating, c.gender AS caregiver_gender, c.age AS caregiver_age, "
                + "c.experience_years AS caregiver_exp, c.license_number AS caregiver_license, c.base_address AS caregiver_address "
                + "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "LEFT JOIN Caregivers c ON b.caregiver_id = c.caregiver_id "
                + "LEFT JOIN Users u ON c.caregiver_id = u.user_id "
                + "WHERE b.creator_user_id = ? OR b.payer_user_id = ? "
                + "ORDER BY b.created_at DESC";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("bookingId", rs.getInt("booking_id"));
                    row.put("bookingCode", rs.getString("booking_code"));
                    row.put("bookingStatus", rs.getString("booking_status"));
                    row.put("paymentMethod", rs.getString("payment_method"));
                    row.put("paymentStatus", rs.getString("payment_status"));
                    row.put("startTime", rs.getTimestamp("start_time").toLocalDateTime().toString().replace('T', ' '));
                    row.put("endTime", rs.getTimestamp("end_time").toLocalDateTime().toString().replace('T', ' '));
                    row.put("pickupAddress", rs.getString("pickup_address"));
                    row.put("totalAmount", rs.getBigDecimal("total_amount"));
                    row.put("serviceName", rs.getString("service_name"));
                    row.put("caregiverName", rs.getString("caregiver_name"));
                    row.put("caregiverPhone", rs.getString("caregiver_phone"));
                    row.put("caregiverRating", rs.getDouble("caregiver_rating"));
                    row.put("caregiverGender", rs.getString("caregiver_gender"));
                    row.put("caregiverAge", rs.getObject("caregiver_age"));
                    row.put("caregiverExp", rs.getObject("caregiver_exp"));
                    row.put("caregiverLicense", rs.getString("caregiver_license"));
                    row.put("caregiverAddress", rs.getString("caregiver_address"));
                    list.add(row);
                }
            }
        }
        return list;
    }

    public List<Map<String, Object>> getCancelledPaidBookings() throws SQLException {
        String sql = "SELECT b.booking_id, b.booking_code, b.start_time, b.end_time, "
                + "b.total_amount, b.gateway_paid, b.credit_used, b.refund_amount, "
                + "b.payment_method, b.payment_status, b.cancel_reason, b.cancelled_at, "
                + "s.service_name, u.full_name AS customer_name, u.phone AS customer_phone "
                + "FROM Bookings b "
                + "JOIN Services s ON b.service_id = s.service_id "
                + "JOIN Users u ON b.creator_user_id = u.user_id "
                + "WHERE b.booking_status = 'CANCELLED' "
                + "AND b.payment_status IN ('PAID', 'CREDITED_REFUND') "
                + "ORDER BY b.cancelled_at DESC, b.booking_id DESC";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("bookingId", rs.getInt("booking_id"));
                row.put("bookingCode", rs.getString("booking_code"));
                row.put("startTime", rs.getTimestamp("start_time"));
                row.put("endTime", rs.getTimestamp("end_time"));
                row.put("totalAmount", rs.getBigDecimal("total_amount"));
                row.put("gatewayPaid", rs.getBigDecimal("gateway_paid"));
                row.put("creditUsed", rs.getBigDecimal("credit_used"));
                row.put("refundAmount", rs.getBigDecimal("refund_amount"));
                row.put("paymentMethod", rs.getString("payment_method"));
                row.put("paymentStatus", rs.getString("payment_status"));
                row.put("cancelReason", rs.getString("cancel_reason"));
                row.put("cancelledAt", rs.getTimestamp("cancelled_at"));
                row.put("serviceName", rs.getString("service_name"));
                row.put("customerName", rs.getString("customer_name"));
                row.put("customerPhone", rs.getString("customer_phone"));
                list.add(row);
            }
        }
        return list;
    }

    public boolean markIncidentResolved(int bookingId) throws SQLException {
        String sql = "UPDATE Bookings SET payment_status = 'CREDITED_REFUND' "
                + "WHERE booking_id = ? AND booking_status = 'CANCELLED' AND payment_status = 'PAID'";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            return ps.executeUpdate() > 0;
        }
    }
}
