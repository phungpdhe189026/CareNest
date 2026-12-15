package com.carenest.device.dao;

import com.carenest.common.DbContext;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Inventory and single-device orders. All state transitions lock the order first. */
public class DeviceOrderDAO {
    public Map<String, Object> getProduct() throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            return one(c, "SELECT device_name, model, sale_price FROM Devices "
                    + "WHERE status = 'AVAILABLE' ORDER BY import_date, device_id LIMIT 1");
        }
    }

    public List<Map<String, Object>> getInventory() throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            return rows(c, "SELECT device_id, device_code, device_name, model, sale_price, status, import_date, notes "
                    + "FROM Devices ORDER BY import_date, device_id");
        }
    }

    public List<Map<String, Object>> getOrders(Integer customerId) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            String sql = "SELECT o.*, d.device_code FROM DeviceOrders o "
                    + "LEFT JOIN Devices d ON d.device_id = o.device_id ";
            return customerId == null ? rows(c, sql + "ORDER BY o.created_at DESC, o.device_order_id DESC")
                    : rows(c, sql + "WHERE o.customer_id = ? ORDER BY o.created_at DESC, o.device_order_id DESC", customerId);
        }
    }

    public Map<String, Object> getOrder(int id) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            return one(c, "SELECT * FROM DeviceOrders WHERE device_order_id = ?", id);
        }
    }

    public void importDevices(int staffId, int quantity, String name, String model,
                              BigDecimal price, LocalDate date, String notes) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            // Keep the lock through commit so parallel imports cannot allocate the same device codes.
            Map<String, Object> lock = one(c, "SELECT GET_LOCK('carenest_device_import', 5) AS acquired");
            if (lock == null || !(lock.get("acquired") instanceof Number n) || n.intValue() != 1) {
                throw new IllegalStateException("Kho đang được cập nhật. Vui lòng thử lại.");
            }
            try {
                c.setAutoCommit(false);
                Map<String, Object> product = one(c, "SELECT device_name, model FROM Devices ORDER BY import_date, device_id LIMIT 1");
                if (product != null) {
                    name = (String) product.get("device_name");
                    model = (String) product.get("model");
                }
                Map<String, Object> last = one(c, "SELECT COALESCE(MAX(CAST(SUBSTRING(device_code, 4) AS UNSIGNED)), 0) AS last_code "
                        + "FROM Devices WHERE device_code REGEXP '^DEV[0-9]{1,18}$'");
                long lastCode = ((Number) last.get("last_code")).longValue();
                insertDevices(c, lastCode, staffId, quantity, name, model, price, date, notes);
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            } finally {
                one(c, "SELECT RELEASE_LOCK('carenest_device_import') AS released");
            }
        }
    }

    private void insertDevices(Connection c, long lastCode, int staffId, int quantity, String name, String model,
                               BigDecimal price, LocalDate date, String notes) throws SQLException {
        String sql = "INSERT INTO Devices (device_code, device_name, model, sale_price, import_date, created_by, notes) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= quantity; i++) {
                String code = String.format(Locale.ROOT, "DEV%05d", lastCode + i);
                bind(ps, code, name, model, price, java.sql.Date.valueOf(date), staffId, notes);
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            if (results.length != quantity) throw new SQLException("Incomplete device import");
            for (int result : results) {
                if (result != 1 && result != Statement.SUCCESS_NO_INFO) throw new SQLException("Failed device import");
            }
        }
    }

    public int createOrder(int customerId, String receiver, String phone, String address, String note,
                           String method) throws SQLException {
        // The price and product snapshot are selected by the backend; device_id remains NULL.
        String sql = "INSERT INTO DeviceOrders (order_code, customer_id, device_name, model, total_amount, "
                + "receiver_name, receiver_phone, delivery_address, note, payment_method) "
                + "SELECT ?, ?, device_name, model, sale_price, ?, ?, ?, ?, ? FROM Devices "
                + "WHERE status = 'AVAILABLE' ORDER BY import_date, device_id LIMIT 1";
        try (Connection c = DbContext.getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, "DO-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase(Locale.ROOT),
                    customerId, receiver, phone, address, note, method);
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Thiết bị hiện đã hết hàng.");
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
            throw new SQLException("Missing generated device order ID");
        }
    }

    public void transition(int id, int actorId, boolean staff, String action) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            c.setAutoCommit(false);
            try {
                Map<String, Object> order = one(c, "SELECT * FROM DeviceOrders WHERE device_order_id = ? FOR UPDATE", id);
                if (order == null || (!staff && ((Number) order.get("customer_id")).intValue() != actorId)) {
                    throw new IllegalArgumentException("Không tìm thấy đơn hàng.");
                }
                String state = (String) order.get("order_status");
                String payment = (String) order.get("payment_status");
                if (!staff && (!"cancel".equals(action) || !"PENDING".equals(state) || !"UNPAID".equals(payment))) {
                    throw new IllegalStateException("Bạn chỉ được hủy đơn đang chờ xác nhận và chưa thanh toán.");
                }
                switch (action) {
                    case "confirm" -> {
                        require(staff && "PENDING".equals(state) && "UNPAID".equals(payment));
                        Map<String, Object> device = one(c, "SELECT device_id FROM Devices WHERE status = 'AVAILABLE' "
                                + "AND device_name = ? AND model = ? ORDER BY import_date, device_id LIMIT 1 FOR UPDATE",
                                order.get("device_name"), order.get("model"));
                        if (device == null) throw new IllegalStateException("Hết hàng: đơn vẫn chờ xác nhận, chưa tạo thanh toán.");
                        update(c, "UPDATE Devices SET status = 'RESERVED' WHERE device_id = ? AND status = 'AVAILABLE'", device.get("device_id"));
                        update(c, "UPDATE DeviceOrders SET device_id = ?, staff_id = ?, order_status = 'CONFIRMED' WHERE device_order_id = ?",
                                device.get("device_id"), actorId, id);
                    }
                    case "receive_cod" -> {
                        require(staff && "CONFIRMED".equals(state) && "UNPAID".equals(payment) && "COD".equals(order.get("payment_method")));
                        update(c, "UPDATE DeviceOrders SET payment_status = 'PAID', paid_at = NOW(), staff_id = ? WHERE device_order_id = ?", actorId, id);
                    }
                    case "complete" -> {
                        require(staff && "CONFIRMED".equals(state) && "PAID".equals(payment));
                        requireReserved(c, order);
                        update(c, "UPDATE DeviceOrders SET order_status = 'DELIVERED', delivered_at = NOW(), staff_id = ? WHERE device_order_id = ?", actorId, id);
                        update(c, "UPDATE Devices SET status = 'SOLD' WHERE device_id = ?", order.get("device_id"));
                    }
                    case "reject" -> {
                        require(staff && "PENDING".equals(state) && "UNPAID".equals(payment));
                        update(c, "UPDATE DeviceOrders SET order_status = 'REJECTED', staff_id = ? WHERE device_order_id = ?", actorId, id);
                    }
                    case "cancel", "expire" -> {
                        require(("PENDING".equals(state) || "CONFIRMED".equals(state)) && ("UNPAID".equals(payment) || "PAID".equals(payment)));
                        if ("expire".equals(action)) {
                            require(staff && "CONFIRMED".equals(state) && "UNPAID".equals(payment) && !"COD".equals(order.get("payment_method")));
                            Map<String, Object> expired = one(c, "SELECT device_order_id FROM DeviceOrders WHERE device_order_id = ? "
                                    + "AND updated_at < DATE_SUB(NOW(), INTERVAL 24 HOUR)", id);
                            if (expired == null) throw new IllegalStateException("Đơn chưa quá hạn thanh toán 24 giờ.");
                        }
                        if ("CONFIRMED".equals(state)) requireReserved(c, order);
                        update(c, "UPDATE DeviceOrders SET order_status = 'CANCELLED', "
                                + "payment_status = CASE WHEN payment_status = 'PAID' THEN 'REFUND_REQUIRED' ELSE payment_status END "
                                + (staff ? ", staff_id = ? " : "") + "WHERE device_order_id = ?",
                                staff ? new Object[]{actorId, id} : new Object[]{id});
                        if (order.get("device_id") != null) {
                            update(c, "UPDATE Devices SET status = 'AVAILABLE' WHERE device_id = ?", order.get("device_id"));
                        }
                    }
                    case "refund" -> {
                        require(staff && "CANCELLED".equals(state) && "REFUND_REQUIRED".equals(payment));
                        update(c, "UPDATE DeviceOrders SET payment_status = 'REFUNDED_EXTERNAL', staff_id = ? WHERE device_order_id = ?", actorId, id);
                    }
                    default -> throw new IllegalArgumentException("Thao tác không hợp lệ.");
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private void requireReserved(Connection c, Map<String, Object> order) throws SQLException {
        Map<String, Object> device = one(c, "SELECT status FROM Devices WHERE device_id = ? FOR UPDATE", order.get("device_id"));
        if (device == null || !"RESERVED".equals(device.get("status"))) {
            throw new IllegalStateException("Trạng thái thiết bị không phù hợp. Vui lòng kiểm tra kho.");
        }
    }

    private static void require(boolean valid) {
        if (!valid) throw new IllegalStateException("Đơn hàng đã thay đổi hoặc không cho phép thao tác này. Vui lòng tải lại.");
    }

    private static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
    }

    private static void update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            if (ps.executeUpdate() != 1) throw new SQLException("Concurrent device/order update");
        }
    }

    private static Map<String, Object> one(Connection c, String sql, Object... args) throws SQLException {
        List<Map<String, Object>> result = rows(c, sql, args);
        return result.isEmpty() ? null : result.get(0);
    }

    private static List<Map<String, Object>> rows(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                List<Map<String, Object>> result = new ArrayList<>();
                ResultSetMetaData columns = rs.getMetaData();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= columns.getColumnCount(); i++) {
                        // MySQL DATETIME represents local wall time. Keep it independent of the JVM time zone.
                        Object value = switch (columns.getColumnType(i)) {
                            case Types.TIMESTAMP -> rs.getObject(i, LocalDateTime.class);
                            case Types.DATE -> rs.getDate(i);
                            default -> rs.getObject(i);
                        };
                        row.put(columns.getColumnLabel(i), value);
                    }
                    result.add(row);
                }
                return result;
            }
        }
    }
}
