package com.carenest.loyalty.service;

import com.carenest.common.DbContext;
import com.carenest.payment.dao.PaymentDAO;
import static com.carenest.loyalty.dao.LoyaltyDAO.*;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public final class LoyaltyService {

    private LoyaltyService() {
    }
    public static final List<String> KEYS = List.of("LOYALTY_ENABLED", "LOYALTY_EARN_UNIT",
            "LOYALTY_REDEEM_STEP", "LOYALTY_REDEEM_VALUE", "LOYALTY_MAX_DISCOUNT_PCT");

    public record Rules(int enabled, int unit, int step, int value, int cap) {

        public Rules     {
            if (enabled < 0 || enabled > 1 || unit < 1 || step < 1 || value < 1 || cap < 1 || cap > 100
                    || value > (long) unit * step) {
                throw new IllegalArgumentException("Kiểm tra tỷ lệ thưởng, các số nguyên dương và giới hạn 1–100%.");
            }
        }

        public int[] values() {
            return new int[]{enabled, unit, step, value, cap};
        }

        public int maximum(int available, BigDecimal price) {
            long steps = price.multiply(BigDecimal.valueOf(cap)).movePointLeft(2)
                    .divideToIntegralValue(BigDecimal.valueOf(value)).longValueExact();
            return (int) Math.min(available / step, steps) * step;
        }

        public Map<String, Object> display(int available) {
            return Map.of("enabled", enabled == 1, "unit", unit, "step", step, "value", value,
                    "cap", cap, "balance", available, "equivalent", (long) (available / step) * value);
        }
    }

    public static Rules rules(Connection c, boolean lock) throws SQLException {
        var values = new HashMap<String, Integer>();
        for (var row : rows(c, "SELECT rule_key,rule_value FROM SystemRules WHERE rule_key LIKE 'LOYALTY%'"
                + (lock ? " FOR SHARE" : ""))) {
            String key = (String) row.get("rule_key");
            if (KEYS.contains(key)) {
                values.put(key, Integer.parseInt(row.get("rule_value").toString()));
            }
        }
        if (values.size() != KEYS.size()) {
            throw new SQLException("Missing Loyalty settings");
        }
        return new Rules(values.get(KEYS.get(0)), values.get(KEYS.get(1)), values.get(KEYS.get(2)),
                values.get(KEYS.get(3)), values.get(KEYS.get(4)));
    }

    public static void save(Rules rules) throws SQLException {
        try (var c = DbContext.getConnection()) {
            c.setAutoCommit(false);
            try {
                int[] values = rules.values();
                for (int i = 0; i < KEYS.size(); i++) {
                    update(c, "UPDATE SystemRules SET rule_value=? WHERE rule_key=?", values[i], KEYS.get(i));
                }
                if (!rules.equals(rules(c, true))) {
                    throw new SQLException("Settings update failed");
                }
                c.commit();
            } catch (RuntimeException | SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public enum Source {
        BOOKING("Bookings", "booking_id", "payer_user_id", "booking_status", "COMPLETED"),
        DEVICE("DeviceOrders", "device_order_id", "customer_id", "order_status", "DELIVERED");

        final String table, key, owner, status, done;

        Source(String table, String key, String owner, String status, String done) {
            this.table = table;
            this.key = key;
            this.owner = owner;
            this.status = status;
            this.done = done;
        }

        String where() {
            return " WHERE " + key + "=?";
        }
    }

    public record Choice(int customer, int points, long discount) {

    }

    /**
     * Lock the order before locking its owner's balance. NULL unit identifies
     * pre-program orders.
     */
    public static BigDecimal checkout(Connection c, Source source, int id, Choice choice, boolean creating)
            throws SQLException {
        boolean booking = source == Source.BOOKING;
        var order = rows(c, "SELECT * FROM " + source.table + source.where() + " FOR UPDATE", id).get(0);
        int owner = (int) order.get(source.owner);
        var price = (BigDecimal) order.get("total_amount");
        if (choice.customer() != owner || !"UNPAID".equals(order.get("payment_status"))
                || (int) order.get("points_used") != 0) {
            throw invalid();
        }
        Rules rules = rules(c, true);
        int unit = rules.enabled == 1 ? rules.unit : 0;
        if (!creating) {
            if (!booking || !Set.of("PENDING_PAYMENT", "PENDING_FINAL_PAYMENT").contains(order.get(source.status))
                    || order.get("loyalty_unit") == null || (int) order.get("loyalty_unit") == 0
                    || !PaymentDAO.canChangePayment(c, id)) {
                throw invalid();
            }
            unit = (int) order.get("loyalty_unit");
        }
        int points = choice.points;
        long discount = 0;
        if (points != 0) {
            if (rules.enabled == 0 || points < 0 || points != rules.maximum(balance(c, owner, true), price)) {
                throw invalid();
            }
            discount = (long) (points / rules.step) * rules.value;
            if (discount != choice.discount) {
                throw invalid();
            }
        }
        var net = price.subtract(BigDecimal.valueOf(discount));
        long earned = unit == 0 ? 0 : net.divideToIntegralValue(BigDecimal.valueOf(unit)).longValueExact();
        if (earned > Integer.MAX_VALUE) {
            throw invalid();
        }
        boolean prepay = (booking ? "PAY_NOW" : "BANK_TRANSFER").equals(order.get("payment_method"));
        String deadline = creating && prepay && net.signum() > 0
                ? ", payment_deadline_at=DATE_ADD(NOW(), INTERVAL 15 MINUTE)" : "";
        // Waiting for the customer balance lock may have carried us past the payment deadline.
        String withinDeadline = creating ? "" : " AND (payment_deadline_at IS NULL OR payment_deadline_at>NOW())";
        if (update(c, "UPDATE " + source.table + " SET loyalty_unit=?, points_used=?, points_discount=?, "
                + "expected_points=?, total_amount=?" + deadline + source.where() + withinDeadline,
                unit, points, discount, earned, net, id) != 1) {
            throw invalid();
        }
        if (points > 0) {
            change(c, source, id, owner, "REDEEM", -points, BigDecimal.valueOf(discount), 1);
            if (net.signum() == 0) {
                if (!booking) {
                    update(c, "UPDATE DeviceOrders SET payment_status='PAID', paid_at=NOW() WHERE device_order_id=?", id);
                } else if ("PENDING_FINAL_PAYMENT".equals(order.get(source.status))) {
                    update(c, "UPDATE Bookings SET payment_status='PAID', booking_status='READY_TO_CHECKOUT' WHERE booking_id=?", id);
                    completeClosedShift(c, id);
                }
            }
        }
        return net;
    }

    public static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Điểm, giá hoặc trạng thái thanh toán đã thay đổi. Vui lòng kiểm tra lại.");
    }

    /**
     * A Staff force-close may have recorded checkout before final payment.
     */
    public static void completeClosedShift(Connection c, int id) throws SQLException {
        if (update(c, """
            UPDATE Bookings SET booking_status='COMPLETED',
              caregiver_payout=ROUND((total_amount+points_discount)*(100-COALESCE(
                (SELECT rule_value FROM SystemRules WHERE rule_key='CAREGIVER_COMMISSION_PCT'),20))/100,2)
            WHERE booking_id=? AND booking_status='READY_TO_CHECKOUT' AND payment_status='PAID' AND checkout_time IS NOT NULL
            """, id) == 1) {
            settle(c, Source.BOOKING, id);
        }
    }

    /**
     * Called in the same transaction as the state change, including staff
     * actions.
     */
    public static void settle(Connection c, Source source, int id) throws SQLException {
        var row = rows(c, "SELECT * FROM " + source.table + source.where() + " FOR UPDATE", id).get(0);
        if (row.get("loyalty_unit") == null) {
            return;
        }
        int owner = (int) row.get(source.owner);
        String status = (String) row.get(source.status);
        if (source.done.equals(status) && "PAID".equals(row.get("payment_status"))) {
            int earned = (int) row.get("expected_points");
            if (earned > 0) {
                change(c, source, id, owner, "EARN", earned, BigDecimal.ZERO, 1);
            }
        } else if (Set.of("CANCELLED", "REJECTED").contains(status)) {
            int used = (int) row.get("points_used");
            int cycle = (int) row.getOrDefault("loyalty_cycle", 1);
            if (used > 0) {
                change(c, source, id, owner, "REFUND", used, (BigDecimal) row.get("points_discount"), cycle);
            }
        }
    }

    public static boolean restore(Connection c, int id) throws SQLException {
        var row = rows(c, "SELECT * FROM Bookings WHERE booking_id=? FOR UPDATE", id).get(0);
        int used = (int) row.get("points_used");
        if (used == 0) {
            return true;
        }
        int owner = (int) row.get("payer_user_id");
        if (balance(c, owner, true) < used) {
            return false;
        }
        int cycle = (int) row.get("loyalty_cycle") + 1;
        update(c, "UPDATE Bookings SET loyalty_cycle=? WHERE booking_id=?", cycle, id);
        change(c, Source.BOOKING, id, owner, "REDEEM", -used, (BigDecimal) row.get("points_discount"), cycle);
        return true;
    }

    private static void change(Connection c, Source source, int id, int owner, String type, int delta,
            BigDecimal amount, int cycle) throws SQLException {
        if (c.getAutoCommit()) {
            throw new SQLException("Loyalty requires a transaction");
        }
        int before = balance(c, owner, true);
        if (!rows(c, "SELECT transaction_id FROM LoyaltyTransactions" + source.where()
                + " AND transaction_type=? AND cycle_no=? FOR UPDATE", id, type, cycle).isEmpty()) {
            return;
        }
        long after = (long) before + delta;
        if (after < 0 || after > Integer.MAX_VALUE) {
            throw new SQLException("Invalid loyalty balance");
        }
        update(c, "UPDATE Users SET loyalty_points=? WHERE user_id=?", after, owner);
        String label = switch (type) {
            case "EARN" ->
                "Tích điểm khi hoàn thành đơn";
            case "REFUND" ->
                "Hoàn điểm khi hủy đơn";
            default ->
                cycle == 1 ? "Sử dụng điểm" : "Khôi phục đơn đã sử dụng điểm";
        };
        update(c, "INSERT INTO LoyaltyTransactions(user_id," + source.key
                + ",transaction_type,points_change,balance_after,amount_value,cycle_no,description) VALUES(?,?,?,?,?,?,?,?)",
                owner, id, type, delta, after, amount, cycle, label);
    }
}
