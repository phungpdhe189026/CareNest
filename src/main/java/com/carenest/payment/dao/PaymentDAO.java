package com.carenest.payment.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.Payment;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Data access object for {@code Payments} and booking payment state updates.
 */
public class PaymentDAO {

    public int createPayment(Payment p) throws SQLException {
        String sql = "INSERT INTO Payments (booking_id, payer_user_id, gateway_txn_ref, amount, channel, status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getBookingId());
            ps.setInt(2, p.getPayerUserId());
            ps.setString(3, p.getGatewayTxnRef());
            ps.setBigDecimal(4, p.getAmount());
            ps.setString(5, p.getChannel());
            ps.setString(6, p.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return -1;
    }

    public Payment getVnpayPayment(String txnRef) throws SQLException {
        String sql = "SELECT booking_id, amount, status FROM Payments WHERE gateway_txn_ref = ? "
                + "AND channel = 'VNPAY' ORDER BY payment_id DESC LIMIT 1";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, txnRef);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Payment payment = new Payment();
                    payment.setBookingId(rs.getInt("booking_id"));
                    payment.setAmount(rs.getBigDecimal("amount"));
                    payment.setStatus(rs.getString("status"));
                    payment.setGatewayTxnRef(txnRef);
                    return payment;
                }
            }
        }
        return null;
    }

    /** A return and an IPN can race. Only the first pending payment may credit the unpaid booking. */
    public boolean markPaymentSuccess(String txnRef, int bookingId, BigDecimal amount, String expectedStatus,
                                      String newBookingStatus, LocalDateTime searchExpiresAt)
            throws SQLException {
        String updatePayment = "UPDATE Payments SET status = 'SUCCESS', paid_at = NOW() "
                + "WHERE gateway_txn_ref = ? AND booking_id = ? AND amount = ? AND status = 'PENDING'";
        String updateBooking = "UPDATE Bookings SET payment_status = 'PAID', gateway_paid = gateway_paid + ?, "
                + "booking_status = ?, search_expires_at = COALESCE(?, search_expires_at) "
                + "WHERE booking_id = ? AND booking_status = ? AND total_amount = ? AND payment_status = 'UNPAID'";
        try (Connection conn = DbContext.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps1 = conn.prepareStatement(updatePayment)) {
                    ps1.setString(1, txnRef);
                    ps1.setInt(2, bookingId);
                    ps1.setBigDecimal(3, amount);
                    if (ps1.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }
                try (PreparedStatement ps2 = conn.prepareStatement(updateBooking)) {
                    ps2.setBigDecimal(1, amount);
                    ps2.setString(2, newBookingStatus);
                    ps2.setTimestamp(3, searchExpiresAt == null ? null : Timestamp.valueOf(searchExpiresAt));
                    ps2.setInt(4, bookingId);
                    ps2.setString(5, expectedStatus);
                    ps2.setBigDecimal(6, amount);
                    if (ps2.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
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

    public void markPaymentFailed(String txnRef) throws SQLException {
        String sql = "UPDATE Payments SET status = 'FAILED' WHERE gateway_txn_ref = ? "
                + "AND channel = 'VNPAY' AND status = 'PENDING'";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, txnRef);
            ps.executeUpdate();
        }
    }
}
