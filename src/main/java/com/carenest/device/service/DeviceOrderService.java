package com.carenest.device.service;

import com.carenest.loyalty.service.LoyaltyService;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.device.dao.DeviceOrderDAO;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Validates device input and permissions; pricing and inventory are
 * authoritative in the DAO.
 */
public class DeviceOrderService {

    public static final int MAX_ORDER_QUANTITY = 10;
    public static final int MAX_IMPORT_QUANTITY = 1000;
    private final DeviceOrderDAO dao = new DeviceOrderDAO();

    public boolean isStaff(UserSessionDTO user) {
        return user != null && "STAFF".equals(user.getRole());
    }

    public boolean isManager(UserSessionDTO user) {
        return user != null && "MANAGER".equals(user.getRole());
    }

    public boolean isCustomer(UserSessionDTO user) {
        return user != null && ("ELDERLY".equals(user.getRole()) || "FAMILY".equals(user.getRole()));
    }

    public Map<String, Object> getProduct() throws SQLException {
        return dao.getProduct();
    }

    public DeviceOrderDAO.InventoryPage getInventory(UserSessionDTO user, String search, String status,
            int page, Integer viewId, boolean importing) throws SQLException {
        require(isManager(user));
        return dao.getInventory(search, status, page, viewId, importing);
    }

    public long getAvailableDeviceCount(UserSessionDTO user) throws SQLException {
        require(isStaff(user));
        return dao.getAvailableDeviceCount();
    }

    public List<Map<String, Object>> getOrders(UserSessionDTO user) throws SQLException {
        require(isStaff(user) || isCustomer(user));
        if (isStaff(user)) {
            return dao.getOrders(null);
        }
        var orders = dao.getOrders(user.getUserId());
        orders.forEach(order -> order.put("canPayOnline", canPayOnline(order)));
        return orders;
    }

    public Map<String, Object> getCustomerOrder(UserSessionDTO user, int id) throws SQLException {
        require(isCustomer(user));
        Map<String, Object> order = dao.getOrder(id);
        if (order == null || ((Number) order.get("customer_id")).intValue() != user.getUserId()) {
            return null;
        }
        return order;
    }

    public boolean canPayOnline(Map<String, Object> order) {
        Object deadline = order.get("payment_deadline_at");
        if (deadline instanceof LocalDateTime && !((LocalDateTime) deadline).isAfter(LocalDateTime.now())) {
            return false;
        }
        return "BANK_TRANSFER".equals(order.get("payment_method")) && "UNPAID".equals(order.get("payment_status"))
                && order.get("transfer_reported_at") == null
                && List.of("PENDING", "CONFIRMED").contains(order.get("order_status"));
    }

    public boolean checkoutReady() throws SQLException {
        return dao.checkoutReady();
    }

    public String defaultAddress(UserSessionDTO user) throws SQLException {
        require(isCustomer(user));
        return "ELDERLY".equals(user.getRole()) ? dao.defaultAddress(user.getUserId()) : "";
    }

    public Map<String, String> bankDetails() {
        String bank = System.getenv("CARENEST_DEVICE_BANK");
        String account = System.getenv("CARENEST_DEVICE_ACCOUNT");
        String holder = System.getenv("CARENEST_DEVICE_HOLDER");
        if (bank == null || bank.isBlank() || account == null || account.isBlank()
                || holder == null || holder.isBlank()) {
            return Map.of();
        }
        return Map.of("name", bank.trim(), "account", account.trim(), "holder", holder.trim());
    }

    public static class InvalidOrder extends IllegalArgumentException {

        public final Map<String, String> errors;

        public InvalidOrder(Map<String, String> errors) {
            super("Vui lòng kiểm tra lại thông tin đặt hàng.");
            this.errors = errors;
        }
    }

    /** One form, stored in the buyer's session until the quote expires. */
    public static final class Checkout implements java.io.Serializable {
        public final String token = UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        private final Map<String, Object> product;
        private Integer orderId;

        public Checkout(Map<String, Object> product) {
            this.product = product;
        }
    }

    public record OrderCreation(int orderId, boolean created) {}

    public OrderCreation createOrder(UserSessionDTO user, Map<String, String> fields, Checkout checkout,
            LoyaltyService.Choice choice) throws SQLException {
        require(isCustomer(user));
        Map<String, String> errors = new LinkedHashMap<>();
        String name = field(fields, errors, "receiverName", "Họ tên", 100);
        String phone = field(fields, errors, "receiverPhone", "Số điện thoại", 20);
        String address = field(fields, errors, "deliveryAddress", "Địa chỉ", 255);
        String note = fields.get("note").strip();
        if (note.length() > 2000) {
            errors.put("note", "Ghi chú tối đa 2.000 ký tự.");
        }
        if (!errors.containsKey("receiverPhone")
                && !phone.replaceAll("[ .-]", "").matches("(?:0|\\+84)(?:[35789]\\d{8}|2\\d{9})")) {
            errors.put("receiverPhone", "Vui lòng nhập số điện thoại Việt Nam hợp lệ.");
        }
        int quantity = 0;
        try {
            String raw = fields.get("quantity").strip();
            if (!raw.matches("[1-9][0-9]*")) {
                throw new NumberFormatException();
            }
            quantity = Integer.parseInt(raw);
            if (quantity > MAX_ORDER_QUANTITY) {
                errors.put("quantity", "Mỗi đơn hàng chỉ được mua tối đa " + MAX_ORDER_QUANTITY + " thiết bị.");
            }
        } catch (NumberFormatException ex) {
            errors.put("quantity", "Số lượng phải là số nguyên dương.");
        }
        String method = fields.get("paymentMethod");
        if (!"COD".equals(method) && !"BANK_TRANSFER".equals(method)) {
            errors.put("paymentMethod", "Vui lòng chọn phương thức thanh toán.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidOrder(errors);
        }
        if (checkout == null) {
            throw new IllegalStateException("Phiên đặt hàng đã hết hạn. Vui lòng kiểm tra lại đơn.");
        }
        if (quantity > ((Number) checkout.product.get("stock")).longValue()) {
            throw new InvalidOrder(Map.of("quantity", "Số lượng thiết bị vượt quá tồn kho hiện có."));
        }
        // Only submissions of the same form wait for each other. Cache the ID after commit.
        synchronized (checkout) {
            if (checkout.orderId != null) {
                return new OrderCreation(checkout.orderId, false);
            }
            checkout.orderId = dao.createOrder(user.getUserId(), checkout.token, checkout.product, quantity,
                    name, phone, address, note, method, choice);
            return new OrderCreation(checkout.orderId, true);
        }
    }

    private static String field(Map<String, String> fields, Map<String, String> errors,
            String key, String label, int max) {
        String value = fields.get(key).strip();
        if (value.isEmpty()) {
            errors.put(key, label + " không được để trống.");
        } else if (value.length() > max) {
            errors.put(key, label + " tối đa " + max + " ký tự.");
        }
        return value;
    }

    public int importDevices(UserSessionDTO user, String quantityText, String name, String model,
            String priceText, String dateText, String notes) throws SQLException {
        require(isManager(user));
        int quantity;
        try {
            quantity = Integer.parseInt(quantityText == null ? "" : quantityText.trim());
            if (quantity < 1 || quantity > MAX_IMPORT_QUANTITY) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Số lượng nhập phải là số nguyên từ 1 đến " + MAX_IMPORT_QUANTITY + ".");
        }
        BigDecimal price = null;
        if (name != null || model != null || priceText != null) {
            name = required(name, 100, "Tên thiết bị");
            model = required(model, 100, "Model");
            try {
                price = new BigDecimal(priceText == null ? "" : priceText.trim());
                if (price.signum() <= 0 || price.scale() > 2 || price.compareTo(new BigDecimal("9999999999.99")) > 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Giá bán phải lớn hơn 0, tối đa 9.999.999.999,99 VNĐ và có tối đa 2 số thập phân.");
            }
        }
        LocalDate date;
        try {
            date = LocalDate.parse(dateText == null ? "" : dateText);
            if (date.isAfter(LocalDate.now())) {
                throw new DateTimeParseException("Future date", dateText, 0);
            }
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Ngày nhập kho không hợp lệ hoặc nằm trong tương lai.");
        }
        dao.importDevices(user.getUserId(), quantity, name, model, price, date, optional(notes, 2000, "Ghi chú"));
        return quantity;
    }

    public void transition(UserSessionDTO user, int id, String action, boolean acknowledged) throws SQLException {
        require(isStaff(user) || isCustomer(user));
        if (!isStaff(user)) {
            require("cancel".equals(action) || "report_transfer".equals(action));
        }
        if (("receive_cod".equals(action) || "verify_transfer".equals(action) || "refund".equals(action) || "complete".equals(action)) && !acknowledged) {
            throw new IllegalArgumentException("Cần xác nhận đã thực hiện thao tác thực tế trước khi cập nhật.");
        }
        dao.transition(id, user.getUserId(), isStaff(user), action == null ? "" : action);
    }

    private static void require(boolean allowed) {
        if (!allowed) {
            throw new SecurityException("Không có quyền thao tác đơn thiết bị.");
        }
    }

    private static String required(String value, int max, String label) {
        String text = optional(value, max, label);
        if (text.isEmpty()) {
            throw new IllegalArgumentException(label + " không được để trống.");
        }
        return text;
    }

    private static String optional(String value, int max, String label) {
        String text = value == null ? "" : value.trim();
        if (text.length() > max) {
            throw new IllegalArgumentException(label + " vượt quá " + max + " ký tự.");
        }
        return text;
    }
}
