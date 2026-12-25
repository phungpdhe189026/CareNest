package com.carenest.device.dao;

import com.carenest.loyalty.service.LoyaltyService;
import static com.carenest.loyalty.service.LoyaltyService.Source.DEVICE;
import com.carenest.common.DbContext;
import com.carenest.common.util.Pagination;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Locks inventory during checkout and the order header before each transition.
 */
public class DeviceOrderDAO {

    public boolean checkoutReady() throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            return hasItems(c);
        }
    }

    private boolean hasItems(Connection c) throws SQLException {
        return one(c, "SELECT 1 AS ready FROM information_schema.tables WHERE table_schema = DATABASE() "
                + "AND table_name = 'DeviceOrderItems' AND (SELECT COUNT(*) FROM information_schema.columns "
                + "WHERE table_schema = DATABASE() AND table_name = 'DeviceOrders' "
                + "AND column_name IN ('quantity','transfer_reported_at')) = 2") != null;
    }

    public String defaultAddress(int userId) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            var row = one(c, "SELECT address FROM CareRecipients WHERE elderly_user_id = ? "
                    + "AND is_blocked = 0 ORDER BY recipient_id LIMIT 1", userId);
            return row == null ? "" : (String) row.get("address");
        }
    }

    public Map<String, Object> getProduct() throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            // Sell the oldest available price batch. Never combine different unit prices.
            return one(c, "SELECT device_name, model, sale_price, COUNT(*) OVER "
                    + "(PARTITION BY device_name, model, sale_price, status) AS stock, status FROM Devices "
                    + "ORDER BY status = 'AVAILABLE' DESC, import_date, device_id LIMIT 1");
        }
    }

    public record InventoryPage(Pagination pagination, Map<String, Object> counts,
            List<Map<String, Object>> rows, Map<String, Object> selected,
            Map<String, Object> stockProduct) {

    }

    public InventoryPage getInventory(String search, String status, int requestedPage, Integer viewId,
            boolean importing) throws SQLException {
        String keyword = search.toLowerCase(Locale.ROOT);
        String filter = "(? = '' OR status = ?) AND (? = '' "
                + "OR LOCATE(?, LOWER(device_code) COLLATE utf8mb4_bin) > 0 "
                + "OR LOCATE(?, LOWER(device_name) COLLATE utf8mb4_bin) > 0 "
                + "OR LOCATE(?, LOWER(model) COLLATE utf8mb4_bin) > 0)";
        String select = "SELECT device_id, device_code, device_name, model, sale_price, status, import_date, notes "
                + "FROM Devices WHERE " + filter;
        try (Connection c = DbContext.getConnection()) {
            var counts = one(c, "SELECT COUNT(*) AS total, COUNT(CASE WHEN " + filter + " THEN 1 END) AS matched, "
                    + "COUNT(CASE WHEN status = 'AVAILABLE' THEN 1 END) AS available, "
                    + "COUNT(CASE WHEN status = 'RESERVED' THEN 1 END) AS reserved_count, "
                    + "COUNT(CASE WHEN status = 'SOLD' THEN 1 END) AS sold FROM Devices",
                    status, status, keyword, keyword, keyword, keyword);
            var pagination = new Pagination(requestedPage, ((Number) counts.get("matched")).intValue());
            var items = rows(c, select + " ORDER BY import_date, device_id LIMIT ? OFFSET ?",
                    status, status, keyword, keyword, keyword, keyword, Pagination.PAGE_SIZE, pagination.getOffset());
            var selected = viewId == null ? null : one(c, select + " AND device_id = ?",
                    status, status, keyword, keyword, keyword, keyword, viewId);
            var product = importing ? firstStockProduct(c) : null;
            return new InventoryPage(pagination, counts, items, selected, product);
        }
    }

    private Map<String, Object> firstStockProduct(Connection c) throws SQLException {
        // The first recorded product stays fixed even if a later import is backdated.
        return one(c, "SELECT device_name, model, sale_price FROM Devices ORDER BY device_id LIMIT 1");
    }

    public long getAvailableDeviceCount() throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            return ((Number) one(c, "SELECT COUNT(*) AS available FROM Devices WHERE status = 'AVAILABLE'")
                    .get("available")).longValue();
        }
    }

    public List<Map<String, Object>> getOrders(Integer customerId) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            if (customerId == null && hasItems(c)) {
                return rows(c, "SELECT o.*, (SELECT GROUP_CONCAT(d.device_code ORDER BY d.device_id SEPARATOR ', ') "
                        + "FROM DeviceOrderItems i JOIN Devices d ON d.device_id = i.device_id "
                        + "WHERE i.device_order_id = o.device_order_id) AS device_codes "
                        + "FROM DeviceOrders o ORDER BY o.created_at DESC, o.device_order_id DESC");
            }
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

    public void importDevices(int managerId, int quantity, String name, String model,
            BigDecimal price, LocalDate date, String notes) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            // Keep the lock through commit so parallel imports cannot allocate the same device codes.
            Map<String, Object> lock = one(c, "SELECT GET_LOCK('carenest_device_import', 5) AS acquired");
            if (lock == null || !(lock.get("acquired") instanceof Number n) || n.intValue() != 1) {
                throw new IllegalStateException("Kho đang được cập nhật. Vui lòng thử lại.");
            }
            try {
                c.setAutoCommit(false);
                // Recheck under the import lock in case another manager filled the empty warehouse.
                var product = firstStockProduct(c);
                if (product == null) {
                    if (name == null || model == null || price == null) {
                        throw new IllegalArgumentException("Lần nhập đầu cần có tên thiết bị, model và giá bán.");
                    }
                } else {
                    BigDecimal fixedPrice = (BigDecimal) product.get("sale_price");
                    if (price != null && (!product.get("device_name").equals(name)
                            || !product.get("model").equals(model) || fixedPrice.compareTo(price) != 0)) {
                        throw new IllegalStateException("Kho đã có thông tin thiết bị khác. Vui lòng kiểm tra lại trước khi nhập.");
                    }
                    name = (String) product.get("device_name");
                    model = (String) product.get("model");
                    price = fixedPrice;
                }
                Map<String, Object> last = one(c, "SELECT COALESCE(MAX(CAST(SUBSTRING(device_code, 4) AS UNSIGNED)), 0) AS last_code "
                        + "FROM Devices WHERE device_code REGEXP '^DEV[0-9]{1,18}$'");
                long lastCode = ((Number) last.get("last_code")).longValue();
                insertDevices(c, lastCode, managerId, quantity, name, model, price, date, notes);
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            } finally {
                one(c, "SELECT RELEASE_LOCK('carenest_device_import') AS released");
            }
        }
    }

    private void insertDevices(Connection c, long lastCode, int managerId, int quantity, String name, String model,
            BigDecimal price, LocalDate date, String notes) throws SQLException {
        String sql = "INSERT INTO Devices (device_code, device_name, model, sale_price, import_date, created_by, notes) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= quantity; i++) {
                String code = String.format(Locale.ROOT, "DEV%05d", lastCode + i);
                bind(ps, code, name, model, price, java.sql.Date.valueOf(date), managerId, notes);
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            if (results.length != quantity) {
                throw new SQLException("Incomplete device import");
            }
            for (int result : results) {
                if (result != 1 && result != Statement.SUCCESS_NO_INFO) {
                    throw new SQLException("Failed device import");
                }
            }
        }
    }

    public int createOrder(int customerId, String checkoutToken, Map<String, Object> quote, int quantity,
            String receiver, String phone, String address, String note,
            String method, LoyaltyService.Choice choice) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Lock the buyer before inventory and loyalty updates.
                require(one(c, "SELECT user_id FROM Users WHERE user_id = ? FOR UPDATE", customerId) != null);
                var stock = rows(c, "SELECT device_id, device_name, model, sale_price FROM Devices "
                        + "WHERE status = 'AVAILABLE' AND device_name = ? AND model = ? AND sale_price = ? "
                        + "ORDER BY import_date, device_id LIMIT ? FOR UPDATE",
                        quote.get("device_name"), quote.get("model"), quote.get("sale_price"), quantity);
                if (stock.size() != quantity) {
                    throw new IllegalStateException("Giá hoặc tồn kho đã thay đổi. Vui lòng kiểm tra lại trước khi đặt.");
                }
                var product = stock.get(0);
                BigDecimal total = ((BigDecimal) product.get("sale_price")).multiply(BigDecimal.valueOf(quantity));
                if (total.precision() > 12) {
                    throw new IllegalArgumentException("Tổng tiền quá lớn. Vui lòng giảm số lượng.");
                }
                String sql = "INSERT INTO DeviceOrders (order_code, customer_id, device_name, model, quantity, "
                        + "total_amount, receiver_name, receiver_phone, delivery_address, note, payment_method) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                int id;
                try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    // order_code is required and unique even before MySQL assigns the ID.
                    bind(ps, "TMP-" + checkoutToken, customerId, product.get("device_name"), product.get("model"),
                            quantity, total, receiver, phone, address, note, method);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException("Missing generated device order ID");
                        }
                        id = rs.getInt(1);
                    }
                }
                String orderCode = String.format(Locale.ROOT, "DO%06d", id);
                update(c, "UPDATE DeviceOrders SET order_code = ? WHERE device_order_id = ?", orderCode, id);
                LoyaltyService.checkout(c, DEVICE, id, choice, true);
                reserve(c, id, stock);
                c.commit();
                return id;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    private void reserve(Connection c, int id, List<Map<String, Object>> devices) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO DeviceOrderItems (device_order_id, device_id) VALUES (?, ?)")) {
            for (var row : devices) {
                bind(ps, id, row.get("device_id"));
                ps.addBatch();
            }
            ps.executeBatch();
        }
        moveStock(c, id, devices.size(), "AVAILABLE", "RESERVED");
    }

    private void moveStock(Connection c, int id, int quantity, String from, String to) throws SQLException {
        String sql = "UPDATE Devices d JOIN DeviceOrderItems i ON i.device_id = d.device_id "
                + "SET d.status = ? WHERE i.device_order_id = ? AND d.status = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, to, id, from);
            if (ps.executeUpdate() != quantity) {
                throw new IllegalStateException("Tồn kho đã thay đổi, vui lòng tải lại.");
            }
        }
    }

    /**
     * Locks the order so repeated return/IPN requests cannot record payment
     * twice.
     */
    public boolean recordOnlinePayment(int id, BigDecimal amount) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            c.setAutoCommit(false);
            try {
                Map<String, Object> order = one(c, "SELECT * FROM DeviceOrders WHERE device_order_id = ? FOR UPDATE", id);
                require(order != null && "BANK_TRANSFER".equals(order.get("payment_method"))
                        && ((BigDecimal) order.get("total_amount")).compareTo(amount) == 0);
                String payment = (String) order.get("payment_status");
                String nextPayment = onlinePaymentStatus((String) order.get("order_status"), payment);
                if (payment.equals(nextPayment)) {
                    c.commit();
                    return false;
                }
                update(c, "UPDATE DeviceOrders SET payment_status = ?, paid_at = NOW(), transfer_reported_at = NULL WHERE device_order_id = ?",
                        nextPayment, id);
                c.commit();
                return true;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public static String onlinePaymentStatus(String orderStatus, String paymentStatus) {
        if (List.of("PAID", "REFUND_REQUIRED", "REFUNDED_EXTERNAL").contains(paymentStatus)) {
            return paymentStatus;
        }
        require("UNPAID".equals(paymentStatus) && List.of("PENDING", "CONFIRMED", "CANCELLED", "REJECTED").contains(orderStatus));
        return "CANCELLED".equals(orderStatus) || "REJECTED".equals(orderStatus) ? "REFUND_REQUIRED" : "PAID";
    }

    public void expireUnpaid() throws SQLException {
        List<Map<String, Object>> due;
        try (Connection c = DbContext.getConnection()) {
            due = rows(c, "SELECT device_order_id FROM DeviceOrders WHERE payment_status='UNPAID' "
                    + "AND payment_deadline_at<=NOW() AND transfer_reported_at IS NULL "
                    + "AND order_status IN ('PENDING','CONFIRMED') LIMIT 100");
        }
        for (var order : due) {
            transition((int) order.get("device_order_id"), 0, true, "expire");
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
                int quantity = (int) order.get("quantity");
                boolean reported = order.get("transfer_reported_at") != null;
                boolean bank = "BANK_TRANSFER".equals(order.get("payment_method"));
                boolean pending = "PENDING".equals(state);
                boolean confirmed = "CONFIRMED".equals(state);
                boolean unpaid = "UNPAID".equals(payment);
                if ("expire".equals(action) && actorId == 0 && (!(pending || confirmed) || !unpaid || reported)) {
                    c.rollback();
                    return;
                }
                if (!staff && !("report_transfer".equals(action) || "cancel".equals(action) && pending && unpaid)) {
                    throw new SecurityException("Không có quyền cập nhật đơn.");
                }
                switch (action) {
                    case "report_transfer" -> {
                        require(!staff && bank && unpaid && !reported && (pending || confirmed));
                        // Check the deadline at write time, even if the form was opened before expiry.
                        try (PreparedStatement ps = c.prepareStatement(
                                "UPDATE DeviceOrders SET transfer_reported_at = NOW() WHERE device_order_id = ? "
                                + "AND (payment_deadline_at IS NULL OR payment_deadline_at > NOW())")) {
                            ps.setInt(1, id);
                            if (ps.executeUpdate() == 0) {
                                throw new IllegalStateException("Đơn hàng đã hết hạn thanh toán. "
                                        + "Nếu đã chuyển khoản, vui lòng liên hệ nhân viên để đối soát.");
                            }
                        }
                    }
                    case "unmatched_transfer" -> {
                        require(staff && confirmed && bank && unpaid && reported);
                        update(c, "UPDATE DeviceOrders SET transfer_reported_at = NULL, staff_id = ? "
                                + "WHERE device_order_id = ?", actorId, id);
                    }
                    case "confirm" -> {
                        require(staff && pending && (unpaid || "PAID".equals(payment)));
                        var items = rows(c, "SELECT d.device_id, d.status FROM DeviceOrderItems i "
                                + "JOIN Devices d ON d.device_id = i.device_id WHERE i.device_order_id = ? "
                                + "ORDER BY d.device_id FOR UPDATE", id);
                        // Legacy pending orders did not reserve inventory at checkout.
                        if (items.isEmpty() && quantity == 1) {
                            items = rows(c, "SELECT device_id FROM Devices WHERE status = 'AVAILABLE' "
                                    + "AND device_name = ? AND model = ? ORDER BY import_date, device_id LIMIT 1 FOR UPDATE",
                                    order.get("device_name"), order.get("model"));
                            if (items.isEmpty()) {
                                throw insufficientStock();
                            }
                            reserve(c, id, items);
                        } else {
                            if (items.size() != quantity || items.stream().anyMatch(i -> !"RESERVED".equals(i.get("status")))) {
                                throw insufficientStock();
                            }
                        }
                        update(c, "UPDATE DeviceOrders SET device_id = ?, staff_id = ?, order_status = 'CONFIRMED' WHERE device_order_id = ?",
                                items.get(0).get("device_id"), actorId, id);
                    }
                    case "verify_transfer", "receive_cod" -> {
                        require(staff && confirmed && unpaid && ("verify_transfer".equals(action)
                                ? bank && reported : "COD".equals(order.get("payment_method"))));
                        update(c, "UPDATE DeviceOrders SET payment_status = 'PAID', paid_at = NOW(), staff_id = ? WHERE device_order_id = ?", actorId, id);
                    }
                    case "complete" -> {
                        require(staff && "CONFIRMED".equals(state) && "PAID".equals(payment));
                        moveStock(c, id, quantity, "RESERVED", "SOLD");
                        update(c, "UPDATE DeviceOrders SET order_status = 'DELIVERED', delivered_at = NOW(), staff_id = ? WHERE device_order_id = ?", actorId, id);
                    }
                    case "cancel", "reject", "expire" -> {
                        require((pending || confirmed) && (unpaid || "PAID".equals(payment)) && !(reported && unpaid));
                        boolean reject = "reject".equals(action);
                        if (reject) {
                            require(staff && pending && unpaid);
                        }
                        if ("expire".equals(action)) {
                            require(staff && unpaid && bank);
                            require(one(c, "SELECT device_order_id FROM DeviceOrders WHERE device_order_id = ? "
                                    + "AND COALESCE(payment_deadline_at, DATE_ADD(created_at, INTERVAL 24 HOUR))<=NOW()", id) != null);
                        }
                        if (confirmed || one(c, "SELECT 1 FROM DeviceOrderItems WHERE device_order_id = ? LIMIT 1", id) != null) {
                            moveStock(c, id, quantity, "RESERVED", "AVAILABLE");
                        }
                        update(c, "UPDATE DeviceOrders SET order_status = ?, "
                                + "paid_at=IF(total_amount=0,NULL,paid_at), "
                                + "payment_status = IF(payment_status='PAID' AND total_amount>0,'REFUND_REQUIRED','UNPAID'), "
                                + "staff_id = COALESCE(?, staff_id) WHERE device_order_id = ?",
                                reject ? "REJECTED" : "CANCELLED", staff && actorId > 0 ? actorId : null, id);
                    }
                    case "refund" -> {
                        require(staff && ("CANCELLED".equals(state) || "REJECTED".equals(state)) && "REFUND_REQUIRED".equals(payment));
                        update(c, "UPDATE DeviceOrders SET payment_status = 'REFUNDED_EXTERNAL', staff_id = ? WHERE device_order_id = ?", actorId, id);
                    }
                    default ->
                        throw new IllegalArgumentException("Thao tác không hợp lệ.");
                }
                LoyaltyService.settle(c, DEVICE, id);
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private static void require(boolean valid) {
        if (!valid) {
            throw new IllegalStateException("Đơn hàng đã thay đổi hoặc không cho phép thao tác này. Vui lòng tải lại.");
        }
    }

    private static IllegalStateException insufficientStock() {
        return new IllegalStateException("Kho không còn đủ thiết bị khả dụng. Vui lòng liên hệ Manager để bổ sung thiết bị.");
    }

    private static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            ps.setObject(i + 1, args[i]);
        }
    }

    private static void update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Concurrent device/order update");
            }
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
                            case Types.TIMESTAMP ->
                                rs.getObject(i, LocalDateTime.class);
                            case Types.DATE ->
                                rs.getDate(i);
                            default ->
                                rs.getObject(i);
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
