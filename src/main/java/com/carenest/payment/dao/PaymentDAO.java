package com.carenest.payment.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.Payment;
import com.carenest.loyalty.service.LoyaltyService;
import static com.carenest.loyalty.dao.LoyaltyDAO.rows;
import static com.carenest.loyalty.dao.LoyaltyDAO.update;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;

/** Writes affecting both tables lock the booking first, including concurrent IPN and browser returns. */
public class PaymentDAO {
    public enum Outcome { PAID, SEARCHING, ALREADY_PAID, REFUND, REJECTED }

    public static void expirePending() throws SQLException {
        try (var c = DbContext.getConnection()) {
            // An older server may still have inserted a pending link while the upgrade was rolling out.
            update(c, "UPDATE Payments SET expires_at=NOW()+INTERVAL 15 MINUTE WHERE status='PENDING' AND expires_at IS NULL LIMIT 100");
            update(c, "UPDATE Payments SET status='EXPIRED' WHERE status='PENDING' AND expires_at<=NOW() LIMIT 100");
        }
    }

    public static LocalDateTime pendingUntil(Connection c, int id) throws SQLException {
        var pending = rows(c, """
                SELECT expires_at FROM Payments WHERE booking_id=? AND status='PENDING' AND expires_at>NOW()
                ORDER BY expires_at DESC LIMIT 1
                """, id);
        return pending.isEmpty() ? null : (LocalDateTime) pending.get(0).get("expires_at");
    }

    /** Caller holds the booking lock. Recheck against DB time even between scheduler ticks. */
    public static boolean canChangePayment(Connection c, int id) throws SQLException {
        return !rows(c, """
                SELECT booking_id FROM Bookings WHERE booking_id=? AND payment_status='UNPAID'
                  AND (payment_deadline_at IS NULL OR payment_deadline_at>NOW())
                  AND NOT EXISTS (SELECT 1 FROM Payments WHERE booking_id=?
                      AND (status='SUCCESS' OR (status='PENDING' AND (expires_at IS NULL OR expires_at>NOW()))))
                FOR UPDATE
                """, id, id).isEmpty();
    }

    public static void cancelPendingVnpay(int bookingId) throws SQLException {
        try (var c = DbContext.getConnection()) {
            update(c, "UPDATE Payments SET status='CANCELLED' WHERE booking_id=? AND channel='VNPAY' AND status='PENDING'", bookingId);
        }
    }

    public int createPayment(Payment p, String expectedStatus) throws SQLException {
        String sql = """
                INSERT INTO Payments (booking_id, payer_user_id, gateway_txn_ref, amount, channel, status, expires_at)
                SELECT booking_id, ?, ?, total_amount, ?, 'PENDING',
                       LEAST(COALESCE(payment_deadline_at, NOW()+INTERVAL 15 MINUTE), NOW()+INTERVAL 15 MINUTE)
                FROM Bookings WHERE booking_id=? AND total_amount=? AND payment_status='UNPAID'
                  AND booking_status=? AND booking_status IN ('PENDING_PAYMENT','IN_PROGRESS','WAIT_REPORT',
                        'PENDING_FINAL_PAYMENT','READY_TO_CHECKOUT')
                  AND (payment_deadline_at IS NULL OR payment_deadline_at>NOW())
                """;
        try (var c = DbContext.getConnection()) {
            c.setAutoCommit(false);
            try (var ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                int id = p.getBookingId();
                if (rows(c, "SELECT booking_id FROM Bookings WHERE booking_id=? FOR UPDATE", id).isEmpty()) {
                    c.rollback();
                    return -1;
                }
                if ("VNPAY".equals(p.getChannel())) {
                    update(c, "UPDATE Payments SET status='CANCELLED' WHERE booking_id=? AND channel='VNPAY' AND status='PENDING'", id);
                }
                if (!canChangePayment(c, id)) {
                    c.rollback();
                    return -1;
                }
                ps.setInt(1, p.getPayerUserId());
                ps.setString(2, p.getGatewayTxnRef());
                ps.setString(3, p.getChannel());
                ps.setInt(4, id);
                ps.setBigDecimal(5, p.getAmount());
                ps.setString(6, expectedStatus);
                if (ps.executeUpdate() != 1) {
                    c.rollback();
                    return -1;
                }
                try (var keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Missing payment ID");
                    p.setPaymentId(keys.getInt(1));
                }
                p.setExpiresAt((LocalDateTime) rows(c, "SELECT expires_at FROM Payments WHERE payment_id=?",
                        p.getPaymentId()).get(0).get("expires_at"));
                c.commit();
                return p.getPaymentId();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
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

    /** A signed success can arrive after link expiry. Always reconcile against the locked price and state. */
    public Outcome confirmPayment(Payment p) throws SQLException {
        try (var c = DbContext.getConnection()) {
            c.setAutoCommit(false);
            try {
                Outcome result = confirm(c, p);
                if (result == Outcome.REJECTED) c.rollback();
                else c.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    private Outcome confirm(Connection c, Payment p) throws SQLException {
        int id = p.getBookingId();
        var orders = rows(c, """
                SELECT booking_status, payment_status, total_amount, booking_code,
                       (booking_mode='INSTANT' OR start_time<=NOW()) AS instant,
                       (payment_deadline_at IS NOT NULL AND payment_deadline_at<=NOW()) AS overdue
                FROM Bookings WHERE booking_id=? FOR UPDATE
                """, id);
        if (orders.isEmpty()) return Outcome.REJECTED;
        var order = orders.get(0);
        String status = (String) order.get("booking_status");
        var attempts = rows(c, """
                SELECT payment_id, status, channel FROM Payments
                WHERE booking_id=? AND gateway_txn_ref=? AND amount=? FOR UPDATE
                """, id, p.getGatewayTxnRef(), p.getAmount());
        if (attempts.size() != 1) return Outcome.REJECTED;
        var attempt = attempts.get(0);
        String state = (String) attempt.get("status");
        boolean online = "VNPAY".equals(attempt.get("channel"));
        if ("REFUND_REQUIRED".equals(state)) return Outcome.REFUND;
        if ("SUCCESS".equals(state)) {
            return "CANCELLED".equals(status) ? Outcome.REFUND : Outcome.ALREADY_PAID;
        }
        if (!"PENDING".equals(state) && !(online && "EXPIRED".equals(state))) return Outcome.REJECTED;

        boolean cancelled = "CANCELLED".equals(status);
        boolean timeout = "PENDING_PAYMENT".equals(status) && ((Number) order.get("overdue")).intValue() == 1;
        boolean matches = "UNPAID".equals(order.get("payment_status"))
                && p.getAmount().compareTo((BigDecimal) order.get("total_amount")) == 0;
        if (!online && (!matches || !"PENDING_FINAL_PAYMENT".equals(status))) return Outcome.REJECTED;
        if (!matches || "COMPLETED".equals(status)) {
            // A different attempt was paid or the customer redeemed points after the old link expired.
            // Preserve the current booking and flag this receipt separately for manual reconciliation.
            update(c, "UPDATE Payments SET status='REFUND_REQUIRED', paid_at=NOW() WHERE payment_id=?",
                    attempt.get("payment_id"));
            update(c, """
                    INSERT INTO Notifications(user_id, booking_id, noti_type, title, message)
                    SELECT user_id, ?, 'PAYMENT_REFUND_REQUIRED', 'Cần đối soát giao dịch VNPay', ?
                    FROM Users WHERE role='STAFF' AND status='ACTIVE' AND is_blocked=0
                    """, id, "Đơn " + order.get("booking_code") + " đã thay đổi hoặc đã thanh toán. Kiểm tra hoàn "
                    + p.getAmount().toPlainString() + "đ cho giao dịch " + p.getGatewayTxnRef() + ".");
            return Outcome.REFUND;
        }

        update(c, "UPDATE Payments SET status='SUCCESS', paid_at=NOW() WHERE payment_id=?", attempt.get("payment_id"));
        if (cancelled || timeout) {
            if (timeout) {
                update(c, """
                        UPDATE Bookings SET booking_status='CANCELLED', cancelled_at=NOW(),
                            cancel_reason='PAYMENT_TIMEOUT' WHERE booking_id=?
                        """, id);
                LoyaltyService.settle(c, LoyaltyService.Source.BOOKING, id);
            }
            update(c, """
                    UPDATE Bookings SET payment_status='REFUND_REQUIRED', gateway_paid=gateway_paid+?,
                        payment_deadline_at=NULL WHERE booking_id=?
                    """, p.getAmount(), id);
            return Outcome.REFUND;
        }

        String next = status;
        boolean search = false;
        if ("PENDING_PAYMENT".equals(status)) {
            search = ((Number) order.get("instant")).intValue() == 1;
            next = search ? "SEARCHING_CAREGIVER" : "WAIT_CAREGIVER_ACCEPT";
        } else if ("PENDING_FINAL_PAYMENT".equals(status)) {
            next = "READY_TO_CHECKOUT";
        }
        update(c, """
                UPDATE Bookings SET payment_status='PAID', gateway_paid=gateway_paid+?,
                    payment_deadline_at=NULL, booking_status=?,
                    search_expires_at=IF(?, TIMESTAMPADD(MINUTE, COALESCE(
                        (SELECT rule_value FROM SystemRules WHERE rule_key='INSTANT_SEARCH_TIMEOUT_MIN'),15), NOW()),
                        search_expires_at)
                WHERE booking_id=?
                """, p.getAmount(), next, search, id);
        if ("READY_TO_CHECKOUT".equals(next)) LoyaltyService.completeClosedShift(c, id);
        return search ? Outcome.SEARCHING : Outcome.PAID;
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
